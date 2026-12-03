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

const { acharCabecalho, valorCelula, linhasDaPlanilha, juntarPlanilhas,
        identificarApoio, montarApoio, aplicarApoio, chaveApoio, ufDoIbge } =
  await import(pathToFileURL(join(saida, "planilha.js")).href);
const { autoMapearColunas, ABAS_EXCEL, ehAbaApoio } =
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
/* "Lanç." passou a cair no campo LANÇAMENTO, que agora existe — antes ia para emissão
   porque "lancamento" era sinônimo dela. O dado não se perde: quando a planilha traz uma
   data só, o worker preenche a emissão a partir do lançamento (e vice-versa). Ver o bloco
   "Emissão, lançamento e competência são TRÊS datas" mais abaixo. */
eq(mapReceber.lancamento, "Lanç.", "Lanç. → lançamento");
eq(mapReceber.emissao, undefined, "e não reivindica também a emissão");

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


/* ── DIGISAT: o cadastro vem repartido em dois relatórios ──────────────────
   "Lista de produtos" traz barras, unidade, estoque, custo e venda; "Lista de produtos com
   tributos" traz NCM, CEST e os quatro CSTs. Mesmos produtos, mesmo código, metade da
   informação em cada arquivo — e as duas últimas linhas são o rodapé do relatório.
   Cabeçalhos e valores abaixo são os do cliente real (1.186 produtos, PA, Simples). */
console.log("\n== DIGISAT: dois relatórios, um cadastro ==");

const digisatProdutos = {
  fileName: "Lista de produtos.xlsx",
  headers: ["Código", "Barras", "Descrição", "", "Un", "Qtde", "Mínima", "Máxima", "Custo",
            "Total Custo", "", "", " Venda", "", "Total Venda"],
  rows: [
    ["1", "7896004812168", "Expec Xpe 120ml", "", "VD", "1,000", "0,000", "0,000", "5,99", "5,99", "", "", "38,00", "", "38,00"],
    ["2", "7898495603843", "Apetiviton Bc Xpe 240 Ml", "", "VD", "15,000", "2,000", "0,000", "5,99", "89,85", "", "", "20,00", "", "300,00"],
    ["Gerado em 6 de outubro de 2026", "", "", "", "", "", "", "", "", "", "", "", "", "", ""],
    ["", "", "", "Desenvolvido por Digisat Tecnologia LTDA", "", "", "", "", "", "", " Página 1 de 1", "", "", "", ""],
  ],
};
const digisatTributos = {
  fileName: "Lista de produtos com tributos.xlsx",
  headers: ["Código", "Descrição", "", "NCM", "CEST", "CST IPI", "% IPI", "CST PIS", "% PIS",
            "CST COFINS", "", "% COFINS", "CST ICMS", "% BC ICMS", "% ICMS"],
  rows: [
    ["1", "Expec Xpe 120ml", "", "30049079", "1300301", "53", "0,00%", "04", "0,00%", "04", "", "0,00%", "500", "0,00%", "0,00%"],
    ["2", "Apetiviton Bc Xpe 240 Ml", "", "30045020", "1300301", "53", "0,00%", "04", "0,00%", "04", "", "0,00%", "500", "0,00%", "0,00%"],
    ["Gerado em 6 de outubro de 2026", "", "", "", "", "", "", "", "", "", "", "", "", "", ""],
    ["", "", "", "Desenvolvido por Digisat Tecnologia LTDA", "", "", "", "", "", "", " Página 1 de 1", "", "", "", ""],
  ],
};

const digisat = juntarPlanilhas([digisatProdutos, digisatTributos]);
eq(digisat.rows.length, 4, "a junção conserva as linhas do primeiro relatório");
ok(!digisat.headers.includes(""), "coluna sem título não entra (viriam várias com o mesmo nome)");
eq(digisat.headers.filter((h) => h === "Descrição").length, 1, "Descrição está nos dois e entra uma vez");
ok(digisat.headers.includes("Barras") && digisat.headers.includes("CST ICMS"),
   "o cadastro junto tem as colunas dos dois relatórios");

const mapDigisat = autoMapearColunas(digisat.headers, "produto");
eq(mapDigisat.cst, "CST ICMS", "o CST do produto é o do ICMS, não o do IPI (que vem antes)");
eq(mapDigisat.pis, "CST PIS", "CST PIS → PIS; o normalizador tira o % e os dois viram 'pis'");
eq(mapDigisat.pis_aliquota, "% PIS", "a alíquota fica com a coluna do %");
eq(mapDigisat.cofins, "CST COFINS", "idem COFINS");
eq(mapDigisat.estoque, "Qtde", "Qtde → estoque");
eq(mapDigisat.estoque_minimo, "Mínima", "Mínima → estoque mínimo (não o saldo)");
eq(mapDigisat.estoque_max, "Máxima", "Máxima → estoque máximo");
eq(mapDigisat.preco_custo, "Custo", "Custo → custo, e não o Total Custo");
eq(mapDigisat.preco_venda, " Venda", "Venda → venda, e não o Total Venda");
eq(mapDigisat.codigo_barras, "Barras", "Barras → EAN");
eq(mapDigisat.unidade, "Un", "Un → unidade");
eq(mapDigisat.ncm, "NCM", "NCM → NCM");
eq(mapDigisat.cest, "CEST", "CEST → CEST");

const linhasDigisat = linhasDaPlanilha({ ...digisat, mapping: mapDigisat }, "produto");
eq(linhasDigisat.length, 2, "as duas linhas de rodapé do relatório não viram produto");
eq(linhasDigisat[0].cst, "500", "o produto chega com o CSOSN 500 (ST retida)");
eq(linhasDigisat[1].codigo_barras, "7898495603843", "o EAN do segundo produto veio do outro relatório");
eq(linhasDigisat[1].ncm, "30045020", "e o NCM veio do relatório de tributos");

