import { ABAS_EXCEL, normalizarTexto, type AbaExcel } from "@/lib/catalogoSistemas";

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

/**
 * Descobre automaticamente para qual cadastro (produto, cliente, fornecedor, receber, pagar)
 * uma planilha pertence, analisando o nome do arquivo e suas colunas.
 */
export function identificarAbaPlanilha(nomeArquivo: string, cabecalhos: string[]): AbaExcel | null {
  const normNome = normalizarTexto(nomeArquivo);
  const normHeads = cabecalhos.map(normalizarTexto);

  // 1. Pelo nome do arquivo
  if (normNome.includes("prod") || normNome.includes("item") || normNome.includes("mercadoria")) return "produto";
  if (normNome.includes("clie")) return "cliente";
  if (normNome.includes("forn")) return "fornecedor";
  if (normNome.includes("receb") || normNome.includes("rec") || normNome.includes("cr") || normNome.includes("contas a receber")) return "receber";
  if (normNome.includes("pag") || normNome.includes("desp") || normNome.includes("cp") || normNome.includes("contas a pagar")) return "pagar";

  // 2. Pelas colunas características
  // Produto
  if (normHeads.some((h) => h.includes("codigo barras") || h.includes("cod barras") || h.includes("ean") || h.includes("gtin") || h.includes("preco venda") || h.includes("preco compra"))) return "produto";
  // Cliente
  if (normHeads.some((h) => h.includes("cpf") || h.includes("nascimento") || h.includes("limite credito") || h.includes("naturalidade") || h.includes("pessoa"))) return "cliente";
  // Fornecedor
  if (normHeads.some((h) => h.includes("fornecedores") || h.includes("fornecedor") || (h.includes("cnpj") && normHeads.some((x) => x.includes("insc"))))) return "fornecedor";
  // Receber
  if (normHeads.some((h) => h.includes("parcela nvenda") || (h.includes("cliente") && normHeads.some((x) => x.includes("vencimento"))))) return "receber";
  // Pagar
  if (normHeads.some((h) => h.includes("forndesp") || (h.includes("fornecedor") && normHeads.some((x) => x.includes("vencimento"))))) return "pagar";

  // Se tem nome/descrição e grupo ou subgrupo
  if (normHeads.some((h) => h.includes("descricao") || h.includes("grupo"))) return "produto";

  return null;
}

/* ── Relatório em blocos (VELO Sistemas) ──────────────────────────────────── */

/** Quantos blocos no começo do arquivo bastam para reconhecer o formato. */
const BLOCOS_PARA_RECONHECER = 2;

const semAcento = (v: string) =>
  v.normalize("NFD").replace(/[̀-ͯ]/g, "").trim().toLowerCase();

/** A primeira célula da linha, já sem acento e em minúscula. */
const primeira = (linha: unknown[]) => semAcento(String(linha?.[0] ?? ""));

/**
 * O relatório de produtos do VELO não é uma tabela: é um bloco de TRÊS linhas que se repete.
 *
 * ```
 *   A="Código de Barras:"   E="103,PG706,PG707,7891235002678,PG709"   <- a grade
 *   A="Código" C="Produto" G="Referência" I="Estoque" ...             <- cabeçalho, de novo
 *   A=103      C="SAPATILHA ..."          I=5 ...                     <- o produto
 * ```
 *
 * <p>Lido como tabela comum, o cabeçalho repetido vira linha de dado e a linha de barras vira
 * um produto chamado "Código de Barras:". No arquivo de referência (out/2026) são 617 produtos
 * em 1.851 linhas.
 */
export function ehRelatorioEmBlocos(aoa: unknown[][]): boolean {
  let barras = 0, cabecalhos = 0;
  for (const linha of aoa) {
    const a = primeira(linha as unknown[]);
    if (a.startsWith("codigo de barras")) barras++;
    else if (a === "codigo") cabecalhos++;
  }
  return barras >= BLOCOS_PARA_RECONHECER && cabecalhos >= BLOCOS_PARA_RECONHECER;
}

