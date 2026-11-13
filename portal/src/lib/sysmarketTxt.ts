/**
 * SYSMARKET — leitor do export de produtos em TEXTO DE LARGURA FIXA.
 *
 * O SYSMARKET roda em SQL Server 2000 e o `.MDF` não abre em container nenhum (ver
 * `docs/estado/sysmarket.md`), então a origem prática é o export que o próprio sistema gera:
 * um `.txt` de largura fixa, uma linha por produto.
 *
 * ## O cabeçalho mente
 *
 * Ele traz **12 rótulos**, mas cada linha tem **14 campos**: as duas últimas colunas —
 * fornecedor e categoria — ficam em posição fixa a partir dos caracteres 429 e 479, **sem
 * rótulo nenhum**. Quem recortar o arquivo pelas colunas do cabeçalho perde as duas. Medido no
 * export de 13/11/2026: 11.109 linhas, todas com exatamente 529 caracteres.
 *
 * ## Codificação
 *
 * **windows-1252**, não UTF-8. Medido: `0xC7` (Ç) aparece 11.109 vezes — uma por linha, no
 * "PREÇO" da coluna de cobrança. Ler como UTF-8 entrega `PRE?O` e estraga os nomes acentuados.
 */

/** Uma coluna do export: onde começa, onde termina, e em que campo do LC ela cai. */
type Coluna = { campo: string; rotulo: string; ini: number; fim: number };

/**
 * O recorte, conferido contra o export real. As posições são absolutas e fixas: o arquivo não
 * tem separador nenhum.
 */
const COLUNAS: Coluna[] = [
  { campo: "codigo",         rotulo: "Codigo",           ini: 0,   fim: 10 },
  { campo: "nome",           rotulo: "Nome",             ini: 10,  fim: 210 },
  { campo: "codigo_barras",  rotulo: "Codigo de Barras", ini: 210, fim: 240 },
  { campo: "descricao",      rotulo: "Descricao",        ini: 240, fim: 270 },
  // PERCENTUAL (270-300) é o markup da origem. O LC calcula a margem a partir de custo e
  // venda, então a coluna fica de fora de propósito — gravá-la seria dado redundante e
  // potencialmente divergente.
  { campo: "preco_custo",    rotulo: "Preco de Custo",   ini: 300, fim: 314 },
  { campo: "preco_venda",    rotulo: "Preco de Venda",   ini: 314, fim: 328 },
  { campo: "preco_venda2",   rotulo: "Preco Venda 2",    ini: 328, fim: 342 },
  { campo: "estoque",        rotulo: "Estoque",          ini: 342, fim: 356 },
  { campo: "estoque_minimo", rotulo: "Estoque Minimo",   ini: 356, fim: 370 },
  // EST CRITICO (370-384) não tem campo equivalente no LC.
  { campo: "fornecedor",     rotulo: "Fornecedor",       ini: 429, fim: 479 },
  { campo: "categoria",      rotulo: "Categoria",        ini: 479, fim: 529 },
];

/** A coluna de cobrança, que não vai para o LC mas decide se o produto é pesável. */
const COBRANCA = { ini: 384, fim: 429 };

/** Comprimento exato de toda linha do export. Serve de assinatura do layout. */
const LARGURA_LINHA = 529;

/**
 * O fornecedor-marcador da origem. Nove em cada dez produtos vêm com ele, e virar cadastro
 * criaria um fornecedor de mentira dono de 82% do estoque — medido: 9.083 de 11.109. Em branco,
 * o produto cai no fornecedor padrão do LC, que é o destino certo. Mesmo critério que o script
 * do setor usa para a categoria (`nome not in ('PADRAO')`).
 */
const FORNECEDOR_MARCADOR = "FORNECEDOR PADRAO";

/** Campos que o leitor acrescenta e que não existem como coluna no arquivo. */
const DERIVADOS = [{ campo: "balanca", rotulo: "Balanca" }];

/** Todos os rótulos, na ordem em que as linhas saem. */
export const SYSMARKET_ROTULOS: string[] = [
  ...COLUNAS.map((c) => c.rotulo),
  ...DERIVADOS.map((d) => d.rotulo),
];

/** Os campos do LC, na mesma ordem dos rótulos. */
export const SYSMARKET_CAMPOS: string[] = [
  ...COLUNAS.map((c) => c.campo),
  ...DERIVADOS.map((d) => d.campo),
];

/**
 * É o export de produtos do SYSMARKET?
 *
 * Confere o cabeçalho E a largura da linha. Só o cabeçalho não basta: outro sistema pode usar
 * os mesmos nomes de coluna com outro recorte, e aí o fatiamento por posição entregaria lixo
 * silenciosamente.
 */
export function ehSysmarketTxt(texto: string): boolean {
  const linhas = texto.split(/\r?\n/);
  if (linhas.length < 2) return false;
  const cab = linhas[0].toUpperCase();
  const marcas = ["CODIGO", "DESCRICAO", "CODIGOBARRA", "IMPRESSAO", "VALOR COMPRA", "VALOR VENDA"];
  if (!marcas.every((m) => cab.includes(m))) return false;
  const comDado = linhas.slice(1).filter((l) => l.trim() !== "");
  if (comDado.length === 0) return false;
  return comDado.every((l) => l.length === LARGURA_LINHA);
}

/** O produto é vendido por peso? A origem diz isso na coluna de cobrança. */
export function ehPesavel(cobranca: string): boolean {
  return cobranca.toUpperCase().includes("KILO");
}

/**
 * Lê o export e devolve no formato que a tela de planilha já consome: cabeçalhos, linhas e o
 * mapeamento coluna→campo **já pronto**. Não há passo de mapeamento a fazer — o layout é fixo,
 * então deixar o operador mapear à mão só criaria chance de errar.
 */
export function lerSysmarketTxt(texto: string): {
  headers: string[];
  rows: string[][];
  mapping: Record<string, string>;
} {
  const linhas = texto.split(/\r?\n/).slice(1).filter((l) => l.trim() !== "");

  const rows = linhas.map((l) => {
    const valores = COLUNAS.map((c) => l.slice(c.ini, c.fim).trim());
    const porCampo: Record<string, string> = {};
    COLUNAS.forEach((c, i) => { porCampo[c.campo] = valores[i]; });

    // "FORNECEDOR PADRAO" é marcador, não fornecedor.
    if (porCampo.fornecedor.toUpperCase() === FORNECEDOR_MARCADOR) {
      valores[COLUNAS.findIndex((c) => c.campo === "fornecedor")] = "";
    }

    // "PREÇO FIXO POR KILO" = pesado no caixa → pode_balanca + pode_fracionado no LC. Sem
    // isto o PDV cobraria por unidade um produto vendido por quilo. Medido: 237 de 11.109.
    const cobranca = l.slice(COBRANCA.ini, COBRANCA.fim).trim();
    valores.push(ehPesavel(cobranca) ? "S" : "N");

    return valores;
  });

  // O mapeamento da tela é por ÍNDICE de coluna, não por nome de cabeçalho.
  const mapping: Record<string, string> = {};
  SYSMARKET_CAMPOS.forEach((campo, i) => { mapping[campo] = String(i); });

  return { headers: SYSMARKET_ROTULOS, rows, mapping };
}
