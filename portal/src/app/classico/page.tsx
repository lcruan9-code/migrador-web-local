"use client";

import { useState, useRef, useEffect, useCallback, useMemo } from "react";
// Upload de partes e download vão DIRETO ao worker quando NEXT_PUBLIC_WORKER_URL
// está definida (a função serverless da Vercel tem teto de 4,5 MB por corpo).
// O tamanho da parte e a retentativa são os MESMOS da tela nova — o transporte é o mesmo
// túnel, e foi ele que derrubou o upload do HIPER em 17/11/2026 (ver CHUNK_BANCO).
import { urlPesada, enviarParte, CHUNK_BANCO } from "@/lib/migracaoApi";

/* ─── Types ─────────────────────────────────────────────────── */
type JobStatus = "idle" | "PENDENTE" | "FILA" | "PROCESSANDO" | "CONCLUIDO" | "ERRO" | "CANCELADO";
type Estado    = { id: number; uf: string; nome: string; iduf: string };
type Cidade    = { id: number; nome: string };

/* ─── Design tokens ──────────────────────────────────────────── */
const C = {
  bg0:       "#07060d",
  bg1:       "#0d0b17",
  bg2:       "#141127",
  card:      "#15122a",
  card2:     "#1b1736",
  line:      "#2a2446",
  line2:     "#3a2f63",
  text:      "#e8e6f5",
  textDim:   "#a49fc7",
  textMute:  "#6e6895",
  violet:    "#8b5cf6",
  indigo:    "#6366f1",
  cyan:      "#22d3ee",
  pink:      "#ec4899",
  green:     "#22c55e",
  red:       "#ef4444",
  amber:     "#f59e0b",
  grad:      "linear-gradient(90deg,#7c3aed 0%,#6366f1 50%,#22d3ee 100%)",
  gradSoft:  "linear-gradient(90deg, rgba(124,58,237,.18), rgba(34,211,238,.18))",
} as const;

const inputStyle: React.CSSProperties = {
  width: "100%", background: C.bg0, border: `1px solid ${C.line}`,
  color: C.text, padding: "10px 12px", borderRadius: 10,
  fontSize: 13, outline: "none", fontFamily: "inherit",
};

/* ─── Sistemas ───────────────────────────────────────────────── */
/* Sistemas de origem — cada um com `grupo` (tipo de banco) para exibição agrupada
   no combobox. `value` é a chave interna (NÃO alterar); `label` é o nome exibido
   (padronizado); `arquivo` é a dica curta de extensão. Ordenados por grupo e nome. */
/* `sigla` = 2 letras do badge (logo-like). Para trocar por logo REAL, adicione
   `logo: "/logos/xxx.png"` no item (arquivos em portal/public/logos/) — o dropdown
   renderiza a imagem quando `logo` existe, senão o badge colorido com a sigla. */
type Sistema = {
  value: string; grupo: string; label: string; arquivo: string; sigla: string; logo?: string;
};
const SISTEMAS: Sistema[] = [
  // ── Firebird ──
  { value: "syspdv",   grupo: "firebird",  label: "Syspdv",                 arquivo: ".FDB",           sigla: "SY" },
  { value: "gdoor",    grupo: "firebird",  label: "GDoor",                  arquivo: ".FDB",           sigla: "GD" },
  // UMA entrada, DOIS motores. O arquivo se chama CLIPP.FDB no legado e no Pro, e as 9
  // tabelas que o legado lê são subconjunto das 15 do Pro — o operador não tem como saber
  // qual é. Quem escolhe o motor é o banco, pelo DetectorClipp no worker. A entrada "clipp"
  // foi retirada daqui em 13/11/2026: em 23 jobs reais, as 13 concluídas rodaram o Pro e
  // nenhuma base de cliente era o legado.
  { value: "clippro",  grupo: "firebird",  label: "Clipp Store / Clip Pro", arquivo: ".FBK / .FDB",    sigla: "CS" },
  { value: "prodo",    grupo: "firebird",  label: "Prodo",                  arquivo: ".FDB",           sigla: "PD" },
  { value: "salepro",  grupo: "firebird",  label: "SalePro",                arquivo: ".FDB",           sigla: "SP" },
  { value: "sgbr",     grupo: "firebird",  label: "SGBR",                   arquivo: ".FDB",           sigla: "SG" },
  { value: "conectpdv",grupo: "firebird",  label: "Conect PDV",             arquivo: ".FDB",           sigla: "CN" },
  { value: "gfil",     grupo: "firebird",  label: "GFIL",                   arquivo: ".FDB liberado",  sigla: "GF" },
  { value: "sief",     grupo: "firebird",  label: "SIEF",                   arquivo: ".FDB / .FBK",    sigla: "SI" },
  { value: "athenas",  grupo: "firebird",  label: "Athenas — Whitelabel",   arquivo: ".FDB",           sigla: "AT" },
  { value: "hotline",  grupo: "firebird",  label: "Host — Hotline",         arquivo: ".FDB",           sigla: "HL" },
  { value: "acmil",    grupo: "firebird",  label: "ACMIL",                  arquivo: ".FDB / .FBK",    sigla: "AC" },
  { value: "resulth",  grupo: "firebird",  label: "Result Business",        arquivo: ".FB / .FDB",     sigla: "RB" },
  // ── PostgreSQL ──
  { value: "arpa",     grupo: "postgres",  label: "ARPA",                   arquivo: ".backup",        sigla: "AR" },
  { value: "gestores", grupo: "postgres",  label: "Gestores / Brajan",      arquivo: ".backup",        sigla: "GB" },
  { value: "trido",    grupo: "postgres",  label: "Trido",                  arquivo: ".backup",        sigla: "TR" },
  { value: "lcweb",    grupo: "postgres",  label: "LC Web",                 arquivo: ".backup (PG 17)",sigla: "LW" },
  { value: "yzidro",   grupo: "postgres",  label: "Yzidro",                 arquivo: ".backup",        sigla: "YZ" },
  { value: "linkpro",  grupo: "postgres",  label: "Link Pro",               arquivo: ".backup",        sigla: "LP" },
  // ── SQL Server ──
  { value: "vrsystem", grupo: "sqlserver", label: "E-Trade / VR System",    arquivo: ".MDF+.LDF ou .BAK", sigla: "VR" },
  { value: "sicnet",   grupo: "sqlserver", label: "Sicnet",                 arquivo: ".BAK",           sigla: "SC" },
  { value: "better",   grupo: "sqlserver", label: "Better Desktop",         arquivo: ".BAK",           sigla: "BT" },
  { value: "hiper",    grupo: "sqlserver", label: "Hiper",                  arquivo: ".BAK",           sigla: "HP" },
  { value: "esystem",  grupo: "sqlserver", label: "ESystem / Amazon System",arquivo: ".MDF+.LDF",      sigla: "ES" },
  { value: "rm",       grupo: "sqlserver", label: "RM Sistemas",             arquivo: ".MDF+.LDF",      sigla: "RM" },
  { value: "moderniza",grupo: "sqlserver", label: "Moderniza / Lojamix",     arquivo: ".BAK",           sigla: "MZ" },
  // ── MySQL ──
  { value: "digisat",  grupo: "mysql",     label: "Digisat",                arquivo: ".zip",           sigla: "DG" },
  { value: "sti3",     grupo: "mysql",     label: "STI3 Power Stock",       arquivo: ".sql",           sigla: "S3" },
  { value: "supermarket", grupo: "mysql",  label: "Supermarket / Sam System (.sql dump)", arquivo: ".sql", sigla: "SM" },
];

/* Ordem, rótulo, emoji e cor de cada grupo (tipo de banco). A cor tinge o badge. */
const SISTEMAS_GRUPOS = [
  { key: "firebird",  titulo: "Firebird",   emoji: "🔥", cor: "#f0803c" },
  { key: "postgres",  titulo: "PostgreSQL", emoji: "🐘", cor: "#4a90d9" },
  { key: "sqlserver", titulo: "SQL Server", emoji: "🟥", cor: "#e0574c" },
  { key: "mysql",     titulo: "MySQL",      emoji: "🐬", cor: "#12a5b8" },
];
const GRUPO_INFO: Record<string, { titulo: string; emoji: string; cor: string }> =
  Object.fromEntries(SISTEMAS_GRUPOS.map((g) => [g.key, g]));

/* Sistemas cuja origem é PostgreSQL (backup .backup/.dump via Docker) */
const SISTEMAS_POSTGRES = new Set(["arpa", "gestores", "trido", "lcweb", "yzidro", "linkpro"]);

/* Sistemas cuja origem é SQL Server (.bak ou par .mdf+.ldf via Docker) */
const SISTEMAS_SQLSERVER = new Set(["siscomsql", "vrsystem", "sicnet", "better", "hiper", "esystem", "rm", "moderniza"]);

/* Sistemas cuja origem é MySQL (dump .zip — ingestão MySQL feita no worker) */
const SISTEMAS_MYSQL = new Set(["digisat"]);

/* Sistemas cuja origem é um dump .sql (mysqldump restaurado em container MySQL 5.7) */
const SISTEMAS_MYSQLDUMP = new Set(["sti3", "supermarket"]);

/* Grupos de tabelas indisponíveis por sistema (ex: GESTORES não tem contas a pagar). */
const SISTEMA_GRUPOS_INDISPONIVEIS: Record<string, string[]> = {
  gestores: ["pagar"],
  sief: ["receber", "pagar"],
  supermarket: ["receber", "pagar"],
};

/* ─── Estados ────────────────────────────────────────────────── */
const ESTADOS_DEFAULT: Estado[] = [
  { id: 1,  uf: "AM", nome: "AMAZONAS",            iduf: "13" },
  { id: 2,  uf: "AP", nome: "AMAPA",               iduf: "16" },
  { id: 3,  uf: "AC", nome: "ACRE",                iduf: "12" },
  { id: 4,  uf: "AL", nome: "ALAGOAS",             iduf: "27" },
  { id: 5,  uf: "BA", nome: "BAHIA",               iduf: "29" },
  { id: 6,  uf: "CE", nome: "CEARA",               iduf: "23" },
  { id: 7,  uf: "DF", nome: "DISTRITO FEDERAL",    iduf: "53" },
  { id: 8,  uf: "ES", nome: "ESPIRITO SANTO",      iduf: "32" },
  { id: 9,  uf: "GO", nome: "GOIAS",               iduf: "52" },
  { id: 10, uf: "MA", nome: "MARANHAO",            iduf: "21" },
  { id: 11, uf: "MG", nome: "MINAS GERAIS",        iduf: "31" },
  { id: 12, uf: "MS", nome: "MATO GROSSO DO SUL",  iduf: "50" },
  { id: 13, uf: "MT", nome: "MATO GROSSO",         iduf: "51" },
  { id: 14, uf: "PA", nome: "PARA",                iduf: "15" },
  { id: 15, uf: "PB", nome: "PARAIBA",             iduf: "25" },
  { id: 16, uf: "PE", nome: "PERNAMBUCO",          iduf: "26" },
  { id: 17, uf: "PR", nome: "PARANA",              iduf: "41" },
  { id: 18, uf: "PI", nome: "PIAUI",               iduf: "22" },
  { id: 19, uf: "RJ", nome: "RIO DE JANEIRO",      iduf: "33" },
  { id: 20, uf: "RN", nome: "RIO GRANDE DO NORTE", iduf: "24" },
  { id: 21, uf: "RS", nome: "RIO GRANDE DO SUL",   iduf: "43" },
  { id: 22, uf: "RO", nome: "RONDONIA",            iduf: "11" },
  { id: 23, uf: "RR", nome: "RORAIMA",             iduf: "14" },
  { id: 24, uf: "SP", nome: "SAO PAULO",           iduf: "35" },
  { id: 25, uf: "SE", nome: "SERGIPE",             iduf: "28" },
  { id: 26, uf: "SC", nome: "SANTA CATARINA",      iduf: "42" },
  { id: 27, uf: "TO", nome: "TOCANTINS",           iduf: "17" },
  { id: 28, uf: "EX", nome: "EXTERIOR",            iduf: "99" },
];

