/**
 * Leitura das planilhas de contas do HIPER, que sobem JUNTO com o banco.
 *
 * O que este teste trava veio da base real do COMERCIAL DIAS (16/11/2026), onde o backup chegou
 * com o cadastro inteiro e `documento_receber`/`documento_pagar` VAZIAS — os títulos ficam na
 * nuvem do fabricante, e o que o cliente exporta é a planilha da tela:
 *
 *   - o fim das duas listas é INVERTIDO (receber termina em "A receber; Recebido"; pagar em
 *     "Pago; A pagar"), então ler por posição colocaria o valor já pago no lugar do saldo;
 *   - o valor que vai para o LC é o SALDO, nunca o "Valor" de face — os 285 títulos somam
 *     21.863,65 de face mas só 19.850,69 a receber;
 *   - o `;` dentro do nome (`C &amp; J DISTRIBUIDORA`) desloca a linha inteira no CSV;
 *   - a parcela só existe dentro do texto do número/descrição: a origem não tem a coluna.
 *
 * Uso:  node scripts/teste-hiper-contas.mjs
 */
import { execFileSync } from "node:child_process";
import { mkdtempSync, readdirSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, dirname } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const RAIZ = join(dirname(fileURLToPath(import.meta.url)), "..");

/* As libs são TypeScript: compila para um diretório temporário e importa de lá. */
const saida = mkdtempSync(join(tmpdir(), "lchiper-"));
try {
  execFileSync(process.execPath, [
    join(RAIZ, "node_modules", "typescript", "bin", "tsc"),
    join(RAIZ, "src/lib/hiperContas.ts"), join(RAIZ, "src/lib/planilha.ts"),
    join(RAIZ, "src/lib/catalogoSistemas.ts"),
    "--outDir", saida, "--module", "es2020", "--target", "es2020",
    "--moduleResolution", "node", "--skipLibCheck",
  ], { stdio: "pipe" });
} catch {
  // O alias "@/lib/..." não resolve fora do Next: o tsc reclama e emite o JS assim mesmo.
  // A checagem de tipos de verdade é `npx tsc --noEmit`, que roda no portão.
}
for (const f of readdirSync(saida).filter((n) => n.endsWith(".js"))) {
  const p = join(saida, f);
  writeFileSync(p, readFileSync(p, "utf8")
    .replace(/(from\s+")@\/lib\/([^"]+)"/g, '$1./$2.js"')
    .replace(/(from\s+"\.\/[^"]+)"/g, (m, g) => (g.endsWith(".js") ? `${g}"` : `${g}.js"`)));
}

const { lerContasHiper, tipoDasContasHiper, acharParcela, paraNumero } =
  await import(pathToFileURL(join(saida, "hiperContas.js")).href);

let falhas = 0;
const ok = (cond, msg) => { console.log(`${cond ? "  ok  " : "FALHA "} ${msg}`); if (!cond) falhas++; };
const eq = (a, b, msg) => ok(JSON.stringify(a) === JSON.stringify(b),
  `${msg}  (obtido=${JSON.stringify(a)}${JSON.stringify(a) === JSON.stringify(b) ? "" : ` esperado=${JSON.stringify(b)}`})`);

/* Cabeçalhos exatamente como o Hiper exporta — repare no fim invertido. */
const CAB_RECEBER = ["Loja", "Cliente", "Número", "Descrição", "Situação",
                     "Data de vencimento", "Valor", "A receber", "Recebido", ""];
const CAB_PAGAR = ["Loja", "Cliente", "Número", "Descrição", "Situação",
                   "Data de vencimento", "Valor", "Pago", "A pagar", ""];

console.log("\n-- reconhecimento das duas listas --");
eq(tipoDasContasHiper(CAB_RECEBER), "receber", "reconhece o relatório de receber");
eq(tipoDasContasHiper(CAB_PAGAR), "pagar", "reconhece o relatório de pagar");
eq(tipoDasContasHiper(["Nome", "Valor", "Vencimento"]), null,
   "planilha qualquer com nome e valor NÃO passa por export do Hiper");
eq(tipoDasContasHiper(["Loja", "Cliente", "Número", "Descrição", "Situação",
                       "Data de vencimento", "Valor"]), null,
   "sem a coluna do saldo não dá para saber se é receber ou pagar");

console.log("\n-- o valor que vai para o LC é o SALDO, não a face --");
const receber = lerContasHiper([
  CAB_RECEBER,
  // O REC-9 real: face 2.224,00 · recebido 750,00 · a receber 1.474,00
  ["COMERCIAL DIAS", "NATALINO PEREIRA RIBEIRO", "REC-9", "TRANSFRENCIA DE SISTEMA",
   "Aberta", "13/10/2026", "2224.00", "1474.00", "750.00", ""],
  ["COMERCIAL DIAS", "JOSE AUGUSTO QUARESMA DIAS", "REC-13", "",
   "Aberta", "31/10/2026", "2139.96", "2139.96", "0.00", ""],
]);
eq(receber.tipo, "receber", "tipo");
eq(receber.linhas.length, 2, "2 títulos");
eq(receber.linhas[0].valor, "1474", "REC-9 migra 1.474,00 (o saldo), não 2.224,00 (a face)");
eq(receber.total, 3613.96, "total = 1.474,00 + 2.139,96");
eq(receber.linhas[0].cliente_nome, "NATALINO PEREIRA RIBEIRO", "liga por NOME (o banco não vem)");
eq(receber.linhas[0].documento, "REC-9", "documento = a coluna Número da tela");
eq(receber.linhas[0].vencimento, "13/10/2026", "vencimento cru — quem converte é o worker");
ok(receber.linhas[0].obs.includes("TRANSFRENCIA DE SISTEMA"), "a descrição vai para a obs");
ok(receber.linhas[0].obs.includes("750,00"),
   "a obs explica por que o título vale menos que a nota: já liquidado 750,00");
ok(!receber.linhas[1].obs.includes("liquidado"),
   "título sem liquidação parcial não ganha esse recado");

console.log("\n-- no PAGAR o fim do cabeçalho é invertido --");
const pagar = lerContasHiper([
  CAB_PAGAR,
  // Se lesse por POSIÇÃO, pegaria "Pago" (0,00) e o título sumiria.
  ["COMERCIAL DIAS", "CAPANEMA MOVEIS LTDA", "DES-50", "Nota fiscal #100350 - (6/6)",
   "Aberta", "24/02/2027", "1107.31", "0.00", "1107.31", ""],
  // Um com pagamento parcial, que esta base não tinha: face 500, pago 320, a pagar 180.
  ["COMERCIAL DIAS", "RIO AZUL DISTRIBUIDORA", "DES-123", "Nota fiscal #102640 - (1/1)",
   "Aberta", "10/12/2026", "500.00", "320.00", "180.00", ""],
]);
eq(pagar.tipo, "pagar", "tipo");
eq(pagar.linhas[0].fornecedor_nome, "CAPANEMA MOVEIS LTDA", "o campo do nome muda de lado");
eq(pagar.linhas[0].valor, "1107.31", "pega 'A pagar', não 'Pago'");
eq(pagar.linhas[1].valor, "180", "pagamento parcial migra o saldo");
eq(pagar.total, 1287.31, "total");

/* "Vencida" é dívida atrasada, não dívida paga — e é o título que a loja mais quer cobrar.
   O script do setor filtra `situação in ('aberta','vencida')`. No relatório do COMERCIAL DIAS as
   285 linhas vieram todas "Aberta", então deixar a vencida de fora não aparecia ali: apareceria
   no primeiro cliente com atraso, apagando justamente o mais velho. */
console.log("\n-- só título em aberto entra, e VENCIDA está em aberto --");
const filtrado = lerContasHiper([
  CAB_RECEBER,
  ["COMERCIAL DIAS", "FULANO", "REC-1", "", "Aberta", "01/12/2026", "100.00", "100.00", "0.00", ""],
  ["COMERCIAL DIAS", "BELTRANO", "REC-2", "", "Quitada", "01/11/2026", "80.00", "80.00", "0.00", ""],
  ["COMERCIAL DIAS", "SICRANO", "REC-3", "", "Aberta", "01/11/2026", "90.00", "0.00", "90.00", ""],
  ["COMERCIAL DIAS", "ATRASADO", "REC-4", "", "Vencida", "01/09/2026", "70.00", "70.00", "0.00", ""],
  ["COMERCIAL DIAS", "CANCELADO", "REC-5", "", "Cancelada", "01/10/2026", "60.00", "60.00", "0.00", ""],
]);
eq(filtrado.linhas.length, 2, "o aberto e o VENCIDO — os dois são dívida viva");
eq(filtrado.total, 170, "100,00 + 70,00");
eq(filtrado.fechadas, 2, "fora: quitada e cancelada");
eq(filtrado.semSaldo, 1, "1 fora por saldo zerado");
ok(filtrado.avisos.some((a) => a.includes("Aberta")), "o operador é avisado do que ficou fora");

console.log("\n-- o ponto-e-vírgula dentro do nome --");
const quebrada = lerContasHiper([
  CAB_PAGAR,
  // Como o CSV real chega: o ';' do nome parte a linha em 11 campos contra 10 do cabeçalho.
  ["COMERCIAL DIAS", "C &amp", " J DISTRIBUIDORA AMAZONIA LTDA", "DES-116",
   "Nota fiscal #1745414 - (2/2)", "Aberta", "19/11/2026", "374.95", "0.00", "374.95", ""],
]);
eq(quebrada.linhas.length, 1, "a linha não se perde");
eq(quebrada.linhas[0].fornecedor_nome, "C &amp; J DISTRIBUIDORA AMAZONIA LTDA",
   "o nome é remontado — inclusive com o &amp; que está escapado no próprio banco");
eq(quebrada.linhas[0].valor, "374.95", "e o valor continua no lugar certo");
ok(quebrada.avisos.some((a) => a.includes("ponto-e-vírgula")),
   "mas o operador é avisado, porque remontar é palpite quando o ';' está na descrição");

/* O SheetJS iguala TODAS as linhas à largura da planilha. Então a linha quebrada chega aqui do
   mesmo tamanho das sãs, e contar células não detecta nada. Na primeira versão foi exatamente
   assim que o título do C &amp; J sumiu calado: o campo "Situação" passou a conter a descrição,
   não casou com "Aberta", e o relatório fechou 13.561,87 em vez de 13.936,82. Quem delata o
   deslocamento é a DATA fora do lugar. */
console.log("\n-- linha quebrada COM todas as linhas do mesmo tamanho (como o SheetJS entrega) --");
const padded = lerContasHiper([
  [...CAB_PAGAR, ""],
  ["COMERCIAL DIAS", "CAPANEMA MOVEIS LTDA", "DES-50", "Nota fiscal #100350 - (6/6)",
   "Aberta", "24/02/2027", "1107.31", "0.00", "1107.31", "", ""],
  ["COMERCIAL DIAS", "C &amp", " J DISTRIBUIDORA AMAZONIA LTDA", "DES-116",
   "Nota fiscal #1745414 - (2/2)", "Aberta", "19/11/2026", "374.95", "0.00", "374.95", ""],
]);
eq(padded.linhas.length, 2, "os DOIS títulos entram, mesmo com as linhas preenchidas até o fim");
eq(padded.total, 1482.26, "1.107,31 + 374,95 — nada some por causa do ponto-e-vírgula");
eq(padded.fechadas, 0, "e nenhum é descartado como 'situação diferente de Aberta'");
eq(padded.linhas[1].fornecedor_nome, "C &amp; J DISTRIBUIDORA AMAZONIA LTDA", "nome remontado");

console.log("\n-- parcela: a origem não tem a coluna, o texto tem --");
eq(acharParcela("NFE-29-1-5/10", "NFE-29"), "5/10", "do número do documento");
eq(acharParcela("DES-50", "Nota fiscal #100350 - (6/6)"), "6/6", "ou de dentro da descrição");
eq(acharParcela("NFVC-2492-1-1/1", "NFVC-2492"), "1/1", "parcela única");
eq(acharParcela("REC-9", "TRANSFRENCIA DE SISTEMA"), "", "sem parcela no texto, fica vazia");
const comParcela = lerContasHiper([
  CAB_RECEBER,
  ["COMERCIAL DIAS", "JOAO HENRIQUE LOBATO SOARES", "NFE-29-1-5/10", "NFE-29",
   "Aberta", "08/04/2027", "320.00", "320.00", "0.00", ""],
]);
eq(comParcela.linhas[0].parcela, "5/10", "e chega na linha enviada ao worker");

console.log("\n-- número em pt-BR ou en-US --");
eq(paraNumero("1107.31"), 1107.31, "ponto decimal, como o Hiper exporta");
eq(paraNumero("1.107,31"), 1107.31, "vírgula decimal, se abrirem e salvarem no Excel pt-BR");
eq(paraNumero("1,107.31"), 1107.31, "milhar com vírgula");
eq(paraNumero("R$ 33,30"), 33.3, "com símbolo");
eq(paraNumero(""), 0, "vazio");

console.log("\n-- relatório com linhas de título antes do cabeçalho --");
const comTitulo = lerContasHiper([
  ["Contas a receber", "", "", "", "", "", "", "", "", ""],
  ["Emitido em 16/11/2026", "", "", "", "", "", "", "", "", ""],
  CAB_RECEBER,
  ["COMERCIAL DIAS", "FULANO", "REC-1", "", "Aberta", "01/12/2026", "10.00", "10.00", "0.00", ""],
]);
ok(comTitulo !== null && comTitulo.linhas.length === 1,
   "o cabeçalho é achado sozinho, como no resto do importador");

console.log("\n-- planilha que não é do Hiper --");
eq(lerContasHiper([["Nome", "Valor"], ["FULANO", "10"]]), null, "devolve null, não lixo");
eq(lerContasHiper([]), null, "planilha vazia");

console.log(falhas === 0
  ? "\nTESTE OK — leitura das contas do HIPER conforme.\n"
  : `\nTESTE FALHOU: ${falhas} problema(s).\n`);
process.exit(falhas === 0 ? 0 : 1);
