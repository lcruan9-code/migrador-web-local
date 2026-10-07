// Cliente server-side do Portal LC (portal-api.lcsistemas.com.br).
// ISOLADO: usado só pelas rotas /api/solicitacao/*. Nunca importar em componente client
// (lê credenciais de process.env). Sem IA — apenas HTTP contra a API de migrações.
import { RESPOSTA_PADRAO } from "@/lib/respostaPadrao";

export { RESPOSTA_PADRAO };

const BASE = (process.env.LC_PORTAL_API || "https://portal-api.lcsistemas.com.br").replace(/\/$/, "");
const LOGIN = process.env.LC_PORTAL_LOGIN || "";
const SENHA = process.env.LC_PORTAL_SENHA || "";

export interface Solicitacao {
  id: number;
  nomeCliente: string;
  cnpjCliente: string;
  cidadeCliente: string;
  estadoCliente: string;
  regimeEmpresa: string;
  nomeSistemaAntigo: string;
  tipoSistema: string;
  tipoBaseAntiga: string;
  tabelasMigrar: string;
  status: string;
  tipoRecebimentoBase: string;
  linkRecebimentoBase: string;
  /** true quando a base foi anexada no portal (download automático). false = LINK externo. */
  isAnexo: boolean;
}

export interface ArquivoBaixado {
  buffer: Buffer;
  filename: string;
  contentType: string;
}

// Cache do token em memória (o portal expira em ~4h). Re-loga sob demanda ou em 401.
let tokenCache: { value: string; exp: number } | null = null;

function decodeExp(token: string): number {
  try {
    const raw = token.replace(/^Bearer\s+/i, "");
    const payload = JSON.parse(Buffer.from(raw.split(".")[1], "base64").toString("utf8"));
    return typeof payload.exp === "number" ? payload.exp : Date.now() / 1000 + 3 * 3600;
  } catch {
    return Date.now() / 1000 + 3 * 3600;
  }
}

async function loginLcPortal(force = false): Promise<string> {
  const agora = Date.now() / 1000;
  if (!force && tokenCache && tokenCache.exp - 60 > agora) {
    return tokenCache.value;
  }
  if (!LOGIN || !SENHA) {
    throw new Error("Credenciais do Portal LC não configuradas. Defina LC_PORTAL_LOGIN e LC_PORTAL_SENHA em portal/.env.local");
  }
  const resp = await fetch(`${BASE}/autenticacao/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ login: LOGIN, senha: SENHA }),
  });
  if (!resp.ok) {
    throw new Error(`Falha no login do Portal LC (HTTP ${resp.status})`);
  }
  const data = (await resp.json()) as { token?: string };
  if (!data.token) {
    throw new Error("Login do Portal LC não retornou token");
  }
  // O portal já devolve o token com o prefixo "Bearer "; usar verbatim no header.
  tokenCache = { value: data.token, exp: decodeExp(data.token) };
  return data.token;
}

async function authFetch(path: string, init: RequestInit = {}, retry = true): Promise<Response> {
  const token = await loginLcPortal();
  const resp = await fetch(`${BASE}${path}`, {
    ...init,
    headers: { ...(init.headers || {}), Authorization: token },
  });
  if (resp.status === 401 && retry) {
    await loginLcPortal(true);
    return authFetch(path, init, false);
  }
  return resp;
}

/** Puxa os dados da solicitação de migração pelo id (nome, CNPJ, cidade, UF, regime, sistema, etc). */
export async function getSolicitacao(id: string | number): Promise<Solicitacao | null> {
  const resp = await authFetch(`/api/migracoes?id=${encodeURIComponent(String(id))}&page=0&size=1`);
  if (!resp.ok) {
    throw new Error(`Falha ao consultar solicitação ${id} (HTTP ${resp.status})`);
  }
  const data = (await resp.json()) as { content?: Record<string, unknown>[] };
  const item = (data.content || [])[0];
  if (!item) return null;

  const str = (k: string): string => (item[k] == null ? "" : String(item[k]));
  const tipoRecebimentoBase = str("tipoRecebimentoBase");
  return {
    id: Number(item.id),
    nomeCliente: str("nomeCliente"),
    cnpjCliente: str("cnpjCliente"),
    cidadeCliente: str("cidadeCliente"),
    estadoCliente: str("estadoCliente"),
    regimeEmpresa: str("regimeEmpresa"),
    nomeSistemaAntigo: str("nomeSistemaAntigo"),
    tipoSistema: str("tipoSistema"),
    tipoBaseAntiga: str("tipoBaseAntiga"),
    tabelasMigrar: str("tabelasMigrar"),
    status: str("status"),
    tipoRecebimentoBase,
    linkRecebimentoBase: str("linkRecebimentoBase"),
    isAnexo: tipoRecebimentoBase.toUpperCase().startsWith("ANEXO"),
  };
}

/** Baixa a base ANEXADA na solicitação (portal-api/file/migracao/baseParaMigracao/{id}). */
export async function baixarBaseAnexo(id: string | number): Promise<ArquivoBaixado> {
  const resp = await authFetch(`/file/migracao/baseParaMigracao/${encodeURIComponent(String(id))}`);
  if (!resp.ok) {
    throw new Error(`Falha ao baixar a base anexa da solicitação ${id} (HTTP ${resp.status})`);
  }
  const cd = resp.headers.get("content-disposition") || "";
  const match = /filename\*?=(?:UTF-8''|")?([^";]+)"?/i.exec(cd);
  const filename = match ? decodeURIComponent(match[1].trim()) : `base-${id}.zip`;
  const buffer = Buffer.from(await resp.arrayBuffer());
  return { buffer, filename, contentType: resp.headers.get("content-type") || "application/octet-stream" };
}

/** Posta no chat da solicitação: texto padrão (ou custom) + arquivo opcional (o zip gerado). */
export async function postarMensagem(
  id: string | number,
  texto: string,
  arquivo?: { buffer: Buffer; filename: string }
): Promise<unknown> {
  const fd = new FormData();
  fd.append("idMigracao", String(id));
  fd.append("mensagem", texto);
  if (arquivo) {
    fd.append("files", new Blob([new Uint8Array(arquivo.buffer)]), arquivo.filename);
  }
  // Não definir Content-Type: o fetch monta o boundary do multipart sozinho.
  const resp = await authFetch(`/api/migracoes/${encodeURIComponent(String(id))}/mensagens`, {
    method: "POST",
    body: fd,
  });
  if (!resp.ok) {
    throw new Error(`Falha ao postar no chat da solicitação ${id} (HTTP ${resp.status})`);
  }
  return resp.json().catch(() => ({}));
}
