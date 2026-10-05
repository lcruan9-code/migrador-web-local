/**
 * Teste das regras de leitura de planilha (src/lib/planilha.ts + os sinônimos do catálogo).
 *
 * O caso que motivou: os relatórios do MEU ERP Online não começam no cabeçalho — a planilha
 * abre com o logo da loja ancorado em A1, duas linhas mescladas de título e só então
 * "Cód | Nome | ...". Além disso, a contraparte das contas vem como "7768 - FULANO" numa coluna
 * só e a última linha é um TOTAL sem dono. Qualquer um dos três, sozinho, estraga a importação
 * em silêncio: mapeamento vazio, título sem cliente, ou um título fantasma com a soma de todos.
 *
 * A planilha de teste é montada aqui (não há binário no repo) com exatamente esse formato.
 *
 * Uso:  node scripts/teste-planilha.mjs
 */
import { execFileSync } from "node:child_process";
import { mkdtempSync, readdirSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, dirname } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const RAIZ = join(dirname(fileURLToPath(import.meta.url)), "..");

/* As libs são TypeScript: compila para um diretório temporário e importa de lá. */
const saida = mkdtempSync(join(tmpdir(), "lcplanilha-"));
try {
  execFileSync(process.execPath, [
    join(RAIZ, "node_modules", "typescript", "bin", "tsc"),
    join(RAIZ, "src/lib/planilha.ts"), join(RAIZ, "src/lib/catalogoSistemas.ts"),
    "--outDir", saida, "--module", "es2020", "--target", "es2020",
    "--moduleResolution", "node", "--skipLibCheck",
  ], { stdio: "pipe" });
} catch {
  // O alias "@/lib/..." não resolve fora do Next: o tsc reclama e emite o JS assim mesmo.
  // Só é erro de verdade se o arquivo não tiver saído — a checagem de tipos de verdade é
  // `npx tsc --noEmit`, que roda no gate.
}

/* ESM no Node exige a extensão no import; o TypeScript emite sem ela, e o alias "@/lib/X"
   não existe fora do Next. Os dois são reescritos aqui, no JS temporário. */
for (const f of readdirSync(saida).filter((n) => n.endsWith(".js"))) {
  const p = join(saida, f);
  const js = readFileSync(p, "utf8")
    .replace(/(from\s+")@\/lib\/([^"]+)"/g, '$1./$2.js"')
    .replace(/(from\s+"\.\/[^"]+)"/g, (m, g) => (g.endsWith(".js") ? `${g}"` : `${g}.js"`));
  writeFileSync(p, js);
}

const { acharCabecalho, valorCelula, linhasDaPlanilha } =
  await import(pathToFileURL(join(saida, "planilha.js")).href);
const { autoMapearColunas } =
  await import(pathToFileURL(join(saida, "catalogoSistemas.js")).href);

let falhas = 0;
const ok = (cond, msg) => { console.log(`${cond ? "  ok  " : "FALHA "} ${msg}`); if (!cond) falhas++; };
const eq = (a, b, msg) => ok(JSON.stringify(a) === JSON.stringify(b), `${msg}  (${JSON.stringify(a)})`);

/* ── Relatório com logo + 2 linhas de título, como o MEU ERP Online exporta ── */
const clientesAoA = [
  ["", "CADASTROS DE CLIENTES\nEmitido por Meu ERP Online em 02/10/2026", "", "", ""],
  ["", "Clientes/Fornedores: Todos", "", "", ""],
  ["Cód", "Nome", "Cnpj/Cpf", "UF", "Município"],
  [2, "CONSUMIDOR FINAL", "", "BA", "PAULO AFONSO"],
  [16, "THALLES DA SILVA", "07594693507", "BA", "PAULO AFONSO"],
];

console.log("== cabeçalho ==");
eq(acharCabecalho(clientesAoA), 2, "o cabeçalho é a 3ª linha (índice 2)");
eq(acharCabecalho([["Cód", "Nome"], [1, "FULANO"]]), 0, "planilha que já começa no cabeçalho");

console.log("\n== células ==");
eq(valorCelula(new Date(2026, 11, 5)), "2026-12-05", "data vira ISO, não texto do JS");
eq(valorCelula(48601260), "48601260", "número vira texto");
eq(valorCelula(null), "", "vazio é string vazia");

console.log("\n== auto-mapeamento ==");
const hdrCliente = clientesAoA[2].map(String);
const mapCliente = autoMapearColunas(hdrCliente, "cliente");
eq(mapCliente.codigo, "Cód", "Cód → código");
eq(mapCliente.cpf_cnpj, "Cnpj/Cpf", "Cnpj/Cpf → documento");
eq(mapCliente.cidade, "Município", "Município → cidade");
eq(mapCliente.estado, "UF", "UF → estado");

const hdrConta = ["Código", "Descrição", "Cliente/Fornecedor", "Pagamento", "Lanç.", "Venc.", "Status", "Base R$", "Pago R$", "Pend R$"];
const mapReceber = autoMapearColunas(hdrConta, "receber");
eq(mapReceber.cliente_codigo, "Cliente/Fornecedor", "a contraparte é a chave do cliente");
eq(mapReceber.documento, "Código", "Código é o número do título, não o do cliente");
eq(mapReceber.valor, "Pend R$", "o que entra no LC é o saldo, não a base nem o pago");
eq(mapReceber.emissao, "Lanç.", "Lanç. → emissão");

const mapPagar = autoMapearColunas(hdrConta, "pagar");
eq(mapPagar.fornecedor_codigo, "Cliente/Fornecedor", "idem do lado do fornecedor");
eq(mapPagar.documento, "Código", "o número do título não vira código de fornecedor");

console.log("\n== linhas ==");
const planilhaConta = {
  fileName: "CONTAS A PAGAR.xlsx",
  headers: hdrConta,
  rows: [
    ["18-6-1", "EMPRESTIMO BNB", "8422 - BNB", "7 - BOLETO", "2026-06-15", "2026-12-05", "Pendente", "1990", "0", "1990"],
    ["", "", "", "", "", "", "", "", "1491.1", "826342.73"],   // linha de TOTAL
  ],
  mapping: mapPagar,
};
const linhasPagar = linhasDaPlanilha(planilhaConta, "pagar");
eq(linhasPagar.length, 1, "a linha de totais não vira título");
eq(linhasPagar[0].fornecedor_codigo, "8422", "o código sai da contraparte");
eq(linhasPagar[0].fornecedor_nome, "BNB", "o nome sai da contraparte");
eq(linhasPagar[0].valor, "1990", "o valor é o saldo pendente");
eq(linhasPagar[0].documento, "18-6-1", "o número do título vai para documento");

const planilhaCliente = {
  fileName: "CADASTROS DE CLIENTES.xlsx",
  headers: hdrCliente,
  rows: clientesAoA.slice(3).map((r) => r.map(valorCelula)),
  mapping: mapCliente,
};
eq(linhasDaPlanilha(planilhaCliente, "cliente").length, 2, "as duas linhas de cliente entram");

console.log(falhas === 0 ? "\nTESTE OK — leitura de planilha conforme.\n"
                         : `\nTESTE FALHOU: ${falhas} problema(s).\n`);
process.exit(falhas === 0 ? 0 : 1);
