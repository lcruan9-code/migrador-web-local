import { NextRequest, NextResponse } from "next/server";
import { getWorkerUrl } from "@/lib/worker";

/** POST /api/admin/cancel — body {jobId} ou {all:true}. Encaminha X-Admin-Senha ao worker. */
export async function POST(request: NextRequest) {
  const senha = request.headers.get("x-admin-senha") ?? "";
  let body = "{}";
  try { body = await request.text(); } catch { /* corpo vazio */ }
  try {
    const r = await fetch(`${getWorkerUrl()}/api/admin/cancel`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Admin-Senha": senha },
      body,
      signal: AbortSignal.timeout(15000),
    });
    const text = await r.text();
    return new NextResponse(text, { status: r.status, headers: { "Content-Type": "application/json" } });
  } catch {
    return NextResponse.json({ ok: false, mensagem: "Worker indisponível" }, { status: 502 });
  }
}