let erroJuncao = "";
try {
  juntarPlanilhas([digisatProdutos, {
    fileName: "CADASTROS DE CLIENTES.xlsx", headers: hdrCliente,
    rows: clientesAoA.slice(3).map((r) => r.map(valorCelula)),
  }]);
} catch (e) { erroJuncao = String(e.message); }
ok(erroJuncao.includes("código em comum") || erroJuncao.includes("casou com"),
   "juntar relatórios de cadastros diferentes falha na cara, em vez de misturar em silêncio");


/* ── Data de planilha não tem fuso, mas o Date tem (out/2026) ──────────────
   O SheetJS ancora a célula de data ora na meia-noite UTC (.xls), ora na meia-noite local
   (.xlsx). Lendo sempre pelos getters locais, a primeira forma volta um dia antes a oeste de
   Greenwich — foi o que levou 52 títulos de um cliente ao LC vencendo em 29/08 quando a
   planilha dizia 30/08. */
console.log("\n== datas: a planilha manda no dia, não o fuso ==");

eq(valorCelula(new Date("2026-08-30T00:00:00.000Z")), "2026-08-30",
   "data ancorada na meia-noite UTC (.xls) mantém o dia");
eq(valorCelula(new Date("2026-07-31T00:00:00.000Z")), "2026-07-31",
   "virada de mês: 31/07 não pode virar 30/07");
eq(valorCelula(new Date("2026-01-01T00:00:00.000Z")), "2026-01-01",
   "virada de ano: 01/01 não pode virar 31/12 do ano anterior");
eq(valorCelula(new Date(2026, 11, 5)), "2026-12-05",
   "data ancorada na meia-noite local (.xlsx) continua como era");
eq(valorCelula(new Date("2026-08-07T14:31:39.000Z")), "2026-08-07",
   "lançamento com hora de verdade: o dia é o mesmo nos dois caminhos");

/* ── O valor do título é a parcela, não o desconto ─────────────────────────
   Cabeçalho real do relatório de um cliente. O campo `parcela` casava VALOR_PARCELA por
   "contém" e o `valor` ficava com a coluna seguinte, VALOR_DESCONTO, que é zero: os títulos
   entrariam no LC valendo nada — e as linhas sem desconto preenchido sumiriam. */
console.log("\n== valor x desconto x parcela ==");

const hdrKm42 = ["COD_CONTA", "COD_CLIENTE", "CLI_NOME_FANT", "DATA_EMISSAO", "DATA_LANCAMENTO",
  "DATA_VENCIMENTO", "DATA_PAGAMENTO", "DATA DE RECEBIMENTO", "VALOR_PARCELA", "VALOR_DESCONTO",
  "VALOR_JUROS", "NUMERO_DOCUMENTO", "OBSERVACAO", "COD_FORMA_PAGAMENTO", "FORMA_PAGAMENTO"];

const mapKm42 = autoMapearColunas(hdrKm42, "receber");
eq(mapKm42.valor, "VALOR_PARCELA", "o saldo do título é a parcela");
ok(mapKm42.valor !== "VALOR_DESCONTO", "o desconto (zero) não pode ser o valor do título");
eq(mapKm42.documento, "NUMERO_DOCUMENTO", "o documento é o número do título");
eq(mapKm42.cliente_codigo, "COD_CLIENTE", "e o cliente vem pelo código");
eq(mapKm42.emissao, "DATA_EMISSAO", "emissão é a emissão, não o lançamento");
eq(mapKm42.vencimento, "DATA_VENCIMENTO", "vencimento → vencimento");

const hdrKm42Pagar = ["COD_CONTA", "COD_FORNECEDOR", "FOR_NOME_FANT", "DATA_EMISSAO",
  "DATA_VENCIMENTO", "DATA_COMPETENCIA", "VALOR_PARCELA", "VALOR_DESCONTO", "NUMERO_DOCUMENTO"];
const mapKm42Pagar = autoMapearColunas(hdrKm42Pagar, "pagar");
eq(mapKm42Pagar.valor, "VALOR_PARCELA", "mesma regra do lado do pagar");
eq(mapKm42Pagar.fornecedor_codigo, "COD_FORNECEDOR", "fornecedor pelo código");

const linhasKm42 = linhasDaPlanilha({
  fileName: "Contas_a_Receber.xls", headers: hdrKm42, mapping: mapKm42,
  rows: [
    ["21320", "100", "CG7", valorCelula(new Date("2026-07-31T00:00:00.000Z")),
     valorCelula(new Date("2026-07-31T14:31:39.000Z")),
     valorCelula(new Date("2026-08-30T00:00:00.000Z")), "", "", "403.11", "", "", "21371", "", "6", "VENDA A PRAZO"],
  ],
}, "receber");
eq(linhasKm42.length, 1, "o título entra");
eq(linhasKm42[0].valor, "403.11", "com o valor da parcela");
eq(linhasKm42[0].vencimento, "2026-08-30", "e com o vencimento que está na planilha");

/* ── As quatro tabelas de preço do LC ─────────────────────────────
   A armadilha é o auto-mapeamento, não a leitura: `preco_venda` tem "preco" e "venda"
   entre os sinônimos, e no passo "contém" ele tomaria a primeira coluna de preço que
   aparecesse — a 3 ou a 4, conforme a ordem do cabeçalho. Quem segura é o passo "exato",
   que roda antes e exige o número. */
const hdrPrecos = ["Descrição", "Preço Venda 3", "Preço Venda", "Preço Venda 4", "Preço Venda 2", "Custo"];
const mapPrecos = autoMapearColunas(hdrPrecos, "produto");
eq(mapPrecos.preco_venda, "Preço Venda", "Preço Venda → preço de venda, mesmo vindo depois da 3");
eq(mapPrecos.preco_venda2, "Preço Venda 2", "Preço Venda 2 → tabela 2");
eq(mapPrecos.preco_venda3, "Preço Venda 3", "Preço Venda 3 → tabela 3");
eq(mapPrecos.preco_venda4, "Preço Venda 4", "Preço Venda 4 → tabela 4");
eq(mapPrecos.preco_custo, "Custo", "e o custo continua no lugar");

