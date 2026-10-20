"use client";

import { useEffect, useRef, useState } from "react";
import type { CSSProperties } from "react";
// Partes do envio/download vão direto ao worker quando NEXT_PUBLIC_WORKER_URL
// está definida (a função serverless da Vercel tem teto de 4,5 MB por corpo).
import { urlPesada, buscarEstados, buscarCidades } from "@/lib/migracaoApi";
import type { Estado, Cidade } from "@/lib/migracaoApi";

/* Paleta — espelha a do portal (page.tsx / excel). */
const C = {
  bg0: "#07060d", bg1: "#0d0b17", card: "#15122a", card2: "#1b1736",
  line: "#2a2446", line2: "#3a2f63", text: "#e8e6f5", textDim: "#a49fc7", textMute: "#6e6895",
  indigo: "#6366f1", violet: "#8b5cf6", green: "#22c55e", red: "#ef4444", amber: "#f59e0b",
  grad: "linear-gradient(90deg,#7c3aed 0%,#6366f1 50%,#22d3ee 100%)",
};

/** Uma linha capturada = objeto já chaveado pelos campos do LC. */
type Linha = Record<string, string | number | boolean | null>;
type Capturado = {
  produtos: Linha[]; clientes: Linha[]; fornecedores: Linha[]; receber: Linha[]; pagar: Linha[];
};

const VAZIO: Capturado = { produtos: [], clientes: [], fornecedores: [], receber: [], pagar: [] };
const CHUNK = 40 * 1024 * 1024;

/** Só aceitamos o postMessage vindo do próprio VELO (qualquer subdomínio do tenant). */
function origemEhVelo(origin: string): boolean {
  try {
    const h = new URL(origin).hostname;
    return h === "velosistema.com.br" || h.endsWith(".velosistema.com.br");
  } catch { return false; }
}

