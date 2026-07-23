import { NextRequest, NextResponse } from "next/server";
import { fetchWorker } from "@/lib/worker";

/** POST /api/cancel/{jobId} — cliente cancela o próprio job. Encaminha ao worker. */
export async function POST(
  _request: NextRequest,
  { params }: { params: Promise<{ jobId: string }> }
) {
  const { jobId } = await params;
  try {
    const response = await fetchWorker(`/api/cancel/${jobId}`, { method: "POST" }, 15000);
    const text = await response.text();
    return new NextResponse(text, {
      status: response.status,
      headers: { "Content-Type": "application/json" },
    });
  } catch {
    return NextResponse.json({ ok: false, mensagem: "Worker indisponível" }, { status: 502 });
  }
}
