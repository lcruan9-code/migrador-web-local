"use client";

import { useCallback, useEffect, useState } from "react";
import { TokenApi, fmtData, fmtNumero } from "./comum";

/* Aba "Portal de API": onde se cria a credencial de um consumidor externo e onde está
   documentado o que ele pode chamar.

   O token em claro aparece uma única vez, no momento em que é criado — o worker guarda só o
   hash. Quem perder gera outro e revoga o antigo. */

type Endpoint = {
  metodo: string;
  caminho: string;
  o_que: string;
  params?: string;
  exemplo?: string;
};

const ENDPOINTS: Endpoint[] = [
  {
    metodo: "GET",
    caminho: "/api/relatorio/resumo",
    o_que: "Indicadores agregados: quantidade, taxa de sucesso, tempos, ranking de sistemas, série diária, uso por horário e erros mais frequentes.",
    params: "dias, de, ate, sistema, status, uf",
  },
  {
    metodo: "GET",
    caminho: "/api/relatorio/migracoes",
    o_que: "Lista das migrações. Com formato=xlsx devolve a planilha do Excel; com formato=csv devolve o CSV (BOM + ponto e vírgula).",
    params: "dias, de, ate, sistema, status, uf, limite, offset, formato=json|csv|xlsx",
  },
  {
    metodo: "GET",
    caminho: "/api/relatorio/status/{job}",
    o_que: "Situação de uma migração — responde tanto do que está em execução quanto do que já terminou. Aceita o id completo ou os 8 primeiros caracteres.",
  },
  {
    metodo: "GET",
    caminho: "/api/relatorio/migracao/{job}",
    o_que: "Detalhe de uma migração do histórico, com a quebra de inseridos/ignorados/erros por step.",
  },
];

function Copiavel({ texto, rotulo }: { texto: string; rotulo?: string }) {
  const [copiado, setCopiado] = useState(false);
  return (
    <button
      className="copiavel"
      title="Clique para copiar"
      onClick={async () => {
        try {
          await navigator.clipboard.writeText(texto);
          setCopiado(true);
          setTimeout(() => setCopiado(false), 1600);
        } catch { /* clipboard bloqueado fora de https */ }
      }}
    >
      <code>{rotulo ?? texto}</code>
      <span>{copiado ? "✓ copiado" : "copiar"}</span>
    </button>
  );
}