export default function VeloConectarPage() {
  const [origin, setOrigin] = useState("");
  const [dados, setDados] = useState<Capturado | null>(null);

  const [regime, setRegime] = useState("SIMPLES");
  const [uf, setUf] = useState("");
  const [cidade, setCidade] = useState("");
  const [cnpjDestino, setCnpj] = useState("");
  const [estados, setEstados] = useState<Estado[]>([]);
  const [cidades, setCidades] = useState<Cidade[]>([]);

  const [erro, setErro] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [jobId, setJobId] = useState<string | null>(null);
  const [status, setStatus] = useState("");
  const [progresso, setProgresso] = useState(0);
  const [total, setTotal] = useState(0);
  const [logs, setLogs] = useState<string[]>([]);
  const [downloadUrl, setDownload] = useState<string | null>(null);
  const logRef = useRef<HTMLPreElement | null>(null);
  const bookmarkRef = useRef<HTMLAnchorElement | null>(null);

  useEffect(() => { setOrigin(window.location.origin); }, []);
  useEffect(() => { buscarEstados().then(setEstados).catch(() => {}); }, []);
  useEffect(() => {
    if (!uf) { setCidades([]); return; }
    buscarCidades(uf).then(setCidades).catch(() => {});
  }, [uf]);

  // Recebe os dados capturados pelo bookmarklet, rodando na aba do VELO.
  useEffect(() => {
    function onMsg(ev: MessageEvent) {
      if (!origemEhVelo(ev.origin)) return;
      const d = ev.data;
      if (d && d.tipo === "velo:dados" && d.payload) {
        setDados({ ...VAZIO, ...d.payload });
        try { (ev.source as Window | null)?.postMessage("velo:ok", ev.origin); } catch { /* ignora */ }
      }
    }
    window.addEventListener("message", onMsg);
    // Avisa o bookmarklet (janela que nos abriu) que já podemos receber.
    try { window.opener?.postMessage("velo:ready", "*"); } catch { /* ignora */ }
    return () => window.removeEventListener("message", onMsg);
  }, []);

  // Polling do status (igual à tela de Excel).
  useEffect(() => {
    if (!jobId) return;
    let parar = false;
    const tick = async () => {
      try {
        const r = await fetch(`/api/status/${jobId}`);
        const d = await r.json();
        setStatus(d.status || "");
        setProgresso(d.progresso || 0);
        setTotal(d.total || 0);
        if (Array.isArray(d.logs)) setLogs(d.logs);
        if (d.status === "CONCLUIDO") { setDownload(urlPesada(`/api/download/${jobId}`)); setEnviando(false); parar = true; }
        else if (d.status === "ERRO" || d.status === "CANCELADO") { setEnviando(false); parar = true; }
      } catch { /* tenta de novo */ }
    };
    tick();
    const id = setInterval(() => { if (!parar) tick(); }, 1500);
    return () => clearInterval(id);
  }, [jobId]);

  useEffect(() => { if (logRef.current) logRef.current.scrollTop = logRef.current.scrollHeight; }, [logs]);

  const contagem = dados
    ? { produtos: dados.produtos.length, clientes: dados.clientes.length, fornecedores: dados.fornecedores.length, receber: dados.receber.length, pagar: dados.pagar.length }
    : null;
  const totalLinhas = contagem ? Object.values(contagem).reduce((a, b) => a + b, 0) : 0;

  // Bookmarklet: injeta a origem deste portal e carrega o script de captura no VELO.
  // O href é setado via ref (abaixo) porque o React faz scrubbing de URLs javascript:.
  const bookmarklet =
    `javascript:(function(){window.__VELO_PORTAL_ORIGIN=${JSON.stringify(origin)};` +
    `var s=document.createElement('script');s.src=${JSON.stringify(origin + "/velo-conectar.js")}+'?v='+Date.now();` +
    `document.body.appendChild(s);})();`;
  useEffect(() => { if (bookmarkRef.current) bookmarkRef.current.setAttribute("href", bookmarklet); }, [bookmarklet]);

  async function iniciarMigracao() {
    if (!dados) return;
    if (!uf || !cidade) { setErro("Selecione o estado e a cidade de destino."); return; }
    setErro(""); setEnviando(true); setLogs([]); setDownload(null);
    try {
      const payload = JSON.stringify({
        produtos: dados.produtos, clientes: dados.clientes, fornecedores: dados.fornecedores,
        receber: dados.receber, pagar: dados.pagar,
      });
      const blob = new Blob([payload], { type: "application/octet-stream" });
      const uuid = (crypto as Crypto).randomUUID();
      const partes = Math.max(1, Math.ceil(blob.size / CHUNK));
      setLogs((l) => [...l, `[Portal] Enviando ${(blob.size / 1048576).toFixed(1)} MB em ${partes} parte(s)...`]);
      for (let i = 0; i < partes; i++) {
        const part = blob.slice(i * CHUNK, Math.min((i + 1) * CHUNK, blob.size));
        const r = await fetch(urlPesada(`/api/chunk/${uuid}/${i}`), {
          method: "POST", headers: { "Content-Type": "application/octet-stream" }, body: part,
        });
        if (!r.ok) throw new Error(`Falha ao enviar parte ${i + 1} (HTTP ${r.status})`);
      }
      setLogs((l) => [...l, "[Portal] Finalizando e iniciando importação..."]);
      const fin = await fetch(`/api/finalize/${uuid}`, {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          sistema: "velosistemas",   // reusa o pipeline da planilha VELO já existente
          uf, cidade, regime, filename: "planilha.json", cnpjDestino: cnpjDestino.replace(/\D/g, ""),
        }),
      });
      const d = await fin.json();
      if (!fin.ok || !d.jobId) throw new Error(d.erro || d.error || "Falha ao iniciar o job.");
      setJobId(d.jobId);
    } catch (err) {
      setErro(err instanceof Error ? err.message : String(err));
      setStatus("ERRO"); setEnviando(false);
    }
  }

  return (
    <main style={{ minHeight: "100vh", background: C.bg0, color: C.text, fontFamily: "system-ui,Arial", padding: "24px 16px" }}>
      <div style={{ maxWidth: 820, margin: "0 auto" }}>
        <h1 style={{ fontSize: 24, fontWeight: 800, margin: "0 0 4px" }}>
          Conectar <span style={{ background: C.grad, WebkitBackgroundClip: "text", WebkitTextFillColor: "transparent" }}>VELO</span>
        </h1>
        <p style={{ color: C.textDim, margin: "0 0 20px" }}>
          Puxe os dados direto do VELO, sem baixar planilha. O login acontece no próprio VELO (onde você resolve a verificação); aqui só chega o que foi capturado.
        </p>

        {!dados && (
          <section style={card()}>
            <h2 style={h2()}>Como conectar</h2>
            <ol style={{ color: C.textDim, lineHeight: 1.7, paddingLeft: 18, margin: "8px 0 16px" }}>
              <li>Arraste o botão abaixo para a sua barra de favoritos (uma vez só).</li>
              <li>Abra o <b>VELO</b> e faça login normalmente.</li>
              <li>Clique no favorito <b>Conectar VELO → Migrador</b>. Um painel abre no canto: marque o que migrar e clique <b>Capturar e enviar</b>.</li>
              <li>Esta aba recebe os dados automaticamente — então é só escolher o destino e migrar.</li>
            </ol>
            <a
              ref={bookmarkRef}
              onClick={(e) => e.preventDefault()}
              draggable
              style={{
                display: "inline-block", background: C.grad, color: "#fff", fontWeight: 700,
                padding: "10px 18px", borderRadius: 10, textDecoration: "none", cursor: "grab",
              }}
            >
              ⚡ Conectar VELO → Migrador
            </a>
            <p style={{ color: C.textMute, fontSize: 12, marginTop: 10 }}>
              Arraste para os favoritos — clicar aqui não faz nada (o favorito só funciona dentro da página do VELO).
            </p>
            <div style={{ marginTop: 18, padding: 12, background: C.bg1, border: `1px solid ${C.line}`, borderRadius: 10, color: C.textDim, fontSize: 13 }}>
              Aguardando a captura no VELO… deixe esta aba aberta.
            </div>
          </section>
        )}

        {dados && !jobId && (
          <section style={card()}>
            <h2 style={h2()}>Dados capturados</h2>
            <div style={{ display: "flex", flexWrap: "wrap", gap: 8, margin: "4px 0 18px" }}>
              {([
                ["Produtos", contagem!.produtos, C.indigo],
                ["Clientes", contagem!.clientes, C.violet],
                ["Fornecedores", contagem!.fornecedores, C.violet],
                ["A receber", contagem!.receber, C.green],
                ["A pagar", contagem!.pagar, C.amber],
              ] as const).map(([rot, n, cor]) => (
                <span key={rot} style={{ background: C.bg1, border: `1px solid ${cor}`, color: C.text, borderRadius: 999, padding: "6px 12px", fontSize: 13 }}>
                  {rot}: <b>{n.toLocaleString("pt-BR")}</b>
                </span>
              ))}
            </div>

            <h2 style={h2()}>Destino no LC</h2>
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12, marginBottom: 12 }}>
              <label style={lbl()}>Estado
                <select value={uf} onChange={(e) => { setUf(e.target.value); setCidade(""); }} style={inp()}>
                  <option value="">—</option>
                  {estados.map((e) => <option key={e.id} value={e.uf}>{e.uf} — {e.nome}</option>)}
                </select>
              </label>
              <label style={lbl()}>Cidade
                <select value={cidade} onChange={(e) => setCidade(e.target.value)} style={inp()} disabled={!uf}>
                  <option value="">—</option>
                  {cidades.map((c) => <option key={c.id} value={c.nome}>{c.nome}</option>)}
                </select>
              </label>
              <label style={lbl()}>Regime tributário
                <select value={regime} onChange={(e) => setRegime(e.target.value)} style={inp()}>
                  <option value="SIMPLES">Simples Nacional</option>
                  <option value="NORMAL">Regime Normal</option>
                </select>
              </label>
              <label style={lbl()}>CNPJ destino (opcional)
                <input value={cnpjDestino} onChange={(e) => setCnpj(e.target.value)} placeholder="só dígitos" style={inp()} />
              </label>
            </div>

            {erro && <div style={{ color: C.red, marginBottom: 10 }}>{erro}</div>}

            <button
              onClick={iniciarMigracao}
              disabled={enviando || totalLinhas === 0}
              style={{ background: C.grad, color: "#fff", fontWeight: 700, border: 0, borderRadius: 10, padding: "12px 20px", cursor: enviando ? "default" : "pointer", opacity: enviando ? 0.6 : 1 }}
            >
              {enviando ? "Enviando…" : `Migrar ${totalLinhas.toLocaleString("pt-BR")} registro(s)`}
            </button>
            <button
              onClick={() => { setDados(null); setErro(""); }}
              style={{ marginLeft: 10, background: "transparent", color: C.textDim, border: `1px solid ${C.line2}`, borderRadius: 10, padding: "12px 16px", cursor: "pointer" }}
            >
              Capturar de novo
            </button>
          </section>
        )}

        {jobId && (
          <section style={card()}>
            <h2 style={h2()}>Migração</h2>
            <div style={{ color: C.textDim, marginBottom: 8 }}>
              Status: <b style={{ color: status === "CONCLUIDO" ? C.green : status === "ERRO" ? C.red : C.text }}>{status || "iniciando…"}</b>
              {total > 0 && <> · {progresso}/{total}</>}
            </div>
            <pre ref={logRef} style={{ maxHeight: 300, overflow: "auto", background: C.bg1, border: `1px solid ${C.line}`, borderRadius: 10, padding: 12, fontSize: 12, whiteSpace: "pre-wrap", color: C.textDim }}>
              {logs.join("\n")}
            </pre>
            {downloadUrl && (
              <a href={downloadUrl} style={{ display: "inline-block", marginTop: 12, background: C.green, color: "#042", fontWeight: 700, padding: "10px 18px", borderRadius: 10, textDecoration: "none" }}>
                Baixar .sql gerado
              </a>
            )}
          </section>
        )}
      </div>
    </main>
  );
}

function card(): CSSProperties {
  return { background: C.card, border: `1px solid ${C.line}`, borderRadius: 16, padding: 20, marginBottom: 16 };
}
function h2(): CSSProperties { return { fontSize: 15, fontWeight: 700, margin: "0 0 6px", color: C.text }; }
function lbl(): CSSProperties { return { display: "flex", flexDirection: "column", gap: 6, fontSize: 13, color: C.textDim }; }
function inp(): CSSProperties {
  return { background: C.bg1, border: `1px solid ${C.line2}`, color: C.text, borderRadius: 8, padding: "9px 10px", fontSize: 14 };
}