const mapCurtos = autoMapearColunas(["Produto", "Preço", "Preço 2", "Preço 3", "Preço 4"], "produto");
eq(mapCurtos.preco_venda, "Preço", "cabeçalho curto: Preço → venda");
eq(mapCurtos.preco_venda3, "Preço 3", "cabeçalho curto: Preço 3 → tabela 3");
eq(mapCurtos.preco_venda4, "Preço 4", "cabeçalho curto: Preço 4 → tabela 4");

const linhasPrecos = linhasDaPlanilha({
  fileName: "produtos.xlsx", headers: hdrPrecos, mapping: mapPrecos,
  rows: [["ARROZ 5KG", "22,00", "25,90", "21,50", "23,40", "18,00"]],
}, "produto");
eq(linhasPrecos[0].preco_venda, "25,90", "a linha sai com o preço de venda da coluna certa");
eq(linhasPrecos[0].preco_venda2, "23,40", "tabela 2");
eq(linhasPrecos[0].preco_venda3, "22,00", "tabela 3");
eq(linhasPrecos[0].preco_venda4, "21,50", "tabela 4");

/* ── Cadastro em várias planilhas: categoria e cidade por código ───────────
   Planilhas reais do cliente (out/2026): PRODUTOS tem a coluna CATEGORIA com o código
   ("001"), e CATEGORIAS traz CODIGO+NOME. CLIENTES tem CIDADE com código, e CIDADES traz
   CODIGO+CIDADE+IBGE — sem UF. Na base medida os códigos fecham: 0 órfãos dos dois lados. */
const apoioCategorias = montarApoio("categoria", {
  fileName: "CATEGORIAS.xlsx",
  headers: ["CODIGO", "NOME", "PRC_COMPRA", "PRECO"],
  rows: [["001", "POPULAR", "0.5", "0.6"], ["002", "CASEIRO", "0.55", "0"],
         ["003", "COBERTURA", "0.75", "0.8"]],
});
eq(apoioCategorias.porCodigo.size, 3, "a tabela de categorias carrega as 3 linhas");

const apoioCidades = montarApoio("cidade", {
  fileName: "CIDADES.xlsx",
  headers: ["CODIGO", "CIDADE", "IBGE"],
  rows: [["001", "FORTALEZA", "2304400"], ["002", "GUAIUBA", "2304954"]],
});
eq(apoioCidades.porCodigo.get("1")?.nome, "FORTALEZA", "cidade pelo código sem zero à esquerda");
eq(apoioCidades.porCodigo.get("1")?.uf, "CE", "a UF sai do IBGE (23 = Ceará), que a planilha não traz");

ok(identificarApoio("CATEGORIAS.xlsx", ["CODIGO", "NOME", "PRC_COMPRA", "PRECO"]) === "categoria",
   "CATEGORIAS.xlsx é tabela de apoio");
ok(identificarApoio("CIDADES.xlsx", ["CODIGO", "CIDADE", "IBGE"]) === "cidade",
   "CIDADES.xlsx é tabela de apoio");
// O cadastro principal TEM uma coluna CATEGORIA: nao pode ser confundido com a tabelinha.
ok(identificarApoio("1792778156806-PRODUTOS.xlsx",
   ["CODIGO","DESCRICAO","CATEGORIA","FABRICANTE","SERIE","UNIDADE","PESO"]) === null,
   "PRODUTOS não é apoio, mesmo tendo coluna CATEGORIA");
ok(identificarApoio("CLIENTES.xlsx", ["CODIGO","RAZ_SOCIAL","FANTASIA","CIDADE","UF","CEP","FONE"]) === null,
   "CLIENTES não é apoio, mesmo tendo coluna CIDADE");

const res = aplicarApoio([
  { nome: "POP GOOD VARIADOS", categoria: "001" },
  { nome: "COB VARIADOS",      categoria: "003" },
  { nome: "ITEM SOLTO",        categoria: "099" },   // orfao
  { nome: "SEM CATEGORIA",     categoria: ""    },
], [apoioCategorias]);
eq(res.registros[0].categoria, "POPULAR", "o código vira o nome da categoria");
eq(res.registros[1].categoria, "COBERTURA", "idem na segunda linha");
// Codigo que nao resolve vira VAZIO, nao o codigo cru: "099" faria o worker cadastrar uma
// categoria chamada 099. Vazio cai na PADRAO que o LC ja tem (ExcelAjusteGeralStep).
eq(res.registros[2].categoria, "", "órfão vira vazio — cai na PADRAO, não vira categoria \"099\"");
eq(res.registros[2].nome, "ITEM SOLTO", "e o registro NÃO é descartado");
eq([...(res.naoResolvidos.get("categoria") ?? [])], ["099"], "e entra na lista de não-resolvidos");

const cli = aplicarApoio([
  { nome: "ELIAS CARNEIRO", cidade: "001", estado: ""   },  // UF vazia: 1.916 na base real
  { nome: "OUTRO CLIENTE",  cidade: "001", estado: "SP" },  // UF do cadastro manda
], [apoioCidades]);
eq(cli.registros[0].cidade, "FORTALEZA", "a cidade vem da tabela de apoio");
eq(cli.registros[0].estado, "CE", "e a UF vazia é preenchida pelo IBGE");
eq(cli.registros[1].estado, "SP", "a UF que o cadastro já tinha NÃO é sobrescrita");

eq(chaveApoio(" 007 "), "7", "o código casa com e sem zero à esquerda");
eq(chaveApoio("A01"), "A01", "código que não é numérico fica inteiro");
eq(ufDoIbge("2304400"), "CE", "IBGE de Fortaleza → CE");
eq(ufDoIbge("3550308"), "SP", "IBGE de São Paulo → SP");
eq(ufDoIbge("230440"), "", "IBGE curto demais não vira UF");