/* ─── Worker URL (resolvido em runtime pelo hostname atual) ──── */
// Removido WORKER_DIRECT como constante de módulo para suportar acesso
// via IP de rede / celular sem precisar alterar variáveis de ambiente.

/* ─── UUID seguro em HTTP (crypto.randomUUID exige secure context) ──── */
function safeUuid(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    try { return crypto.randomUUID(); } catch { /* cai no fallback */ }
  }
  // Fallback RFC4122 v4 usando crypto.getRandomValues (funciona em HTTP)
  const bytes = new Uint8Array(16);
  if (typeof crypto !== "undefined" && crypto.getRandomValues) {
    crypto.getRandomValues(bytes);
  } else {
    for (let i = 0; i < 16; i++) bytes[i] = Math.floor(Math.random() * 256);
  }
  bytes[6] = (bytes[6] & 0x0f) | 0x40; // version 4
  bytes[8] = (bytes[8] & 0x3f) | 0x80; // variant 10
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
  return `${hex.slice(0,8)}-${hex.slice(8,12)}-${hex.slice(12,16)}-${hex.slice(16,20)}-${hex.slice(20)}`;
}

/* ─── Upload com progresso real (XHR — fetch não emite upload.onprogress) ──── */
type UpResp = { ok: boolean; status: number; text: string };
function xhrUpload(
  url: string,
  body: Blob | FormData,
  onProgress: (loaded: number, total: number) => void,
  signal?: AbortSignal,
  contentType?: string,
): Promise<UpResp> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open("POST", url);
    if (contentType) xhr.setRequestHeader("Content-Type", contentType);
    xhr.upload.onprogress = (e) => { if (e.lengthComputable) onProgress(e.loaded, e.total); };
    xhr.onload  = () => resolve({ ok: xhr.status >= 200 && xhr.status < 300, status: xhr.status, text: xhr.responseText });
    xhr.onerror = () => reject(new Error("Falha de rede no envio"));
    xhr.onabort = () => reject(Object.assign(new Error("AbortError"), { name: "AbortError" }));
    if (signal) {
      if (signal.aborted) { xhr.abort(); return; }
      signal.addEventListener("abort", () => xhr.abort());
    }
    xhr.send(body);
  });
}

/* ─── Anel de progresso circular (modal de status) ──── */
function Ring({ pct, cor, children, indeterminado }: { pct: number; cor: string; children?: React.ReactNode; indeterminado?: boolean }) {
  const r = 52, circ = 2 * Math.PI * r;
  const p = Math.max(0, Math.min(100, pct));
  const off = indeterminado ? circ * 0.7 : circ * (1 - p / 100);
  return (
    <div style={{ position: "relative", width: 128, height: 128 }}>
      <svg width={128} height={128} viewBox="0 0 128 128"
        className={indeterminado ? "lc-spin" : undefined}
        style={{ transform: indeterminado ? undefined : "rotate(-90deg)" }}>
        <circle cx={64} cy={64} r={r} fill="none" stroke="#2a2446" strokeWidth={9} />
        <circle cx={64} cy={64} r={r} fill="none" stroke={cor} strokeWidth={9}
          strokeLinecap="round" strokeDasharray={circ} strokeDashoffset={off}
          style={{ transition: indeterminado ? undefined : "stroke-dashoffset .4s ease" }} />
      </svg>
      <div style={{ position: "absolute", inset: 0, display: "flex", flexDirection: "column", alignItems: "center", justifyContent: "center", textAlign: "center", padding: "0 16px", boxSizing: "border-box" }}>
        {children}
      </div>
    </div>
  );
}

/* ═══════════════════════════════════════════════════════════════
   LÓGICA DE SELEÇÃO DE TABELAS
════════════════════════════════════════════════════════════════ */
interface GroupDef {
  id:           string;
  label:        string;
  hint:         string;
  color:        string;
  tables:       string[];
  requires:     string[];
  attractedBy?: string[];
}

const GROUPS: Record<string, GroupDef> = {
  produto: {
    id: "produto", label: "Produtos", hint: "Cadastros principais", color: "#8b5cf6",
    tables: ["PRODUTO","UNIDADE","CATEGORIA","SUBCATEGORIA","FABRICANTE","CST","NCM","CEST","GRUPO_TRIBUTACAO"],
    requires: [],
  },
  fornecedores: {
    id: "fornecedores", label: "Fornecedores", hint: "Cadastro de fornecedor", color: "#a78bfa",
    tables: ["FORNECEDORES"],
    requires: [], attractedBy: ["produto"],
  },
  estoque: {
    id: "estoque", label: "Estoque", hint: "Saldos e movimentos", color: "#22d3ee",
    tables: ["AJUSTE_ESTOQUE","ESTOQUE_SALDO","ESTOQUE"],
    requires: ["produto"],
  },
  cliente: {
    id: "cliente", label: "Clientes", hint: "Base de cadastro", color: "#6366f1",
    tables: ["CLIENTE"],
    requires: [],
  },
  receber: {
    id: "receber", label: "Receber", hint: "Contas a receber (CA)", color: "#22c55e",
    tables: ["RECEBER"],
    requires: ["cliente"],
  },
  pagar: {
    id: "pagar", label: "Pagar", hint: "", color: "#f59e0b",
    tables: ["PAGAR"],
    requires: ["fornecedores"],
  },
};

const COLUMNS = [
  {
    title: "CADASTROS PRINCIPAIS",
    blocks: [
      { kind: "group" as const, id: "produto",
        items: ["PRODUTO","UNIDADE","CATEGORIA","SUBCATEGORIA","FABRICANTE"],
        children: [{ kind: "group" as const, id: "fornecedores" }] },
      { kind: "group" as const, id: "cliente" },
    ],
  },
  {
    title: "TRIBUTAÇÃO",
    note:  "arrastado por Produtos",
    blocks: [
      { kind: "derived" as const, fromGroup: "produto",
        items: ["CST","NCM","CEST","GRUPO_TRIBUTACAO"] },
    ],
  },
  {
    title: "ESTOQUE / LOTE",
    blocks: [
      { kind: "group" as const, id: "estoque",
        items: ["ESTOQUE","AJUSTE_ESTOQUE","ESTOQUE_SALDO"] },
    ],
  },
  {
    title: "FINANCEIRO",
    blocks: [
      { kind: "group" as const, id: "receber" },
      { kind: "group" as const, id: "pagar"   },
    ],
  },
];

function resolve(selected: string[]) {
  const sel = new Set(selected);
  let changed = true;
  while (changed) {
    changed = false;
    for (const id of Array.from(sel)) {
      for (const dep of GROUPS[id].requires) {
        if (!sel.has(dep)) { sel.add(dep); changed = true; }
      }
    }
    for (const gid of Object.keys(GROUPS)) {
      const att = GROUPS[gid].attractedBy ?? [];
      if (att.some((a) => sel.has(a)) && !sel.has(gid)) { sel.add(gid); changed = true; }
    }
  }
  const tables = new Set<string>();
  sel.forEach((gid) => GROUPS[gid].tables.forEach((t) => tables.add(t)));
  return { groups: sel, tables };
}

function isAvailable(groupId: string, selSet: Set<string>) {
  return GROUPS[groupId].requires.every((r) => selSet.has(r));
}

/* ═══════════════════════════════════════════════════════════════
   PRIMITIVOS VISUAIS
════════════════════════════════════════════════════════════════ */
function Dot({
  checked, color = C.violet, disabled = false, onClick, dim = false,
}: {
  checked: boolean; color?: string; disabled?: boolean;
  onClick?: (e: React.MouseEvent) => void; dim?: boolean;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      disabled={disabled}
      aria-pressed={checked}
      style={{
        width: 18, height: 18, borderRadius: "50%", padding: 0, position: "relative",
        border: `1.5px solid ${disabled ? "#39335a" : checked ? color : "#4b4370"}`,
        background: checked ? color : "transparent",
        boxShadow: checked ? `0 0 0 3px ${color}22, 0 0 12px ${color}66` : "none",
        cursor: disabled ? "not-allowed" : "pointer",
        transition: "all .15s ease",
        opacity: disabled ? 0.35 : dim ? 0.75 : 1,
        flex: "0 0 auto",
      }}
    >
      {checked && (
        <span style={{
          position: "absolute", inset: 4, borderRadius: "50%",
          background: "#fff", boxShadow: `0 0 6px ${color}`,
        }} />
      )}
    </button>
  );
}

function TableRow({
  name, checked, disabled, derived, onClick, color,
}: {
  name: string; checked: boolean; disabled: boolean;
  derived?: boolean; onClick: () => void; color: string;
}) {
  return (
    <div
      onClick={disabled ? undefined : onClick}
      style={{
        display: "flex", alignItems: "center", gap: 10,
        padding: "8px 10px", borderRadius: 8,
        cursor: disabled ? "not-allowed" : "pointer",
        background: checked ? `${color}11` : "transparent",
        border: `1px solid ${checked ? color + "44" : "transparent"}`,
        transition: "all .12s ease",
        opacity: disabled ? 0.45 : 1,
      }}
      onMouseEnter={(e) => { if (!disabled && !checked) (e.currentTarget as HTMLElement).style.background = "#ffffff06"; }}
      onMouseLeave={(e) => { if (!disabled && !checked) (e.currentTarget as HTMLElement).style.background = "transparent"; }}
    >
      <Dot checked={checked} color={color} disabled={disabled}
        onClick={(ev) => { ev.stopPropagation(); if (!disabled) onClick(); }} dim={derived} />
      <span style={{
        fontSize: 13.5, fontWeight: checked ? 600 : 500, letterSpacing: 0.1,
        color: checked ? "#fff" : "#cfcae8",
        textDecoration: disabled && !checked ? "line-through" : "none",
      }}>{name}</span>
      {derived && (
        <span style={{
          marginLeft: "auto", fontSize: 10, textTransform: "uppercase",
          letterSpacing: 1, color, opacity: 0.85,
          fontFamily: "JetBrains Mono, monospace",
        }}>auto</span>
      )}
    </div>
  );
}

function ColumnCard({ title, note, children }: {
  title: string; note?: string; children: React.ReactNode;
}) {
  return (
    <div style={{
      background: "linear-gradient(180deg,#15122a 0%,#120f24 100%)",
      border: `1px solid ${C.line}`,
      borderRadius: 14, display: "flex", flexDirection: "column",
      minHeight: 340, overflow: "hidden",
    }}>
      <div style={{
        padding: "10px 14px",
        background: "linear-gradient(180deg,#1d1838,#181530)",
        borderBottom: `1px solid ${C.line}`,
      }}>
        <div style={{ fontSize: 11, fontWeight: 700, letterSpacing: 2, color: "#cfcae8", textTransform: "uppercase" }}>
          {title}
        </div>
        {note && <div style={{ fontSize: 10.5, color: "#8b86ad", marginTop: 2, fontStyle: "italic" }}>{note}</div>}
      </div>
      <div style={{ padding: 8, display: "flex", flexDirection: "column", gap: 2, flex: 1 }}>
        {children}
      </div>
    </div>
  );
}