/**
 * Desdobra o relatório em blocos numa tabela comum: <b>uma linha por código da grade</b>.
 *
 * <p>No VELO um produto carrega vários códigos — tamanhos e cores da mesma peça. O LC não tem
 * grade: cada código vira um produto próprio, repetindo o resto da informação. É a mesma regra
 * já usada no NEOPDV e no HIPER.
 *
 * <p><b>O estoque fica só na primeira linha.</b> Repetir o saldo em cada variação multiplicaria
 * o estoque da loja pelo tamanho da grade — 5 pares viram 35 se a peça tem 7 numerações.
 *
 * <p>O primeiro item da lista é o código do próprio produto, não um código de barras; ele sai
 * fora quando confere com a coluna "Código" da linha de dados. Os demais entram como estão:
 * parte são GTIN de verdade (3.393 no arquivo de referência) e parte são códigos internos do
 * sistema, tipo `PG706` (1.568) — quem decide o que é código de barras legível é o
 * {@code AjusteGeralStep} do worker, no fim da migração.
 *
 * @returns a matriz achatada, com "Código de Barras" como última coluna
 */
export function expandirRelatorioEmBlocos(aoa: unknown[][]): unknown[][] {
  const COLUNA_BARRAS = "Código de Barras";
  let cabecalho: unknown[] | null = null;
  const saida: unknown[][] = [];
  let grade: string[] = [];
  let esperandoDado = false;

  for (const bruta of aoa) {
    const linha = bruta as unknown[];
    const a = primeira(linha);

    if (a.startsWith("codigo de barras")) {
      // A lista mora na primeira célula preenchida depois da primeira — no arquivo de
      // referência é a coluna E, mas não vale fixar a coluna: o relatório é gerado com
      // células mescladas e a posição muda com a largura escolhida na exportação.
      const lista = linha.slice(1).map((c) => String(c ?? "").trim()).find((v) => v !== "") ?? "";
      grade = lista.split(",").map((v) => v.trim()).filter((v) => v !== "");
      esperandoDado = false;
      continue;
    }
    if (a === "codigo") {
      if (!cabecalho) cabecalho = [...linha, COLUNA_BARRAS];
      esperandoDado = true;
      continue;
    }
    if (!esperandoDado || a === "") continue;

    // Linha de dado. O primeiro item da grade é o código do produto, não uma barra.
    const codigo = String(linha[0] ?? "").trim();
    const variacoes = grade.length > 0 && grade[0] === codigo ? grade.slice(1) : grade;
    const iEstoque = cabecalho ? cabecalho.findIndex(
      (h) => semAcento(String(h ?? "")) === "estoque") : -1;

    if (variacoes.length === 0) {
      saida.push([...linha, ""]);
    } else {
      variacoes.forEach((barra, i) => {
        const copia = [...linha];
        if (i > 0 && iEstoque >= 0) copia[iEstoque] = "0";
        saida.push([...copia, barra]);
      });
    }
    grade = [];
    esperandoDado = false;
  }

  return cabecalho ? [cabecalho, ...saida] : aoa;
}

/**
 * Celula -> texto. Data vira ISO: `String(new Date())` viraria "Mon Dec 05 2026 ...".
 *
 * <p>**A data da planilha nao tem fuso, mas o `Date` tem.** O SheetJS ancora a celula de data
 * ora na meia-noite UTC (planilhas .xls), ora na meia-noite local (.xlsx). Lendo sempre pelos
 * getters locais, a primeira forma volta **um dia antes** em qualquer fuso a oeste de
 * Greenwich: `2026-08-30T00:00:00Z` vira 29/08 no Brasil. Foi o que aconteceu com o
 * Contas_a_Receber.xls de um cliente (out/2026) — os 52 titulos chegaram ao LC vencendo um dia
 * antes do que a planilha mostra.
 *
 * <p>Quem diz qual das duas ancoras foi usada e' a propria hora: se em UTC a celula esta
 * exatamente na meia-noite, o dia certo e' o dia UTC; senao, e' o local. Celula com hora de
 * verdade (um lancamento as 14:31) cai no caminho local e nao muda — o dia e' o mesmo nos dois.
 */
