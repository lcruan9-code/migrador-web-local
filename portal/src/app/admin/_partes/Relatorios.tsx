"use client";

import { useCallback, useEffect, useState } from "react";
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
};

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

  const carregar = useCallback(async (filtros: Filtros) => {
    setCarregando(true);
    setErro("");
    const cab = { "X-Admin-Senha": senha };
    const q = montarQuery(filtros);
    try {
      const [r1, r2, r3] = await Promise.all([
        fetch(`/api/relatorio/resumo?${q}`, { headers: cab }),
        fetch(`/api/relatorio/migracoes?${montarQuery(filtros, { limite: "300" })}`, { headers: cab }),
        // Entregues NAO passam pelo filtro de periodo: o registro sobrevive ao log
        // apagado, e filtrar por data de migracao aqui esconderia justamente as
        // entregas antigas, que sao as que o operador mais precisa conferir.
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
            <span className="legenda"><i style={{ background: COR_OK }} />concluídas <i style={{ background: COR_ERRO }} />com erro</span>
          </div>
          <Colunas
            dados={(resumo?.porDia ?? []).slice(-30).map((d) => ({
              rotulo: fmtDiaIso(d.dia),
              fatias: [
                { valor: d.concluidas, cor: COR_OK, titulo: "concluídas" },
                { valor: d.comErro, cor: COR_ERRO, titulo: "com erro" },
              ],
            }))}
          />
        </div>

        {/* ─── Entregues de fato ───
            Separa entrega real de teste. A fonte e' a marcacao do operador no
            Historico, guardada fora dos .log — a retencao apaga os logs, e uma
            marca dentro deles levaria o controle junto. Por isso este bloco NAO
            respeita o filtro de periodo: entrega antiga continua contando mesmo
            depois que o log dela sumiu. */}
        <div className="card bloco">
          <div className="bloco-head">
            <h3>Migrações entregues</h3>
            <span className="legenda">{entregas?.total ?? 0} no total · marcadas no Histórico</span>
          </div>
          {!entregas || entregas.total === 0 ? (
            <div className="entregues-vazio">
              Nenhuma migração marcada como entregue ainda. Marque na aba <b>Histórico</b> —
              serve para separar o que foi entregue ao cliente do que foi teste.
            </div>
          ) : (
            <>
              <div style={{ marginBottom: 14 }}>
                <div className="bloco-head" style={{ marginBottom: 6 }}><h3>Por mês</h3></div>
                {Object.entries(entregas.porMes).map(([mes, n]) => {
                  const maior = Math.max(...Object.values(entregas.porMes), 1);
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
                {Object.entries(entregas.porSistema).map(([sis, n]) => {
                  const maior = Math.max(...Object.values(entregas.porSistema), 1);
                  return (
                    <div key={sis} className="entregues-barra">
                      <span className="rotulo">{sis}</span>
                      <span className="trilho"><span className="preenche" style={{ width: `${(n / maior) * 100}%` }} /></span>
                      <span className="num">{n}</span>
                    </div>
                  );
                })}
              </div>
            </>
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