/* ── Emissão, lançamento e competência são TRÊS datas, não uma ─────────────
   O título tem três datas distintas e o importador tratava todas como uma só: o campo
   se chamava "Emissão / lançamento" e `lancamento` era sinônimo de `emissao`, então a
   coluna DATA_LANCAMENTO da planilha nunca era mapeada e o worker repetia a emissão.

   Apareceu no CG7 / CASA DE CARNE GOIANA (solicitação 5310, açougue): dos 19 títulos a
   pagar, só 8 tinham lançamento igual à emissão. Os outros erravam de 1 a 24 dias — e os
   dois que erravam por 1 dia chegaram no chamado como "vencimento com um dia de
   diferença", mandando o diagnóstico para o lado errado (fuso horário). Era coluna
   errada, não fuso.

   O cabeçalho real tem as três lado a lado, dividindo o prefixo "DATA_": é a armadilha de
   sempre do automap, e por isso cada uma precisa do nome exato. */
const hdrCG7 = ["COD_CONTA", "COD_FORNECEDOR", "RAZAO_SOCIAL", "DATA_EMISSAO",
                "DATA_LANCAMENTO", "TIPO_DESPESA", "DATA_VENCIMENTO", "DATA_PAGAMENTO",
                "VALOR_PARCELA", "VALOR_DESCONTO", "VALOR_JUROS", "NUMERO_DOCUMENTO",
                "DATA_COMPETENCIA"];
const mapCG7 = autoMapearColunas(hdrCG7, "pagar");
eq(mapCG7.emissao, "DATA_EMISSAO", "DATA_EMISSAO → emissão");
eq(mapCG7.lancamento, "DATA_LANCAMENTO", "DATA_LANCAMENTO → lançamento, e não emissão");
eq(mapCG7.competencia, "DATA_COMPETENCIA", "DATA_COMPETENCIA → competência");
eq(mapCG7.vencimento, "DATA_VENCIMENTO", "DATA_VENCIMENTO → vencimento");
eq(mapCG7.valor, "VALOR_PARCELA", "o valor continua sendo a parcela, não o desconto");

/* A ordem das colunas no cabeçalho não pode trocar as três. */
const mapInv = autoMapearColunas(
  ["DATA_COMPETENCIA", "DATA_LANCAMENTO", "DATA_EMISSAO", "VALOR_PARCELA"], "pagar");
eq(mapInv.emissao, "DATA_EMISSAO", "ordem invertida: emissão no lugar");
eq(mapInv.lancamento, "DATA_LANCAMENTO", "ordem invertida: lançamento no lugar");
eq(mapInv.competencia, "DATA_COMPETENCIA", "ordem invertida: competência no lugar");

/* Planilha que traz UMA data só continua mapeando para emissão, como sempre foi — é o
   caso da maioria dos clientes, e o worker completa o lançamento a partir dela. */
const mapUmaData = autoMapearColunas(["Documento", "Emissão", "Vencimento", "Valor"], "pagar");
eq(mapUmaData.emissao, "Emissão", "uma data só segue sendo emissão");
eq(mapUmaData.lancamento, undefined, "e não inventa lançamento");

/* O contas a receber tem o mesmo par de colunas e a mesma regra. */
const mapRec = autoMapearColunas(
  ["COD_CONTA", "DATA_EMISSAO", "DATA_LANCAMENTO", "DATA_VENCIMENTO", "VALOR_PARCELA"],
  "receber");
eq(mapRec.emissao, "DATA_EMISSAO", "receber: emissão");
eq(mapRec.lancamento, "DATA_LANCAMENTO", "receber: lançamento separado");

/* E a linha sai com as três datas separadas. */
const linhasCG7 = linhasDaPlanilha({
  fileName: "Contas_a_Pagar.xls", headers: hdrCG7, mapping: mapCG7,
  rows: [["141", "8", "G & R", "2026-07-31", "2026-08-24 11:09:23", "F", "2027-01-21", "",
          "163.80", "0.00", "0.00", "SN", "2026-12-28"]],
}, "pagar");
eq(linhasCG7[0].emissao, "2026-07-31", "emissão da linha");
eq(linhasCG7[0].lancamento, "2026-08-24 11:09:23", "lançamento da linha, 24 dias depois");
eq(linhasCG7[0].competencia, "2026-12-28", "competência da linha");

/* ── As duas balanças: do setor e do checkout ──────────────────────────────
   O LC tem dois campos: pode_balanca (+ pode_fracionado), a balança do setor — o produto
   sai do açougue já com a etiqueta pesada — e pode_lerpeso, a balança do CHECKOUT, em que
   o caixa pesa na hora. O CPLUG do MERCADO MANECO (solicitação 5318) traz as duas colunas
   LADO A LADO: "Produto Pesado" com 154 Sim e "Balança CheckOut" com 42.

   Antes do campo existir, "balanca" casava por "contém" dentro de "Balança CheckOut" e
   levava a coluna errada — o operador só não migrou a coisa errada porque corrigiu o
   mapa na mão. Com o nome exato de cada uma, o passo "exato" resolve antes do "contém". */
const hdrCplug = ["Código Interno", "Código Produto", "Nome", "DESCRIÇÃO", "Valor",
                  "Produto Pesado", "Balança CheckOut", "Disponível para Venda"];
const mapCplug = autoMapearColunas(hdrCplug, "produto");
eq(mapCplug.balanca, "Produto Pesado", "Produto Pesado → balança do setor");
eq(mapCplug.lerpeso, "Balança CheckOut", "Balança CheckOut → balança do checkout");

/* A ordem inversa no cabeçalho não pode trocar as duas. */
const mapInverso = autoMapearColunas(["Nome", "Balança CheckOut", "Produto Pesado"], "produto");
eq(mapInverso.balanca, "Produto Pesado", "a ordem das colunas não troca a balança do setor");
eq(mapInverso.lerpeso, "Balança CheckOut", "nem a do checkout");

/* Planilha com uma balança só continua indo para a do setor, como sempre foi. */
const mapUma = autoMapearColunas(["Nome", "Balança"], "produto");
eq(mapUma.balanca, "Balança", "uma coluna 'Balança' sozinha segue sendo a do setor");
eq(mapUma.lerpeso, undefined, "e não inventa checkout");

