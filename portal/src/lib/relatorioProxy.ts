import { NextRequest, NextResponse } from "next/server";
import { getWorkerUrl } from "@/lib/worker";

/**
 * Ponte entre o portal público e o worker, para as rotas de relatório.
 *
 * O worker fica atrás do túnel e não é endereçável de fora; quem consome a API chama o portal na
 * Vercel. Por isso a credencial é repassada como veio — senha do admin (painel) ou token de API
 * (consumidor externo) — e a validação continua sendo feita num único lugar, no worker.
 */
const CREDENCIAIS = ["x-admin-senha", "x-api-token", "authorization"] as const;

function repassarCredenciais(request: NextRequest): HeadersInit {
  const h: Record<string, string> = {};
  for (const nome of CREDENCIAIS) {
    const v = request.headers.get(nome);
    if (v) h[nome] = v;
  }
  return h;
}

/** Repassa um GET e devolve o JSON do worker sem reinterpretar. */
export async function proxyJson(
  request: NextRequest,
  caminho: string,
  timeoutMs = 20000
): Promise<NextResponse> {
  const url = `${getWorkerUrl()}${caminho}${request.nextUrl.search}`;
  try {
    const r = await fetch(url, {
      headers: repassarCredenciais(request),
      signal: AbortSignal.timeout(timeoutMs),
    });
    const text = await r.text();
    return new NextResponse(text, {
      status: r.status,
      headers: { "Content-Type": "application/json" },
    });
  } catch {
    return NextResponse.json({ erro: "Worker indisponível" }, { status: 502 });
  }
}

/**
 * Repassa um GET que pode voltar arquivo (xlsx/csv) ou JSON.
 *
 * Lê como ArrayBuffer porque tratar .xlsx como texto corromperia a planilha, e preserva o
 * Content-Disposition para o navegador salvar com o nome que o worker escolheu.
 */
export async function proxyArquivo(
  request: NextRequest,
  caminho: string,
  timeoutMs = 90000
): Promise<NextResponse> {
  const url = `${getWorkerUrl()}${caminho}${request.nextUrl.search}`;
  try {
    const r = await fetch(url, {
      headers: repassarCredenciais(request),
      signal: AbortSignal.timeout(timeoutMs),
    });
    const corpo = await r.arrayBuffer();
    const headers = new Headers();
    const tipo = r.headers.get("content-type");
    const disp = r.headers.get("content-disposition");
    headers.set("Content-Type", tipo ?? "application/octet-stream");
    if (disp) headers.set("Content-Disposition", disp);
    return new NextResponse(corpo, { status: r.status, headers });
  } catch {
    return NextResponse.json({ erro: "Worker indisponível" }, { status: 502 });
  }
}

/** Repassa um POST com corpo JSON (usado só pela gerência de tokens). */
export async function proxyPost(
  request: NextRequest,
  caminho: string,
  timeoutMs = 20000
): Promise<NextResponse> {
  const url = `${getWorkerUrl()}${caminho}`;
  try {
    const corpo = await request.text();
    const r = await fetch(url, {
      method: "POST",
      headers: { ...repassarCredenciais(request), "Content-Type": "application/json" },
      body: corpo,
      signal: AbortSignal.timeout(timeoutMs),
    });
    const text = await r.text();
    return new NextResponse(text, {
      status: r.status,
      headers: { "Content-Type": "application/json" },
    });
  } catch {
    return NextResponse.json({ erro: "Worker indisponível" }, { status: 502 });
  }
}
