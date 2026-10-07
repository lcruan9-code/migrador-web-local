"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { Barras, Colunas, Horas } from "./Graficos";
import {
  ListaMigracoes, Migracao, NOME_GRUPO, Resumo,
  classeStatus, fmtDataCurta, fmtDiaIso, fmtDuracao, fmtMB, fmtNumero,
} from "./comum";

/* Aba de relatórios: os números da operação e a exportação.
   Tudo vem do worker, que deriva os dados dos próprios logs de migração — a tela não recalcula
   nada, para não haver duas versões da mesma conta. */

const COR_OK = "var(--green)";
const COR_ERRO = "var(--red)";

type Filtros = { dias: string; sistema: string; status: string; de: string; ate: string };

/** Agregacoes das migracoes marcadas como ENTREGUES (worker: Entregas.java). */
type Entregas = {
  total: number;
  porMes: Record<string, number>;
  porSistema: Record<string, number>;
  /** Cada entrega com sistema e data da MIGRACAO (epoch ms) — base dos filtros da tela. */
  itens?: { arquivo: string; sistema: string; quando: number }[];
};

/** Quais series o grafico "Migracoes por dia" mostra. */
type SeriePorDia = "todas" | "concluidas" | "erro";

const SERIES_POR_DIA: [SeriePorDia, string][] = [
  ["todas", "Todas"], ["concluidas", "Concluídas"], ["erro", "Com erro"],
];

const DIA_MS = 86_400_000;

/** Intervalo [de, ate) em epoch ms que os filtros da tela descrevem; null = sem limite. */
function intervalo(f: Filtros): [number | null, number | null] {
  if (f.de || f.ate) {
    const de = f.de ? new Date(`${f.de}T00:00:00`).getTime() : null;
    const ate = f.ate ? new Date(`${f.ate}T00:00:00`).getTime() + DIA_MS : null;   // inclui o dia todo
    return [de, ate];
  }
  if (f.dias) return [Date.now() - Number(f.dias) * DIA_MS, null];
  return [null, null];
}

/** Contagem por chave, na ordem que o comparador mandar. */
function contar<T>(itens: T[], chave: (i: T) => string,
                   ordem: (a: [string, number], b: [string, number]) => number): Record<string, number> {
  const m = new Map<string, number>();
  for (const i of itens) { const k = chave(i); m.set(k, (m.get(k) ?? 0) + 1); }
  return Object.fromEntries([...m.entries()].sort(ordem));
}

