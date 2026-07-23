import { NextRequest, NextResponse } from "next/server";
import { fetchWorker } from "@/lib/worker";

/** POST /api/chunk-aux/{jobId}/{filename} — arquivo auxiliar (ex: .LDF). Encaminha ao worker. */
export async function POST(
  request: NextRequest,
  { params }: { params: Promise<{ jobId: string; filename: string }> }
) {
  const { jobId, filename } = await params;
  try {
    const body = await request.arrayBuffer();
    const response = await fetchWorker(
      `/api/chunk-aux/${jobId}/${encodeURIComponent(filename)}`,
      { method: "POST", headers: { "Content-Type": "application/octet-stream" }, body },
      300_000 // 5 min (o .LDF costuma ser pequeno)
    );
    const text = await response.text();
    return new NextResponse(text, { status: response.status });
  } catch {
    return NextResponse.json({ error: "Falha ao encaminhar auxiliar ao worker" }, { status: 500 });
  }
}
