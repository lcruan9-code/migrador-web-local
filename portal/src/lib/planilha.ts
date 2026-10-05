import { ABAS_EXCEL, type AbaExcel } from "@/lib/catalogoSistemas";

/** O que o portal guarda de cada planilha carregada. */
export type PlanilhaCarregada = {
  fileName: string;
  headers: string[];
  rows: string[][];
  mapping: Record<string, string>;
};

/**
 * Leitura de planilha: onde está o cabeçalho, como virar texto e como separar a contraparte.
 *
 * Fica fora do componente de propósito — é regra pura, testável sem React, e usada tanto pelo
 * assistente quanto por qualquer prova de contrato com as planilhas reais do cliente.
 */

/** Quantas celulas da linha tem conteudo. */
const preenchidas = (linha: unknown[]) =>
  linha.reduce<number>((n, c) => (String(c ?? "").trim() === "" ? n : n + 1), 0);

/**
 * Em que linha esta o cabecalho.
 *
 * Relatorio de sistema nao comeca na linha 1: o MEU ERP Online abre com o logo da loja
 * (imagem ancorada em A1) e duas linhas mescladas de titulo — "CADASTROS DE CLIENTES / Emitido
 * por ... " e os filtros do relatorio —, e so' na terceira vem "Cod | Nome | Sobrenome | ...".
 * Tomar a primeira linha como cabecalho faria o mapeamento de colunas nascer vazio.
 *
 * O cabecalho e' a primeira das 10 primeiras linhas com pelo menos metade das colunas da
 * linha mais cheia. Planilha que ja' comeca no cabecalho (linha 1) continua funcionando: ali a
 * primeira linha e' justamente a mais cheia.
 */
export function acharCabecalho(aoa: unknown[][]): number {
  const limite = Math.min(10, aoa.length);
  let maior = 0;
  for (let i = 0; i < limite; i++) maior = Math.max(maior, preenchidas(aoa[i] as unknown[]));
  if (maior === 0) return 0;
  for (let i = 0; i < limite; i++) {
    if (preenchidas(aoa[i] as unknown[]) * 2 >= maior) return i;
  }
  return 0;
}

/** Celula -> texto. Data vira ISO: `String(new Date())` viraria "Mon Dec 05 2026 ...". */
export function valorCelula(c: unknown): string {
  if (c == null) return "";
  if (c instanceof Date) {
    const y = c.getFullYear();
    const m = String(c.getMonth() + 1).padStart(2, "0");
    const d = String(c.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
  }
  return String(c).trim();
}

/**
 * "7768 - CRISTIANA CONCEICAO DOS SANTOS" -> { codigo, nome }.
 *
 * Os relatorios de contas trazem a contraparte numa coluna so'. Sem separar, o titulo ficaria
 * sem ligacao: nenhum cadastro tem esse texto inteiro como nome nem como codigo.
 */
export function separarContraparte(v: string): { codigo: string; nome: string } {
  const m = /^\s*(\d+)\s*-\s*(.+)$/.exec(v || "");
  return m ? { codigo: m[1], nome: m[2].trim() } : { codigo: "", nome: (v || "").trim() };
}

/**
 * Aplica o mapeamento coluna→campo e devolve as linhas no formato que o worker espera.
 *
 * Duas regras valem só para as contas (receber/pagar):
 *
 * 1. a contraparte costuma vir numa coluna só ("7768 - FULANO") e é separada em código e nome,
 *    senão o título chega ao LC sem ninguém a quem pertencer;
 * 2. a última linha do relatório é o TOTAL — tem valor e nenhuma contraparte. Sem descartá-la,
 *    entraria no LC um título fantasma com a soma de todos os outros.
 */
export function linhasDaPlanilha(
  d: PlanilhaCarregada | null | undefined,
  aba: AbaExcel,
): Record<string, string>[] {
  if (!d) return [];
  const campos = ABAS_EXCEL.find((a) => a.key === aba)!.campos;
  const conta = aba === "receber" || aba === "pagar";
  const prefixo = aba === "pagar" ? "fornecedor" : "cliente";
  const out: Record<string, string>[] = [];

  for (const row of d.rows) {
    const reg: Record<string, string> = {};
    for (const c of campos) {
      const col = d.mapping[c.key];
      if (!col) continue;
      const idx = d.headers.indexOf(col);
      if (idx < 0) continue;
      reg[c.key] = row[idx] ?? "";
    }
    if (conta) {
      const chaveCod = `${prefixo}_codigo`, chaveNome = `${prefixo}_nome`;
      // A contraparte pode ter caído em qualquer um dos dois campos, conforme o cabeçalho.
      for (const chave of [chaveCod, chaveNome]) {
        const bruto = reg[chave] ?? "";
        if (!bruto.includes("-")) continue;
        const { codigo, nome } = separarContraparte(bruto);
        if (!codigo) continue;
        reg[chaveCod] = codigo;
        if (!(reg[chaveNome] ?? "").trim() || reg[chaveNome] === bruto) reg[chaveNome] = nome;
      }
      const temParte = (reg[chaveCod] ?? "").trim() !== "" || (reg[chaveNome] ?? "").trim() !== "";
      if ((reg["valor"] ?? "").trim() !== "" && temParte) out.push(reg);
      continue;
    }
    if ((reg["nome"] ?? "").length > 0) out.push(reg);
  }
  return out;
}
