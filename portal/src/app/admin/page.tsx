"use client";

import { useState, useEffect, useCallback } from "react";

/* Portal ADMIN — separado do portal do cliente. Protegido por senha (ADMIN_SENHA).
   Abas: Painel (métricas + fila + log ao vivo + config) e Histórico (logs salvos). */

const c = {
  bg: "#07060d", card: "#15122a", line: "#2a2446", text: "#e8e6f5",
  dim: "#a49fc7", cyan: "#22d3ee", green: "#22c55e", red: "#ef4444",
  amber: "#f59e0b", violet: "#7c3aed",
};

type Metrics = {
  cpuSistemaPct?: number; cpuProcessoPct?: number;
  memTotalMB?: number; memUsadaMB?: number;
  discoLivreGB?: number; discoTotalGB?: number;
  rodando?: number; aguardando?: number; totalJobs?: number;
  concorrencia?: number; retencaoHoras?: number; mediaDuracaoSeg?: number;
};
type JobRun  = { jobId: string; idFull?: string; sistema: string; arquivo: string; progresso: number; total: number; decorridoSeg: number };
type JobFila = { jobId: string; idFull?: string; sistema: string; arquivo: string; posicao: number; etaSeg: number };
type JobsResp = { rodando: JobRun[]; fila: JobFila[] };
type HistItem = { arquivo: string; sistema: string; status: string; quando: number; tamanho: number; trecho: string };

function fmtMin(seg: number) { const m = Math.floor(seg / 60), s = seg % 60; return m > 0 ? `${m}m ${s}s` : `${s}s`; }
function fmtData(ms: number) { try { return new Date(ms).toLocaleString("pt-BR"); } catch { return ""; } }
function corStatus(st: string) { return st === "CONCLUIDO" ? c.green : st === "ERRO" ? c.red : st === "CANCELADO" ? c.dim : c.amber; }

function Badge({ sistema }: { sistema: string }) {
  return <span style={{
    fontSize: 10, fontWeight: 700, textTransform: "uppercase", color: c.violet,
    background: "#1b1736", border: `1px solid ${c.line}`, borderRadius: 999,
    padding: "3px 8px", flex: "0 0 auto",
  }}>{sistema || "?"}</span>;
}

const linha = (cor: string): React.CSSProperties => ({
  display: "flex", alignItems: "center", gap: 10,
  background: c.bg, border: `1px solid ${c.line}`, borderLeft: `3px solid ${cor}`,
  borderRadius: 8, padding: "8px 10px",
});
const ell: React.CSSProperties = {
  fontSize: 13, fontWeight: 600, color: c.text,
  overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap",
};
const box: React.CSSProperties = { background: c.card, border: `1px solid ${c.line}`, borderRadius: 12, padding: 16 };
const inp: React.CSSProperties = {
  width: "100%", background: c.bg, border: `1px solid ${c.line}`, color: c.text,
  padding: "10px 12px", borderRadius: 8, fontSize: 14, outline: "none",
};
const preLog: React.CSSProperties = {
  background: "#000", border: `1px solid ${c.line}`, borderRadius: 8, padding: 10,
  fontFamily: "JetBrains Mono, monospace", fontSize: 11.5, lineHeight: 1.55,
  color: "#cfcae8", maxHeight: 440, overflow: "auto",
  whiteSpace: "pre", margin: 0,                       // sem quebra: linhas longas rolam na horizontal
  width: "100%", maxWidth: "100%", boxSizing: "border-box", // trava a largura — não empurra/vaza nas outras linhas
};

function Stat({ label, value, sub, alert }: { label: string; value: string; sub?: string; alert?: boolean }) {
  return (
    <div style={{ ...box, padding: 14 }}>
      <div style={{ fontSize: 11, color: c.dim, textTransform: "uppercase", letterSpacing: 1 }}>{label}</div>
      <div style={{ fontSize: 24, fontWeight: 800, color: alert ? c.red : c.text, marginTop: 4 }}>{value}</div>
      {sub && <div style={{ fontSize: 11, color: c.dim, marginTop: 2 }}>{sub}</div>}
    </div>
  );
}