type BlkDef =
  | { kind: "group"; id: string; items?: string[]; children?: BlkDef[] }
  | { kind: "derived"; fromGroup: string; items: string[] };

function GroupBlock({
  blk, selSet, shakeIds, pulseIds, toggleGroup, nested = false, unavailable,
}: {
  blk: BlkDef; selSet: Set<string>; shakeIds: Set<string>; pulseIds: Set<string>;
  toggleGroup: (id: string) => void; nested?: boolean; unavailable: Set<string>;
}) {
  if (blk.kind !== "group") return null;
  const g       = GROUPS[blk.id];
  const indispo = unavailable.has(blk.id);
  const avail   = isAvailable(blk.id, selSet);
  const checked = selSet.has(blk.id) && !indispo;
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
      <div
        className={`${shakeIds.has(blk.id) ? "lc-shake" : ""} ${pulseIds.has(blk.id) ? "lc-pulse" : ""}`}
        onClick={() => { if (!indispo) toggleGroup(blk.id); }}
        title={indispo ? "Indisponível neste sistema" : undefined}
        style={{
          display: "flex", alignItems: "center", gap: 8,
          padding: nested ? "8px 10px" : "10px 10px",
          borderRadius: 8,
          background: checked ? `linear-gradient(90deg, ${g.color}22, transparent)` : "transparent",
          border: `1px solid ${checked ? g.color + "55" : nested ? "#2a244688" : "transparent"}`,
          cursor: indispo ? "not-allowed" : "pointer",
          opacity: indispo ? 0.3 : (avail ? 1 : 0.55),
          position: "relative",
        }}
      >
        <Dot checked={checked} color={g.color} disabled={indispo}
          onClick={(ev) => { ev.stopPropagation(); if (!indispo) toggleGroup(blk.id); }} />
        <div style={{ display: "flex", flexDirection: "column", minWidth: 0 }}>
          <div style={{ fontSize: nested ? 13 : 14, fontWeight: 700, color: checked ? "#fff" : C.text, letterSpacing: 0.2 }}>
            {g.label}
          </div>
          <div style={{ fontSize: 10.5, color: "#8b86ad", marginTop: 1 }}>
            {indispo
              ? "indisponível neste sistema"
              : avail
                ? (g.hint ? `${g.tables.length} tabelas · ${g.hint}` : `${g.tables.length} tabelas`)
                : `requer ${g.requires.map((r) => GROUPS[r].label).join(", ")}`}
          </div>
        </div>
        {g.requires.length > 0 && !indispo && (
          <span style={{
            marginLeft: "auto", fontSize: 9.5, textTransform: "uppercase",
            letterSpacing: 1, color: avail ? g.color : "#6e6895",
            fontFamily: "JetBrains Mono, monospace",
            border: `1px solid ${avail ? g.color + "55" : "#39335a"}`,
            padding: "2px 6px", borderRadius: 999,
            width: 95, textAlign: "center",
          }}>
            req {g.requires.join("+")}
          </span>
        )}
      </div>

      {blk.items && blk.items.length > 0 && (
        <div style={{
          display: "flex", flexDirection: "column", gap: 2,
          paddingLeft: 6, borderLeft: `1px dashed ${g.color}44`, marginLeft: 14,
        }}>
          {blk.items.map((t) => (
            <TableRow key={t}
              name={t.replace(/_/g, " ")}
              checked={checked} disabled={false}
              derived color={g.color}
              onClick={() => toggleGroup(blk.id)}
            />
          ))}
        </div>
      )}

      {blk.children && blk.children.length > 0 && (
        <div style={{ display: "flex", flexDirection: "column", gap: 4, marginTop: 6, paddingLeft: 10 }}>
          {blk.children.map((ch, i) => (
            <GroupBlock key={i} blk={ch} selSet={selSet} shakeIds={shakeIds}
              pulseIds={pulseIds} toggleGroup={toggleGroup} nested unavailable={unavailable} />
          ))}
        </div>
      )}
    </div>
  );
}

/* ═══════════════════════════════════════════════════════════════
   EXTRACT SECTION
════════════════════════════════════════════════════════════════ */
function ExtractSection({
  selected, setSelected, disabled, unavailable, isMobile,
}: {
  selected: string[]; setSelected: (v: string[]) => void; disabled: boolean; unavailable: Set<string>; isMobile: boolean;
}) {
  const selSet = useMemo(() => new Set(selected), [selected]);
  const { groups: effective, tables } = useMemo(() => resolve(selected), [selected]);

  const [shakeIds, setShakeIds] = useState(new Set<string>());
  const [pulseIds, setPulseIds] = useState(new Set<string>());
  const shakeTimers = useRef<Record<string, ReturnType<typeof setTimeout>>>({});

  const triggerShake = useCallback((gid: string) => {
    const reqs = GROUPS[gid].requires;
    setShakeIds((p) => { const n = new Set(p); n.add(gid); return n; });
    setPulseIds((p) => { const n = new Set(p); reqs.forEach((r) => n.add(r)); return n; });
    clearTimeout(shakeTimers.current[gid]);
    shakeTimers.current[gid] = setTimeout(() => {
      setShakeIds((p) => { const n = new Set(p); n.delete(gid); return n; });
      setPulseIds((p) => { const n = new Set(p); reqs.forEach((r) => n.delete(r)); return n; });
    }, 900);
  }, []);

  const toggleGroup = useCallback((gid: string) => {
    if (disabled) return;
    if (unavailable.has(gid)) return;   // grupo indisponível p/ este sistema
    if (!isAvailable(gid, selSet)) { triggerShake(gid); return; }
    const next = new Set(selSet);
    if (next.has(gid)) {
      const lockedBy = Object.keys(GROUPS).filter((other) =>
        next.has(other) && (GROUPS[gid].attractedBy ?? []).includes(other)
      );
      if (lockedBy.length > 0) {
        setShakeIds((p) => { const n = new Set(p); n.add(gid); return n; });
        setPulseIds((p) => { const n = new Set(p); lockedBy.forEach((l) => n.add(l)); return n; });
        clearTimeout(shakeTimers.current[gid]);
        shakeTimers.current[gid] = setTimeout(() => {
          setShakeIds((p) => { const n = new Set(p); n.delete(gid); return n; });
          setPulseIds((p) => { const n = new Set(p); lockedBy.forEach((l) => n.delete(l)); return n; });
        }, 900);
        return;
      }
      next.delete(gid);
      for (const other of Object.keys(GROUPS)) {
        if (GROUPS[other].requires.includes(gid)) next.delete(other);
      }
    } else {
      next.add(gid);
      let changed = true;
      while (changed) {
        changed = false;
        for (const other of Object.keys(GROUPS)) {
          const att = GROUPS[other].attractedBy ?? [];
          if (att.some((a) => next.has(a)) && !next.has(other)) { next.add(other); changed = true; }
        }
      }
    }
    setSelected(Array.from(next));
  }, [disabled, selSet, setSelected, triggerShake, unavailable]);

  const selecionaveis = Object.keys(GROUPS).filter((g) => !unavailable.has(g));
  const allSelected = selecionaveis.length > 0 && selecionaveis.every((g) => selSet.has(g));
  const selectAll   = () => !disabled && setSelected(allSelected ? [] : selecionaveis);

  return (
    <div style={{ width: "100%", opacity: disabled ? 0.6 : 1, transition: "opacity .3s" }}>
      {/* Header */}
      <div style={{
        background: "linear-gradient(90deg,#0b0914,#15122a 40%,#0b0914)",
        border: `1px solid ${C.line}`, borderBottom: "none",
        borderRadius: "14px 14px 0 0",
        padding: "14px 18px",
        display: "flex", alignItems: "center", justifyContent: "space-between",
      }}>
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <div style={{
            width: 28, height: 28, borderRadius: 8,
            background: C.grad, display: "grid", placeItems: "center",
            boxShadow: "0 0 18px rgba(139,92,246,.55)",
          }}>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
              <ellipse cx="12" cy="5" rx="8" ry="3" />
              <path d="M4 5v6c0 1.66 3.58 3 8 3s8-1.34 8-3V5" />
              <path d="M4 11v6c0 1.66 3.58 3 8 3s8-1.34 8-3v-6" />
            </svg>
          </div>
          <div>
            <div style={{ fontSize: 17, fontWeight: 700, letterSpacing: 0.3 }}>Extrair Tabelas</div>
            <div style={{ fontSize: 11.5, color: "#8b86ad", marginTop: 1 }}>
              Selecione o que será entregue na migração final
            </div>
          </div>
        </div>
        <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
          <span style={{
            fontFamily: "JetBrains Mono, monospace", fontSize: 11,
            color: "#cfcae8", background: "#0b0914", border: `1px solid ${C.line}`,
            padding: "5px 10px", borderRadius: 999,
          }}>
            {tables.size} tabelas · {effective.size} grupos
          </span>
          <button onClick={selectAll} disabled={disabled} style={{
            fontSize: 11, fontWeight: 600, letterSpacing: 0.6, textTransform: "uppercase",
            color: "#cfcae8", background: "#0b0914",
            border: `1px solid ${C.line2}`, padding: "6px 12px", borderRadius: 8,
            cursor: disabled ? "not-allowed" : "pointer",
          }}>
            {allSelected ? "Limpar" : "Selecionar tudo"}
          </button>
        </div>
      </div>

      {/* grid auto-responsivo: encolhe de 4→2→1 col conforme o espaço */}
      <div style={{
        background: "#0b0914",
        border: `1px solid ${C.line}`,
        borderRadius: "0 0 14px 14px",
        padding: 14,
        display: "grid",
        gridTemplateColumns: isMobile ? "1fr 1fr" : "repeat(4, 1fr)",
        gap: 12,
      }}>
        {COLUMNS.map((col, ci) => (
          <ColumnCard key={ci} title={col.title} note={col.note}>
            {col.blocks.map((blk, bi) => {
              if (blk.kind === "group") {
                return (
                  <GroupBlock key={bi} blk={blk} selSet={selSet}
                    shakeIds={shakeIds} pulseIds={pulseIds} toggleGroup={toggleGroup} unavailable={unavailable} />
                );
              }
              if (blk.kind === "derived") {
                const g       = GROUPS[blk.fromGroup];
                const checked = selSet.has(blk.fromGroup);
                return (
                  <div key={bi} style={{ display: "flex", flexDirection: "column", gap: 2 }}>
                    {blk.items.map((t) => (
                      <TableRow key={t}
                        name={t.replace(/_/g, " ")}
                        checked={checked} disabled={false} derived
                        color={g.color}
                        onClick={() => toggleGroup(blk.fromGroup)}
                      />
                    ))}
                  </div>
                );
              }
              return null;
            })}
          </ColumnCard>
        ))}
      </div>
    </div>
  );
}

/* LogPanel removido da tela do cliente — os logs agora ficam no portal admin (/admin).
   O estado `logs` continua sendo coletado internamente para derivar o status/progresso. */

/* ═══════════════════════════════════════════════════════════════
   FIELD WRAPPER
════════════════════════════════════════════════════════════════ */
function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
      <span style={{ fontSize: 11.5, color: "#cfcae8", fontWeight: 600, letterSpacing: 0.2 }}>{label}</span>
      {children}
    </label>
  );
}

/* Badge (logo-like) de um sistema: imagem se `logo` existir, senão quadradinho colorido
   com a sigla, tingido pela cor do grupo (tipo de banco). */
