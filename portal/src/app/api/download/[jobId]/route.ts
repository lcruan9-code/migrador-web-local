import { NextRequest, NextResponse } from "next/server";
import { fetchWorker } from "@/lib/worker";

export async function GET(
  _request: NextRequest,
  { params }: { params: Promise<{ jobId: string }> }
) {
  const { jobId } = await params;
  try {
    const response = await fetchWorker(`/api/download/${jobId}`, {}, 60000);

    if (!response.ok) {
      return NextResponse.json(
        { error: "Falha ao buscar arquivo no worker" },
        { status: response.status }
      );
    }

    const blob = await response.blob();
    return new NextResponse(blob, {
      status: 200,
      headers: {
        "Content-Type": "application/octet-stream",
        "Content-Disposition": 'attachment; filename="TabelasParaImportacao.sql"',
      },
    });
  } catch {
    return NextResponse.json(
      { error: "Erro interno ao processar o download" },
      { status: 500 }
    );
  }
}
