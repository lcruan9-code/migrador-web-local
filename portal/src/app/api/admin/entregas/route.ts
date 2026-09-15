import { NextRequest, NextResponse } from "next/server";
import { getWorkerUrl } from "@/lib/worker";

/**
 * Proxy protegido das entregas — quais migrações foram entregues de fato.
 *
 * GET lista o que está marcado + as agregações do relatório.
 * POST marca ou desmarca um log. Encaminha X-Admin-Senha; a senha nunca sai do servidor.
 */

async function encaminhar(request: NextRequest, init: RequestInit) {
  const senha = request.headers.get("x-admin-senha") ?? "";
  try {
    const r = await fetch(`${getWorkerUrl()}/api/admin/entregas`, {
      ...init,
      headers: { ...(init.headers ?? {}), "X-Admin-Senha": senha },
      signal: AbortSignal.timeout(15000),
    });
    const text = await r.text();
    return new NextResponse(text, { status: r.status, headers: { "Content-Type": "application/json" } });
  } catch {
    return NextResponse.json({ error: "Worker indisponível" }, { status: 502 });
  }
}

export async function GET(request: NextRequest) {
  return encaminhar(request, { method: "GET" });
}

export async function POST(request: NextRequest) {
  const corpo = await request.text();
  return encaminhar(request, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: corpo,
  });
}