/* A linha sai com os dois campos separados. */
const linhasCplug = linhasDaPlanilha({
  fileName: "produtos.xlsx", headers: hdrCplug, mapping: mapCplug,
  rows: [["912", "912", "MAMAO", "", "7,99", "Sim", "Sim", "Sim"],
         ["1", "1", "ACHOCOLATADO", "", "15,99", "0", "0", "Sim"]],
}, "produto");
eq(linhasCplug[0].balanca, "Sim", "o pesado do hortifruti chega no campo da balança");
eq(linhasCplug[0].lerpeso, "Sim", "e o checkout no campo dele");
eq(linhasCplug[1].balanca, "0", "produto de prateleira não é pesado");
eq(linhasCplug[1].lerpeso, "0", "nem vai para a balança do caixa");

/* ── As duas balanças numa coluna só, com sigla ────────────────────────────
   KITANDA KAZUHIRO (03/12/2026): a planilha não tem duas colunas, tem UMA — "pesaveis" —,
   e a sigla diz qual balança. MEDIDO nos 3.842 produtos: 3.427 em branco (produto simples),
   226 "CX" (lê o peso no checkout) e 189 "B" (vai para a balança de etiqueta via MGV).

   A armadilha, pela quinta vez: na lista antiga o campo `balanca` tem o sinônimo "pesa",
   que casa por "contém" dentro de "pesaveis". Se ele levasse a coluna, "CX" e "B" virariam
   N no parseSN do worker e os 415 produtos pesáveis entrariam como prateleira, em silêncio.
   Dois nomes exatos ("pesaveis") e a ordem na lista de campos impedem isso. */
const hdrKazu = ["ID", "CODIGO", "DESCRICAO", "UN", "QTDE", "PRECOVENDA", "pesaveis", "NBM"];
const mapKazu = autoMapearColunas(hdrKazu, "produto");
eq(mapKazu.pesaveis, "pesaveis", "a coluna de sigla vai para o campo das duas balanças");
eq(mapKazu.balanca, undefined, "e a balança do setor não rouba a coluna");
eq(mapKazu.lerpeso, undefined, "nem a do checkout");

/* A ordem das colunas no cabeçalho não muda nada. */
const mapKazuInv = autoMapearColunas(["pesaveis", "DESCRICAO", "UN"], "produto");
eq(mapKazuInv.pesaveis, "pesaveis", "a ordem das colunas não troca o campo");

/* E quem manda as duas colunas separadas continua caindo nos campos de sempre:
   o campo novo não pode roubar "Produto Pesado" nem "Balança CheckOut". */
const mapAindaCplug = autoMapearColunas(hdrCplug, "produto");
eq(mapAindaCplug.balanca, "Produto Pesado", "duas colunas separadas seguem funcionando");
eq(mapAindaCplug.lerpeso, "Balança CheckOut", "a do checkout também");
eq(mapAindaCplug.pesaveis, undefined, "e o campo da coluna única fica de fora");

/* A linha chega ao worker com a sigla crua — quem traduz CX/B é o ExcelProdutoStep. */
const linhasKazu = linhasDaPlanilha({
  fileName: "produtos kazu.xls", headers: hdrKazu, mapping: mapKazu,
  rows: [["2", "0001", "ALCATRA KG", "KG", "12", "49,90", "CX", "02013000"],
         ["6", "0004", "QUEIJO MUSSARELA", "KG", "8", "39,90", "B", "04061010"],
         ["1", "123456789", "REFRIGERANTE 2L", "UN", "30", "9,99", "", "22021000"]],
}, "produto");
eq(linhasKazu[0].pesaveis, "CX", "a sigla do checkout chega ao worker");
eq(linhasKazu[1].pesaveis, "B", "a sigla da balança de etiqueta também");
eq(linhasKazu[2].pesaveis, "", "e o produto simples chega vazio");

/* ── Sinônimo curto não pode casar no meio de outra palavra ────────────────
   MEDIDO na mesma planilha: "QTDEANT" (quantidade anterior, 0 nas 3.842 linhas) CONTÉM
   "ean" e levava o campo do código de barras, enquanto a coluna "CODIGO" — com 3.337 GTIN
   de verdade — ficava de fora. O produto chegaria ao LC sem código de barras nenhum. */
const hdrEan = ["CODIGO", "DESCRICAO", "QTDEANT", "QTDE"];
const mapEan = autoMapearColunas(hdrEan, "produto");
eq(mapEan.codigo_barras, undefined, "'ean' dentro de QTDEANT não é código de barras");
eq(mapEan.codigo, "CODIGO", "e o código segue na coluna dele");

/* Mas no começo ou como palavra inteira continua valendo — a trava é só contra coincidência. */
eq(autoMapearColunas(["Nome", "EAN13"], "produto").codigo_barras, "EAN13",
   "EAN13 continua sendo código de barras");
eq(autoMapearColunas(["Nome", "EAN do Produto"], "produto").codigo_barras, "EAN do Produto",
   "e 'EAN' como palavra inteira também");
/* "Código EAN" contém "codigo", e o campo `codigo` vem antes na lista — só o sinônimo
   exato impede que o código de barras vire código interno. */
eq(autoMapearColunas(["Nome", "Código EAN"], "produto").codigo_barras, "Código EAN",
   "'Código EAN' é código de barras, não código interno");

/* ── Seis colunas de preço, e o automap pegava a vazia ─────────────────────
   MEDIDO: PRECOREP e ULTPRECO estão VAZIAS nas 3.842 linhas; quem tem preço é PRECOVENDA
   (3.830 preenchidas, soma R$ 5.503.837). Com o sinônimo genérico "preco" casando por
   "contém", a loja inteira entrava valendo ZERO — e o erro é mudo: o LC aceita preço 0. */
const hdrPreco = ["CODIGO", "DESCRICAO", "PRECOREP", "ULTPRECO", "PRECOMEDIO",
                  "PRECOVENDA", "PRECODOLAR", "PRECOATACADO"];
