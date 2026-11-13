/**
 * Teste da BUSCA DE SISTEMAS: procurar um sistema pelo nome dele tem que achar ELE.
 *
 * O caso que motivou (10/11/2026): a tela não é o único lugar que usa `buscarSistemas`.
 * O fluxo de solicitação do Portal LC chama `acharSistemaSugerido`, que faz
 * `buscarSistemas(nome, 1)` e SELECIONA O TOPO SOZINHO. Com o termo "HOS", o topo era
 * "Delphos Sistemas" — Delp·hos contém "hos" no meio —, porque o desempate caía em número
 * de migrações e o HOS tinha perdido as suas (a entrada dele em sistemasCatalogados.ts foi
 * apagada por parecer duplicada). Resultado: a migração de um cliente de verdade entrou
 * como `delphossistemas`, o motor whitelabel procurou a tabela C000025 na base do HOS e
 * morreu no ProdutoStep. O erro só aparece com o arquivo do cliente já enviado.
 *
 * O teste roda sobre os DADOS reais dos dois catálogos e repete o critério de ordenação.
 * Para o repeteco não virar mentira se alguém mexer no original, ele também confere que o
 * desempate por nome exato continua lá.
 *
 * Uso:  node scripts/teste-busca-sistemas.mjs
 */
import { readFileSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const RAIZ = join(dirname(fileURLToPath(import.meta.url)), "..");
const catalogo = readFileSync(join(RAIZ, "src/lib/catalogoSistemas.ts"), "utf8");
const catalogados = readFileSync(join(RAIZ, "src/lib/sistemasCatalogados.ts"), "utf8");

let falhas = 0;
const falhar = (msg) => { falhas++; console.log(`FALHA  ${msg}`); };

/* ── 1. Os dados dos dois catálogos, do jeito que SISTEMAS_UI os junta ───────────── */

const blocoImplementados = () => {
  const b = catalogo.slice(catalogo.indexOf("export const SISTEMAS:"));
  return b.slice(0, b.indexOf("\n];"));
};

const implementados = [...blocoImplementados()
  .matchAll(/value:\s*"([^"]+)"[^}]*?label:\s*"([^"]+)"/g)]
  .map((m) => ({ value: m[1], label: m[2] }));

const naCatalogo = [...catalogados
  .matchAll(/value:\s*"([^"]+)"[^}]*?label:\s*"([^"]+)"[^}]*?status:\s*"([^"]+)"/g)]
  .map((m) => ({ value: m[1], label: m[2], status: m[3] }));

const migracoesPorValue = {};
for (const m of catalogados.matchAll(/value:\s*"([^"]+)"[^}]*?migracoes:\s*(\d+)/g)) {
  migracoesPorValue[m[1]] = Number(m[2]);
}

const valoresImplementados = new Set(implementados.map((s) => s.value));

/* Implementado vira status "ok" e herda do catálogo só a história (migracoes/temScript). */
const SISTEMAS_UI = [
  ...implementados.map((s) => ({ ...s, status: "ok", migracoes: migracoesPorValue[s.value] })),
  ...naCatalogo.filter((s) => !valoresImplementados.has(s.value))
    .map((s) => ({ ...s, migracoes: migracoesPorValue[s.value] })),
];

/* ── 2. O mesmo critério de busca do catalogoSistemas.ts ─────────────────────────── */

const normalizar = (s) => s
  .normalize("NFD").replace(/[̀-ͯ]/g, "")
  .toLowerCase().replace(/[^a-z0-9 ]/g, " ").replace(/\s+/g, " ").trim();

const ordem = { ok: 0, mapeado: 1, incompleto: 2 };

function buscar(termo, limite = 36) {
  const alvo = normalizar(termo);
  if (alvo.length < 2) return [];
  const semEspaco = alvo.replace(/ /g, "");
  const posto = (s) => {
    const label = normalizar(s.label);
    if (label === alvo || s.value === semEspaco) return 0;
    if (label.startsWith(alvo) || s.value.startsWith(semEspaco)) return 1;
    return 2;
  };
  return SISTEMAS_UI
    .filter((s) => normalizar(s.label).includes(alvo) || s.value.includes(semEspaco))
    .sort((a, b) => posto(a) - posto(b)
      || ordem[a.status] - ordem[b.status]
      || (b.migracoes ?? 0) - (a.migracoes ?? 0)
      || a.label.localeCompare(b.label, "pt-BR"))
    .slice(0, limite);
}

/* ── 3. O desempate por nome exato tem que existir no original ───────────────────── */

const fonteBusca = catalogo.slice(
  catalogo.indexOf("export function buscarSistemas"),
  catalogo.indexOf("export function paginasDoGrupo"));

if (!/posto\(a\)\s*-\s*posto\(b\)/.test(fonteBusca)) {
  falhar("buscarSistemas não ordena mais por `posto(a) - posto(b)` (nome exato primeiro)."
    + " Sem esse desempate, nome curto perde a busca pelo próprio nome e a solicitação"
    + " auto-seleciona o sistema errado — e este teste deixa de valer, porque ele repete"
    + " o critério do original.");
}

/* ── 4. Buscar o nome de um sistema tem que trazer AQUELE sistema em 1º ──────────── */

console.log(`${implementados.length} sistema(s) implementado(s), ${SISTEMAS_UI.length} no catálogo\n`);

for (const s of implementados) {
  const porNome = buscar(s.label)[0];
  if (!porNome) {
    falhar(`"${s.label}": a busca pelo próprio nome não devolve nada`);
    continue;
  }
  if (porNome.value !== s.value) {
    falhar(`"${s.label}" (${s.value}): o 1º resultado é "${porNome.label}" (${porNome.value})`
      + ` — a solicitação auto-selecionaria o sistema errado`);
  }
}

/* O `value` é o que vai no payload do worker: buscar por ele também tem que achar ele. */
for (const s of implementados) {
  if (s.value.length < 2) continue;
  const porValue = buscar(s.value)[0];
  if (porValue && porValue.value !== s.value) {
    falhar(`value "${s.value}": o 1º resultado é "${porValue.value}"`);
  }
}

/* CLIPP: o portal mostra UMA entrada ("Clipp Store / Clip Pro") e o BANCO decide qual dos
   dois motores roda. A entrada dedicada `clipp` saiu em 13/11/2026 — em 23 jobs reais, as 13
   concluidas rodaram o Pro e nenhuma base de cliente era o legado. Mas o operador continua
   digitando "clipp", e o nome velho nao pode deixar de achar o sistema. */
const achouClipp = buscar("clipp")[0];
if (!achouClipp) {
  falhar('buscar "clipp" nao devolve nada — quem tem base legada nao acha o sistema');
} else if (achouClipp.value !== "clippro") {
  falhar(`buscar "clipp" devolve "${achouClipp.value}" — tem de cair em clippro`);
}
if (implementados.some((s) => s.value === "clipp")) {
  falhar("a entrada `clipp` voltou ao seletor: sao dois motores, mas UMA entrada so");
}

console.log(falhas === 0
  ? "\nTESTE OK — todo sistema implementado vence a busca pelo próprio nome.\n"
  : `\nTESTE FALHOU: ${falhas} problema(s) na busca de sistemas.\n`);
process.exit(falhas === 0 ? 0 : 1);
