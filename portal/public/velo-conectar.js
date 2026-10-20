/**
 * Conector direto VELO → Migrador (payload do bookmarklet).
 *
 * <p>Roda DENTRO da página do VELO (`velo.velosistema.com.br`), depois que o
 * cliente já logou e resolveu o captcha. Só aqui a chamada à API do VELO é
 * válida: é a mesma origem da API e a sessão (JWT) já existe. O migrador não
 * consegue logar sozinho — o login tem Cloudflare Turnstile. Por isso a captura
 * acontece no navegador do cliente, e o que viaja para o migrador já são as
 * linhas prontas (sem senha, sem token).
 *
 * <p>Fluxo:
 *   1. Captura o header Authorization de uma requisição real do app (a sessão
 *      fica cifrada no sessionStorage, então lemos o token do tráfego vivo).
 *   2. Mostra um painel: o cliente marca o que quer (produtos, clientes,
 *      fornecedores, contas a receber/pagar) e clica "Capturar e enviar".
 *   3. Para cada entidade: dispara o relatório na API do VELO
 *      (generate → status → baixa o JSON), mapeia os campos do VELO para as
 *      chaves que o importador do migrador já consome ("velosistemas").
 *   4. Abre o portal do migrador e entrega as linhas por postMessage. O portal
 *      (origem permitida) é quem sobe ao worker — assim o worker não muda.
 *
 * <p>O PORTAL_ORIGIN é injetado pela página /velo que gera o bookmarklet
 * (window.__VELO_PORTAL_ORIGIN), caindo para a origem atual quando ausente.
 */