const mapPreco = autoMapearColunas(hdrPreco, "produto");
eq(mapPreco.preco_venda, "PRECOVENDA", "o preço de venda é o da coluna de venda");

/* E a ordem no cabeçalho não muda isso. */
eq(autoMapearColunas(["PRECOVENDA", "PRECOREP", "DESCRICAO"], "produto").preco_venda,
   "PRECOVENDA", "nem com a coluna de venda na frente");

/* Quem manda uma coluna de preço só continua caindo no preço de venda, como sempre. */
eq(autoMapearColunas(["Nome", "Preço"], "produto").preco_venda, "Preço",
   "uma coluna 'Preço' sozinha segue sendo o preço de venda");

/* ── A aba de apoio nao vira entidade no JSON ───────────────────────────
   A tela mostra 7 blocos de upload, mas so' 5 viram lista no JSON que vai ao worker.
   Se "categoria" ou "cidade" vazasse para o payload, o LeitorPlanilha ignoraria em
   silencio e o operador acharia que migrou. */
const abasApoio = ABAS_EXCEL.filter((a) => ehAbaApoio(a.key)).map((a) => a.key);
eq(abasApoio, ["categoria", "cidade"], "as duas abas de apoio estao no catalogo");
eq(ABAS_EXCEL.length, 7, "a tela passa a ter 7 blocos de upload");
ok(ABAS_EXCEL.filter((a) => !ehAbaApoio(a.key)).length === 5,
   "e 5 continuam sendo cadastro de verdade");
ok(!abasApoio.some((k) => ["produto","cliente","fornecedor","receber","pagar"].includes(k)),
   "nenhuma aba de cadastro foi marcada como apoio por engano");

/* ── Localização do produto × estoque ──────────────────────────────────────
   O campo `local` guarda onde a mercadoria fica na loja (prateleira, gôndola, corredor) e
   vai para produto.local. O cabeçalho mais provável para ele é "Local de Estoque" — que
   CONTÉM "estoque". Sem sinônimo exato, o passo "contém" entregaria essa coluna ao campo
   `estoque` e o saldo do produto viraria um texto de prateleira; e, na outra ponta, o
   estoque de verdade ficaria sem coluna. Mesma armadilha de `estoque` × `estoque_minimo`
   e de `valor` × `valor parcela`. */
const hdrLocal = ["Código", "Descrição", "Local de Estoque", "Estoque", "Estoque Mínimo"];
const mapLocal = autoMapearColunas(hdrLocal, "produto");
eq(mapLocal.local, "Local de Estoque", "Local de Estoque → localização, não saldo");
eq(mapLocal.estoque, "Estoque", "e o saldo fica com a coluna Estoque");
eq(mapLocal.estoque_minimo, "Estoque Mínimo", "o mínimo continua no lugar dele");

/* A ordem das colunas não pode trocar os dois. */
const mapLocalInv = autoMapearColunas(["Nome", "Estoque", "Local de Estoque"], "produto");
eq(mapLocalInv.local, "Local de Estoque", "a ordem no cabeçalho não troca a localização");
eq(mapLocalInv.estoque, "Estoque", "nem o saldo");

/* Outros nomes que a mesma coisa recebe por aí. */
eq(autoMapearColunas(["Nome", "Localização"], "produto").local, "Localização",
   "Localização sozinha é o campo de local");
eq(autoMapearColunas(["Nome", "Prateleira"], "produto").local, "Prateleira",
   "Prateleira também");
eq(autoMapearColunas(["Nome", "Localização no Estoque"], "produto").local,
   "Localização no Estoque", "e a variação que contém 'estoque' no meio");

/* "Setor" continua sendo categoria: é sinônimo dela desde antes, e local NÃO o reivindica. */
eq(autoMapearColunas(["Nome", "Setor"], "produto").categoria, "Setor",
   "Setor segue sendo categoria, não localização");

/* Planilha sem coluna de localização não inventa uma. */
eq(autoMapearColunas(["Nome", "Estoque"], "produto").local, undefined,
   "sem coluna de localização o campo fica vazio");

/* A linha chega com os dois campos separados. */
const linhasLocal = linhasDaPlanilha({
  fileName: "produtos.xlsx", headers: hdrLocal, mapping: mapLocal,
  rows: [["912", "MAMAO", "COR 03 / GOND 12", "40", "5"]],
}, "produto");
eq(linhasLocal[0].local, "COR 03 / GOND 12", "a prateleira chega no campo de localização");
eq(linhasLocal[0].estoque, "40", "e o saldo continua sendo número");

/* -- Unidade tributavel x unidade comercial ------------------------------
   `unidade_tributavel` vira produto.trib_unidadetributavel: o uTrib da NF-e, quase sempre
   UN ou KG. O cabecalho "Unidade Tributavel" CONTEM "unidade" — sem sinonimo exato e sem
   vir antes na lista, o campo da unidade COMERCIAL levaria a coluna e a tributavel ficaria
   vazia (nota com uTrib em branco e' rejeitada na SEFAZ). Mesma armadilha de `estoque` x
   `estoque_minimo`, `valor` x `valor parcela` e `local` x `local de estoque`. */
const hdrUtrib = ["Codigo", "Descricao", "Unidade", "Unidade Tributavel", "Estoque"];
const mapUtrib = autoMapearColunas(hdrUtrib, "produto");
eq(mapUtrib.unidade_tributavel, "Unidade Tributavel", "Unidade Tributavel -> unidade tributavel");
eq(mapUtrib.unidade, "Unidade", "e a comercial fica com a coluna Unidade");

/* A ordem das colunas no cabecalho nao pode trocar as duas. */
const mapUtribInv = autoMapearColunas(["Nome", "Unidade Tributavel", "Unidade"], "produto");
eq(mapUtribInv.unidade_tributavel, "Unidade Tributavel", "a ordem nao troca a tributavel");
eq(mapUtribInv.unidade, "Unidade", "nem a comercial");

