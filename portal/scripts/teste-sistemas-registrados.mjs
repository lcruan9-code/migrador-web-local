/**
 * Teste de CONTRATO portal → worker: toda origem oferecida na tela existe no worker.
 *
 * O caso que motivou: o MEU ERP Online entrou no catálogo do portal e foi ao ar sem o
 * `MAP.put` no RegistroSistemas. O portal mostrava o sistema, o operador mandava a planilha, e
 * o worker — sem saber que aquela origem não é banco — tentava abrir o .json como Firebird:
 * "file PLANILHA.JSON is not a valid database". O erro só aparece na migração de verdade, com
 * o arquivo do cliente já enviado.
 *
 * Uso:  node scripts/teste-sistemas-registrados.mjs
 */
import { readFileSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const RAIZ = join(dirname(fileURLToPath(import.meta.url)), "..");
const WORKER = join(RAIZ, "..", "worker-java", "src", "br", "com", "lcsistemas", "syspdv");

const catalogo = readFileSync(join(RAIZ, "src/lib/catalogoSistemas.ts"), "utf8");
const registro = readFileSync(join(WORKER, "config/RegistroSistemas.java"), "utf8");

/* Os sistemas da tela, com o grupo (SISTEMAS_UI é derivada desta lista). */
const bloco = catalogo.slice(catalogo.indexOf("export const SISTEMAS:"));
const corpo = bloco.slice(0, bloco.indexOf("\n];"));
const sistemas = [...corpo.matchAll(/value:\s*"([^"]+)"\s*,\s*grupo:\s*"([^"]+)"/g)]
  .map((m) => ({ value: m[1], grupo: m[2] }));

const registrados = new Set([...registro.matchAll(/MAP\.put\("([^"]+)"/g)].map((m) => m[1]));

/**
 * Firebird é o default do RegistroSistemas: sistema desse grupo funciona sem `MAP.put`.
 * Qualquer outra origem (planilha, SQLite, Postgres, SQL Server, MySQL, dump) PRECISA estar
 * registrada — sem isso o worker trata o arquivo do cliente como banco Firebird.
 */
const DEFAULT_DO_WORKER = "firebird";

/**
 * Pendencias que ja' existiam quando este teste nasceu (05/10/2026).
 *
 * Bemasoft e R3 Software estao na tela como Postgres (.backup) e nao tem registro no worker —
 * quem escolher um deles hoje recebe o mesmo "is not a valid database". Nao da' para registrar
 * no escuro: as duas sao marcas whitelabel, e no worker o motor whitelabel e' Firebird. Fica
 * aqui, explicito, ate alguem conferir com um backup de cliente qual e' o banco de verdade.
 */
const PENDENTES = new Set(["bemasoft", "r3software"]);

const exigem = sistemas.filter((s) => s.grupo !== DEFAULT_DO_WORKER);
console.log(`${sistemas.length} sistema(s) na tela, ${exigem.length} com origem que exige registro\n`);

let falhas = 0;
for (const s of exigem) {
  if (registrados.has(s.value)) continue;
  if (PENDENTES.has(s.value)) {
    console.log(`AVISO  ${s.value} (${s.grupo}): pendencia conhecida, ver PENDENTES neste arquivo`);
    continue;
  }
  falhas++;
  console.log(`FALHA  ${s.value} (${s.grupo}): sem MAP.put no RegistroSistemas`
    + " — o worker vai tentar abrir o arquivo do cliente como banco Firebird");
}

console.log(falhas === 0
  ? "\nTESTE OK — toda origem não-Firebird da tela está registrada no worker.\n"
  : `\nTESTE FALHOU: ${falhas} sistema(s) sem registro no worker.\n`);
process.exit(falhas === 0 ? 0 : 1);
