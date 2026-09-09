"use client";

import { useCallback, useEffect, useState } from "react";
import { JobRun, JobsResp, Metrics, fmtDuracao, fmtNumero } from "./comum";

/* Aba Painel: o agora — saúde do servidor, fila e as configurações operacionais.
   Atualiza a cada 5s, como antes. */

export default function Painel({ senha, metrics }: { senha: string; metrics: Metrics | null }) {
  const [jobs, setJobs] = useState<JobsResp | null>(null);
  const [logAberto, setLogAberto] = useState<string | null>(null);
  const [logTxt, setLogTxt] = useState("");
  const [logCopiado, setLogCopiado] = useState(false);
  const [msgCancel, setMsgCancel] = useState("");
  const [concorrencia, setConcorrencia] = useState(2);
  const [retencao, setRetencao] = useState(48);
  const [msgConfig, setMsgConfig] = useState("");

  const carregarJobs = useCallback(async () => {
    try {
      const r = await fetch("/api/admin/jobs", { headers: { "X-Admin-Senha": senha } });
      if (r.ok) setJobs(await r.json());
    } catch { /* worker fora do ar: o painel mostra o último estado */ }
  }, [senha]);

  const carregarConfig = useCallback(async () => {
    try {
      const r = await fetch("/api/admin/config", { headers: { "X-Admin-Senha": senha } });
      if (!r.ok) return;
      const cfg = await r.json();
      if (cfg.concorrencia) setConcorrencia(cfg.concorrencia);
      if (cfg.retencaoHoras) setRetencao(cfg.retencaoHoras);
    } catch { /* mantém os valores atuais */ }
  }, [senha]);

  const carregarLog = useCallback(async (idFull: string) => {
    try {
      const r = await fetch(`/api/status/${idFull}`);
      if (r.ok) { const d = await r.json(); setLogTxt((d.logs ?? []).join("\n")); }
    } catch { /* ignora */ }
  }, []);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    carregarJobs(); carregarConfig();
    const t = setInterval(() => {
      carregarJobs();
      if (logAberto) carregarLog(logAberto);
    }, 5000);
    return () => clearInterval(t);
  }, [carregarJobs, carregarConfig, carregarLog, logAberto]);

  const verLog = (j: JobRun) => {
    const id = j.idFull;
    if (!id) return;
    if (logAberto === id) { setLogAberto(null); setLogTxt(""); return; }
    setLogAberto(id);
    setLogTxt("carregando…");
    carregarLog(id);
  };

  const cancelar = async (corpo: object, aviso: string) => {
    if (!window.confirm(aviso)) return;
    try {
      const r = await fetch("/api/admin/cancel", {
        method: "POST",
        headers: { "Content-Type": "application/json", "X-Admin-Senha": senha },
        body: JSON.stringify(corpo),
      });
      const d = await r.json().catch(() => ({}));
      setMsgCancel(d?.mensagem ?? "Solicitado");
      carregarJobs();
      setTimeout(() => setMsgCancel(""), 4000);
    } catch { setMsgCancel("✗ Falha ao cancelar"); }
  };

  const salvarConfig = async () => {
    setMsgConfig("");
    try {
      const r = await fetch("/api/admin/config", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ senha, concorrencia, retencaoHoras: retencao }),
      });
      setMsgConfig(r.ok ? "✓ Salvo" : "✗ Erro ao salvar (senha?)");
    } catch { setMsgConfig("✗ Worker indisponível"); }
  };

  const discoLivre = metrics?.discoLivreGB ?? 0;
  const discoTotal = metrics?.discoTotalGB ?? 0;
  const discoAlerta = discoTotal > 0 && discoLivre / discoTotal < 0.1;
  const emAndamento = jobs?.rodando.length ?? 0;
  const aguardando = jobs?.fila.length ?? 0;

  return (
    <div className="painel">
      <div className="kpis">
        <div className="kpi">
          <span className="kpi-rotulo">CPU do servidor</span>
          <strong className="kpi-valor">
            {metrics?.cpuSistemaPct != null && metrics.cpuSistemaPct >= 0 ? `${metrics.cpuSistemaPct}%` : "—"}
          </strong>
          <span className="kpi-sub">
            {metrics?.cpuProcessoPct != null ? `processo ${metrics.cpuProcessoPct}%` : "—"}
          </span>
        </div>
        <div className="kpi">
          <span className="kpi-rotulo">Memória</span>
          <strong className="kpi-valor">
            {metrics?.memTotalMB
              ? `${Math.round((metrics.memUsadaMB ?? 0) / 1024)} / ${Math.round(metrics.memTotalMB / 1024)} GB`
              : "—"}
          </strong>
          <span className="kpi-sub">em uso no servidor</span>
        </div>
        <div className={`kpi ${discoAlerta ? "erro" : ""}`}>
          <span className="kpi-rotulo">Disco livre</span>
          <strong className="kpi-valor">{discoTotal ? `${discoLivre} GB` : "—"}</strong>
          <span className="kpi-sub">{discoTotal ? `de ${discoTotal} GB` : "—"}</span>
        </div>
        <div className="kpi">
          <span className="kpi-rotulo">Agora</span>
          <strong className="kpi-valor">{emAndamento} rodando</strong>
          <span className="kpi-sub">{aguardando} na fila · limite {metrics?.concorrencia ?? "—"}</span>
        </div>
        <div className="kpi">
          <span className="kpi-rotulo">Duração média (ETA)</span>
          <strong className="kpi-valor">{fmtDuracao(metrics?.mediaDuracaoSeg ?? 0)}</strong>
          <span className="kpi-sub">base da estimativa da fila</span>
        </div>
        <div className="kpi">
          <span className="kpi-rotulo">Jobs em memória</span>
          <strong className="kpi-valor">{fmtNumero(metrics?.totalJobs)}</strong>
          <span className="kpi-sub">retenção {metrics?.retencaoHoras ?? "—"} h</span>
        </div>
      </div>

      {discoAlerta && (
        <div className="alerta erro">
          ⚠ Disco abaixo de 10% livre — risco de falha na migração. Revise a retenção ou libere espaço.
        </div>
      )}

      {/* ─── Fila ─── */}
      <div className="card bloco">
        <div className="bloco-head">
          <h3>Fila de migrações</h3>
          <div className="hist-acoes">
            {msgCancel && <span className="legenda-txt">{msgCancel}</span>}
            <span className="legenda-txt">{emAndamento} em andamento · {aguardando} aguardando</span>
            {emAndamento + aguardando > 0 && (
              <button className="btn-sm perigo"
                onClick={() => cancelar({ all: true }, "PARAR TUDO — cancelar TODAS as migrações (fila + em andamento)?")}>
                ■ Parar tudo
              </button>
            )}
          </div>
        </div>

        <div className="fila-secao">Em andamento ({emAndamento})</div>
        {emAndamento === 0 && <div className="vazio">Nenhuma migração em andamento.</div>}
        {jobs?.rodando.map((j) => (
          <div key={j.jobId} className="fila-bloco">
            <div className="fila-linha rodando" onClick={() => verLog(j)}>
              <span className="seta">{logAberto && j.idFull === logAberto ? "▾" : "▸"}</span>
              <span className="tag-sis">{j.sistema || "?"}</span>
              <div className="fila-info">
                <span className="corta" title={j.arquivo}>{j.arquivo || "(sem nome)"}</span>
                <em>step {j.progresso}/{j.total} · {fmtDuracao(j.decorridoSeg)} decorrido · job {j.jobId}</em>
              </div>
              <button className="btn-sm perigo"
                onClick={(e) => { e.stopPropagation(); cancelar({ jobId: j.idFull }, `Cancelar a migração "${j.arquivo || j.jobId}"?`); }}>
                Cancelar
              </button>
            </div>
            {logAberto && j.idFull === logAberto && (
              <div className="hist-corpo">
                <pre className="log">{logTxt}</pre>
                <div className="hist-rodape">
                  <button className="btn-sm primario" onClick={async () => {
                    try { await navigator.clipboard.writeText(logTxt); setLogCopiado(true); setTimeout(() => setLogCopiado(false), 1500); }
                    catch { /* clipboard bloqueado */ }
                  }}>Copiar log</button>
                  {logCopiado && <span className="ok-txt">✓ copiado</span>}
                  <span className="legenda-txt">log ao vivo · atualiza a cada 5s</span>
                </div>
              </div>
            )}
          </div>
        ))}

        <div className="fila-secao">Aguardando ({aguardando})</div>
        {aguardando === 0 && <div className="vazio">Fila vazia.</div>}
        {jobs?.fila.map((j) => (
          <div key={j.jobId} className="fila-linha">
            <span className="fila-pos">{j.posicao + 1}</span>
            <span className="tag-sis">{j.sistema || "?"}</span>
            <div className="fila-info">
              <span className="corta" title={j.arquivo}>{j.arquivo || "(sem nome)"}</span>
              <em>começa em ~{Math.max(1, Math.round(j.etaSeg / 60))} min · job {j.jobId}</em>
            </div>
            <button className="btn-sm perigo"
              onClick={() => cancelar({ jobId: j.idFull }, `Cancelar a migração "${j.arquivo || j.jobId}"?`)}>
              Cancelar
            </button>
          </div>
        ))}
      </div>

      {/* ─── Configurações ─── */}
      <div className="card bloco">
        <div className="bloco-head"><h3>Configurações operacionais</h3></div>
        <div className="filtro-campos">
          <label>
            <span>Migrações simultâneas</span>
            <input type="number" min={1} max={10} value={concorrencia}
              onChange={(e) => setConcorrencia(Math.max(1, Math.min(10, Number(e.target.value) || 1)))} />
          </label>
          <label>
            <span>Retenção de jobs (horas)</span>
            <input type="number" min={1} max={8760} value={retencao}
              onChange={(e) => setRetencao(Math.max(1, Math.min(8760, Number(e.target.value) || 1)))} />
          </label>
          <div className="filtro-acoes">
            <button className="btn-sm primario" onClick={salvarConfig}>Salvar</button>
            {msgConfig && <span className={msgConfig.startsWith("✓") ? "ok-txt" : "erro-txt"}>{msgConfig}</span>}
          </div>
        </div>
        <p className="ajuda">
          Retenção é o tempo que o backup, o <code>.sql</code> gerado e o log ficam no servidor antes
          da limpeza automática.
        </p>
      </div>
    </div>
  );
}
