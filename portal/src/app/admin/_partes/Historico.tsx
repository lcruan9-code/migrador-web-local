"use client";

import { useCallback, useEffect, useState } from "react";
import { HistItem, classeStatus, fmtData } from "./comum";

/* Aba Histórico: os arquivos de log crus, do jeito que o worker gravou.
   É a fonte de tudo que a aba Relatórios mostra — quando um número parecer estranho, o log
   completo está aqui para conferir. */

export default function Historico({ senha }: { senha: string }) {
  const [itens, setItens] = useState<HistItem[]>([]);
  const [aberto, setAberto] = useState<string | null>(null);
  const [copiado, setCopiado] = useState("");
  const [carregando, setCarregando] = useState(false);
  const [conteudo, setConteudo] = useState<Record<string, string>>({});
  const [carregandoArq, setCarregandoArq] = useState("");
  const [busca, setBusca] = useState("");

  const carregar = useCallback(async () => {
    setCarregando(true);
    try {
      const r = await fetch("/api/admin/historico", { headers: { "X-Admin-Senha": senha } });
      if (r.ok) { const d = await r.json(); setItens(d.itens ?? []); setConteudo({}); }
    } finally { setCarregando(false); }
  }, [senha]);

  // eslint-disable-next-line react-hooks/set-state-in-effect
  useEffect(() => { carregar(); }, [carregar]);

  /** Busca o log COMPLETO de um arquivo (uma vez; fica em cache). */
  const buscarConteudo = async (arq: string): Promise<string> => {
    if (conteudo[arq] !== undefined) return conteudo[arq];
    setCarregandoArq(arq);
    let txt = "(falha ao carregar o log)";
    try {
      const r = await fetch(`/api/admin/historico?arq=${encodeURIComponent(arq)}`, {
        headers: { "X-Admin-Senha": senha },
      });
      if (r.ok) { const d = await r.json(); txt = d.conteudo ?? ""; }
    } catch { /* mantém a mensagem de falha */ }
    setConteudo((p) => ({ ...p, [arq]: txt }));
    setCarregandoArq("");
    return txt;
  };

  const alternar = (arq: string) => {
    if (aberto === arq) { setAberto(null); return; }
    setAberto(arq);
    void buscarConteudo(arq);
  };

  const copiarLog = async (arq: string) => {
    try {
      const txt = await buscarConteudo(arq);
      await navigator.clipboard.writeText(txt);
      setCopiado(arq);
      setTimeout(() => setCopiado(""), 1800);
    } catch { /* clipboard bloqueado fora de https */ }
  };

  const filtro = busca.trim().toLowerCase();
  const visiveis = filtro
    ? itens.filter((i) => `${i.sistema} ${i.status} ${i.arquivo}`.toLowerCase().includes(filtro))
    : itens;

  return (
    <div className="card bloco hist">
      <div className="bloco-head">
        <h3>Logs de migração ({visiveis.length}{filtro ? ` de ${itens.length}` : ""})</h3>
        <div className="hist-acoes">
          <input placeholder="Filtrar por sistema, situação ou arquivo…" value={busca}
            onChange={(e) => setBusca(e.target.value)} />
          <button className="btn-sm ghost" onClick={carregar}>{carregando ? "Atualizando…" : "Atualizar"}</button>
        </div>
      </div>
      <p className="ajuda">
        Guardados em <code>worker-java/logs-migracoes/</code>. A limpeza automática remove pelo prazo
        de retenção — e o que sai daqui sai também dos relatórios, porque os relatórios são derivados
        destes arquivos.
      </p>

      <div className="hist-lista">
        {visiveis.length === 0 && <div className="vazio">Nenhum log no histórico.</div>}
        {visiveis.map((it) => {
          const exp = aberto === it.arquivo;
          return (
            <div key={it.arquivo} className={`hist-item ${exp ? "aberto" : ""}`}>
              <button className="hist-topo" onClick={() => alternar(it.arquivo)}>
                <span className="seta">{exp ? "▾" : "▸"}</span>
                <span className="tag-sis">{it.sistema || "?"}</span>
                <span className={`tag-st ${classeStatus(it.status)}`}>{it.status}</span>
                <span className="hist-nome" title={it.arquivo}>{it.arquivo}</span>
                <span className="hist-meta">{fmtData(it.quando)} · {(it.tamanho / 1024).toFixed(0)} KB</span>
              </button>
              {exp && (
                <div className="hist-corpo">
                  <pre className="log">
                    {conteudo[it.arquivo] ?? (carregandoArq === it.arquivo ? "Carregando log completo…" : "…")}
                  </pre>
                  <div className="hist-rodape">
                    <button className="btn-sm primario" onClick={() => copiarLog(it.arquivo)}>Copiar log completo</button>
                    {copiado === it.arquivo && <span className="ok-txt">✓ copiado</span>}
                    <span className="legenda-txt">role para ver tudo (vertical e horizontal)</span>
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
