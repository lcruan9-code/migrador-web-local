/* Leitor do export de largura fixa do SYSMARKET.
 *
 * O SYSMARKET roda em SQL Server 2000 e o .MDF nao abre em container nenhum, entao a origem
 * pratica e' o .txt que o proprio sistema gera. Este teste trava o que o arquivo real ensinou,
 * medido em 13/11/2026 sobre 11.109 linhas:
 *
 *   - o CABECALHO MENTE: 12 rotulos, 14 campos. Fornecedor e categoria ficam nos caracteres
 *     429 e 479, SEM ROTULO. Recortar pelo cabecalho perde os dois.
 *   - toda linha tem EXATAMENTE 529 caracteres -- e' a assinatura do layout.
 *   - "PRECO FIXO POR KILO" na cobranca = produto pesado no caixa (237 de 11.109).
 *   - "FORNECEDOR PADRAO" e' marcador, nao fornecedor (9.083 de 11.109).
 */
import { ehSysmarketTxt, lerSysmarketTxt, ehPesavel, SYSMARKET_CAMPOS }
  from "../src/lib/sysmarketTxt.ts";

let falhas = 0;
const eq = (obtido, esperado, msg) => {
  const ok = JSON.stringify(obtido) === JSON.stringify(esperado);
  if (!ok) { falhas++; console.log(`  FALHOU  ${msg}\n          obtido=${JSON.stringify(obtido)} esperado=${JSON.stringify(esperado)}`); }
  else console.log(`  ok   ${msg}  (${JSON.stringify(obtido)})`);
};
const ok = (cond, msg) => { if (!cond) { falhas++; console.log(`  FALHOU  ${msg}`); } else console.log(`  ok   ${msg}`); };

/* Monta uma linha de 529 caracteres com os campos nas posicoes reais. */
function linha({ codigo = "", nome = "", barras = "", impressao = "", percentual = "",
                 custo = "", venda = "", prazo = "", estoque = "", minimo = "", critico = "",
                 cobranca = "", fornecedor = "", categoria = "" }) {
  const p = (v, n) => String(v).padEnd(n).slice(0, n);
  return p(codigo, 10) + p(nome, 200) + p(barras, 30) + p(impressao, 30) + p(percentual, 30)
       + p(custo, 14) + p(venda, 14) + p(prazo, 14) + p(estoque, 14) + p(minimo, 14)
       + p(critico, 14) + p(cobranca, 45) + p(fornecedor, 50) + p(categoria, 50);
}
const CABECALHO =
  "CODIGO    DESCRICAO".padEnd(210) + "CODIGOBARRA".padEnd(30) + "IMPRESSAO".padEnd(30)
  + "PERCENTUAL".padEnd(30) + "VALOR COMPRA  VALOR VENDA   VENDA PRAZO   ESTOQUE       "
  + "EST MINIMO    EST CRITICO   COBRANCA";

console.log("\n-- reconhecimento do layout --");
const umaLinha = linha({ codigo: "7", nome: "CATCHUP BONARE 300GR", barras: "7899659900037",
  impressao: "CATCHUP BONARE 300GR", percentual: "330,5", custo: "0,87", venda: "3,75",
  prazo: "3,75", estoque: "-58", minimo: "0", critico: "0",
  cobranca: "PREÇO FIXO DO PRODUTO", fornecedor: "GOIAS VERDE ALIMENTOS LTDA",
  categoria: "ENLATADOS" });
eq(umaLinha.length, 529, "a linha montada tem a largura do arquivo real");
ok(ehSysmarketTxt(CABECALHO + "\n" + umaLinha + "\n"), "reconhece o export do SYSMARKET");
ok(!ehSysmarketTxt("Nome;Preco\nARROZ;10,00\n"), "nao confunde com CSV");
ok(!ehSysmarketTxt(CABECALHO + "\n" + umaLinha.slice(0, 400) + "\n"),
   "cabecalho certo mas linha curta NAO passa -- o recorte por posicao entregaria lixo");
ok(!ehSysmarketTxt(CABECALHO + "\n"), "cabecalho sem nenhuma linha de dado nao passa");

console.log("\n-- as duas colunas que o cabecalho nao rotula --");
const r1 = lerSysmarketTxt(CABECALHO + "\n" + umaLinha + "\n");
const campo = (linhaIdx, nome) => r1.rows[linhaIdx][Number(r1.mapping[nome])];
eq(campo(0, "fornecedor"), "GOIAS VERDE ALIMENTOS LTDA", "fornecedor vem do caractere 429");
eq(campo(0, "categoria"), "ENLATADOS", "categoria vem do caractere 479");
eq(campo(0, "codigo"), "7", "codigo");
eq(campo(0, "nome"), "CATCHUP BONARE 300GR", "nome");
eq(campo(0, "codigo_barras"), "7899659900037", "codigo de barras");
eq(campo(0, "preco_custo"), "0,87", "custo em pt-BR, sem converter (quem converte e' o worker)");
eq(campo(0, "preco_venda"), "3,75", "venda");
eq(campo(0, "estoque"), "-58", "estoque negativo passa cru -- o AjusteGeral zera no fim");

console.log("\n-- balanca: a cobranca decide --");
ok(ehPesavel("PREÇO FIXO POR KILO"), "por quilo e' pesavel");
ok(!ehPesavel("PREÇO FIXO DO PRODUTO"), "preco fixo do produto nao e'");
ok(ehPesavel("PREÇO FIXO POR KILO           31/01/2015"),
   "a origem as vezes cola uma data no campo; continua sendo por quilo");
eq(campo(0, "balanca"), "N", "produto comum nao vai para a balanca");
const rKilo = lerSysmarketTxt(CABECALHO + "\n"
  + linha({ codigo: "9", nome: "QUEIJO MUSSARELA", cobranca: "PREÇO FIXO POR KILO",
            categoria: "PERECIVEL" }) + "\n");
eq(rKilo.rows[0][Number(rKilo.mapping["balanca"])], "S",
   "vendido por quilo vira balanca (pode_balanca + pode_fracionado no LC)");

console.log("\n-- FORNECEDOR PADRAO e' marcador, nao fornecedor --");
const rPad = lerSysmarketTxt(CABECALHO + "\n"
  + linha({ codigo: "1", nome: "RETIRADA", fornecedor: "FORNECEDOR PADRAO",
            categoria: "DIVERSOS" }) + "\n");
eq(rPad.rows[0][Number(rPad.mapping["fornecedor"])], "",
   "fica em branco para cair no fornecedor padrao do LC");
eq(rPad.rows[0][Number(rPad.mapping["categoria"])], "DIVERSOS",
   "mas a categoria DIVERSOS e' real nesta base e continua");

console.log("\n-- o mapeamento ja' vem pronto --");
ok(SYSMARKET_CAMPOS.includes("fornecedor") && SYSMARKET_CAMPOS.includes("estoque_minimo"),
   "fornecedor e estoque_minimo estao no mapeamento (a tela v1 nao os tinha)");
ok(Object.keys(r1.mapping).length === SYSMARKET_CAMPOS.length,
   "todo campo tem coluna -- o layout e' fixo, nao ha o que o operador mapear");
ok(r1.headers.length === r1.rows[0].length,
   "cabecalho e linha tem o mesmo tamanho");

console.log(falhas === 0
  ? "\nTESTE OK — leitura do export SYSMARKET conforme.\n"
  : `\nTESTE FALHOU: ${falhas} problema(s).\n`);
process.exit(falhas === 0 ? 0 : 1);
