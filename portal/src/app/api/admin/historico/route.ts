import { NextRequest, NextResponse } from "next/server";
import { getWorkerUrl } from "@/lib/worker";

/** Proxy protegido: lista logs (ou conteúdo de um, via ?arq=). Encaminha X-Admin-Senha. */
export async function GET(request: NextRequest) {
  const senha = request.headers.get("x-admin-senha") ?? "";
  const arq = request.nextUrl.searchParams.get("arq");
  const url = `${getWorkerUrl()}/api/admin/historico` + (arq ? `?arq=${encodeURIComponent(arq)}` : "");
  try {
    const r = await fetch(url, {
      headers: { "X-Admin-Senha": senha },
      signal: AbortSignal.timeout(15000),
    });
    const text = await r.text();
    return new NextResponse(text, { status: r.status, headers: { "Content-Type": "application/json" } });
  } catch {
    return NextResponse.json({ error: "Worker indisponível" }, { status: 502 });
  }
}
