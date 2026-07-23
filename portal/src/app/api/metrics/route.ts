import { NextRequest, NextResponse } from "next/server";
import { getWorkerUrl } from "@/lib/worker";

/** Proxy protegido: encaminha X-Admin-Senha ao worker /api/metrics. */
export async function GET(request: NextRequest) {
  const senha = request.headers.get("x-admin-senha") ?? "";
  try {
    const r = await fetch(`${getWorkerUrl()}/api/metrics`, {
      headers: { "X-Admin-Senha": senha },
      signal: AbortSignal.timeout(10000),
    });
    const text = await r.text();
    return new NextResponse(text, {
      status: r.status,
      headers: { "Content-Type": "application/json" },
    });
  } catch {
    return NextResponse.json({ error: "Worker indisponível" }, { status: 502 });
  }
}
