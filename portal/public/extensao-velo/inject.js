/**
 * inject.js — roda no CONTEXTO da página do VELO (mundo principal).
 *
 * <p>A content-script (content-velo.js) injeta este arquivo APENAS na aba que o
 * Migrador abriu para conectar. Aqui temos acesso ao fetch/XHR da própria página
 * do VELO, então conseguimos o token da sessão (o sessionStorage é cifrado, por
 * isso lemos o token do tráfego vivo) e chamamos a API na mesma origem (sem CORS).
 *
 * <p>Fluxo automático: espera o cliente logar (captura o Authorization do primeiro
 * request autenticado), gera os relatórios, baixa o JSON, mapeia para as chaves do
 * LC e entrega à content-script por window.postMessage. O cliente só digita a senha.
 */
(function () {
  "use strict";
  if (window.__veloInjetado) return;
  window.__veloInjetado = true;

  var API = "https://v1.api.velosistema.com.br";
  var GRUPO = "1";

  var RELATORIOS = {
    produtos:     { nome: "Lista de Produtos",          controler: "listarProdutoRelatorio",    id: 2 },
    clientes:     { nome: "Lista de Clientes",          controler: "listarClienteRelatorio",    id: 4 },
    fornecedores: { nome: "Lista de Fornecedores",      controler: "listarFornecedorRelatorio", id: 5 },
    receber:      { nome: "Contas a Receber em Aberto", controler: "listaContaReceberAberto",   id: 7 },
    pagar:        { nome: "Contas a Pagar em Aberto",   controler: "listaContaPagarAberto",     id: 11 },
  };

  function post(tipo, extra) {
    var m = { __veloInject: tipo };
    if (extra) for (var k in extra) m[k] = extra[k];
    window.postMessage(m, "*");
  }
  function log(msg) { post("log", { msg: msg }); }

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

  /* ── Captura do token (hook em fetch/XHR) ── */
  var authHeader = null;
  function registrar(h) { if (!h) return; var a = h.Authorization || h.authorization; if (a && /bearer/i.test(a)) authHeader = a; }
  var of = window.fetch;
  window.fetch = function (input, init) {
    try {
      var url = String(typeof input === "string" ? input : (input && input.url));
      var h = (init && init.headers) || (input && input.headers);
      if (h && url.indexOf("velosistema") >= 0) {
        var o = {};
        if (h.forEach) h.forEach(function (v, k) { o[k] = v; }); else Object.assign(o, h);
        registrar(o);
      }
    } catch (e) {}
    return of.apply(this, arguments);
  };
  var oset = XMLHttpRequest.prototype.setRequestHeader;
  XMLHttpRequest.prototype.setRequestHeader = function (k, v) {
    try { if (/^authorization$/i.test(k) && /bearer/i.test(v)) authHeader = v; } catch (e) {}
    return oset.apply(this, arguments);
  };

  function headers() { return { "Authorization": authHeader, "Content-Type": "application/json", "Accept": "application/json" }; }

  function esperarLogin(ms) {
    return new Promise(function (resolve) {
      if (authHeader) return resolve(true);
      var fim = Date.now() + (ms || 300000); // até 5 min: o cliente precisa logar
      var t = setInterval(function () {
        if (authHeader || Date.now() > fim) { clearInterval(t); resolve(!!authHeader); }
      }, 400);
    });
  }

  async function gerar(rel) {
    var body = {
      type: "JSON_QUERY", reportName: rel.nome, reportId: rel.controler, userId: "1", veloId: "1",
      parameters: { filtroTexto: "", orderBy: "", ascDesc: "asc", camposPersonalizados: [], empresasIds: GRUPO, filtros: "", relatorioId: String(rel.id), grupoAcessoId: GRUPO },
    };
    var g = await fetch(API + "/reports/generate/custom", { method: "POST", headers: headers(), body: JSON.stringify(body) });
    if (!g.ok) throw new Error(rel.nome + ": HTTP " + g.status);
    var job = await g.json();
    var s, n = 0;
    do {
      await new Promise(function (r) { setTimeout(r, 700); });
      s = await (await fetch(API + "/reports/status/" + job.jobId, { headers: headers() })).json();
      n++;
    } while (s.status !== "COMPLETED" && s.status !== "FAILED" && n < 40);
    if (s.status !== "COMPLETED") throw new Error(rel.nome + ": " + s.status);
    var url = s.response && s.response.jsonFile && s.response.jsonFile.url;
    if (!url) throw new Error(rel.nome + ": sem arquivo");
    return await (await fetch(url)).json();
  }

  /* ── Mapas VELO → chaves do importador (velosistemas) ── */
  function mapProduto(r) {
    return { codigo: str(r.produtoId), nome: str(r.produto), codigo_barras: str(r.codBarras), referencia: str(r.referencia),
      ncm: str(r.ncm), cest: str(r.cest), cst: str(r.cstcsosn), cfop: str(r.cfop), preco_custo: str(r.precoCusto),
      preco_venda: str(r.precoVenda), estoque: str(r.quantidade != null ? r.quantidade : r.produtoEstoque),
      unidade: str(r.unidade), categoria: str(r.grupo), fabricante: str(r.marca), fornecedor: str(r.ultimoFornecedor), balanca: str(r.isBalanca) };
  }
  function mapPessoa(r) {
    return { codigo: str(r.pessoaId), nome: str(r.nomeRazaoSocial), apelido: str(r.apelidoFantasia), cpf_cnpj: str(r.cpfCnpj),
      tipo: str(r.isTipoPessoa), telefone: str(r.telefone), email: str(r.email), logradouro: str(r.logradouro),
      numero: str(r.numero), complemento: str(r.complemento), bairro: str(r.bairro), cidade: str(r.cidade),
      estado: str(r.estado), cep: str(r.cep), referencia: str(r.referencia) };
  }
  function mapCliente(r) { var p = mapPessoa(r); p.ativo = str(r.isCliente); return p; }
  function mapFornecedor(r) { var p = mapPessoa(r); p.ie = str(r.ie); p.celular = ""; return p; }
  // Título usa o SALDO = valorParcela − valorPago (principal). valorAtual soma juros/multa
  // de atraso que o LC recalcula — não é usado. Saldo ≤ 0 não vira título.
  function mapReceber(r) {
    var s = Math.round((num(r.valorParcela) - num(r.valorPago)) * 100) / 100;
    return { cliente_codigo: str(r.pessoaId), cliente_nome: str(r.nomeRazaoSocial), documento: str(r.documento), parcela: str(r.parcela), valor: s, vencimento: str(r.dataVencimento), emissao: str(r.dataEmissao), obs: str(r.descricao) };
  }
  function mapPagar(r) {
    var s = Math.round((num(r.valorParcela) - num(r.valorPago)) * 100) / 100;
    return { fornecedor_codigo: str(r.pessoaId), fornecedor_nome: str(r.nomeRazaoSocial), documento: str(r.documento), parcela: str(r.parcela), valor: s, vencimento: str(r.dataVencimento), emissao: str(r.dataEmissao), obs: str(r.descricao) };
  }

  async function capturar() {
    var out = { produtos: [], clientes: [], fornecedores: [], receber: [], pagar: [] };
    log("Produtos…");      out.produtos     = (await gerar(RELATORIOS.produtos)).map(mapProduto);
    log("Clientes…");      out.clientes     = (await gerar(RELATORIOS.clientes)).map(mapCliente);
    log("Fornecedores…");  out.fornecedores = (await gerar(RELATORIOS.fornecedores)).map(mapFornecedor);
    log("Contas a receber…"); out.receber   = (await gerar(RELATORIOS.receber)).map(mapReceber).filter(function (x) { return x.valor > 0; });
    log("Contas a pagar…");   out.pagar     = (await gerar(RELATORIOS.pagar)).map(mapPagar).filter(function (x) { return x.valor > 0; });
    return out;
  }

  (async function () {
    try {
      log("Aguardando você logar no VELO…");
      var ok = await esperarLogin(300000);
      if (!ok) { post("erro", { msg: "Tempo esgotado esperando o login." }); return; }
      log("Login detectado. Puxando os dados…");
      await new Promise(function (r) { setTimeout(r, 1200); }); // deixa o app assentar
      var dados = await capturar();
      var tot = dados.produtos.length + dados.clientes.length + dados.fornecedores.length + dados.receber.length + dados.pagar.length;
      log("Pronto: " + tot + " registro(s). Enviando ao Migrador…");
      post("dados", { payload: dados });
    } catch (e) {
      post("erro", { msg: (e && e.message) ? e.message : String(e) });
    }
  })();
})();
