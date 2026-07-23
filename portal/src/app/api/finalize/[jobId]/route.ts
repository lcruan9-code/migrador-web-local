import { NextRequest, NextResponse } from "next/server";
import { fetchWorker } from "@/lib/worker";

export async function POST(
  request: NextRequest,
  { params }: { params: Promise<{ jobId: string }> }
) {
  const { jobId } = await params;
  try {
    const body = await request.text();
    const response = await fetchWorker(
      `/api/finalize/${jobId}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body,
      },
      60_000
    );
    const text = await response.text();
    return new NextResponse(text, {
      status: response.status,
      headers: { "Content-Type": "application/json" },
    });
  } catch {
    return NextResponse.json(
      { error: "Falha ao finalizar chunks no worker" },
      { status: 500 }
    );
  }
}