function botao(cor: string): React.CSSProperties {
  return { background: cor, border: "none", borderRadius: 8, padding: "8px 14px", color: "#fff", fontWeight: 700, fontSize: 12.5, cursor: "pointer" };
}
const btnCancel: React.CSSProperties = {
  background: "transparent", border: `1px solid ${c.red}66`, color: c.red,
  borderRadius: 8, padding: "6px 10px", fontSize: 11, fontWeight: 700, cursor: "pointer", flex: "0 0 auto",
};

/* ════════════ Aba Histórico ════════════ */
function Historico({ senha }: { senha: string }) {
  const [itens, setItens] = useState<HistItem[]>([]);
  const [aberto, setAberto] = useState<string | null>(null);
  const [copiado, setCopiado] = useState("");
  const [carregando, setCarregando] = useState(false);
  const [conteudo, setConteudo] = useState<Record<string, string>>({});  // log completo por arquivo (cache)
  const [carregandoArq, setCarregandoArq] = useState("");

  const carregar = useCallback(async () => {
    setCarregando(true);
    try {
      const r = await fetch("/api/admin/historico", { headers: { "X-Admin-Senha": senha } });
      if (r.ok) { const d = await r.json(); setItens(d.itens ?? []); setConteudo({}); }
    } finally { setCarregando(false); }
  }, [senha]);

  // eslint-disable-next-line react-hooks/set-state-in-effect
  useEffect(() => { carregar(); }, [carregar]); // carga inicial do histórico (fetch async)

  // Busca o LOG COMPLETO de um arquivo (1x; fica em cache)
  const buscarConteudo = async (arq: string): Promise<string> => {
    if (conteudo[arq] !== undefined) return conteudo[arq];
    setCarregandoArq(arq);
    let txt = "(falha ao carregar o log)";
    try {
      const r = await fetch(`/api/admin/historico?arq=${encodeURIComponent(arq)}`, { headers: { "X-Admin-Senha": senha } });
      if (r.ok) { const d = await r.json(); txt = d.conteudo ?? ""; }
    } catch { /* mantém mensagem de falha */ }
    setConteudo((p) => ({ ...p, [arq]: txt }));
    setCarregandoArq("");
    return txt;
  };

  const toggle = (arq: string) => {
    if (aberto === arq) { setAberto(null); return; }
    setAberto(arq);
    void buscarConteudo(arq);   // carrega o log completo ao expandir
  };

  const copiarLog = async (arq: string) => {
    try {
      const txt = await buscarConteudo(arq);
      await navigator.clipboard.writeText(txt);
      setCopiado(arq); setTimeout(() => setCopiado(""), 1800);
    } catch { /* clipboard pode falhar fora de https */ }
  };

  return (
    <div style={{ ...box, overflowX: "hidden", minWidth: 0 }}>
      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: 12 }}>
        <div style={{ fontSize: 15, fontWeight: 700 }}>Histórico de migrações ({itens.length})</div>
        <button onClick={carregar} style={botao(c.line)}>{carregando ? "Atualizando…" : "Atualizar"}</button>
      </div>
      <div style={{ fontSize: 11, color: c.dim, marginBottom: 10 }}>
        Logs salvos em <code style={{ color: c.cyan }}>worker-java/logs-migracoes/</code> — pode apagar a pasta após analisar.
      </div>
      <div style={{ display: "flex", flexDirection: "column", gap: 8, minWidth: 0 }}>
        {itens.length === 0 && <div style={{ fontSize: 12, color: c.dim }}>Nenhuma migração no histórico ainda.</div>}
        {itens.map((it) => {
          const exp = aberto === it.arquivo;
          return (
            <div key={it.arquivo} style={{ border: `1px solid ${c.line}`, borderRadius: 8, overflow: "hidden", minWidth: 0, flexShrink: 0 }}>
              <div onClick={() => toggle(it.arquivo)}
                style={{ display: "flex", alignItems: "center", gap: 10, padding: "8px 10px", cursor: "pointer", background: c.bg }}>
                <span style={{ color: c.dim, fontSize: 12, width: 12, flex: "0 0 auto" }}>{exp ? "▾" : "▸"}</span>
                <Badge sistema={it.sistema} />
                <span style={{
                  fontSize: 10, fontWeight: 700, color: corStatus(it.status),
                  border: `1px solid ${corStatus(it.status)}55`, borderRadius: 999, padding: "2px 7px", flex: "0 0 auto",
                }}>{it.status}</span>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={ell} title={it.arquivo}>{it.arquivo}</div>
                  <div style={{ fontSize: 11, color: c.dim }}>{fmtData(it.quando)} · {(it.tamanho / 1024).toFixed(0)} KB</div>
                </div>
              </div>
              {exp && (
                <div style={{ padding: 10, borderTop: `1px solid ${c.line}`, display: "flex", flexDirection: "column", gap: 8, minWidth: 0 }}>
                  <pre style={preLog}>{conteudo[it.arquivo] ?? (carregandoArq === it.arquivo ? "Carregando log completo…" : "…")}</pre>
                  <div style={{ display: "flex", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
                    <button onClick={() => copiarLog(it.arquivo)} style={botao(c.violet)}>Copiar log completo</button>
                    {copiado === it.arquivo && <span style={{ fontSize: 12, color: c.green }}>✓ copiado!</span>}
                    <span style={{ fontSize: 10.5, color: c.dim, marginLeft: "auto" }}>log completo · role para ver tudo (vertical e horizontal)</span>
                  </div>
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* ════════════ Página Admin ════════════ */
export default function Admin() {
  const [senha, setSenha] = useState("");
  const [auth, setAuth] = useState(false);
  const [erro, setErro] = useState("");
  const [aba, setAba] = useState<"painel" | "historico">("painel");
  const [m, setM] = useState<Metrics | null>(null);
  const [concorrencia, setConcorrencia] = useState(2);
  const [retencao, setRetencao] = useState(48);
  const [msgConfig, setMsgConfig] = useState("");
  const [jobs, setJobs] = useState<JobsResp | null>(null);
  const [logAberto, setLogAberto] = useState<string | null>(null);
  const [logTxt, setLogTxt] = useState("");
  const [logCopiado, setLogCopiado] = useState(false);
  const [msgCancel, setMsgCancel] = useState("");

  useEffect(() => {
    // Lê a senha salva só APÓS o mount (no SSR não há sessionStorage; ler no render causaria hydration mismatch).
    const s = sessionStorage.getItem("lc_admin_senha");
    // eslint-disable-next-line react-hooks/set-state-in-effect
    if (s) { setSenha(s); setAuth(true); }
  }, []);

  const carregarMetrics = useCallback(async (s: string) => {
    const r = await fetch("/api/metrics", { headers: { "X-Admin-Senha": s } });
    if (r.status === 401) { setAuth(false); sessionStorage.removeItem("lc_admin_senha"); setErro("Senha inválida ou expirada."); return; }
    if (r.ok) setM(await r.json());
  }, []);

  const carregarConfig = useCallback(async (s: string) => {
    const r = await fetch("/api/admin/config", { headers: { "X-Admin-Senha": s } });
    if (r.ok) { const cfg = await r.json(); if (cfg.concorrencia) setConcorrencia(cfg.concorrencia); if (cfg.retencaoHoras) setRetencao(cfg.retencaoHoras); }
  }, []);

  const carregarJobs = useCallback(async (s: string) => {
    const r = await fetch("/api/admin/jobs", { headers: { "X-Admin-Senha": s } });
    if (r.ok) setJobs(await r.json());
  }, []);

  const carregarLog = useCallback(async (idFull: string) => {
    try {
      const r = await fetch(`/api/status/${idFull}`);
      if (r.ok) { const d = await r.json(); setLogTxt((d.logs ?? []).join("\n")); }
    } catch { /* ignora */ }
  }, []);

  // Polling 5s — sincroniza com o worker (API externa); fetch async, setState ocorre depois da resposta.
  useEffect(() => {
    if (!auth || !senha) return;
    // eslint-disable-next-line react-hooks/set-state-in-effect
    carregarMetrics(senha); carregarConfig(senha); carregarJobs(senha);
    const t = setInterval(() => {
      carregarMetrics(senha); carregarJobs(senha);
      if (logAberto) carregarLog(logAberto);
    }, 5000);
    return () => clearInterval(t);
  }, [auth, senha, carregarMetrics, carregarConfig, carregarJobs, carregarLog, logAberto]);

  const verLog = (j: JobRun) => {
    const id = j.idFull;
    if (!id) return;
    if (logAberto === id) { setLogAberto(null); setLogTxt(""); return; }
    setLogAberto(id); setLogTxt("carregando…"); carregarLog(id);
  };

  const entrar = async () => {
    setErro("");
    const r = await fetch("/api/metrics", { headers: { "X-Admin-Senha": senha } });
    if (r.ok) { sessionStorage.setItem("lc_admin_senha", senha); setAuth(true); }
    else setErro("Senha inválida.");
  };

  const salvarConfig = async () => {
    setMsgConfig("");
    const r = await fetch("/api/admin/config", {
      method: "POST", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ senha, concorrencia, retencaoHoras: retencao }),
    });
    if (r.ok) { setMsgConfig("✓ Salvo"); carregarMetrics(senha); } else setMsgConfig("✗ Erro ao salvar (senha?)");
  };

  const cancelarUm = async (idFull?: string, label?: string) => {
    if (!idFull) return;
    if (!window.confirm(`Cancelar a migração "${label || idFull}"?`)) return;
    try {
      const r = await fetch("/api/admin/cancel", {
        method: "POST", headers: { "Content-Type": "application/json", "X-Admin-Senha": senha },
        body: JSON.stringify({ jobId: idFull }),
      });
      const d = await r.json().catch(() => ({}));
      setMsgCancel(d?.mensagem ?? "Solicitado"); carregarJobs(senha);
      setTimeout(() => setMsgCancel(""), 4000);
    } catch { setMsgCancel("✗ Falha ao cancelar"); }
  };

  const pararTudo = async () => {
    if (!window.confirm("PARAR TUDO — cancelar TODAS as migrações (fila + em andamento)?")) return;
    try {
      const r = await fetch("/api/admin/cancel", {
        method: "POST", headers: { "Content-Type": "application/json", "X-Admin-Senha": senha },
        body: JSON.stringify({ all: true }),
      });
      const d = await r.json().catch(() => ({}));
      setMsgCancel(d?.mensagem ?? "Solicitado"); carregarJobs(senha);
      setTimeout(() => setMsgCancel(""), 4000);
    } catch { setMsgCancel("✗ Falha ao parar tudo"); }
  };

  /* ─── Login ─── */
  if (!auth) {
    return (
      <div style={{ minHeight: "100vh", background: c.bg, display: "grid", placeItems: "center", padding: 24 }}>
        <div style={{ ...box, width: 340, display: "flex", flexDirection: "column", gap: 12 }}>
          <div style={{ fontSize: 18, fontWeight: 800, color: c.text }}>Portal Admin — LC</div>
          <div style={{ fontSize: 12, color: c.dim }}>Acesso restrito. Informe a senha de administrador.</div>
          <input type="password" value={senha} placeholder="Senha admin" style={inp}
            onChange={(e) => setSenha(e.target.value)} onKeyDown={(e) => e.key === "Enter" && entrar()} />
          {erro && <div style={{ color: c.red, fontSize: 12 }}>{erro}</div>}
          <button onClick={entrar} style={{ ...botao(c.violet), padding: "11px 14px", fontSize: 14 }}>Entrar</button>
        </div>
      </div>
    );
  }

  /* ─── Dashboard ─── */
  const discoLivre = m?.discoLivreGB ?? 0;
  const discoTotal = m?.discoTotalGB ?? 0;
  const discoAlerta = discoTotal > 0 && discoLivre / discoTotal < 0.1;
  const mediaMin = m?.mediaDuracaoSeg ? Math.round(m.mediaDuracaoSeg / 60) : 0;
  const tab = (id: "painel" | "historico", label: string) => (
    <button onClick={() => setAba(id)} style={{
      background: aba === id ? c.violet : "transparent",
      border: `1px solid ${aba === id ? c.violet : c.line}`,
      color: aba === id ? "#fff" : c.dim, borderRadius: 8, padding: "8px 16px",
      fontWeight: 700, fontSize: 13, cursor: "pointer",
    }}>{label}</button>
  );

  return (
    <div style={{ minHeight: "100vh", background: c.bg, color: c.text, padding: "24px 20px", maxWidth: 1100, margin: "0 auto", width: "100%", overflowX: "hidden", boxSizing: "border-box" }}>
      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: 16 }}>
        <div>
          <div style={{ fontSize: 20, fontWeight: 800 }}>Portal Admin — LC Migrador</div>
          <div style={{ fontSize: 12, color: c.dim }}>atualiza a cada 5s</div>
        </div>
        <button onClick={() => { sessionStorage.removeItem("lc_admin_senha"); setAuth(false); }}
          style={{ background: "transparent", border: `1px solid ${c.line}`, color: c.dim, borderRadius: 8, padding: "8px 12px", cursor: "pointer", fontSize: 12 }}>Sair</button>
      </div>

      {/* Abas */}
      <div style={{ display: "flex", gap: 8, marginBottom: 18 }}>
        {tab("painel", "Painel")}
        {tab("historico", "Histórico")}
      </div>

      {aba === "historico" ? (
        <Historico senha={senha} />
      ) : (
        <>
          {/* Métricas */}
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(160px, 1fr))", gap: 12, marginBottom: 20 }}>
            <Stat label="CPU Sistema" value={m?.cpuSistemaPct != null && m.cpuSistemaPct >= 0 ? `${m.cpuSistemaPct}%` : "—"}
              sub={m?.cpuProcessoPct != null ? `processo ${m.cpuProcessoPct}%` : undefined} />
            <Stat label="Memória" value={m?.memTotalMB ? `${Math.round((m.memUsadaMB ?? 0) / 1024)} / ${Math.round(m.memTotalMB / 1024)} GB` : "—"} />
            <Stat label="Disco livre" value={discoTotal ? `${discoLivre} GB` : "—"} sub={discoTotal ? `de ${discoTotal} GB` : undefined} alert={discoAlerta} />
            <Stat label="Migrações" value={`${m?.rodando ?? 0} rodando`} sub={`${m?.aguardando ?? 0} na fila`} />
            <Stat label="Duração média" value={mediaMin ? `~${mediaMin} min` : "—"} />
            <Stat label="Jobs em memória" value={`${m?.totalJobs ?? 0}`} />
          </div>
          {discoAlerta && (
            <div style={{ ...box, borderColor: c.red, color: c.red, marginBottom: 20, fontSize: 13 }}>
              ⚠ Disco abaixo de 10% livre — risco de falhas. Verifique a limpeza/retenção.
            </div>
          )}

          {/* Fila + log ao vivo */}
          <div style={{ ...box, marginBottom: 20 }}>
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: 10, gap: 10, flexWrap: "wrap" }}>
              <div style={{ fontSize: 15, fontWeight: 700 }}>Fila de migrações</div>
              <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                {msgCancel && <span style={{ fontSize: 11, color: c.amber }}>{msgCancel}</span>}
                <span style={{ fontSize: 11, color: c.dim }}>{(jobs?.rodando.length ?? 0)} em andamento · {(jobs?.fila.length ?? 0)} aguardando</span>
                {((jobs?.rodando.length ?? 0) + (jobs?.fila.length ?? 0)) > 0 && (
                  <button onClick={pararTudo} style={{ ...botao(c.red), fontSize: 11.5, padding: "6px 12px" }}>■ Parar tudo</button>
                )}
              </div>
            </div>
            <div style={{ maxHeight: 360, overflowY: "auto", display: "flex", flexDirection: "column", gap: 8, paddingRight: 4 }}>
              <div style={{ fontSize: 11, color: c.dim, textTransform: "uppercase", letterSpacing: 1 }}>Em andamento ({jobs?.rodando.length ?? 0})</div>
              {(!jobs || jobs.rodando.length === 0) && <div style={{ fontSize: 12, color: c.dim }}>Nenhuma migração em andamento.</div>}
              {jobs?.rodando.map((j) => (
                <div key={j.jobId} style={{ flexShrink: 0 }}>
                  <div onClick={() => verLog(j)} style={{ ...linha("#6366f1"), cursor: j.idFull ? "pointer" : "default" }}>
                    <span style={{ color: c.dim, fontSize: 12, width: 12 }}>{logAberto && j.idFull === logAberto ? "▾" : "▸"}</span>
                    <Badge sistema={j.sistema} />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={ell}>{j.arquivo || "(sem nome)"}</div>
                      <div style={{ fontSize: 11, color: c.dim }}>step {j.progresso}/{j.total} · {fmtMin(j.decorridoSeg)} decorrido · job {j.jobId}</div>
                    </div>
                    <button onClick={(e) => { e.stopPropagation(); cancelarUm(j.idFull, j.arquivo); }} style={btnCancel}>Cancelar</button>
                  </div>
                  {logAberto && j.idFull === logAberto && (
                    <div style={{ padding: "8px 0", display: "flex", flexDirection: "column", gap: 6 }}>
                      <pre style={preLog}>{logTxt}</pre>
                      <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                        <button onClick={async () => { try { await navigator.clipboard.writeText(logTxt); setLogCopiado(true); setTimeout(() => setLogCopiado(false), 1500); } catch {} }} style={botao(c.violet)}>Copiar log</button>
                        {logCopiado && <span style={{ fontSize: 12, color: c.green }}>✓ copiado!</span>}
                        <span style={{ fontSize: 10.5, color: c.dim, marginLeft: "auto" }}>log ao vivo · atualiza a cada 5s</span>
                      </div>
                    </div>
                  )}
                </div>
              ))}

              <div style={{ fontSize: 11, color: c.dim, textTransform: "uppercase", letterSpacing: 1, marginTop: 8 }}>Aguardando ({jobs?.fila.length ?? 0})</div>
              {(!jobs || jobs.fila.length === 0) && <div style={{ fontSize: 12, color: c.dim }}>Fila vazia.</div>}
              {jobs?.fila.map((j) => (
                <div key={j.jobId} style={{ ...linha(c.cyan), flexShrink: 0 }}>
                  <div style={{ width: 26, textAlign: "center", fontWeight: 800, color: c.cyan, flex: "0 0 auto" }}>{j.posicao + 1}</div>
                  <Badge sistema={j.sistema} />
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div style={ell}>{j.arquivo || "(sem nome)"}</div>
                    <div style={{ fontSize: 11, color: c.dim }}>estimativa ~{Math.max(1, Math.round(j.etaSeg / 60))} min para começar · job {j.jobId}</div>
                  </div>
                  <button onClick={() => cancelarUm(j.idFull, j.arquivo)} style={btnCancel}>Cancelar</button>
                </div>
              ))}
            </div>
          </div>

          {/* Configurações */}
          <div style={{ ...box, display: "flex", flexDirection: "column", gap: 14 }}>
            <div style={{ fontSize: 15, fontWeight: 700 }}>Configurações operacionais</div>
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 14 }}>
              <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
                <span style={{ fontSize: 12, color: c.dim }}>Migrações simultâneas</span>
                <input type="number" min={1} max={10} value={concorrencia} style={inp}
                  onChange={(e) => setConcorrencia(Math.max(1, Math.min(10, Number(e.target.value) || 1)))} />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
                <span style={{ fontSize: 12, color: c.dim }}>Retenção de jobs (horas)</span>
                <input type="number" min={1} max={8760} value={retencao} style={inp}
                  onChange={(e) => setRetencao(Math.max(1, Math.min(8760, Number(e.target.value) || 1)))} />
              </label>
            </div>
            <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
              <button onClick={salvarConfig} style={botao(c.green)}>Salvar</button>
              {msgConfig && <span style={{ fontSize: 13, color: msgConfig.startsWith("✓") ? c.green : c.red }}>{msgConfig}</span>}
              <span style={{ fontSize: 11, color: c.dim, marginLeft: "auto" }}>Retenção = tempo do backup/.sql/log antes da limpeza automática.</span>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