(function () {
  "use strict";

  var API = "https://v1.api.velosistema.com.br";
  var PORTAL_ORIGIN = window.__VELO_PORTAL_ORIGIN || "";
  var GRUPO_ACESSO = "1"; // grupoAcessoId/empresa padrão da base de teste; lido do app quando possível

  // Relatórios (id + controler) confirmados na árvore do VELO.
  var RELATORIOS = {
    produtos:     { nome: "Lista de Produtos",          controler: "listarProdutoRelatorio",   id: 2 },
    clientes:     { nome: "Lista de Clientes",          controler: "listarClienteRelatorio",   id: 4 },
    fornecedores: { nome: "Lista de Fornecedores",      controler: "listarFornecedorRelatorio",id: 5 },
    receber:      { nome: "Contas a Receber em Aberto", controler: "listaContaReceberAberto",  id: 7 },
    pagar:        { nome: "Contas a Pagar em Aberto",   controler: "listaContaPagarAberto",    id: 11 },
  };

  /* ── Número pt-BR/en tolerante (mesma regra do ExcelValores do worker) ── */
  function num(v) {
    if (v == null) return 0;
    var s = String(v).replace(/[^0-9,.-]/g, "");
    if (!s || s === "-") return 0;
    var a = s.lastIndexOf(","), b = s.lastIndexOf(".");
    if (a >= 0 && b >= 0) s = a > b ? s.replace(/\./g, "").replace(",", ".") : s.replace(/,/g, "");
    else if (a >= 0) s = s.replace(",", ".");
    var n = parseFloat(s);
    return isNaN(n) ? 0 : n;
  }
  function str(v) { return v == null ? "" : String(v); }

  /* ── Captura do token: hook em fetch/XHR + gatilho de tráfego ─────────── */
  var authHeader = null;
  function registrar(h) {
    if (!h) return;
    var a = h.Authorization || h.authorization;
    if (a && /bearer/i.test(a)) authHeader = a;
  }
  (function instalarHook() {
    if (window.__veloHook) return; window.__veloHook = 1;
    var of = window.fetch;
    window.fetch = function (input, init) {
      try {
        var h = (init && init.headers) || (input && input.headers);
        if (h && String((typeof input === "string" ? input : input && input.url)).indexOf("velosistema") >= 0) {
          var obj = {};
          if (h.forEach) h.forEach(function (v, k) { obj[k] = v; }); else Object.assign(obj, h);
          registrar(obj);
        }
      } catch (e) {}
      return of.apply(this, arguments);
    };
    var oset = XMLHttpRequest.prototype.setRequestHeader;
    XMLHttpRequest.prototype.setRequestHeader = function (k, v) {
      try { if (/^authorization$/i.test(k) && /bearer/i.test(v)) authHeader = v; } catch (e) {}
      return oset.apply(this, arguments);
    };
  })();

  // Provoca uma requisição autenticada do próprio app para revelar o token,
  // sem navegar para fora: clica num item de menu da barra lateral. Os itens têm
  // ícone Material junto do texto ("home" + "INÍCIO"), então casamos por trecho,
  // sem acento, e só em elemento visível.
  function norm(s) { return (s || "").normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase(); }
  function provocarTrafego() {
    try {
      var all = document.querySelectorAll("a, [routerlink], li, button");
      for (var i = 0; i < all.length; i++) {
        var el = all[i];
        if (el.offsetParent === null) continue; // invisível
        if (/\b(inicio|home|produtos|pessoas)\b/.test(norm(el.textContent))) { el.click(); return; }
      }
    } catch (e) {}
  }

  function esperarToken(ms) {
    return new Promise(function (resolve) {
      if (authHeader) return resolve(authHeader);
      provocarTrafego();
      var fim = Date.now() + (ms || 9000);
      var t = setInterval(function () {
        if (authHeader || Date.now() > fim) { clearInterval(t); resolve(authHeader); }
      }, 300);
    });
  }

  function headers() {
    return { "Authorization": authHeader, "Content-Type": "application/json", "Accept": "application/json" };
  }

  /* ── Geração de um relatório: generate → status → baixa o JSON ────────── */
  async function gerar(rel, onLog) {
    var body = {
      type: "JSON_QUERY", reportName: rel.nome, reportId: rel.controler,
      userId: "1", veloId: "1",
      parameters: {
        filtroTexto: "", orderBy: "", ascDesc: "asc", camposPersonalizados: [],
        empresasIds: GRUPO_ACESSO, filtros: "", relatorioId: String(rel.id), grupoAcessoId: GRUPO_ACESSO,
      },
    };
    var g = await fetch(API + "/reports/generate/custom", { method: "POST", headers: headers(), body: JSON.stringify(body) });
    if (!g.ok) throw new Error(rel.nome + ": falha ao iniciar (HTTP " + g.status + ")");
    var job = await g.json();
    var s, tentativas = 0;
    do {
      await new Promise(function (r) { setTimeout(r, 700); });
      s = await (await fetch(API + "/reports/status/" + job.jobId, { headers: headers() })).json();
      tentativas++;
      if (onLog && s.progress != null) onLog("   " + rel.nome + ": " + s.status + " " + (s.progress || 0) + "%");
    } while (s.status !== "COMPLETED" && s.status !== "FAILED" && tentativas < 40);
    if (s.status !== "COMPLETED") throw new Error(rel.nome + ": não concluiu (" + s.status + ")");
    var url = s.response && s.response.jsonFile && s.response.jsonFile.url;
    if (!url) throw new Error(rel.nome + ": resultado sem arquivo");
    return await (await fetch(url)).json();
  }

  /* ── Mapas VELO → chaves do importador do migrador (velosistemas) ─────── */
  function mapProduto(r) {
    return {
      codigo: str(r.produtoId), nome: str(r.produto), codigo_barras: str(r.codBarras),
      referencia: str(r.referencia), ncm: str(r.ncm), cest: str(r.cest),
      cst: str(r.cstcsosn), cfop: str(r.cfop),
      preco_custo: str(r.precoCusto), preco_venda: str(r.precoVenda),
      estoque: str(r.quantidade != null ? r.quantidade : r.produtoEstoque),
      unidade: str(r.unidade), categoria: str(r.grupo), fabricante: str(r.marca),
      fornecedor: str(r.ultimoFornecedor), balanca: str(r.isBalanca),
    };
  }
  function mapPessoa(r) {
    return {
      codigo: str(r.pessoaId), nome: str(r.nomeRazaoSocial), apelido: str(r.apelidoFantasia),
      cpf_cnpj: str(r.cpfCnpj), tipo: str(r.isTipoPessoa), telefone: str(r.telefone),
      email: str(r.email), logradouro: str(r.logradouro), numero: str(r.numero),
      complemento: str(r.complemento), bairro: str(r.bairro), cidade: str(r.cidade),
      estado: str(r.estado), cep: str(r.cep), referencia: str(r.referencia),
    };
  }
  function mapCliente(r) { var p = mapPessoa(r); p.ativo = str(r.isCliente); return p; }
  function mapFornecedor(r) {
    var p = mapPessoa(r); p.ie = str(r.ie); p.celular = ""; return p;
  }
  // Conta a receber/pagar: o título usa o SALDO = valorParcela − valorPago
  // (principal em aberto). O valorAtual do VELO soma juros/multa de atraso, que
  // o LC recalcula sozinho — por isso NÃO é usado. Parcela quitada (saldo ≤ 0)
  // não vira título.
  function mapReceber(r) {
    var saldo = Math.round((num(r.valorParcela) - num(r.valorPago)) * 100) / 100;
    return {
      cliente_codigo: str(r.pessoaId), cliente_nome: str(r.nomeRazaoSocial),
      documento: str(r.documento), parcela: str(r.parcela), valor: saldo,
      vencimento: str(r.dataVencimento), emissao: str(r.dataEmissao), obs: str(r.descricao),
    };
  }
  function mapPagar(r) {
    var saldo = Math.round((num(r.valorParcela) - num(r.valorPago)) * 100) / 100;
    return {
      fornecedor_codigo: str(r.pessoaId), fornecedor_nome: str(r.nomeRazaoSocial),
      documento: str(r.documento), parcela: str(r.parcela), valor: saldo,
      vencimento: str(r.dataVencimento), emissao: str(r.dataEmissao), obs: str(r.descricao),
    };
  }

  async function capturar(selecao, onLog) {
    var out = { produtos: [], clientes: [], fornecedores: [], receber: [], pagar: [] };
    if (selecao.produtos) { onLog("Produtos…"); out.produtos = (await gerar(RELATORIOS.produtos, onLog)).map(mapProduto); onLog("  ✓ " + out.produtos.length + " produto(s)"); }
    if (selecao.clientes) { onLog("Clientes…"); out.clientes = (await gerar(RELATORIOS.clientes, onLog)).map(mapCliente); onLog("  ✓ " + out.clientes.length + " cliente(s)"); }
    if (selecao.fornecedores) { onLog("Fornecedores…"); out.fornecedores = (await gerar(RELATORIOS.fornecedores, onLog)).map(mapFornecedor); onLog("  ✓ " + out.fornecedores.length + " fornecedor(es)"); }
    if (selecao.receber) { onLog("Contas a receber…"); out.receber = (await gerar(RELATORIOS.receber, onLog)).map(mapReceber).filter(function (x) { return x.valor > 0; }); onLog("  ✓ " + out.receber.length + " título(s) a receber (saldo > 0)"); }
    if (selecao.pagar) { onLog("Contas a pagar…"); out.pagar = (await gerar(RELATORIOS.pagar, onLog)).map(mapPagar).filter(function (x) { return x.valor > 0; }); onLog("  ✓ " + out.pagar.length + " título(s) a pagar (saldo > 0)"); }
    return out;
  }

  /* ── Entrega ao portal do migrador (postMessage para a janela aberta) ─── */
  function entregar(payload, onLog) {
    if (!PORTAL_ORIGIN) { onLog("ERRO: origem do migrador não configurada no bookmarklet."); return; }
    onLog("Abrindo o migrador…");
    var w = window.open(PORTAL_ORIGIN + "/velo?handoff=1", "migradorVelo");
    if (!w) { onLog("ERRO: o navegador bloqueou a janela. Libere pop-ups e tente de novo."); return; }
    var enviado = false;
    function onMsg(ev) {
      if (ev.origin !== PORTAL_ORIGIN) return;
      if (ev.data === "velo:ready" && !enviado) {
        enviado = true;
        w.postMessage({ tipo: "velo:dados", payload: payload }, PORTAL_ORIGIN);
        onLog("Dados enviados ao migrador. Continue na aba do migrador.");
      }
      if (ev.data === "velo:ok") { onLog("✓ Migrador recebeu os dados."); window.removeEventListener("message", onMsg); }
    }
    window.addEventListener("message", onMsg);
    // Reenvia enquanto a aba do portal ainda não sinalizou "ready".
    var tentativas = 0;
    var t = setInterval(function () {
      if (enviado || tentativas++ > 20) { clearInterval(t); return; }
      try { w.postMessage({ tipo: "velo:dados", payload: payload }, PORTAL_ORIGIN); } catch (e) {}
    }, 500);
  }

  /* ── Painel (overlay) ──────────────────────────────────────────────────── */
  function painel() {
    if (document.getElementById("velo-conectar-box")) return;
    var box = document.createElement("div");
    box.id = "velo-conectar-box";
    box.style.cssText = "position:fixed;top:16px;right:16px;z-index:2147483647;width:340px;background:#fff;border:1px solid #ddd;border-radius:12px;box-shadow:0 8px 30px rgba(0,0,0,.25);font:13px/1.4 system-ui,Arial;color:#222;overflow:hidden";
    box.innerHTML =
      '<div style="background:#c0392b;color:#fff;padding:10px 14px;font-weight:700;display:flex;justify-content:space-between;align-items:center">' +
      'Migrador · Conectar VELO<span id="velo-x" style="cursor:pointer;font-weight:400">✕</span></div>' +
      '<div style="padding:14px">' +
      '<div style="margin-bottom:8px;color:#555">Marque o que deseja migrar:</div>' +
      ["produtos", "clientes", "fornecedores", "receber", "pagar"].map(function (k) {
        var rot = { produtos: "Produtos", clientes: "Clientes", fornecedores: "Fornecedores", receber: "Contas a receber", pagar: "Contas a pagar" }[k];
        return '<label style="display:block;margin:4px 0"><input type="checkbox" data-k="' + k + '" checked> ' + rot + "</label>";
      }).join("") +
      '<button id="velo-go" style="margin-top:10px;width:100%;background:#c0392b;color:#fff;border:0;border-radius:8px;padding:10px;font-weight:700;cursor:pointer">Capturar e enviar</button>' +
      '<pre id="velo-log" style="margin-top:10px;max-height:160px;overflow:auto;background:#f7f7f7;border-radius:8px;padding:8px;white-space:pre-wrap;color:#333"></pre>' +
      "</div>";
    document.body.appendChild(box);
    var logEl = box.querySelector("#velo-log");
    function onLog(m) { logEl.textContent += (logEl.textContent ? "\n" : "") + m; logEl.scrollTop = logEl.scrollHeight; }
    box.querySelector("#velo-x").onclick = function () { box.remove(); };
    box.querySelector("#velo-go").onclick = async function () {
      var btn = this; btn.disabled = true; btn.textContent = "Capturando…";
      var sel = {};
      box.querySelectorAll("input[data-k]").forEach(function (c) { sel[c.getAttribute("data-k")] = c.checked; });
      try {
        onLog("Obtendo sessão do VELO…");
        await esperarToken(9000);
        if (!authHeader) { onLog("Não achei a sessão. Clique em qualquer menu do VELO e tente de novo."); btn.disabled = false; btn.textContent = "Capturar e enviar"; return; }
        onLog("Sessão OK. Gerando relatórios…");
        var dados = await capturar(sel, onLog);
        var tot = dados.produtos.length + dados.clientes.length + dados.fornecedores.length + dados.receber.length + dados.pagar.length;
        if (tot === 0) { onLog("Nada selecionado/retornado."); btn.disabled = false; btn.textContent = "Capturar e enviar"; return; }
        entregar(dados, onLog);
        btn.textContent = "Concluído";
      } catch (e) {
        onLog("ERRO: " + (e && e.message ? e.message : e));
        btn.disabled = false; btn.textContent = "Tentar de novo";
      }
    };
  }

  painel();
})();
