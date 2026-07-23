import { NextRequest, NextResponse } from "next/server";
import { fetchWorker } from "@/lib/worker";

export async function POST(
  request: NextRequest,
  { params }: { params: Promise<{ jobId: string; chunkIndex: string }> }
) {
  const { jobId, chunkIndex } = await params;
  try {
    const body = await request.arrayBuffer();
    const response = await fetchWorker(
      `/api/chunk/${jobId}/${chunkIndex}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/octet-stream" },
        body,
      },
      120_000 // 2 min por chunk
    );
    const text = await response.text();
    return new NextResponse(text, { status: response.status });
  } catch {
    return NextResponse.json(
      { error: "Falha ao encaminhar chunk ao worker" },
      { status: 500 }
    );
  }
}