/* Variacoes de cabecalho que a mesma coluna recebe por ai. */
eq(autoMapearColunas(["Nome", "uTrib"], "produto").unidade_tributavel, "uTrib",
   "uTrib e' a unidade tributavel");
eq(autoMapearColunas(["Nome", "Unidade Tributaria"], "produto").unidade_tributavel,
   "Unidade Tributaria", "e a grafia com 'tributaria'");

/* Planilha so com a unidade comercial nao inventa uma tributavel. */
const mapSoUn = autoMapearColunas(["Nome", "Unidade"], "produto");
eq(mapSoUn.unidade, "Unidade", "unidade comercial sozinha continua sendo a comercial");
eq(mapSoUn.unidade_tributavel, undefined, "e a tributavel fica sem coluna");

/* A linha chega com os dois campos separados. */
const linhasUtrib = linhasDaPlanilha({
  fileName: "produtos.xlsx", headers: hdrUtrib, mapping: mapUtrib,
  rows: [["912", "MAMAO", "KG", "KG", "40"], ["1", "ACHOCOLATADO", "CX", "UN", "15"]],
}, "produto");
eq(linhasUtrib[0].unidade_tributavel, "KG", "o hortifruti vai tributado em KG");
eq(linhasUtrib[0].unidade, "KG", "e vendido em KG");
eq(linhasUtrib[1].unidade_tributavel, "UN", "a caixa de achocolatado e' tributada em UN");
eq(linhasUtrib[1].unidade, "CX", "mas vendida em CX");

/* -- Unidade de cada tabela de preco (atacado) ---------------------------
   Cada tabela de preco do LC pode ser vendida numa unidade diferente: o preco 1 na unidade
   do produto (`id_unidade`), e os precos 2/3/4 em `id_unidadeatacado2..4` — a caixa, o
   fardo. A armadilha aqui e' DUPLA e as duas ja aconteceram com os vizinhos:
     1. "Unidade Atacado 2" CONTEM "unidade" → sem vir antes na lista, o campo da unidade
        comercial levaria a coluna, como quase aconteceu com a tributavel;
     2. "Unidade Atacado 2" CONTEM "atacado", que e' sinonimo SOLTO de `preco_venda2` → sem
        vir antes DELE, o campo do PRECO levaria a coluna da unidade e o preco de atacado
        sumiria da planilha sem aviso.
   Por isso os tres campos ficam antes dos tres precos na lista. */
const hdrAtac = ["Descricao", "Unidade", "Preco Venda", "Unidade Atacado 2", "Preco Venda 2"];
const mapAtac = autoMapearColunas(hdrAtac, "produto");
eq(mapAtac.unidade_atacado2, "Unidade Atacado 2", "a unidade do preco 2 fica com a coluna dela");
eq(mapAtac.preco_venda2, "Preco Venda 2", "e o preco 2 continua com a sua");
eq(mapAtac.unidade, "Unidade", "a unidade comercial nao e' roubada");

/* As tres numeradas, cada uma na sua — o passo "exato" e' quem garante isto. */
const mapTres = autoMapearColunas(
  ["Nome", "Unidade Atacado 2", "Unidade Atacado 3", "Unidade Atacado 4"], "produto");
eq(mapTres.unidade_atacado2, "Unidade Atacado 2", "atacado 2 na sua coluna");
eq(mapTres.unidade_atacado3, "Unidade Atacado 3", "atacado 3 na sua coluna");
eq(mapTres.unidade_atacado4, "Unidade Atacado 4", "atacado 4 na sua coluna");

/* Planilha com UMA coluna de atacado so': cai na tabela 2, que e' a do atacado no LC. */
const mapUmaAtac = autoMapearColunas(["Nome", "Unidade Atacado"], "produto");
eq(mapUmaAtac.unidade_atacado2, "Unidade Atacado", "coluna unica de atacado vira a unidade da tabela 2");
eq(mapUmaAtac.unidade_atacado3, undefined, "e nao se espalha para a 3");

/* Sem coluna de atacado nenhuma, ninguem inventa uma. */
const mapSemAtac = autoMapearColunas(["Nome", "Unidade", "Preco Venda 2"], "produto");
eq(mapSemAtac.unidade_atacado2, undefined, "sem coluna, a unidade do preco 2 fica vazia");
eq(mapSemAtac.preco_venda2, "Preco Venda 2", "e o preco 2 continua mapeado");

/* A linha chega com a sigla de cada tabela separada. */
const linhasAtac = linhasDaPlanilha({
  fileName: "produtos.xlsx", headers: hdrAtac, mapping: mapAtac,
  rows: [["REFRIGERANTE 2L", "UN", "7,99", "CX", "84,00"]],
}, "produto");
eq(linhasAtac[0].unidade, "UN", "vendido a unidade no varejo");
eq(linhasAtac[0].unidade_atacado2, "CX", "e em caixa no atacado");
eq(linhasAtac[0].preco_venda2, "84,00", "com o preco da caixa na tabela 2");

/* -- Quantidade minima de atacado (0 a 999) ------------------------------
   A partir de quantas unidades a tabela de preco passa a valer (qtd_minimapv2..4). O
   cabecalho "Qtd Minima Atacado 2" cai em TRES armadilhas: contem "minima" (sinonimo solto de
   estoque_minimo), contem "quantidade"/"qtd" (de estoque) e contem "atacado" (de
   preco_venda2). Por isso os tres campos vem antes dos tres na lista. */
const hdrQtd = ["Descricao", "Estoque", "Estoque Minimo", "Preco Venda 2",
                "Qtd Minima Atacado 2", "Unidade Atacado 2"];
const mapQtd = autoMapearColunas(hdrQtd, "produto");
eq(mapQtd.qtd_minima2, "Qtd Minima Atacado 2", "a minima do atacado fica com a coluna dela");
eq(mapQtd.estoque_minimo, "Estoque Minimo", "e o estoque minimo com a dele");
eq(mapQtd.estoque, "Estoque", "o saldo nao e' roubado");
eq(mapQtd.preco_venda2, "Preco Venda 2", "nem o preco 2");
eq(mapQtd.unidade_atacado2, "Unidade Atacado 2", "nem a unidade do atacado");