export function valorCelula(c: unknown): string {
  if (c == null) return "";
  if (c instanceof Date) {
    const ancoradaEmUtc = c.getUTCHours() === 0 && c.getUTCMinutes() === 0
      && c.getUTCSeconds() === 0 && c.getUTCMilliseconds() === 0;
    const y = ancoradaEmUtc ? c.getUTCFullYear() : c.getFullYear();
    const m = String((ancoradaEmUtc ? c.getUTCMonth() : c.getMonth()) + 1).padStart(2, "0");
    const d = String(ancoradaEmUtc ? c.getUTCDate() : c.getDate()).padStart(2, "0");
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

/** Uma das planilhas que o operador selecionou de uma vez — antes de virarem uma só. */
export type ParteDePlanilha = { fileName: string; headers: string[]; rows: string[][] };

/** Quanto de um relatório precisa casar com o outro para a junção ser aceita. */
const CASAMENTO_MINIMO = 0.5;

/** Coluna sem título não entra na junção: duas delas viriam com o mesmo nome. */
const limpar = (p: ParteDePlanilha) => {
  const uteis = p.headers.map((h, i) => [h, i] as const).filter(([h]) => h.trim() !== "");
  return {
    fileName: p.fileName,
    headers: uteis.map(([h]) => h),
    rows: p.rows.map((r) => uteis.map(([, i]) => r[i] ?? "")),
  };
};

/** Primeira coluna que existe em todos os relatórios e identifica a linha no primeiro deles. */
function acharChave(partes: ReturnType<typeof limpar>[]): number {
  const base = partes[0];
  const outras = partes.slice(1).map((p) => p.headers.map(normalizarTexto));
  for (let i = 0; i < base.headers.length; i++) {
    const nome = normalizarTexto(base.headers[i]);
    if (!nome || !outras.every((h) => h.includes(nome))) continue;
    const vistos = new Set(base.rows.map((r) => (r[i] ?? "").trim()).filter((v) => v !== ""));
    if (vistos.size === base.rows.filter((r) => (r[i] ?? "").trim() !== "").length && vistos.size > 0)
      return i;
  }
  return -1;
}

/**
 * Junta vários relatórios da MESMA entidade numa planilha só, casando as linhas pelo código.
 *
 * <p>Sistema que não entrega banco costuma entregar o cadastro repartido: o DIGISAT exporta
 * "Lista de produtos" (barras, unidade, estoque, custo e venda) e "Lista de produtos com
 * tributos" (NCM, CEST e os CSTs) — mesmos produtos, mesmo código, metade das informações em
 * cada arquivo. Importar um de cada vez perderia a outra metade; importar os dois como listas
 * separadas criaria o produto duas vezes.
 *
 * <p>A chave é a primeira coluna que aparece nos dois e identifica a linha sem repetir (no
 * DIGISAT, "Código"). O relatório que sobra entra só com as colunas novas — coluna de mesmo
 * nome ("Descrição" nos dois) fica com o valor do primeiro.
 *
 * @throws Error quando não há chave comum ou quando os arquivos mal se encontram — dois
 *         relatórios de entidades diferentes selecionados juntos, por exemplo.
 */
export function juntarPlanilhas(partes: ParteDePlanilha[]): ParteDePlanilha {
  const lim = partes.map(limpar).filter((p) => p.headers.length > 0);
  if (lim.length === 0) throw new Error("Nenhuma das planilhas tem cabeçalho.");
  if (lim.length === 1) return lim[0];

  const iChave = acharChave(lim);
  if (iChave < 0) {
    throw new Error(
      "As planilhas não têm uma coluna de código em comum para juntá-las. "
      + "Envie uma de cada vez, ou confira se são relatórios do mesmo cadastro.");
  }
  const base = lim[0];
  const nomeChave = base.headers[iChave];

  const headers = [...base.headers];
  const normalizados = new Set(headers.map(normalizarTexto));
  const rows = base.rows.map((r) => [...r]);

  for (const outra of lim.slice(1)) {
    const jChave = outra.headers.findIndex(
      (h) => normalizarTexto(h) === normalizarTexto(nomeChave));
    const novas = outra.headers
      .map((h, i) => ({ h, i }))
      .filter(({ h }) => !normalizados.has(normalizarTexto(h)));

    const porChave = new Map<string, string[]>();
    for (const r of outra.rows) {
      const k = (r[jChave] ?? "").trim();
      if (k !== "" && !porChave.has(k)) porChave.set(k, r);
    }

    let casadas = 0;
    for (let l = 0; l < rows.length; l++) {
      const achada = porChave.get((base.rows[l][iChave] ?? "").trim());
      if (achada) casadas++;
      for (const { i } of novas) rows[l].push(achada ? (achada[i] ?? "") : "");
    }
    if (casadas < rows.length * CASAMENTO_MINIMO) {
      throw new Error(
        `"${outra.fileName}" casou com ${casadas} das ${rows.length} linhas de `
        + `"${base.fileName}" pela coluna "${nomeChave}". `
        + "Confira se os dois relatórios são do mesmo cadastro.");
    }
    for (const { h } of novas) { headers.push(h); normalizados.add(normalizarTexto(h)); }
  }

  return { fileName: lim.map((p) => p.fileName).join(" + "), headers, rows };
}
