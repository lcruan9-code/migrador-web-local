"use client";

/* Gráficos do painel, feitos com CSS puro.
   Sem biblioteca de charts de propósito: são três formatos simples (coluna empilhada, barra
   horizontal e mini-histograma), e uma lib custaria ~100 KB no bundle para desenhar retângulos
   que o flexbox já desenha — além de trazer texto em SVG que distorce ao redimensionar. */

export type Fatia = { valor: number; cor: string; titulo: string };

/** Colunas empilhadas — usado na série por dia. */
export function Colunas({ dados, altura = 130 }: { dados: { rotulo: string; fatias: Fatia[] }[]; altura?: number }) {
  if (dados.length === 0) return <div className="vazio">Nenhuma migração no período.</div>;
  const maiorTotal = Math.max(
    1,
    ...dados.map((d) => d.fatias.reduce((s, f) => s + f.valor, 0))
  );
  return (
    <div className="graf-colunas" style={{ height: altura + 26 }}>
      {dados.map((d) => {
        const total = d.fatias.reduce((s, f) => s + f.valor, 0);
        return (
          <div key={d.rotulo} className="col" title={`${d.rotulo}: ${total}`}>
            <span className="col-valor">{total}</span>
            <div className="col-pilha" style={{ height: altura }}>
              {d.fatias.filter((f) => f.valor > 0).map((f) => (
                <div
                  key={f.titulo}
                  className="col-fatia"
                  title={`${f.titulo}: ${f.valor}`}
                  style={{ height: `${(f.valor / maiorTotal) * 100}%`, background: f.cor }}
                />
              ))}
            </div>
            <span className="col-rotulo">{d.rotulo}</span>
          </div>
        );
      })}
    </div>
  );
}

export type LinhaBarra = { rotulo: string; valor: number; detalhe?: string; fatias?: Fatia[] };

/** Barras horizontais — ranking de sistemas, registros por grupo, erros. */
export function Barras({ dados, cor = "var(--lc-purple)", sufixo = "" }: { dados: LinhaBarra[]; cor?: string; sufixo?: string }) {
  if (dados.length === 0) return <div className="vazio">Sem dados no período.</div>;
  const maior = Math.max(1, ...dados.map((d) => d.valor));
  return (
    <div className="graf-barras">
      {dados.map((d) => (
        <div key={d.rotulo} className="barra-linha">
          <span className="barra-rotulo" title={d.rotulo}>{d.rotulo}</span>
          <span className="barra-trilha">
            {d.fatias && d.fatias.length > 0 ? (
              <span className="barra-preenche empilhada" style={{ width: `${(d.valor / maior) * 100}%` }}>
                {d.fatias.filter((f) => f.valor > 0).map((f) => (
                  <i
                    key={f.titulo}
                    title={`${f.titulo}: ${f.valor}`}
                    style={{ flex: f.valor, background: f.cor }}
                  />
                ))}
              </span>
            ) : (
              <span className="barra-preenche" style={{ width: `${(d.valor / maior) * 100}%`, background: cor }} />
            )}
          </span>
          <span className="barra-valor">
            {d.valor.toLocaleString("pt-BR")}{sufixo}
            {d.detalhe && <em>{d.detalhe}</em>}
          </span>
        </div>
      ))}
    </div>
  );
}

/** Mini-histograma de 24 posições — em que horário o setor usa o migrador. */
export function Horas({ dados }: { dados: { hora: number; total: number }[] }) {
  const maior = Math.max(1, ...dados.map((d) => d.total));
  const vazio = dados.every((d) => d.total === 0);
  if (vazio) return <div className="vazio">Sem uso registrado no período.</div>;
  return (
    <div className="graf-horas">
      {dados.map((d) => (
        <div key={d.hora} className="hora" title={`${String(d.hora).padStart(2, "0")}h — ${d.total} migração(ões)`}>
          <div className="hora-barra" style={{ height: `${Math.max(3, (d.total / maior) * 100)}%` }} />
          {d.hora % 3 === 0 && <span className="hora-rotulo">{String(d.hora).padStart(2, "0")}</span>}
        </div>
      ))}
    </div>
  );
}