function SistemaBadge({ s, size = 22 }: { s: Sistema; size?: number }) {
  const cor = GRUPO_INFO[s.grupo]?.cor ?? C.indigo;
  // Tenta a logo real (campo `logo` explícito OU convenção /logos/<value>.png).
  // Se o arquivo não existir (onError) ou não houver logo, cai no badge da sigla.
  const src = s.logo ?? `/logos/${s.value}.png`;
  const [erro, setErro] = useState(false);

  if (!erro) {
    return (
      <img src={src} alt={s.label} width={size} height={size} onError={() => setErro(true)}
        style={{ borderRadius: 6, objectFit: "contain", flex: "0 0 auto",
          background: "#fff", padding: 1 }} />
    );
  }
  return (
    <span style={{
      width: size, height: size, borderRadius: 6, flex: "0 0 auto",
      display: "inline-flex", alignItems: "center", justifyContent: "center",
      fontSize: size * 0.42, fontWeight: 800, color: "#fff", letterSpacing: 0.3,
      background: cor, boxShadow: `0 0 0 1px ${cor}66, inset 0 -${size * 0.28}px ${size * 0.36}px rgba(0,0,0,.22)`,
    }}>{s.sigla}</span>
  );
}

/* Combobox custom (parece o <select>, mas cada linha tem badge/logo + grupo por banco). */
function SistemaSelect({ value, onChange, disabled }:
  { value: string; onChange: (v: string) => void; disabled?: boolean }) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  const sel = SISTEMAS.find((s) => s.value === value) ?? SISTEMAS[0];

  useEffect(() => {
    if (!open) return;
    const onDoc = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    const onKey = (e: KeyboardEvent) => { if (e.key === "Escape") setOpen(false); };
    document.addEventListener("mousedown", onDoc);
    document.addEventListener("keydown", onKey);
    return () => { document.removeEventListener("mousedown", onDoc); document.removeEventListener("keydown", onKey); };
  }, [open]);

  return (
    <div ref={ref} style={{ position: "relative" }}>
      <button type="button" disabled={disabled} onClick={() => setOpen((o) => !o)}
        style={{ ...inputStyle, display: "flex", alignItems: "center", gap: 10,
          cursor: disabled ? "not-allowed" : "pointer", opacity: disabled ? 0.6 : 1, textAlign: "left" }}>
        <SistemaBadge key={sel.value} s={sel} />
        <span style={{ flex: 1, minWidth: 0, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{sel.label}</span>
        <span style={{ color: C.textMute, fontSize: 11, flex: "0 0 auto" }}>{sel.arquivo}</span>
        <span style={{ color: C.textDim, flex: "0 0 auto", transform: open ? "rotate(180deg)" : "none", transition: "transform .15s" }}>▾</span>
      </button>
      {open && (
        <div style={{ position: "absolute", zIndex: 50, top: "calc(100% + 6px)", left: 0, right: 0,
          background: C.card2, border: `1px solid ${C.line2}`, borderRadius: 12,
          boxShadow: "0 18px 50px rgba(0,0,0,.55)", maxHeight: 360, overflowY: "auto", padding: 6 }}>
          {SISTEMAS_GRUPOS.map((g) => {
            const itens = SISTEMAS.filter((s) => s.grupo === g.key)
              .sort((a, b) => a.label.localeCompare(b.label, "pt-BR"));
            if (itens.length === 0) return null;
            return (
              <div key={g.key}>
                <div style={{ display: "flex", alignItems: "center", gap: 6, padding: "8px 8px 4px",
                  fontSize: 10.5, fontWeight: 700, letterSpacing: 0.5, color: C.textDim, textTransform: "uppercase" }}>
                  <span style={{ fontSize: 13 }}>{g.emoji}</span><span>{g.titulo}</span>
                  <span style={{ flex: 1, height: 1, background: C.line, marginLeft: 6 }} />
                </div>
                {itens.map((s) => {
                  const active = s.value === value;
                  return (
                    <button key={s.value} type="button" onClick={() => { onChange(s.value); setOpen(false); }}
                      style={{ width: "100%", display: "flex", alignItems: "center", gap: 10, padding: "8px",
                        borderRadius: 8, background: active ? "rgba(99,102,241,.18)" : "transparent",
                        border: active ? `1px solid ${C.indigo}` : "1px solid transparent",
                        color: C.text, cursor: "pointer", textAlign: "left", fontFamily: "inherit", fontSize: 13 }}
                      onMouseEnter={(e) => { if (!active) (e.currentTarget as HTMLButtonElement).style.background = C.card; }}
                      onMouseLeave={(e) => { if (!active) (e.currentTarget as HTMLButtonElement).style.background = "transparent"; }}>
                      <SistemaBadge s={s} />
                      <span style={{ flex: 1, minWidth: 0, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{s.label}</span>
                      <span style={{ color: C.textMute, fontSize: 11, flex: "0 0 auto" }}>{s.arquivo}</span>
                      {active && <span style={{ color: C.indigo, flex: "0 0 auto" }}>✓</span>}
                    </button>
                  );
                })}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

/* ═══════════════════════════════════════════════════════════════
   PAGE
════════════════════════════════════════════════════════════════ */
export default function Home() {
  /* — form state — */
  // Nota: a versão do Firebird não é mais escolhida na UI.
  // O GerenciadorFirebird (worker) detecta o ODS do .FDB e troca para
  // a versão correta automaticamente (2.5 / 4.0 / 5.0).
  const [sistema,  setSistema]  = useState("syspdv");
  const [file,     setFile]     = useState<File | null>(null);
  const [fileLdf,  setFileLdf]  = useState<File | null>(null);   // .LDF do SQL Server (par do .MDF)
  const [dragging, setDragging] = useState(false);
  const [estados,  setEstados]  = useState<Estado[]>(ESTADOS_DEFAULT);
  const [cidades,  setCidades]  = useState<Cidade[]>([]);
  const [uf,       setUf]       = useState("");
  const [cidade,   setCidade]   = useState("");
  const [regime,   setRegime]   = useState("SIMPLES");
  const [cnpjDestino, setCnpjDestino] = useState("");
  const [gerarLcWeb, setGerarLcWeb] = useState(false);

  /* — seleção de tabelas — */
  const [selected, setSelected] = useState<string[]>([]);
  const { tables: selectedTables } = useMemo(() => resolve(selected), [selected]);

  /* — grupos indisponíveis para o sistema atual (ex: GESTORES sem PAGAR) — */
  const gruposIndisponiveis = useMemo(
    () => new Set(SISTEMA_GRUPOS_INDISPONIVEIS[sistema] ?? []),
    [sistema]
  );
  // Ao trocar de sistema, remove da seleção qualquer grupo indisponível
  useEffect(() => {
    if (gruposIndisponiveis.size === 0) return;
    setSelected((prev) => prev.filter((g) => !gruposIndisponiveis.has(g)));
  }, [gruposIndisponiveis]);

  /* — worker — */
  const [workerOnline,   setWorkerOnline]   = useState(false);
  const [checkingWorker, setCheckingWorker] = useState(true);

  /* — job — */
  const [jobId,       setJobId]       = useState<string | null>(null);
  const [status,      setStatus]      = useState<JobStatus>("idle");
  const [progresso,   setProgresso]   = useState(0);
  const [total,       setTotal]       = useState(15);
  const [logs,        setLogs]        = useState<string[]>([]);
  const [downloadUrl, setDownloadUrl] = useState<string | null>(null);
  const [submittedLcWeb, setSubmittedLcWeb] = useState(false); // gerarLcWeb no momento do envio (rege o rótulo/nome do download)
  const [erroValidacao, setErroValidacao] = useState<string | null>(null);
  const [fila, setFila] = useState<{ posicao: number; eta: number; rodando: number; aguardando: number } | null>(null);

  /* — upload + modal de status — */
  const [uploadPct,  setUploadPct]  = useState(0);     // 0-100 byte a byte
  const [uploadInfo, setUploadInfo] = useState("");    // "Parte 3 de 60 · 150 / 3000 MB"
  const [modalMin,   setModalMin]   = useState(false); // modal minimizado (vira pílula flutuante)
  const [cancelando, setCancelando] = useState(false); // cancelamento pedido, aguardando parar

  /* — cronômetro — */
  const [duracao,       setDuracao]       = useState(0);   // segundos decorridos
  const [duracaoFinal,  setDuracaoFinal]  = useState<number | null>(null); // congela no fim
  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);

  const pollingRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const inputRef   = useRef<HTMLInputElement>(null);
  const uploadCtrlRef = useRef<AbortController | null>(null);  // p/ abortar o envio (cancelar no upload)
  const canceladoRef  = useRef(false);                          // marca cancelamento manual (não tratar como erro)

  /* — worker wake-up URL (ping inicial); chamadas leves seguem no proxy /api/* — */
  const [workerBase, setWorkerBase] = useState(
    process.env.NEXT_PUBLIC_WORKER_URL || "http://localhost:8080",
  );
  useEffect(() => {
    if (!process.env.NEXT_PUBLIC_WORKER_URL) {
      setWorkerBase(`http://${window.location.hostname}:8080`);
    }
  }, []);

  /* — detecção mobile/tablet (< 1100 px) — */
  const [isMobile, setIsMobile] = useState(false);
  useEffect(() => {
    const update = () => setIsMobile(window.innerWidth < 1100);
    update();
    window.addEventListener("resize", update);
    return () => window.removeEventListener("resize", update);
  }, []);

  /* — verifica worker a cada 5s — */
  useEffect(() => {
    const check = async () => {
      try {
        const r = await fetch("/api/estados");
        if (r.ok) {
          const data = await r.json();
          if (data?.length > 0) setEstados(data);
          setWorkerOnline(true);
        } else { setWorkerOnline(false); setEstados(ESTADOS_DEFAULT); }
      } catch { setWorkerOnline(false); setEstados(ESTADOS_DEFAULT); }
      finally  { setCheckingWorker(false); }
    };
    check();
    const t = setInterval(check, 5000);
    return () => clearInterval(t);
  }, []);

  /* — carrega cidades — */
  useEffect(() => {
    if (!uf) return;
    fetch(`/api/cidades?uf=${uf}`)
      .then(async (r) => { if (!r.ok) throw new Error(); return r.json(); })
      .then((data: Cidade[]) => {
        setCidades(Array.isArray(data) ? data.sort((a, b) => a.nome.localeCompare(b.nome)) : []);
        setCidade("");
      })
      .catch(() => { setCidades([]); setCidade(""); });
  }, [uf, workerOnline]);

  /* — polling — */
  useEffect(() => {
    if (!jobId || status === "CONCLUIDO" || status === "ERRO" || status === "CANCELADO") {
      if (pollingRef.current) clearInterval(pollingRef.current);
      return;
    }
    pollingRef.current = setInterval(async () => {
      try {
        const res  = await fetch(`/api/status/${jobId}`);
        if (res.status === 404) {
          setStatus("ERRO");
          setLogs((l) => [...l, "[Worker] Job não encontrado — o container reiniciou. Tente novamente."]);
          return;
        }
        const data = await res.json();
        if (data.status)  setStatus(data.status);
        setCancelando(!!data.cancelando);
        setProgresso(data.progresso ?? 0);
        setTotal(data.total ?? 15);
        setFila({
          posicao:    data.posicaoFila ?? -1,
          eta:        data.etaSegundos ?? 0,
          rodando:    data.rodando ?? 0,
          aguardando: data.aguardando ?? 0,
        });
        if (data.logs?.length > 0) setLogs(data.logs);
        if (data.status === "CONCLUIDO") setDownloadUrl(urlPesada(`/api/download/${jobId}`));
      } catch { /* worker inicializando */ }
    }, 2000);
    return () => { if (pollingRef.current) clearInterval(pollingRef.current); };
  }, [jobId, status]);

  /* — cronômetro: inicia ao PROCESSANDO, congela ao CONCLUIDO/ERRO — */
  useEffect(() => {
    if (status === "PROCESSANDO" || status === "PENDENTE") {
      if (timerRef.current) return; // já rodando
      setDuracao(0);
      setDuracaoFinal(null);
      timerRef.current = setInterval(() => setDuracao((s) => s + 1), 1000);
    } else if (status === "CONCLUIDO" || status === "ERRO" || status === "CANCELADO") {
      if (timerRef.current) {
        clearInterval(timerRef.current);
        timerRef.current = null;
        setDuracaoFinal((prev) => prev ?? duracao); // congela o valor atual
      }
    } else {
      // idle — reseta
      if (timerRef.current) { clearInterval(timerRef.current); timerRef.current = null; }
      setDuracao(0);
      setDuracaoFinal(null);
    }
  }, [status]); // eslint-disable-line react-hooks/exhaustive-deps

  /* — seleção de arquivo(s): SQL Server aceita o par .MDF + .LDF — */
  const aplicarArquivos = (files: FileList | File[]) => {
    const arr = Array.from(files);
    if (arr.length === 0) return;
    if (SISTEMAS_SQLSERVER.has(sistema)) {
      const ldf  = arr.find((f) => f.name.toLowerCase().endsWith(".ldf")) || null;
      const main = arr.find((f) => !f.name.toLowerCase().endsWith(".ldf")) || null; // .mdf ou .bak
      if (main) setFile(main);
      if (ldf)  setFileLdf(ldf);
    } else {
      setFile(arr[0]);
    }
  };

  /* — drag & drop — */
  const onDragOver  = useCallback((e: React.DragEvent) => { e.preventDefault(); setDragging(true); }, []);
  const onDragLeave = useCallback(() => setDragging(false), []);
  const onDrop = (e: React.DragEvent) => {
    e.preventDefault(); setDragging(false);
    if (e.dataTransfer.files?.length) aplicarArquivos(e.dataTransfer.files);
  };

  /* — iniciar migração — */
  const isRunning = status === "PROCESSANDO" || status === "PENDENTE" || status === "FILA";

  const handleIniciar = async () => {
    setErroValidacao(null);
    if (!file)   { setErroValidacao("Selecione o arquivo .FDB/.FBK primeiro."); return; }
    if (!uf)     { setErroValidacao("Selecione o Estado (UF) da empresa."); return; }
    if (!cidade) { setErroValidacao("Selecione a Cidade da empresa."); return; }
    if (selectedTables.size === 0) { setErroValidacao("Selecione ao menos uma tabela/grupo para migrar."); return; }

    setLogs([]); setProgresso(0); setDownloadUrl(null);
    setStatus("PENDENTE"); setJobId(null);
    setSubmittedLcWeb(gerarLcWeb);
    setUploadPct(0); setUploadInfo("Acordando o servidor…"); setModalMin(false);
    canceladoRef.current = false; setCancelando(false);

    const fileMB = (file.size / 1024 / 1024).toFixed(1);
    const totalMB = (file.size / 1024 / 1024).toFixed(0);
    setLogs([`[Portal] Acordando o servidor...`]);

    try {
      await fetch(`${workerBase}/health`, { signal: AbortSignal.timeout(10000) });
    } catch { /* ignora */ }

    const controller = new AbortController();
    uploadCtrlRef.current = controller;
    // Teto do upload INTEIRO (o de cada parte é o TEMPO_MAX_PARTE_MS da lib). Eram 10 min,
    // que já não davam para um .LDF de 2,5 GB (RM Sistemas) nem na melhor banda medida —
    // e com retentativa de parte passam mais fácil ainda. 2 h só evita a aba presa.
    const timeoutId  = setTimeout(() => controller.abort(), 7_200_000);

    const CHUNK_SIZE = CHUNK_BANCO;
    // Com .LDF (SQL Server) usamos sempre o fluxo chunk+finalize (suporta o auxiliar).
    // O limiar era 80 MB: o POST único de /api/processar tem de subir o arquivo
    // inteiro E o worker parsear o multipart dentro dos 100 s que a Cloudflare dá
    // à origem. Medido em 11/09/2026 com o CLIPP.FDB (70,5 MB): POST único levou
    // 133,4 s e voltou HTTP 524; fatiado em 2 partes levou 24,1 s e voltou 200.
    // Mesma decisão de lib/migracaoApi.ts (LIMIAR_CHUNK) — mudar nos dois.
    const useChunks  = file.size > 20 * 1024 * 1024 || !!fileLdf;

    // extras de payload
    const extras = {
      cnpjDestino:       cnpjDestino.replace(/\D/g, ""),
      gruposSelecionados: selected,
      tabelas:           Array.from(selectedTables),
      gerarLcWeb,
    };

    try {
      let data: Record<string, unknown>;

      if (useChunks) {
        const jobUuid     = safeUuid();
        const totalChunks = Math.ceil(file.size / CHUNK_SIZE);

        // SQL Server: envia primeiro o .LDF como auxiliar, EM PARTES de 50 MB (igual ao .MDF).
        // Enviar o .LDF inteiro numa requisição estoura o arrayBuffer() do proxy Next quando
        // o log tem vários GB (ex.: RM Sistemas, 2,5 GB). Em partes, nenhuma requisição
        // bufferiza mais que um chunk.
        if (fileLdf) {
          const ldfMB     = (fileLdf.size / 1048576).toFixed(0);
          const ldfChunks = Math.ceil(fileLdf.size / CHUNK_SIZE);
          setLogs((l) => [...l, `[Portal] Enviando log .LDF (${ldfMB} MB) em ${ldfChunks} parte(s)...`]);
          setUploadInfo(`Enviando .LDF (0 / ${ldfMB} MB)…`);
          for (let i = 0; i < ldfChunks; i++) {
            const start = i * CHUNK_SIZE;
            const end   = Math.min(start + CHUNK_SIZE, fileLdf.size);
            const part  = fileLdf.slice(start, end);
            await enviarParte({
              url: urlPesada(`/api/chunk-aux/${jobUuid}/${encodeURIComponent(fileLdf.name)}/${i}`),
              parte: part,
              rotulo: `O .LDF (parte ${i + 1} de ${ldfChunks})`,
              onProgress: (loaded) => {
                const enviado = start + loaded;
                setUploadPct(Math.round((enviado / fileLdf.size) * 100));
                setUploadInfo(`.LDF ${(enviado / 1048576).toFixed(0)} / ${ldfMB} MB · parte ${i + 1} de ${ldfChunks}`);
              },
              onLog: (m) => setLogs((l) => [...l, m]),
              signal: controller.signal,
            });
          }
        }

        setLogs((l) => [...l, `[Portal] Enviando ${file.name} (${fileMB} MB) em ${totalChunks} parte(s)...`]);
        setUploadInfo(`0 / ${totalMB} MB · parte 1 de ${totalChunks}`);

        for (let i = 0; i < totalChunks; i++) {
          const start   = i * CHUNK_SIZE;
          const end     = Math.min(start + CHUNK_SIZE, file.size);
          const chunk   = file.slice(start, end);
          const chunkMB = ((end - start) / 1024 / 1024).toFixed(0);
          setLogs((l) => [
            ...l.filter((x) => !x.startsWith("[Portal] Enviando parte")),
            `[Portal] Enviando parte ${i + 1}/${totalChunks} (${chunkMB} MB)...`,
          ]);
          await enviarParte({
            url: urlPesada(`/api/chunk/${jobUuid}/${i}`),
            parte: chunk,
            rotulo: `A parte ${i + 1} de ${totalChunks}`,
            onProgress: (loaded) => {
              const enviado = start + loaded;                    // bytes acumulados
              setUploadPct(Math.round((enviado / file.size) * 100));
              setUploadInfo(`${(enviado / 1048576).toFixed(0)} / ${totalMB} MB · parte ${i + 1} de ${totalChunks}`);
            },
            onLog: (m) => setLogs((l) => [...l, m]),
            signal: controller.signal,
          });
          setUploadPct(Math.round((end / file.size) * 100));
        }

        setUploadPct(100);
        setUploadInfo("Montando o arquivo no servidor…");
        setLogs((l) => [...l, "[Portal] Finalizando e iniciando migração..."]);
        const finRes = await fetch(`/api/finalize/${jobUuid}`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ sistema, uf, cidade, regime, filename: file.name, ...extras }),
          signal: controller.signal,
        });
        data = await finRes.json();
      } else {
        setLogs([`[Portal] Enviando arquivo ${file.name} (${fileMB} MB)... aguarde`]);
        setUploadInfo(`0 / ${totalMB} MB`);
        const formData = new FormData();
        formData.append("sistema",  sistema);
        formData.append("uf",       uf);
        formData.append("cidade",   cidade);
        formData.append("regime",   regime);
        formData.append("arquivo",  file, file.name);
        if (extras.cnpjDestino)
          formData.append("cnpjDestino", extras.cnpjDestino);
        if (extras.tabelas.length > 0)
          formData.append("tabelas", extras.tabelas.join(","));
        if (extras.gruposSelecionados.length > 0)
          formData.append("gruposSelecionados", extras.gruposSelecionados.join(","));
        formData.append("gerarLcWeb", extras.gerarLcWeb ? "true" : "false");

        const res = await xhrUpload(
          urlPesada(`/api/processar`), formData,
          (loaded, total) => {
            setUploadPct(Math.round((loaded / total) * 100));
            setUploadInfo(`${(loaded / 1048576).toFixed(0)} / ${totalMB} MB`);
            if (loaded >= total) setUploadInfo("Processando o arquivo no servidor…");
          },
          controller.signal,            // FormData: browser define o Content-Type com boundary
        );
        if (!res.ok) throw new Error(`Envio falhou: HTTP ${res.status}`);
        data = JSON.parse(res.text || "{}");
      }

      clearTimeout(timeoutId);

      if (data.jobId) {
        setJobId(data.jobId as string);
        setStatus("FILA");   // entra na fila; o polling atualiza para PROCESSANDO na vez
        setLogs((l) => [...l, `[Portal] Arquivo recebido — job ${(data.jobId as string).slice(0, 8)} na fila`]);
      } else {
        setStatus("ERRO");
        setLogs((l) => [...l, "Erro: " + (data.erro ?? data.error ?? "resposta inválida do worker")]);
      }
    } catch (err: unknown) {
      clearTimeout(timeoutId);
      if (canceladoRef.current) return;   // cancelamento manual no upload — não tratar como erro
      setStatus("ERRO");
      const e = err as { name?: string };
      if (e?.name === "AbortError") {
        setLogs((l) => [...l,
          "⚠ Timeout: o arquivo demorou mais de 10 min para ser enviado.",
          "Verifique sua conexão e tente novamente.",
        ]);
      } else {
        setLogs((l) => [...l,
          "Não foi possível conectar ao Worker Java.",
          "Verifique se o worker está rodando na porta 8080.",
          String(err),
        ]);
      }
    }
  };

  /* — cancelar migração (upload / fila / rodando) — */
  const handleCancelar = async () => {
    if (cancelando) return;
    if (!window.confirm("Cancelar a migração atual? Essa ação não pode ser desfeita.")) return;
    canceladoRef.current = true;
    // Fase de upload (ainda sem jobId): aborta o envio em andamento
    if (status === "PENDENTE" && !jobId) {
      try { uploadCtrlRef.current?.abort(); } catch { /* ok */ }
      setStatus("CANCELADO");
      setLogs((l) => [...l, "[Portal] Envio cancelado pelo usuário."]);
      return;
    }
    // Fila/rodando: pede cancelamento ao worker
    if (jobId) {
      setCancelando(true);
      setLogs((l) => [...l, "[Portal] Cancelamento solicitado..."]);
      try {
        const r = await fetch(`/api/cancel/${jobId}`, { method: "POST" });
        const d = await r.json().catch(() => ({}));
        if (d?.mensagem) setLogs((l) => [...l, "[Portal] " + d.mensagem]);
      } catch {
        setLogs((l) => [...l, "[Portal] Falha ao contatar o worker para cancelar."]);
      }
    }
  };

  const pct = total > 0 ? Math.round((progresso / total) * 100) : 0;

  /* — formata segundos em MM:SS — */
  const fmtDuracao = (s: number) => {
    const m = Math.floor(s / 60).toString().padStart(2, "0");
    const sec = (s % 60).toString().padStart(2, "0");
    return `${m}:${sec}`;
  };

  /* — duração a exibir (correndo ou congelada) — */
  const duracaoExibida = duracaoFinal !== null ? duracaoFinal : duracao;

  /* — nome/rótulo do download: LC WEB gera .rar (nome vem do Content-Disposition do
     servidor); sem LC WEB mantém o nome fixo de sempre — download="" deixa o navegador
     usar o nome sugerido pelo servidor em vez de forçar a extensão errada. — */
  const downloadAttr  = submittedLcWeb ? "" : "TabelasParaImportacao.sql";
  const downloadLabel = submittedLcWeb ? "Baixar (.rar LC WEB)" : "Baixar TabelasParaImportacao.sql";

  const resetForm = () => {
    setStatus("idle"); setJobId(null); setLogs([]);
    setProgresso(0); setDownloadUrl(null); setErroValidacao(null);
    setSubmittedLcWeb(false);
    setFile(null); setFileLdf(null); setSelected([]); setFila(null);
    setDuracao(0); setDuracaoFinal(null);
    setUploadPct(0); setUploadInfo(""); setModalMin(false);
    setCancelando(false); canceladoRef.current = false; uploadCtrlRef.current = null;
    if (timerRef.current) { clearInterval(timerRef.current); timerRef.current = null; }
  };

  /* ─── CNPJ mask ─────────────────────────────────────────── */
  const handleCnpj = (v: string) => {
    let d = v.replace(/\D/g, "").slice(0, 14);
    d = d
      .replace(/^(\d{2})(\d)/, "$1.$2")
      .replace(/^(\d{2})\.(\d{3})(\d)/, "$1.$2.$3")
      .replace(/\.(\d{3})(\d)/, ".$1/$2")
      .replace(/(\d{4})(\d)/, "$1-$2");
    setCnpjDestino(d);
  };

  /* ─── Modal de status (upload → fila → processando → fim) ───── */
  const modalAtivo = status !== "idle";
  const etapaAtual = (() => {
    for (let i = logs.length - 1; i >= 0; i--) {
      const l = (logs[i] || "").trim();
      if (l && !l.startsWith("[Portal]")) return l;
    }
    return "Preparando…";
  })();
  const errosLog = logs.slice(-6);

  const ovStyle: React.CSSProperties = {
    position: "fixed", inset: 0, zIndex: 60, padding: 16,
    background: "rgba(4,3,10,.72)", backdropFilter: "blur(6px)",
    display: "grid", placeItems: "center",
  };
  const cardModalStyle: React.CSSProperties = {
    position: "relative", width: "min(440px, 92vw)",
    background: `linear-gradient(180deg, ${C.card}, ${C.bg1})`,
    border: `1px solid ${C.line2}`, borderRadius: 18,
    padding: "26px 24px 22px", boxShadow: "0 30px 80px rgba(0,0,0,.6)",
  };
  const btnPrimary = (bg: string): React.CSSProperties => ({
    background: bg, border: "none", borderRadius: 10, padding: "12px 16px",
    color: "#fff", fontWeight: 700, fontSize: 14, cursor: "pointer",
    display: "flex", alignItems: "center", justifyContent: "center", gap: 8, textDecoration: "none",
  });
  const btnGhost: React.CSSProperties = {
    background: "transparent", border: `1px solid ${C.line2}`, borderRadius: 10,
    padding: "11px 16px", color: "#cfcae8", fontWeight: 600, fontSize: 13, cursor: "pointer",
  };

  const pill =
    cancelando && status !== "CANCELADO" ? { txt: "Cancelando…", cor: C.amber, girando: true } :
    status === "PENDENTE"    ? { txt: `Enviando ${uploadPct}%`, cor: C.indigo, girando: true } :
    status === "FILA"        ? { txt: fila && fila.posicao >= 0 ? `Na fila · #${fila.posicao + 1}` : "Na fila", cor: C.cyan, girando: true } :
    status === "PROCESSANDO" ? { txt: `Migrando ${pct}%`, cor: C.violet, girando: true } :
    status === "CONCLUIDO"   ? { txt: "Concluído ✓", cor: C.green, girando: false } :
    status === "CANCELADO"   ? { txt: "Cancelada", cor: C.textMute, girando: false } :
                               { txt: "Erro na migração", cor: C.red, girando: false };

  const statusModal = !modalAtivo ? null : modalMin ? (
    <button onClick={() => setModalMin(false)} style={{
      position: "fixed", right: 18, bottom: 18, zIndex: 60,
      display: "flex", alignItems: "center", gap: 10,
      background: C.card, border: `1px solid ${pill.cor}66`, borderRadius: 999,
      padding: "10px 16px", cursor: "pointer", boxShadow: "0 10px 30px rgba(0,0,0,.5)",
    }}>
      {pill.girando
        ? <span className="lc-spin" style={{ width: 14, height: 14, borderRadius: "50%", border: `2px solid ${pill.cor}`, borderTopColor: "transparent", display: "inline-block" }} />
        : <span style={{ width: 9, height: 9, borderRadius: "50%", background: pill.cor, boxShadow: `0 0 8px ${pill.cor}` }} />}
      <span style={{ fontSize: 12.5, fontWeight: 700, color: C.text }}>{pill.txt}</span>
      <span style={{ fontSize: 11, color: C.textMute }}>abrir</span>
    </button>
  ) : (
    <div className="lc-overlay-in" onClick={() => { if (status === "CONCLUIDO" || status === "ERRO" || status === "CANCELADO") setModalMin(true); }} style={ovStyle}>
      <div className="lc-modal-in" onClick={(e) => e.stopPropagation()} style={cardModalStyle}>
        {/* minimizar */}
        <button onClick={() => setModalMin(true)} title="Minimizar" style={{
          position: "absolute", top: 12, right: 12, background: "transparent", border: "none",
          color: C.textMute, cursor: "pointer", display: "flex", alignItems: "center", gap: 4, fontSize: 11, padding: 6,
        }}>
          Minimizar
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round"><path d="M6 9l6 6 6-6" /></svg>
        </button>

        <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 14, textAlign: "center" }}>
          {/* ENVIANDO */}
          {status === "PENDENTE" && (<>
            <Ring pct={uploadPct} cor={C.indigo}>
              <div style={{ fontSize: 23, fontWeight: 800, lineHeight: 1, color: C.text }}>{uploadPct}%</div>
            </Ring>
            <div>
              <div style={{ fontSize: 17, fontWeight: 800 }}>{uploadPct >= 100 ? "Finalizando envio…" : "Enviando seu arquivo…"}</div>
              <div style={{ fontSize: 12.5, color: C.textDim, marginTop: 4, wordBreak: "break-all" }}>{file?.name}</div>
            </div>
            <div style={{ fontSize: 12, color: C.cyan, fontFamily: "JetBrains Mono, monospace" }}>{uploadInfo}</div>
            <div style={{ fontSize: 11.5, color: C.textMute, lineHeight: 1.5 }}>Mantenha esta janela aberta. Arquivos grandes podem levar alguns minutos.</div>
          </>)}

          {/* FILA */}
          {status === "FILA" && (<>
            <Ring pct={0} cor={C.cyan} indeterminado>
              <svg width="34" height="34" viewBox="0 0 24 24" fill="none" stroke={C.cyan} strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
            </Ring>
            <div style={{ fontSize: 17, fontWeight: 800 }}>Na fila de processamento</div>
            {fila && fila.posicao >= 0 ? (
              <div style={{ fontSize: 13, color: C.textDim, lineHeight: 1.7 }}>
                Posição <b style={{ color: C.cyan, fontSize: 20 }}>{fila.posicao + 1}</b> de {fila.aguardando} na fila
                {fila.eta > 0 && <div>estimativa <b style={{ color: C.cyan }}>~{Math.max(1, Math.round(fila.eta / 60))} min</b> para começar</div>}
              </div>
            ) : <div style={{ fontSize: 13, color: C.textDim }}>Aguardando uma vaga livre…</div>}
            <div style={{ fontSize: 11, color: C.textMute }}>{fila ? `${fila.rodando} em andamento · ${fila.aguardando} aguardando` : ""}</div>
            <div style={{ fontSize: 11.5, color: C.textMute, lineHeight: 1.5 }}>Começa automaticamente quando liberar uma vaga. Pode minimizar — o andamento continua aqui.</div>
          </>)}

          {/* PROCESSANDO */}
          {status === "PROCESSANDO" && (<>
            <Ring pct={pct} cor={C.violet}>
              <div style={{ fontSize: 23, fontWeight: 800, lineHeight: 1, color: C.text }}>{pct}%</div>
            </Ring>
            <div style={{ fontSize: 17, fontWeight: 800 }}>Migrando seus dados…</div>
            <div style={{ fontSize: 12.5, color: C.textDim, maxWidth: 340, lineHeight: 1.45, minHeight: 34 }}>{etapaAtual}</div>
            <div style={{ fontSize: 12, color: C.violet, fontFamily: "JetBrains Mono, monospace" }}>Etapa {progresso}/{total} · Duração {fmtDuracao(duracaoExibida)}</div>
            <div style={{ fontSize: 11.5, color: C.textMute }}>O download abre automaticamente ao terminar.</div>
          </>)}

          {/* CONCLUIDO */}
          {status === "CONCLUIDO" && (<>
            <div style={{ width: 84, height: 84, borderRadius: "50%", background: "rgba(34,197,94,.14)", display: "grid", placeItems: "center", boxShadow: "0 0 30px rgba(34,197,94,.35)" }}>
              <svg width="44" height="44" viewBox="0 0 24 24" fill="none" stroke={C.green} strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round"><path d="M20 6 9 17l-5-5" /></svg>
            </div>
            <div style={{ fontSize: 19, fontWeight: 800 }}>Migração concluída!</div>
            <div style={{ fontSize: 12.5, color: C.textDim }}>Tempo total: {fmtDuracao(duracaoExibida)}</div>
            <div style={{ display: "flex", flexDirection: "column", gap: 10, width: "100%", marginTop: 6 }}>
              {downloadUrl && (
                <a href={downloadUrl} download={downloadAttr} style={btnPrimary("linear-gradient(90deg,#16a34a,#059669)")}>
                  <svg width="18" height="18" fill="none" strokeWidth="2" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5M7.5 12L12 16.5m0 0L16.5 12M12 16.5V3" /></svg>
                  {downloadLabel}
                </a>
              )}
              <button onClick={resetForm} style={btnGhost}>↺ Nova migração</button>
            </div>
          </>)}

          {/* ERRO */}
          {status === "ERRO" && (<>
            <div style={{ width: 84, height: 84, borderRadius: "50%", background: "rgba(239,68,68,.14)", display: "grid", placeItems: "center", boxShadow: "0 0 30px rgba(239,68,68,.3)" }}>
              <svg width="42" height="42" viewBox="0 0 24 24" fill="none" stroke={C.red} strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round"><path d="M18 6 6 18M6 6l12 12" /></svg>
            </div>
            <div style={{ fontSize: 19, fontWeight: 800 }}>Não foi possível concluir</div>
            <div style={{ width: "100%", maxHeight: 140, overflowY: "auto", background: C.bg0, border: `1px solid ${C.line}`, borderRadius: 8, padding: "8px 10px", textAlign: "left", fontFamily: "JetBrains Mono, monospace", fontSize: 11, color: "#f0a8a8", lineHeight: 1.5 }}>
              {errosLog.map((l, i) => <div key={i}>{l}</div>)}
            </div>
            <div style={{ display: "flex", flexDirection: "column", gap: 10, width: "100%", marginTop: 4 }}>
              <button onClick={resetForm} style={btnPrimary(C.grad)}>↺ Tentar novamente</button>
              <button onClick={() => setModalMin(true)} style={btnGhost}>Fechar</button>
            </div>
          </>)}

          {/* CANCELADO */}
          {status === "CANCELADO" && (<>
            <div style={{ width: 84, height: 84, borderRadius: "50%", background: "rgba(110,104,149,.18)", display: "grid", placeItems: "center" }}>
              <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke={C.textMute} strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round"><circle cx="12" cy="12" r="9" /><path d="M9 9l6 6M15 9l-6 6" /></svg>
            </div>
            <div style={{ fontSize: 19, fontWeight: 800 }}>Migração cancelada</div>
            <div style={{ fontSize: 12.5, color: C.textDim }}>O processamento foi interrompido. Nenhum arquivo foi gerado.</div>
            <div style={{ display: "flex", flexDirection: "column", gap: 10, width: "100%", marginTop: 6 }}>
              <button onClick={resetForm} style={btnPrimary(C.grad)}>↺ Nova migração</button>
            </div>
          </>)}

          {/* Botão cancelar — visível nas fases ativas */}
          {(status === "PENDENTE" || status === "FILA" || status === "PROCESSANDO") && (
            <button onClick={handleCancelar} disabled={cancelando} style={{
              marginTop: 4, background: "transparent",
              border: `1px solid ${cancelando ? C.line2 : "#ef444455"}`,
              borderRadius: 10, padding: "9px 16px",
              color: cancelando ? C.textMute : "#f0a8a8", fontWeight: 600, fontSize: 12.5,
              cursor: cancelando ? "default" : "pointer",
            }}>
              {cancelando ? "Cancelando… (terminando o passo atual)" : "✕ Cancelar migração"}
            </button>
          )}
        </div>
      </div>
    </div>
  );

  /* ─── RENDER ─────────────────────────────────────────────── */
  return (
    <>
    <div style={{
      minHeight: "100vh",
      background: `
        radial-gradient(1200px 600px at 85% -10%, rgba(124,58,237,.22), transparent 60%),
        radial-gradient(900px 500px at -10% 110%, rgba(34,211,238,.14), transparent 60%),
        radial-gradient(600px 400px at 50% 120%, rgba(236,72,153,.10), transparent 60%),
        ${C.bg0}
      `,
      padding: isMobile ? "12px 12px 32px" : "28px 40px 60px",
      display: "grid",
      gridTemplateColumns: isMobile ? "1fr" : "minmax(380px, 460px) 1fr",
      gridTemplateRows: "auto 1fr",
      gap: isMobile ? 16 : 28,
      maxWidth: 1800,
      margin: "0 auto",
      boxSizing: "border-box",
    }}>

      {/* ── Header ─────────────────────────────────────────── */}
      <div style={{ gridColumn: "1 / -1", display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: 4 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <div style={{
            width: 34, height: 34, borderRadius: 10,
            background: C.grad, display: "grid", placeItems: "center",
            boxShadow: "0 0 22px rgba(99,102,241,.45)",
          }}>
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M7 10l5-5 5 5" /><path d="M7 14l5 5 5-5" />
            </svg>
          </div>
          <div>
            <div style={{ fontSize: 14, fontWeight: 700, letterSpacing: 0.3 }}>LC Portal — Migrador Web</div>
            <div style={{ fontSize: 11, color: "#8b86ad" }}>Geração Direta de SQL — Ambiente Cloud</div>
          </div>
        </div>
        <div style={{ display: "inline-flex", alignItems: "center", gap: 6,
          background: "#0b0914", border: `1px solid ${workerOnline ? "#1f3a2a" : "#3a1f1f"}`, borderRadius: 999,
          padding: "4px 10px" }}>
          <span style={{
            width: 7, height: 7, borderRadius: "50%",
            background: workerOnline ? C.green : C.red,
            boxShadow: `0 0 8px ${workerOnline ? C.green : C.red}`,
          }} />
          <span style={{ fontSize: 10.5, color: workerOnline ? C.green : C.red, fontWeight: 600, letterSpacing: 1, textTransform: "uppercase" as const }}>
            Worker: {checkingWorker ? "Verificando..." : workerOnline ? "Online" : "Offline"}
          </span>
        </div>
      </div>

      {/* ── Coluna esquerda ─────────────────────────────────── */}
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>

        {/* Origin panel */}
        <div style={{
          background: "linear-gradient(180deg, rgba(21,18,42,.85), rgba(13,11,23,.85))",
          border: `1px solid ${C.line}`,
          borderRadius: 16, padding: 20, backdropFilter: "blur(8px)",
          display: "flex", flexDirection: "column", gap: 14,
        }}>
          {/* Título interno */}
          <div style={{ textAlign: "center" }}>
            <div style={{
              background: C.grad, WebkitBackgroundClip: "text", backgroundClip: "text",
              color: "transparent", fontSize: 24, fontWeight: 800, letterSpacing: 0.2,
            }}>
              Portal de Migração LC
            </div>
            <div style={{ fontSize: 11.5, color: "#8b86ad", marginTop: 3 }}>
              Geração Direta de .SQL — Ambiente Cloud
            </div>
          </div>

          {/* Sistema — combobox custom com badge/logo por sistema, agrupado por banco */}
          <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
            <span style={{ fontSize: 11.5, color: "#cfcae8", fontWeight: 600, letterSpacing: 0.2 }}>Sistema de Origem</span>
            <SistemaSelect value={sistema} onChange={setSistema} disabled={isRunning} />
          </div>

          {/* Importador genérico de planilha Excel (fluxo separado, nova aba) */}
          <a href="/excel" target="_blank" rel="noopener noreferrer" style={{
            display: "flex", alignItems: "center", justifyContent: "center", gap: 8,
            background: "linear-gradient(180deg, rgba(99,102,241,.24), rgba(99,102,241,.08))",
            border: `1px solid ${C.indigo}`, color: "#fff",
            padding: "11px 12px", borderRadius: 10, fontSize: 13, fontWeight: 600,
            textDecoration: "none", boxShadow: "0 0 0 3px rgba(99,102,241,.15)",
            marginTop: 2, marginBottom: 8, userSelect: "none",
          }}>
            📊 Importar produtos de planilha Excel →
          </a>

          {/* Estado + Cidade */}
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 10 }}>
            <Field label="Estado (UF) *">
              <select value={uf} disabled={isRunning}
                onChange={(e) => { setUf(e.target.value); setCidades([]); setCidade(""); }}
                style={inputStyle}>
                <option value="">Selecione...</option>
                {estados.map((e) => <option key={e.id} value={e.uf}>{e.uf} — {e.nome}</option>)}
              </select>
            </Field>
            <Field label="Cidade *">
              <select value={cidade} disabled={isRunning || !uf}
                onChange={(e) => setCidade(e.target.value)}
                style={inputStyle}>
                <option value="">{uf ? "Selecione..." : "Escolha o estado"}</option>
                {cidades.map((c) => <option key={c.id} value={c.nome}>{c.nome}</option>)}
              </select>
            </Field>
          </div>

          {/* Regime */}
          <Field label="Regime Tributário">
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
              {[{ k: "SIMPLES", n: "Simples Nacional" }, { k: "NORMAL", n: "Regime Normal" }].map((opt) => {
                const on = regime === opt.k;
                return (
                  <div key={opt.k} onClick={() => !isRunning && setRegime(opt.k)} style={{
                    background: on ? "linear-gradient(180deg, rgba(99,102,241,.24), rgba(99,102,241,.08))" : "#0b0914",
                    border: `1px solid ${on ? C.indigo : C.line}`,
                    color: on ? "#fff" : "#cfcae8",
                    padding: "10px 12px", borderRadius: 10,
                    cursor: isRunning ? "not-allowed" : "pointer",
                    fontSize: 13, fontWeight: 500,
                    display: "flex", alignItems: "center", gap: 8,
                    boxShadow: on ? "0 0 0 3px rgba(99,102,241,.15)" : "none",
                    userSelect: "none" as const,
                    opacity: isRunning ? 0.6 : 1,
                  }}>
                    <Dot checked={on} color={C.indigo} onClick={() => !isRunning && setRegime(opt.k)} />
                    {opt.n}
                  </div>
                );
              })}
            </div>
          </Field>

          {/* Versão Firebird agora é detectada automaticamente pelo worker
              (GerenciadorFirebird lê o ODS do .FDB e troca de versão sozinho).
              Bloco anterior de seleção manual foi removido. */}

          {/* CNPJ Destino */}
          <Field label="CNPJ de Destino">
            <input
              value={cnpjDestino}
              onChange={(e) => handleCnpj(e.target.value)}
              placeholder="00.000.000/0000-00"
              inputMode="numeric"
              disabled={isRunning}
              style={{ ...inputStyle, fontFamily: "JetBrains Mono, monospace", letterSpacing: 0.4 }}
            />
            <span style={{ fontSize: 10.5, color: "#8b86ad", marginTop: -2 }}>
              Aplicado na tabela <b style={{ color: "#cfcae8" }}>EMPRESA</b> ao final da migração
            </span>
          </Field>

          {/* LC WEB — exportação extra em XML (.rar com .sql + .zip).
             Toggle destacado estilo botão de baixar: verde quando ativo, elevado (flutuante) e
             com indicador circular estilo JRadio. */}
          <label style={{
            display: "flex", alignItems: "center", gap: 12,
            background: gerarLcWeb ? "linear-gradient(90deg,#16a34a,#059669)" : "#0b0914",
            border: `1px solid ${gerarLcWeb ? "#10b981" : C.line}`,
            borderRadius: 12, padding: "13px 16px",
            cursor: isRunning ? "not-allowed" : "pointer",
            opacity: isRunning ? 0.6 : 1,
            userSelect: "none" as const,
            boxShadow: gerarLcWeb ? "0 8px 24px rgba(16,163,74,.40)" : "none",
            transform: gerarLcWeb ? "translateY(-1px)" : "none",
            transition: "background .18s ease, box-shadow .18s ease, transform .18s ease, border-color .18s ease",
          }}>
            <input
              type="checkbox"
              checked={gerarLcWeb}
              disabled={isRunning}
              onChange={(e) => setGerarLcWeb(e.target.checked)}
              style={{ position: "absolute", opacity: 0, width: 0, height: 0 }}
            />
            {/* Indicador circular estilo JRadio */}
            <span aria-hidden style={{
              width: 20, height: 20, borderRadius: "50%", flexShrink: 0,
              border: `2px solid ${gerarLcWeb ? "#fff" : "#6b6880"}`,
              display: "flex", alignItems: "center", justifyContent: "center",
              transition: "border-color .18s ease",
            }}>
              {gerarLcWeb && <span style={{ width: 10, height: 10, borderRadius: "50%", background: "#fff" }} />}
            </span>
            <span style={{ fontSize: 13.5, fontWeight: 700, color: gerarLcWeb ? "#fff" : "#cfcae8", letterSpacing: 0.2 }}>
              Gerar também LC WEB (.rar com .sql + .zip)
            </span>
          </label>

          {/* Upload */}
          {/* Input fora do <Field>/<label> para evitar trigger duplo do file picker */}
          <input ref={inputRef} type="file"
            accept={SISTEMAS_SQLSERVER.has(sistema) ? ".bak,.mdf,.ldf"
                  : SISTEMAS_POSTGRES.has(sistema) ? ".backup,.dump,.sql"
                  : SISTEMAS_MYSQLDUMP.has(sistema) ? ".sql"
                  : SISTEMAS_MYSQL.has(sistema) ? ".zip" : ".fdb,.fbk"}
            multiple={SISTEMAS_SQLSERVER.has(sistema)}
            className="hidden"
            disabled={isRunning}
            onChange={(e) => {
              if (e.target.files?.length) aplicarArquivos(e.target.files);
              // Limpa o value para permitir re-selecionar o MESMO arquivo
              e.target.value = "";
            }} />
          {/* Wrapper usa <div> em vez de <label> para não disparar input duplo */}
          <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
            <span style={{ fontSize: 11.5, color: "#cfcae8", fontWeight: 600, letterSpacing: 0.2 }}>
              Banco de Dados de Origem
            </span>
            <div
              onDragOver={onDragOver} onDragLeave={onDragLeave} onDrop={onDrop}
              onClick={() => { if (!isRunning) inputRef.current?.click(); }}
              style={{
                background: file
                  ? "linear-gradient(180deg, rgba(34,197,94,.12), rgba(34,197,94,.04))"
                  : dragging
                    ? "rgba(99,102,241,.08)"
                    : "#0b0914",
                border: `1px dashed ${file ? "#22c55e66" : dragging ? C.indigo : C.line}`,
                borderRadius: 12, padding: "16px 12px",
                textAlign: "center", cursor: isRunning ? "not-allowed" : "pointer",
                transition: "all .2s ease",
                opacity: isRunning ? 0.7 : 1,
              }}
            >
              {file ? (
                <>
                  <div style={{
                    margin: "0 auto 8px", width: 38, height: 38, borderRadius: "50%",
                    background: "rgba(34,197,94,.18)", display: "grid", placeItems: "center",
                    boxShadow: "0 0 18px rgba(34,197,94,.35)",
                  }}>
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#22c55e" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round">
                      <path d="M20 6 9 17l-5-5" />
                    </svg>
                  </div>
                  <div style={{ fontFamily: "JetBrains Mono, monospace", fontSize: 13, color: C.green, fontWeight: 600 }}>
                    {file.name}
                  </div>
                  <div style={{ fontSize: 10.5, color: "#8b86ad", marginTop: 3 }}>
                    {(file.size / 1024 / 1024).toFixed(1)} MB — clique para trocar
                  </div>
                  {fileLdf && (
                    <div style={{ fontSize: 10.5, color: C.cyan, marginTop: 4, fontFamily: "JetBrains Mono, monospace" }}>
                      + {fileLdf.name} ({(fileLdf.size / 1024 / 1024).toFixed(1)} MB)
                    </div>
                  )}
                </>
              ) : (
                <>
                  <div style={{
                    margin: "0 auto 8px", width: 38, height: 38, borderRadius: "50%",
                    background: "rgba(99,102,241,.12)", display: "grid", placeItems: "center",
                  }}>
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke={C.textDim} strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
                      <path d="M12 16.5V9.75m0 0l3 3m-3-3l-3 3M6.75 19.5a4.5 4.5 0 01-1.41-8.775 5.25 5.25 0 0110.233-2.33 3 3 0 013.758 3.848A3.752 3.752 0 0118 19.5H6.75z" />
                    </svg>
                  </div>
                  <div style={{ fontSize: 13, fontWeight: 500, color: "#cfcae8" }}>Clique ou arraste o arquivo aqui</div>
                  <div style={{ fontSize: 10.5, color: "#8b86ad", marginTop: 2 }}>
                    {SISTEMAS_SQLSERVER.has(sistema) ? "Selecione o .MDF e o .LDF juntos (ou um .BAK)"
                      : SISTEMAS_POSTGRES.has(sistema) ? "Arquivo suportado: .backup (PostgreSQL custom)"
                      : SISTEMAS_MYSQLDUMP.has(sistema) ? "Arquivo suportado: .sql (dump MySQL / mysqldump)"
                      : SISTEMAS_MYSQL.has(sistema) ? "Arquivo suportado: .zip (dump MySQL DIGISAT)" : "Arquivos suportados: .FDB ou .FBK"}
                  </div>
                </>
              )}
            </div>
          </div>

          {/* Card da fila */}
          {status === "FILA" && (
            <div style={{
              padding: "14px 16px", borderRadius: 10,
              background: "linear-gradient(180deg, rgba(34,211,238,.14), rgba(34,211,238,.04))",
              border: `1px solid ${C.cyan}55`,
            }}>
              <div style={{ display: "flex", alignItems: "center", gap: 8, marginBottom: 6 }}>
                <span style={{
                  width: 8, height: 8, borderRadius: "50%", background: C.cyan,
                  boxShadow: `0 0 8px ${C.cyan}`,
                  animation: "lc-aguarde-pulse 1.2s ease-in-out infinite",
                }} />
                <span style={{ fontSize: 13, fontWeight: 700, color: "#fff" }}>Você está na fila</span>
              </div>
              <div style={{ fontSize: 12.5, color: "#cfcae8", lineHeight: 1.6 }}>
                {fila && fila.posicao >= 0 ? (
                  <>
                    Posição <b style={{ color: C.cyan }}>{fila.posicao + 1}</b> de {fila.aguardando} na fila
                    {fila.eta > 0 && <> · estimativa <b style={{ color: C.cyan }}>~{Math.max(1, Math.round(fila.eta / 60))} min</b> para começar</>}
                  </>
                ) : (
                  <>Aguardando uma vaga livre…</>
                )}
              </div>
              <div style={{ fontSize: 10.5, color: "#8b86ad", marginTop: 6 }}>
                {fila ? `${fila.rodando} em andamento · ${fila.aguardando} aguardando` : ""} · estimativa pela média das últimas migrações
              </div>
            </div>
          )}

          {/* Progress bar + duração */}
          {status !== "idle" && status !== "FILA" && (
            <div>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", fontSize: 11, color: "#8b86ad", marginBottom: 6 }}>
                <span>Step {progresso} de {total}</span>
                <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                  {/* Cronômetro */}
                  <span style={{
                    fontFamily: "JetBrains Mono, monospace",
                    fontSize: 11,
                    color: status === "CONCLUIDO" ? C.green : status === "ERRO" ? C.red : C.textDim,
                    letterSpacing: 0.5,
                  }}>
                    {status === "CONCLUIDO" ? "✓ " : status === "ERRO" ? "✗ " : ""}
                    Duração: {fmtDuracao(duracaoExibida)}
                  </span>
                  <span>{pct}%</span>
                </div>
              </div>
              <div style={{ height: 6, background: C.bg2, borderRadius: 999, overflow: "hidden", border: `1px solid ${C.line}` }}>
                <div style={{
                  height: "100%",
                  width: `${pct}%`,
                  background: status === "ERRO" ? C.red : status === "CONCLUIDO" ? C.green : C.grad,
                  boxShadow: status === "PROCESSANDO" ? "0 0 12px rgba(139,92,246,.5)" : "none",
                  transition: "width .4s ease",
                }} />
              </div>
            </div>
          )}

          {/* Erro validação */}
          {erroValidacao && (
            <div style={{
              padding: "10px 12px", borderRadius: 8,
              background: "rgba(239,68,68,.1)", border: "1px solid rgba(239,68,68,.4)",
              color: C.red, fontSize: 13, fontWeight: 500,
            }}>
              {erroValidacao}
            </div>
          )}

          {/* Botão */}
          {(status === "CONCLUIDO" || status === "ERRO" || status === "CANCELADO") ? (
            <button onClick={resetForm} style={{
              background: "transparent", border: `1px solid ${C.line2}`,
              borderRadius: 10, padding: "13px 16px",
              color: "#cfcae8", fontWeight: 600, fontSize: 13,
              cursor: "pointer", letterSpacing: 0.3,
            }}>
              ↺ Nova Migração
            </button>
          ) : (() => {
            const semTabelas = selectedTables.size === 0;
            const bloqueado  = isRunning || !file || semTabelas;
            return (
            <>
            <button onClick={handleIniciar} disabled={bloqueado} style={{
              background: bloqueado ? "rgba(99,102,241,.3)" : C.grad,
              border: "none", borderRadius: 10, padding: "13px 16px",
              color: "#fff", fontWeight: 700, letterSpacing: 0.3, fontSize: 14,
              cursor: bloqueado ? "not-allowed" : "pointer",
              boxShadow: bloqueado ? "none" : "0 0 22px rgba(124,58,237,.35)",
              transition: "all .2s ease",
            }}>
              {isRunning ? "Processando migração…" : "Começar Processamento"}
            </button>
            {!isRunning && file && semTabelas && (
              <span style={{ fontSize: 11.5, color: C.amber, textAlign: "center", marginTop: 2 }}>
                Selecione ao menos uma tabela/grupo à direita para liberar a migração.
              </span>
            )}
            </>
            );
          })()}

          {/* Download */}
          {downloadUrl && (
            <a href={downloadUrl} download={downloadAttr}
              className="animate-bounce-subtle"
              style={{
                background: "linear-gradient(90deg, #16a34a, #059669)",
                borderRadius: 10, padding: "13px 16px",
                color: "#fff", fontWeight: 700, fontSize: 14, letterSpacing: 0.3,
                textDecoration: "none", textAlign: "center",
                display: "flex", alignItems: "center", justifyContent: "center", gap: 8,
                boxShadow: "0 0 22px rgba(22,163,74,.35)",
              }}>
              <svg width="18" height="18" fill="none" strokeWidth="2" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5M7.5 12L12 16.5m0 0L16.5 12M12 16.5V3" />
              </svg>
              {downloadLabel}
            </a>
          )}
        </div>

        {/* Logs da operação foram movidos para o portal admin (/admin). */}
      </div>

      {/* ── Coluna direita — Extrair Tabelas ─────────────────── */}
      <div style={{ display: "flex", flexDirection: "column", gap: 16, minWidth: 0 }}>
        <ExtractSection selected={selected} setSelected={setSelected} disabled={isRunning} unavailable={gruposIndisponiveis} isMobile={isMobile} />
      </div>

    </div>

    {/* ── Modal de status (upload / fila / processamento) ───── */}
    {statusModal}
    </>
  );
}
