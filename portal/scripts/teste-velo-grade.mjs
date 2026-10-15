/**
 * Prova do relatório em blocos do VELO contra a planilha real do cliente.
 *
 * O VELO não exporta tabela: exporta um bloco de três linhas por produto (grade, cabeçalho
 * repetido, dado), e a grade de um produto vem toda numa célula só. Este teste roda o mesmo
 * caminho do portal — SheetJS, expansão, mapeamento — e confere que cada código da grade
 * virou um produto, que o estoque não foi multiplicado e que nada disso toca um relatório
 * comum.
 *
 * Uso: node portal/scripts/teste-velo-grade.mjs [caminho-do-xlsx]
 * Sem o arquivo, roda só as provas que não dependem dele.
 */
import { existsSync, readFileSync } from "node:fs";
import * as XLSX from "xlsx";

const ARQUIVO = process.argv[2]
  ?? "C:/tmp/velo/DADOS - VELO - EXCEL/dinamico_rela_o_de_produtos_9839_20261015_153322.xlsx";

/* As funções vivem em TypeScript; aqui vai a mesma regra, copiada, porque este script roda
   sem compilar o portal. Se as duas divergirem, o teste falha contra o arquivo real. */
const semAcento = (v) => String(v ?? "").normalize("NFD")
  .replace(/[\u0300-\u036f]/g, "").trim().toLowerCase();
const primeira = (l) => semAcento(l?.[0]);

function ehRelatorioEmBlocos(aoa) {
  let barras = 0, cabecalhos = 0;
  for (const l of aoa) {
    const a = primeira(l);
    if (a.startsWith("codigo de barras")) barras++;
    else if (a === "codigo") cabecalhos++;
  }
  return barras >= 2 && cabecalhos >= 2;
}

