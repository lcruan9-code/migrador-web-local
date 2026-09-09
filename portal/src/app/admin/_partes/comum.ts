/* Tipos e formatadores compartilhados pelas abas do painel admin.
   O contrato aqui espelha o que o worker devolve em /api/relatorio/* e /api/metrics. */

export type Metrics = {
  cpuSistemaPct?: number; cpuProcessoPct?: number;
  memTotalMB?: number; memUsadaMB?: number;
  discoLivreGB?: number; discoTotalGB?: number;
  rodando?: number; aguardando?: number; totalJobs?: number;
  concorrencia?: number; retencaoHoras?: number; mediaDuracaoSeg?: number;
};

export type JobRun = {
  jobId: string; idFull?: string; sistema: string; arquivo: string;
  progresso: number; total: number; decorridoSeg: number;
};
export type JobFila = {
  jobId: string; idFull?: string; sistema: string; arquivo: string;
  posicao: number; etaSeg: number;
};
export type JobsResp = { rodando: JobRun[]; fila: JobFila[] };

export type HistItem = {
  arquivo: string; sistema: string; status: string;
  quando: number; tamanho: number; trecho: string;
};

export type Resumo = {
  geradoEm: number;
  periodo: string;
  totais: {
    migracoes: number; concluidas: number; comErro: number; outros: number;
    taxaSucessoPct: number; registros: number; registrosIgnorados: number;
    registrosComErro: number; volumeMB: number; horasProcessando: number;
  };
  tempos: { amostras: number; mediaSeg: number; medianaSeg: number; p90Seg: number; minSeg: number; maxSeg: number };
  porSistema: { sistema: string; total: number; concluidas: number; comErro: number; registros: number; mediaSeg: number }[];
  porDia: { dia: string; total: number; concluidas: number; comErro: number; registros: number }[];
  porHora: { hora: number; total: number }[];
  porGrupo: { grupo: string; registros: number }[];
  porUf: { uf: string; total: number }[];
  porRegime: { regime: string; total: number }[];
  errosFrequentes: { erro: string; total: number; sistema: string }[];
  sistemasDisponiveis: string[];
  agora: { rodando: number; aguardando: number; concorrencia: number; mediaDuracaoSeg: number };
};

export type Migracao = {
  job: string; sistema: string; status: string;
  inicio: number; fim: number; duracaoSeg: number;
  arquivo: string; uf: string; cidade: string; regime: string;
  tamanhoMB: number; registros: number; ignorados: number; comErro: number;
  lcWeb: boolean; erro: string | null; arquivoLog: string; tabelas: string[];
};
export type ListaMigracoes = { total: number; offset: number; itens: Migracao[] };

export type TokenApi = {
  id: string; nome: string; prefixo: string;
  criadoEm: number; ultimoUso: number; usos: number;
};

/* ─── formatadores ─── */

export function fmtDuracao(seg: number) {
  if (!seg || seg <= 0) return "—";
  if (seg < 60) return `${seg}s`;
  const h = Math.floor(seg / 3600);
  const m = Math.floor((seg % 3600) / 60);
  const s = seg % 60;
  return h > 0 ? `${h}h ${m}m` : `${m}m ${s}s`;
}

export function fmtNumero(n: number | undefined) {
  if (n == null) return "—";
  return n.toLocaleString("pt-BR");
}

export function fmtData(ms: number) {
  if (!ms) return "—";
  try { return new Date(ms).toLocaleString("pt-BR"); } catch { return "—"; }
}

export function fmtDataCurta(ms: number) {
  if (!ms) return "—";
  try { return new Date(ms).toLocaleDateString("pt-BR", { day: "2-digit", month: "2-digit" }); } catch { return "—"; }
}

/** "2026-09-08" → "08/09" (rótulo do gráfico diário). */
export function fmtDiaIso(dia: string) {
  const p = dia.split("-");
  return p.length === 3 ? `${p[2]}/${p[1]}` : dia;
}

export function fmtMB(mb: number | undefined) {
  if (!mb) return "—";
  return mb >= 1024 ? `${(mb / 1024).toFixed(1)} GB` : `${mb} MB`;
}

export function classeStatus(status: string) {
  if (status === "CONCLUIDO") return "st-ok";
  if (status === "ERRO") return "st-erro";
  if (status === "CANCELADO") return "st-cancel";
  return "st-andamento";
}

/** Rótulo amigável dos grupos de dados (o mesmo vocabulário da tela do cliente). */
export const NOME_GRUPO: Record<string, string> = {
  produto: "Produtos e tributação",
  fornecedores: "Fornecedores",
  cliente: "Clientes",
  estoque: "Estoque",
  receber: "Contas a receber",
  pagar: "Contas a pagar",
  outros: "Outros",
};