export default function PortalApi({ senha }: { senha: string }) {
  const [tokens, setTokens] = useState<TokenApi[]>([]);
  const [doAmbiente, setDoAmbiente] = useState(0);
  const [nome, setNome] = useState("");
  const [novo, setNovo] = useState<{ nome: string; token: string } | null>(null);
  const [msg, setMsg] = useState("");
  const [base, setBase] = useState("");
  const [teste, setTeste] = useState("");
  const [testando, setTestando] = useState(false);

  const carregar = useCallback(async () => {
    try {
      const r = await fetch("/api/admin/tokens", { headers: { "X-Admin-Senha": senha } });
      if (!r.ok) return;
      const d = await r.json();
      setTokens(d.tokens ?? []);
      setDoAmbiente(d.doAmbiente ?? 0);
    } catch { /* worker fora do ar: a aba segue mostrando a documentação */ }
  }, [senha]);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setBase(window.location.origin);   // só existe no cliente
    carregar();
  }, [carregar]);

  const criar = async () => {
    setMsg("");
    setNovo(null);
    try {
      const r = await fetch("/api/admin/tokens", {
        method: "POST",
        headers: { "Content-Type": "application/json", "X-Admin-Senha": senha },
        body: JSON.stringify({ acao: "criar", nome }),
      });
      const d = await r.json();
      if (!r.ok) { setMsg(d?.erro ?? "Não foi possível criar o token."); return; }
      setNovo({ nome: d.nome, token: d.token });
      setNome("");
      setTokens(d.tokens ?? []);
    } catch { setMsg("Worker indisponível."); }
  };

  const revogar = async (t: TokenApi) => {
    if (!window.confirm(`Revogar o token "${t.nome}"? Quem estiver usando perde o acesso na hora.`)) return;
    setMsg("");
    try {
      const r = await fetch("/api/admin/tokens", {
        method: "POST",
        headers: { "Content-Type": "application/json", "X-Admin-Senha": senha },
        body: JSON.stringify({ acao: "revogar", id: t.id }),
      });
      const d = await r.json();
      setTokens(d.tokens ?? []);
      setMsg(r.ok ? `Token "${t.nome}" revogado.` : (d?.mensagem ?? "Falha ao revogar."));
    } catch { setMsg("Worker indisponível."); }
  };

  const testar = async () => {
    setTestando(true);
    setTeste("");
    try {
      const r = await fetch("/api/relatorio/resumo?dias=30", { headers: { "X-Admin-Senha": senha } });
      const txt = await r.text();
      setTeste(`HTTP ${r.status}\n\n${txt.slice(0, 1200)}${txt.length > 1200 ? "\n… (resposta truncada)" : ""}`);
    } catch {
      setTeste("Falha na chamada — worker indisponível.");
    } finally { setTestando(false); }
  };

  return (
    <div className="api">
      {/* ─── Credenciais ─── */}
      <div className="card bloco">
        <div className="bloco-head">
          <h3>Credenciais de acesso</h3>
          <span className="legenda-txt">{tokens.length} token(s) ativo(s)</span>
        </div>
        <p className="ajuda">
          Cada consumidor (BI, planilha, sistema do cliente) usa o seu próprio token. Assim dá para
          revogar um sem derrubar os outros e para ver quem andou consultando.
        </p>

        <div className="linha-criar">
          <input
            placeholder="Para quem é este token? Ex.: BI do setor"
            value={nome}
            maxLength={60}
            onChange={(e) => setNome(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && criar()}
          />
          <button className="btn-sm primario" onClick={criar} disabled={nome.trim() === ""}>Gerar token</button>
        </div>

        {novo && (
          <div className="alerta atencao">
            <b>Token de “{novo.nome}” criado.</b> Copie agora — ele não pode ser exibido novamente
            (o servidor guarda apenas o hash).
            <div className="token-novo"><Copiavel texto={novo.token} /></div>
          </div>
        )}
        {msg && <div className="alerta">{msg}</div>}

        <div className="tabela-rolagem">
          <table className="tabela">
            <thead>
              <tr><th>Nome</th><th>Início do token</th><th>Criado</th><th>Último uso</th><th className="num">Chamadas</th><th /></tr>
            </thead>
            <tbody>
              {tokens.length === 0 && (
                <tr><td colSpan={6} className="vazio">Nenhum token criado ainda.</td></tr>
              )}
              {tokens.map((t) => (
                <tr key={t.id}>
                  <td>{t.nome}</td>
                  <td><code>{t.prefixo}…</code></td>
                  <td>{fmtData(t.criadoEm)}</td>
                  <td>{t.ultimoUso ? fmtData(t.ultimoUso) : "nunca usado"}</td>
                  <td className="num">{fmtNumero(t.usos)}</td>
                  <td className="num"><button className="btn-sm perigo" onClick={() => revogar(t)}>Revogar</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {doAmbiente > 0 && (
          <div className="filtro-nota">
            Há também {doAmbiente} token fixo definido na variável de ambiente
            <code> RELATORIO_TOKENS</code> do servidor — esse não aparece aqui e só muda no servidor.
          </div>
        )}
      </div>

      {/* ─── Como consumir ─── */}
      <div className="card bloco">
        <div className="bloco-head"><h3>Como consumir</h3></div>
        <p className="ajuda">
          Base: <Copiavel texto={base} /> — a mesma URL do portal. O worker fica atrás do túnel e
          não é chamado direto; o portal repassa a credencial.
        </p>
        <div className="cabecalho-auth">
          <span>Autenticação (um dos dois cabeçalhos):</span>
          <Copiavel texto="X-Api-Token: SEU_TOKEN" />
          <Copiavel texto="Authorization: Bearer SEU_TOKEN" />
        </div>

        <div className="endpoints">
          {ENDPOINTS.map((e) => (
            <div key={e.caminho} className="endpoint">
              <div className="ep-head">
                <span className="ep-metodo">{e.metodo}</span>
                <code className="ep-caminho">{e.caminho}</code>
              </div>
              <p>{e.o_que}</p>
              {e.params && <div className="ep-params"><span>Parâmetros:</span> <code>{e.params}</code></div>}
            </div>
          ))}
        </div>

        <div className="exemplo">
          <span>Exemplo — últimas 30 dias em JSON:</span>
          <pre>{`curl -H "X-Api-Token: SEU_TOKEN" \\
  "${base || "https://seu-portal"}/api/relatorio/resumo?dias=30"`}</pre>
        </div>
        <div className="exemplo">
          <span>Exemplo — planilha do Excel de um sistema:</span>
          <pre>{`curl -H "X-Api-Token: SEU_TOKEN" -o migracoes.xlsx \\
  "${base || "https://seu-portal"}/api/relatorio/migracoes?sistema=clippro&formato=xlsx"`}</pre>
        </div>
        <div className="exemplo">
          <span>Exemplo — status de um job (serve para o cliente acompanhar):</span>
          <pre>{`curl -H "X-Api-Token: SEU_TOKEN" \\
  "${base || "https://seu-portal"}/api/relatorio/status/7b9c75f3"`}</pre>
        </div>

        <div className="linha-criar">
          <button className="btn-sm ghost" onClick={testar} disabled={testando}>
            {testando ? "Chamando…" : "Testar /api/relatorio/resumo agora"}
          </button>
        </div>
        {teste && <pre className="resposta">{teste}</pre>}
      </div>
    </div>
  );
}