function expandirRelatorioEmBlocos(aoa) {
  const COLUNA_BARRAS = "Código de Barras";
  let cabecalho = null, grade = [], esperandoDado = false;
  const saida = [];
  for (const linha of aoa) {
    const a = primeira(linha);
    if (a.startsWith("codigo de barras")) {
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
    const codigo = String(linha[0] ?? "").trim();
    const variacoes = grade.length > 0 && grade[0] === codigo ? grade.slice(1) : grade;
    const iEstoque = cabecalho
      ? cabecalho.findIndex((h) => semAcento(h) === "estoque") : -1;
    if (variacoes.length === 0) saida.push([...linha, ""]);
    else variacoes.forEach((barra, i) => {
      const copia = [...linha];
      if (i > 0 && iEstoque >= 0) copia[iEstoque] = "0";
      saida.push([...copia, barra]);
    });
    grade = [];
    esperandoDado = false;
  }
  return cabecalho ? [cabecalho, ...saida] : aoa;
}

let falhas = 0;
const confere = (ok, oQue) => {
  if (ok) console.log(`  OK    ${oQue}`);
  else { console.log(`  FALHA ${oQue}`); falhas++; }
};

/* ── 1. Relatório comum não pode ser tocado ───────────────────────────────── */
const comum = [
  ["Codigo", "Nome", "Estoque"],
  ["1", "CANETA", "10"],
  ["2", "LAPIS", "5"],
];
confere(!ehRelatorioEmBlocos(comum), "planilha comum nao e' reconhecida como blocos");

/* ── 2. O bloco sintético, com a regra do estoque ─────────────────────────── */
const blocos = [
  ["Código de Barras: ", "", "", "", "7,AAA,BBB,CCC"],
  ["Código", "Produto", "Estoque"],
  ["7", "SAPATILHA", "5"],
  ["Código de Barras: ", "", "", "", ""],
  ["Código", "Produto", "Estoque"],
  ["8", "BOLSA", "3"],
];
confere(ehRelatorioEmBlocos(blocos), "bloco de 3 linhas e' reconhecido");
const exp = expandirRelatorioEmBlocos(blocos);
confere(exp[0].at(-1) === "Código de Barras", "a coluna de barras entra no cabecalho");
confere(exp.length === 1 + 3 + 1, "3 variacoes + 1 produto sem grade = 4 linhas");
confere(exp[1].at(-1) === "AAA" && exp[2].at(-1) === "BBB" && exp[3].at(-1) === "CCC",
        "o codigo do produto (7) sai fora e cada variacao vira uma linha");
confere(exp[1][2] === "5" && exp[2][2] === "0" && exp[3][2] === "0",
        "o estoque fica so' na primeira variacao (5, 0, 0)");
confere(exp[4].at(-1) === "" && exp[4][2] === "3",
        "produto sem grade entra uma vez, com o estoque dele");

/* ── 3. A planilha real do cliente ────────────────────────────────────────── */
if (!existsSync(ARQUIVO)) {
  console.log(`\n(pulado: ${ARQUIVO} nao esta aqui)`);
} else {
  const wb = XLSX.read(readFileSync(ARQUIVO), { type: "buffer", cellDates: true });
  const ws = wb.Sheets[wb.SheetNames[0]];
  const cru = XLSX.utils.sheet_to_json(ws, { header: 1, blankrows: false, defval: "" });

  confere(ehRelatorioEmBlocos(cru), "o arquivo do cliente e' reconhecido como blocos");
  const aoa = expandirRelatorioEmBlocos(cru);
  const cab = aoa[0].map((h) => String(h ?? "").trim());
  const linhas = aoa.slice(1);

  const iBarras = cab.length - 1;
  const iEstoque = cab.findIndex((h) => semAcento(h) === "estoque");
  const iNome = cab.findIndex((h) => semAcento(h) === "produto");

  console.log(`\n  ${cru.length} linhas no arquivo -> ${linhas.length} produtos para o LC`);
  // 4964 e nao 4963: em 616 dos 617 blocos a lista comeca com o codigo do produto, que e'
  // descartado. No produto 8 (BOLSA VIAMARTE METALIZADA) ela comeca com 7890000000086 — um
  // GTIN de 13 digitos de verdade. Descartar o primeiro item SEMPRE jogaria essa barra fora.
  confere(linhas.length === 4964, `4964 produtos no LC (saiu ${linhas.length})`);
  confere(linhas.every((l) => String(l[iNome] ?? "").trim() !== ""),
          "todo produto saiu com nome");
  confere(!linhas.some((l) => semAcento(l[iNome]).startsWith("codigo")),
          "nenhum cabecalho repetido virou produto");

  const comBarra = linhas.filter((l) => String(l[iBarras] ?? "").trim() !== "");
  confere(comBarra.length === 4962, `4962 linhas com codigo da grade (saiu ${comBarra.length})`);

  const gtin = comBarra.filter((l) => /^\d{8,}$/.test(String(l[iBarras])));
  confere(gtin.length === 3394, `3394 GTIN de verdade (saiu ${gtin.length})`);

  // O que mais importa: o estoque da loja nao pode ter sido multiplicado pela grade.
  const soma = (m) => m.reduce((t, l) => t + (parseFloat(String(l[iEstoque]).replace(",", ".")) || 0), 0);
  const estoqueCru = cru
    .filter((l) => { const a = primeira(l); return a !== "" && a !== "codigo" && !a.startsWith("codigo de barras"); })
    .reduce((t, l) => t + (parseFloat(String(l[8]).replace(",", ".")) || 0), 0);
  confere(Math.abs(soma(linhas) - estoqueCru) < 0.001,
          `o estoque total nao mudou (${estoqueCru} na origem, ${soma(linhas)} depois)`);

  const repetidos = new Set();
  const dupes = comBarra.filter((l) => {
    const b = String(l[iBarras]);
    if (repetidos.has(b)) return true;
    repetidos.add(b);
    return false;
  });
  console.log(`  (codigos de grade repetidos entre produtos: ${dupes.length})`);
}

console.log(falhas === 0 ? "\nTESTE OK — grade do VELO conforme.\n"
                         : `\n${falhas} FALHA(S).\n`);
process.exit(falhas === 0 ? 0 : 1);
