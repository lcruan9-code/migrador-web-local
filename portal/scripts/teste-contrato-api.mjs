/**
 * Teste de CONTRATO front → back.
 *
 * O back (rotas app/api/* + worker Java) NAO deve mudar quando trocamos o front.
 * Este teste compara o cliente novo (src/lib/migracaoApi.ts) com as telas de
 * referencia (src/app/classico/page.tsx e src/app/excel/page.tsx) e falha se
 * algum endpoint, campo de payload ou constante de upload divergir.
 *
 * Uso:  node scripts/teste-contrato-api.mjs
 */

import { readFileSync } from "node:fs";

const ler = (p) => readFileSync(new URL(`../${p}`, import.meta.url), "utf8");

const paginaAntiga = ler("src/app/classico/page.tsx");
const excelAntigo = ler("src/app/excel/page.tsx");
const libNova = ler("src/lib/migracaoApi.ts");

let falhas = 0;
const ok = (msg) => console.log(`  ok   ${msg}`);
const falhar = (msg) => { falhas++; console.log(`  FALHA ${msg}`); };

const check = (cond, msg) => (cond ? ok(msg) : falhar(msg));

/* 1) Endpoints usados pelas telas antigas devem existir no cliente novo. */
const endpoints = (src) => {
  const achados = new Set();
  for (const m of src.matchAll(/\/api\/[a-z-]+/g)) achados.add(m[0]);
  return achados;
};
console.log("\n[1] Endpoints /api/* presentes no cliente novo");
const esperados = new Set([...endpoints(paginaAntiga), ...endpoints(excelAntigo)]);
const doNovo = endpoints(libNova);
// /api/admin/* e /api/metrics pertencem ao painel admin (fora do assistente).
const ignorar = new Set(["/api/admin", "/api/metrics"]);
for (const e of esperados) {
  if (ignorar.has(e)) continue;
  check(doNovo.has(e), `${e}`);
}

/* 2) Campos de payload (nomes são contrato com o worker). */
console.log("\n[2] Campos de payload");
const camposObrigatorios = [
  "sistema", "uf", "cidade", "regime", "filename", "cnpjDestino",
  "gruposSelecionados", "tabelas", "gerarLcWeb", "arquivo",
];
for (const c of camposObrigatorios) {
  check(new RegExp(`["'\`]?\\b${c}\\b`).test(libNova), `campo "${c}"`);
}

/* 3) Constantes de upload iguais às da tela antiga. */
console.log("\n[3] Constantes de upload (chunk e limiar)");
const num = (src, re) => {
  const m = src.match(re);
  return m ? m[1].replace(/[\s_]/g, "") : null;
};
const limiarAntigo = num(paginaAntiga, /file\.size\s*>\s*([\d]+)\s*\*\s*1024\s*\*\s*1024/);
const limiarNovo = num(libNova, /LIMIAR_CHUNK\s*=\s*([\d]+)\s*\*\s*1024\s*\*\s*1024/);
check(limiarAntigo === limiarNovo, `limiar chunk: antigo=${limiarAntigo}MB novo=${limiarNovo}MB`);

// Desde 17/11/2026 as telas antigas NAO repetem o numero: importam a constante da lib.
// Repetir o valor foi o que deixou 50 MB em tres lugares quando o tunel so' aguentava 8.
// O contrato agora e' mais forte — um valor so', num lugar so'.
check(/CHUNK_SIZE\s*=\s*CHUNK_BANCO/.test(paginaAntiga),
  "tela antiga usa CHUNK_BANCO da lib (sem numero proprio)");
check(/CHUNK\s*=\s*CHUNK_PLANILHA/.test(excelAntigo),
  "tela /excel usa CHUNK_PLANILHA da lib (sem numero proprio)");
// E as duas tem de passar pelo enviarParte: sem ele, uma requisicao ruim mata o upload
// inteiro, que foi o defeito do HIPER (.BAK de 98 MB, tres tentativas perdidas).
check(/enviarParte\(/.test(paginaAntiga), "tela antiga envia parte com retentativa");
check(/enviarParte\(/.test(excelAntigo), "tela /excel envia parte com retentativa");

/* 4) Payload do Excel: sistema fixo e filename fixo. */
console.log("\n[4] Payload do fluxo Excel");
check(/sistema:\s*"excel"/.test(libNova), 'sistema: "excel"');
check(/filename:\s*"planilha\.json"/.test(libNova), 'filename: "planilha.json"');
for (const c of ["produtos", "clientes", "receber"]) {
  check(new RegExp(`\\b${c}\\b`).test(libNova), `chave "${c}" no JSON enviado`);
}

/* 5) Intervalo de polling igual (2s). */
console.log("\n[5] Polling");
const pollAntigo = num(paginaAntiga, /\}\s*,\s*(2000)\s*\)/);
check(pollAntigo === "2000", `tela antiga usa ${pollAntigo}ms`);

/* 6) Upload unico e upload fatiado tem de mandar os MESMOS campos opcionais.
 *
 * O upload direto monta FormData e o fatiado manda JSON no finalize. Um campo que entra
 * so' num dos dois some em silencio para metade das migracoes — e ninguem nota, porque o
 * job conclui normalmente, so' que sem a opcao que o operador escolheu. */
console.log("\n[6] Os dois caminhos de envio carregam o mesmo contrato");
const corpoDe = (nome) => {
  const i = libNova.indexOf(`export function ${nome}`);
  if (i < 0) return "";
  const fim = libNova.indexOf("\n}", i);
  return libNova.slice(i, fim < 0 ? libNova.length : fim);
};
const corpoForm = corpoDe("montarFormData");
const corpoJson = corpoDe("montarCorpoFinalize");
const camposForm = new Set([...corpoForm.matchAll(/fd\.append\("([a-zA-Z]+)"/g)].map((m) => m[1]));
const camposJson = new Set([...corpoJson.matchAll(/([a-zA-Z]+):\s*o\./g)].map((m) => m[1]));
for (const m of corpoJson.matchAll(/\{\s*([a-zA-Z]+):/g)) camposJson.add(m[1]);

// "arquivo" so' existe no FormData: no fatiado o binario vai em chunks, nao no finalize.
const soDoFormData = new Set(["arquivo", "arquivoLdf"]);
for (const campo of camposForm) {
  if (soDoFormData.has(campo)) continue;
  check(camposJson.has(campo), `"${campo}" viaja nos dois caminhos de envio`);
}

console.log(
  falhas === 0
    ? "\nRESULTADO: contrato PRESERVADO (todas as verificações passaram).\n"
    : `\nRESULTADO: ${falhas} divergência(s) de contrato — corrigir antes de trocar o front.\n`,
);
process.exit(falhas === 0 ? 0 : 1);