const mesDe = (quando: number) => {
  const d = new Date(quando);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}`;
};

/**
 * As entregas dentro dos MESMOS filtros dos outros relatorios (periodo, sistema e situacao).
 * A situacao vem do log quando ele ainda existe; entrega cujo log ja' foi apagado pela retencao
 * conta como concluida — so' se marca como entregue o que deu certo.
 */
function filtrarEntregas(entregas: Entregas, f: Filtros, lista: ListaMigracoes | null): Entregas {
  if (!entregas.itens) return entregas;   // worker antigo: so' as agregacoes, sem como filtrar
  const [de, ate] = intervalo(f);
  const statusPorLog = new Map((lista?.itens ?? []).map((m) => [m.arquivoLog, m.status]));
  const itens = entregas.itens.filter((e) =>
    (de == null || e.quando >= de) && (ate == null || e.quando < ate)
    && (!f.sistema || e.sistema === f.sistema)
    && (!f.status || (statusPorLog.get(e.arquivo) ?? "CONCLUIDO") === f.status));
  return {
    total: itens.length,
    itens,
    porMes: contar(itens, (e) => mesDe(e.quando), (a, b) => a[0].localeCompare(b[0])),
    porSistema: contar(itens, (e) => e.sistema || "?", (a, b) => b[1] - a[1] || a[0].localeCompare(b[0])),
  };
}

const FILTRO_INICIAL: Filtros = { dias: "30", sistema: "", status: "", de: "", ate: "" };

const PERIODOS: { id: string; label: string }[] = [
  { id: "7", label: "7 dias" },
  { id: "30", label: "30 dias" },
  { id: "90", label: "90 dias" },
  { id: "", label: "Tudo" },
];

function montarQuery(f: Filtros, extra?: Record<string, string>) {
  const p = new URLSearchParams();
  if (f.de) p.set("de", f.de);
  if (f.ate) p.set("ate", f.ate);
  if (!f.de && !f.ate && f.dias) p.set("dias", f.dias);
  if (f.sistema) p.set("sistema", f.sistema);
  if (f.status) p.set("status", f.status);
  for (const [k, v] of Object.entries(extra ?? {})) p.set(k, v);
  return p.toString();
}

function Kpi({ rotulo, valor, sub, tom }: { rotulo: string; valor: string; sub?: string; tom?: "ok" | "erro" | "neutro" }) {
  return (
    <div className={`kpi ${tom ?? ""}`}>
      <span className="kpi-rotulo">{rotulo}</span>
      <strong className="kpi-valor">{valor}</strong>
      {sub && <span className="kpi-sub">{sub}</span>}
    </div>
  );
}

export default function Relatorios({ senha }: { senha: string }) {
  const [f, setF] = useState<Filtros>(FILTRO_INICIAL);
  const [resumo, setResumo] = useState<Resumo | null>(null);
  const [entregas, setEntregas] = useState<Entregas | null>(null);
  const [lista, setLista] = useState<ListaMigracoes | null>(null);
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState("");
  const [baixando, setBaixando] = useState("");
  const [detalhe, setDetalhe] = useState<Migracao | null>(null);
  const [seriePorDia, setSeriePorDia] = useState<SeriePorDia>("todas");

  const entreguesFiltradas = useMemo(
    () => (entregas ? filtrarEntregas(entregas, f, lista) : null),
    [entregas, f, lista]);

  const carregar = useCallback(async (filtros: Filtros) => {
    setCarregando(true);
    setErro("");
    const cab = { "X-Admin-Senha": senha };
    const q = montarQuery(filtros);
    try {
      const [r1, r2, r3] = await Promise.all([
        fetch(`/api/relatorio/resumo?${q}`, { headers: cab }),
        fetch(`/api/relatorio/migracoes?${montarQuery(filtros, { limite: "300" })}`, { headers: cab }),
        // Vem tudo; os filtros da tela sao aplicados aqui (filtrarEntregas), sobre o
        // sistema e a data de migracao que o registro guarda mesmo depois do log apagado.
        fetch("/api/admin/entregas", { headers: cab }),
      ]);
      if (!r1.ok) { setErro(r1.status === 401 ? "Sessão expirada — entre novamente." : "Não foi possível carregar os indicadores."); return; }
      setResumo(await r1.json());
      if (r2.ok) setLista(await r2.json());
      if (r3.ok) setEntregas(await r3.json());
    } catch {
      setErro("Worker indisponível — verifique se o servidor de migração está no ar.");
    } finally {
      setCarregando(false);
    }
  }, [senha]);

  // eslint-disable-next-line react-hooks/set-state-in-effect
  useEffect(() => { carregar(f); }, [carregar, f]);   // recarrega quando o filtro muda

  const baixar = async (formato: "xlsx" | "csv") => {
    setBaixando(formato);
    try {
      const r = await fetch(`/api/relatorio/migracoes?${montarQuery(f, { formato })}`, {
        headers: { "X-Admin-Senha": senha },
      });
      if (!r.ok) { setErro("Falha ao gerar o arquivo."); return; }
      const blob = await r.blob();
      const disp = r.headers.get("content-disposition") ?? "";
      const achado = /filename="?([^";]+)"?/.exec(disp);
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = achado ? achado[1] : `migracoes.${formato}`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch {
      setErro("Falha ao baixar o arquivo.");
    } finally {
      setBaixando("");
    }
  };

  const t = resumo?.totais;
  const tp = resumo?.tempos;

  return (
    <div className="rel">
      {/* ─── Filtros ─── */}
      <div className="card filtros">
        <div className="chips">
          {PERIODOS.map((p) => (
            <button
              key={p.id || "tudo"}
              className={`chip ${!f.de && !f.ate && f.dias === p.id ? "on" : ""}`}
              onClick={() => setF({ ...f, dias: p.id, de: "", ate: "" })}
            >{p.label}</button>
          ))}
        </div>
        <div className="filtro-campos">
          <label>
            <span>De</span>
            <input type="date" value={f.de} onChange={(e) => setF({ ...f, de: e.target.value })} />
          </label>
          <label>
            <span>Até</span>
            <input type="date" value={f.ate} onChange={(e) => setF({ ...f, ate: e.target.value })} />
          </label>
          <label>
            <span>Sistema</span>
            <select value={f.sistema} onChange={(e) => setF({ ...f, sistema: e.target.value })}>
              <option value="">Todos</option>
              {(resumo?.sistemasDisponiveis ?? []).map((s) => <option key={s} value={s}>{s}</option>)}
            </select>
          </label>
          <label>
            <span>Situação</span>
            <select value={f.status} onChange={(e) => setF({ ...f, status: e.target.value })}>
              <option value="">Todas</option>
              <option value="CONCLUIDO">Concluídas</option>
              <option value="ERRO">Com erro</option>
              <option value="CANCELADO">Canceladas</option>
            </select>
          </label>
          <div className="filtro-acoes">
            <button className="btn-sm ghost" onClick={() => setF({ ...FILTRO_INICIAL })}>Limpar</button>
            <button className="btn-sm ghost" onClick={() => carregar(f)}>{carregando ? "Atualizando…" : "Atualizar"}</button>
            <button className="btn-sm excel" onClick={() => baixar("xlsx")} disabled={baixando !== ""}>
              {baixando === "xlsx" ? "Gerando…" : "⬇ Excel"}
            </button>
            <button className="btn-sm ghost" onClick={() => baixar("csv")} disabled={baixando !== ""}>
              {baixando === "csv" ? "Gerando…" : "CSV"}
            </button>
          </div>
        </div>
        <div className="filtro-nota">
          Período: <b>{resumo?.periodo ?? "—"}</b> · duração medida da entrada na fila até a conclusão.
        </div>
      </div>

      {erro && <div className="alerta erro">{erro}</div>}

      {/* ─── Indicadores ─── */}
      <div className="kpis">
        <Kpi rotulo="Migrações" valor={fmtNumero(t?.migracoes)} sub={`${fmtNumero(t?.concluidas)} concluídas`} />
        <Kpi rotulo="Taxa de sucesso" valor={t ? `${t.taxaSucessoPct}%` : "—"} sub={`${fmtNumero(t?.comErro)} com erro`}
          tom={t ? (t.taxaSucessoPct >= 90 ? "ok" : t.taxaSucessoPct < 70 ? "erro" : "neutro") : "neutro"} />
        <Kpi rotulo="Tempo médio" valor={fmtDuracao(tp?.mediaSeg ?? 0)} sub={`mediana ${fmtDuracao(tp?.medianaSeg ?? 0)}`} />
        <Kpi rotulo="Pior caso (p90)" valor={fmtDuracao(tp?.p90Seg ?? 0)} sub={`máximo ${fmtDuracao(tp?.maxSeg ?? 0)}`} />
        <Kpi rotulo="Registros migrados" valor={fmtNumero(t?.registros)} sub={`${fmtNumero(t?.registrosComErro)} com erro`} />
        <Kpi rotulo="Volume recebido" valor={fmtMB(t?.volumeMB)} sub={`${t?.horasProcessando ?? 0} h processando`} />
      </div>

      {/* ─── Gráficos ─── */}
      <div className="grid-2">
        <div className="card bloco">
          <div className="bloco-head">
            <h3>Migrações por dia</h3>
            <div className="chips chips-sm">
              {SERIES_POR_DIA.map(([id, rotulo]) => (
                <button key={id} className={`chip ${seriePorDia === id ? "on" : ""}`}
                  onClick={() => setSeriePorDia(id)}>{rotulo}</button>
              ))}
            </div>
          </div>
          <Colunas
            dados={(resumo?.porDia ?? []).slice(-30).map((d) => ({
              rotulo: fmtDiaIso(d.dia),
              fatias: [
                ...(seriePorDia !== "erro" ? [{ valor: d.concluidas, cor: COR_OK, titulo: "concluídas" }] : []),
                ...(seriePorDia !== "concluidas" ? [{ valor: d.comErro, cor: COR_ERRO, titulo: "com erro" }] : []),
              ],
            }))}
          />
        </div>

        {/* ─── Entregues de fato ───
            Separa entrega real de teste. A fonte e' a marcacao do operador no
            Historico, guardada fora dos .log — a retencao apaga os logs, e uma
            marca dentro deles levaria o controle junto. O registro guarda sistema
            e data da migracao, entao os filtros da tela valem aqui tambem mesmo
            depois que o log sumiu — para ver todas, use o periodo "Tudo". */}
        <div className="card bloco">
          <div className="bloco-head">
            <h3>Migrações entregues</h3>
            <span className="legenda">{entreguesFiltradas?.total ?? 0} no filtro · {entregas?.total ?? 0} no total</span>
          </div>
          {!entregas || entregas.total === 0 ? (
            <div className="entregues-vazio">
              Nenhuma migração marcada como entregue ainda. Marque na aba <b>Histórico</b> —
              serve para separar o que foi entregue ao cliente do que foi teste.
            </div>
          ) : !entreguesFiltradas || entreguesFiltradas.total === 0 ? (
            <div className="entregues-vazio">Nenhuma entrega dentro dos filtros selecionados.</div>
          ) : (
            <div className="entregues-rolagem">
              <div style={{ marginBottom: 14 }}>
                <div className="bloco-head" style={{ marginBottom: 6 }}><h3>Por mês</h3></div>
                {Object.entries(entreguesFiltradas.porMes).map(([mes, n]) => {
                  const maior = Math.max(...Object.values(entreguesFiltradas.porMes), 1);
                  return (
                    <div key={mes} className="entregues-barra">
                      <span className="rotulo">{mes}</span>
                      <span className="trilho"><span className="preenche" style={{ width: `${(n / maior) * 100}%` }} /></span>
                      <span className="num">{n}</span>
                    </div>
                  );
                })}
              </div>
              <div>
                <div className="bloco-head" style={{ marginBottom: 6 }}><h3>Por sistema</h3></div>
                {Object.entries(entreguesFiltradas.porSistema).map(([sis, n]) => {
                  const maior = Math.max(...Object.values(entreguesFiltradas.porSistema), 1);
                  return (
                    <div key={sis} className="entregues-barra">
                      <span className="rotulo">{sis}</span>
                      <span className="trilho"><span className="preenche" style={{ width: `${(n / maior) * 100}%` }} /></span>
                      <span className="num">{n}</span>
                    </div>
                  );
                })}
              </div>
            </div>
          )}
        </div>

        <div className="card bloco">
          <div className="bloco-head">
            <h3>Sistemas mais migrados</h3>
            <span className="legenda"><i style={{ background: COR_OK }} />ok <i style={{ background: COR_ERRO }} />erro</span>
          </div>
          <Barras
            dados={(resumo?.porSistema ?? []).map((s) => ({
              rotulo: s.sistema,
              valor: s.total,
              detalhe: s.mediaSeg > 0 ? fmtDuracao(s.mediaSeg) : undefined,
              fatias: [
                { valor: s.concluidas, cor: COR_OK, titulo: "concluídas" },
                { valor: s.comErro, cor: COR_ERRO, titulo: "com erro" },
              ],
            }))}
          />
        </div>

        <div className="card bloco">
          <div className="bloco-head"><h3>Registros por tipo de dado</h3></div>
          <Barras
            dados={(resumo?.porGrupo ?? []).map((g) => ({
              rotulo: NOME_GRUPO[g.grupo] ?? g.grupo,
              valor: g.registros,
            }))}
            cor="var(--lc-purple)"
          />
        </div>

        <div className="card bloco">
          <div className="bloco-head">
            <h3>Uso por horário</h3>
            <span className="legenda-txt">quando o setor roda migração</span>
          </div>
          <Horas dados={resumo?.porHora ?? []} />
        </div>
      </div>

      {/* ─── Erros mais frequentes ─── */}
      {(resumo?.errosFrequentes.length ?? 0) > 0 && (
        <div className="card bloco">
          <div className="bloco-head">
            <h3>Erros mais frequentes</h3>
            <span className="legenda-txt">números foram trocados por N para agrupar a mesma falha</span>
          </div>
          <Barras
            dados={(resumo?.errosFrequentes ?? []).map((e) => ({
              rotulo: e.erro,
              valor: e.total,
              detalhe: e.sistema,
            }))}
            cor="var(--red)"
            sufixo="×"
          />
        </div>
      )}

      {/* ─── Tabela ─── */}
      <div className="card bloco">
        <div className="bloco-head">
          <h3>Migrações do período ({fmtNumero(lista?.total ?? 0)})</h3>
          <span className="legenda-txt">clique numa linha para ver o detalhe</span>
        </div>
        <div className="tabela-rolagem">
          <table className="tabela">
            <thead>
              <tr>
                <th>Quando</th><th>Sistema</th><th>Situação</th><th>Cliente</th>
                <th className="num">Duração</th><th className="num">Registros</th>
                <th className="num">Tamanho</th><th>Origem</th>
              </tr>
            </thead>
            <tbody>
              {(lista?.itens ?? []).length === 0 && (
                <tr><td colSpan={8} className="vazio">Nenhuma migração no período selecionado.</td></tr>
              )}
              {(lista?.itens ?? []).map((m) => (
                <tr key={m.arquivoLog} onClick={() => setDetalhe(detalhe?.arquivoLog === m.arquivoLog ? null : m)}>
                  <td>{fmtDataCurta(m.inicio)}</td>
                  <td><span className="tag-sis">{m.sistema}</span></td>
                  <td><span className={`tag-st ${classeStatus(m.status)}`}>{m.status}</span></td>
                  <td className="corta" title={`${m.cidade}/${m.uf} · ${m.regime}`}>{m.cidade || "—"}{m.uf ? `/${m.uf}` : ""}</td>
                  <td className="num">{fmtDuracao(m.duracaoSeg)}</td>
                  <td className="num">{fmtNumero(m.registros)}</td>
                  <td className="num">{fmtMB(m.tamanhoMB)}</td>
                  <td className="corta" title={m.arquivo}>{m.arquivo || "—"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {lista && lista.total > lista.itens.length && (
          <div className="filtro-nota">Mostrando as {lista.itens.length} mais recentes de {lista.total} — a exportação leva todas.</div>
        )}
      </div>

      {/* ─── Detalhe ─── */}
      {detalhe && (
        <div className="card bloco detalhe">
          <div className="bloco-head">
            <h3>{detalhe.sistema} · {detalhe.arquivo}</h3>
            <button className="btn-sm ghost" onClick={() => setDetalhe(null)}>Fechar</button>
          </div>
          <div className="detalhe-grade">
            <div><span>Job</span><b>{detalhe.job}</b></div>
            <div><span>Situação</span><b className={classeStatus(detalhe.status)}>{detalhe.status}</b></div>
            <div><span>Duração</span><b>{fmtDuracao(detalhe.duracaoSeg)}</b></div>
            <div><span>Cliente</span><b>{detalhe.cidade}/{detalhe.uf} · {detalhe.regime}</b></div>
            <div><span>Registros</span><b>{fmtNumero(detalhe.registros)}</b></div>
            <div><span>Ignorados / com erro</span><b>{fmtNumero(detalhe.ignorados)} / {fmtNumero(detalhe.comErro)}</b></div>
            <div><span>Upload</span><b>{fmtMB(detalhe.tamanhoMB)}</b></div>
            <div><span>Saída LC WEB</span><b>{detalhe.lcWeb ? "sim" : "não"}</b></div>
          </div>
          {detalhe.tabelas.length > 0 && (
            <div className="detalhe-tabelas">
              <span>Tabelas pedidas:</span> {detalhe.tabelas.join(", ")}
            </div>
          )}
          {detalhe.erro && <div className="alerta erro">{detalhe.erro}</div>}
          <div className="filtro-nota">Log completo na aba <b>Histórico</b>: <code>{detalhe.arquivoLog}</code></div>
        </div>
      )}
    </div>
  );
}
