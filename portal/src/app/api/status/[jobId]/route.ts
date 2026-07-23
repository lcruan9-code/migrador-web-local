import { NextRequest, NextResponse } from "next/server";
import { fetchWorker } from "@/lib/worker";

export async function GET(
  _request: NextRequest,
  { params }: { params: Promise<{ jobId: string }> }
) {
  const { jobId } = await params;
  try {
    const response = await fetchWorker(`/api/status/${jobId}`, {}, 10000);
    const text = await response.text();
    return new NextResponse(text, {
      status: response.status,
      headers: {
        "Content-Type": response.headers.get("content-type") || "application/json",
      },
    });
  } catch {
    return NextResponse.json(
      { error: "Falha ao consultar status no worker" },
      { status: 500 }
    );
  }
}