/* As tres numeradas, cada uma na sua. */
const mapQtd3 = autoMapearColunas(
  ["Nome", "Qtd Minima 2", "Qtd Minima 3", "Qtd Minima 4"], "produto");
eq(mapQtd3.qtd_minima2, "Qtd Minima 2", "minima 2 na sua coluna");
eq(mapQtd3.qtd_minima3, "Qtd Minima 3", "minima 3 na sua coluna");
eq(mapQtd3.qtd_minima4, "Qtd Minima 4", "minima 4 na sua coluna");

/* Planilha com UMA coluna de minima so': cai na tabela 2, igual a unidade. */
const mapQtdUma = autoMapearColunas(["Nome", "Qtd Minima Atacado"], "produto");
eq(mapQtdUma.qtd_minima2, "Qtd Minima Atacado", "coluna unica cai na tabela 2");

/* Planilha sem coluna de minima nenhuma: o estoque minimo continua inteiro. */
const mapSemQtd = autoMapearColunas(["Nome", "Estoque Minimo"], "produto");
eq(mapSemQtd.estoque_minimo, "Estoque Minimo", "sem minima de atacado, o estoque minimo fica");
eq(mapSemQtd.qtd_minima2, undefined, "e a minima de atacado fica sem coluna");

/* A linha chega com a minima separada do estoque minimo. */
const linhasQtd = linhasDaPlanilha({
  fileName: "produtos.xlsx", headers: hdrQtd, mapping: mapQtd,
  rows: [["REFRIGERANTE 2L", "120", "10", "84,00", "12", "CX"]],
}, "produto");
eq(linhasQtd[0].estoque, "120", "saldo");
eq(linhasQtd[0].estoque_minimo, "10", "estoque minimo da loja");
eq(linhasQtd[0].qtd_minima2, "12", "e a minima do atacado, que e' outra coisa");

/* -- Planilha com matriz fiscal: PIS, COFINS e ICMS por produto ----------
   A planilha de parametrizacao do SEBRAE (16/11/2026) traz a tributacao coluna a coluna:
   CST_PIS / PIS_Percent / CST_COFINS / COFINS_Percent / Aliquota_ICMS / CST_CSOSN / CFOP.
   Dois pontos que este bloco trava:

   1. "CST_PIS" normaliza para "cst pis", que e' sinonimo EXATO de `pis`. Sem isso, o passo
      "contem" deixaria `pis_aliquota` (sinonimo solto "pis") roubar a coluna do CST.
   2. `icms_aliquota` existe. Ela ficava CHUMBADA em 0 no worker, e e' dela que o
      GrupoTributacaoStep monta os grupos: sem a coluna, a loja inteira cai num grupo de 0%.
      O sinonimo solto "icms" vem depois de `cst` ("cst icms" exato) de proposito. */
const hdrFiscal = ["ID_Sebrae", "Codigo_Interno", "Descricao", "Unidade", "NCM", "Preco_Venda",
                   "Tratamento_Aplicado", "CEST", "CFOP", "CST_CSOSN", "Aliquota_ICMS",
                   "CST_PIS", "PIS_Percent", "CST_COFINS", "COFINS_Percent", "Preco_Custo"];
const mapFiscal = autoMapearColunas(hdrFiscal, "produto");
eq(mapFiscal.pis, "CST_PIS", "CST_PIS fica com o campo do CST de PIS");
eq(mapFiscal.pis_aliquota, "PIS_Percent", "e o percentual com a aliquota");
eq(mapFiscal.cofins, "CST_COFINS", "idem para o COFINS");
eq(mapFiscal.cofins_aliquota, "COFINS_Percent", "idem para o percentual dele");
eq(mapFiscal.icms_aliquota, "Aliquota_ICMS", "a aliquota de ICMS tem campo (nao tinha ate 16/11/2026)");
eq(mapFiscal.cst, "CST_CSOSN", "o CST/CSOSN do produto nao e' roubado pelos CSTs de PIS/COFINS");
eq(mapFiscal.cfop, "CFOP", "CFOP");
eq(mapFiscal.ncm, "NCM", "NCM");
eq(mapFiscal.cest, "CEST", "CEST");

/* Planilha que traz "CST ICMS" nao pode perder a coluna para a aliquota. */
const mapCstIcms = autoMapearColunas(["Nome", "CST ICMS", "Aliquota ICMS"], "produto");
eq(mapCstIcms.cst, "CST ICMS", "o sinonimo exato 'cst icms' ganha a coluna do CST");
eq(mapCstIcms.icms_aliquota, "Aliquota ICMS", "e a aliquota fica com a dela");

/* Os valores chegam COM o simbolo de porcentagem; quem converte e' o worker (parseNumero
   descarta tudo que nao e' digito, virgula ou ponto). A linha tem de passar o texto cru. */
const linhasFiscal = linhasDaPlanilha({
  fileName: "sebrae.xlsx", headers: hdrFiscal, mapping: mapFiscal,
  rows: [["1001", "PROD-001", "NOTEBOOK", "UN", "8471.30.12", "3499,00", "Tributacao Integral",
          "21.053.00", "5102", "102", "18%", "01", "0,65%", "01", "3,00%", "2150,00"]],
}, "produto");
eq(linhasFiscal[0].icms_aliquota, "18%", "a aliquota de ICMS chega crua, com o %");
eq(linhasFiscal[0].pis_aliquota, "0,65%", "idem o PIS");
eq(linhasFiscal[0].cofins_aliquota, "3,00%", "idem o COFINS");
eq(linhasFiscal[0].pis, "01", "e o CST de PIS e' o codigo, nao o percentual");

console.log(falhas === 0 ? "\nTESTE OK — leitura de planilha conforme.\n"
                         : `\nTESTE FALHOU: ${falhas} problema(s).\n`);
process.exit(falhas === 0 ? 0 : 1);
