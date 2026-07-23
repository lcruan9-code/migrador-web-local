import { NextRequest, NextResponse } from "next/server";
import { getWorkerUrl } from "@/lib/worker";

/** GET: lê config (protegido por X-Admin-Senha). */
export async function GET(request: NextRequest) {
  const senha = request.headers.get("x-admin-senha") ?? "";
  try {
    const r = await fetch(`${getWorkerUrl()}/api/admin/config`, {
      headers: { "X-Admin-Senha": senha },
      signal: AbortSignal.timeout(10000),
    });
    const text = await r.text();
    return new NextResponse(text, { status: r.status, headers: { "Content-Type": "application/json" } });
  } catch {
    return NextResponse.json({ error: "Worker indisponível" }, { status: 502 });
  }
}

/** POST: atualiza config (senha vai no corpo). */
export async function POST(request: NextRequest) {
  try {
    const body = await request.text();
    const r = await fetch(`${getWorkerUrl()}/api/admin/config`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body,
      signal: AbortSignal.timeout(10000),
    });
    const text = await r.text();
    return new NextResponse(text, { status: r.status, headers: { "Content-Type": "application/json" } });
  } catch {
    return NextResponse.json({ error: "Worker indisponível" }, { status: 502 });
  }
}
