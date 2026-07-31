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

    // Encaminha o Content-Disposition/Content-Type do worker em vez de fixar o nome:
    // quando LC WEB está ativo o worker devolve um .rar (ou .zip no fallback) com o
    // nome correto; sem LC WEB o worker já manda "TabelasParaImportacao.sql" — mesmo
    // resultado de antes, só que via passthrough em vez de hardcode.
    const contentDisposition =
      response.headers.get("content-disposition") ||
      'attachment; filename="TabelasParaImportacao.sql"';
    const contentType = response.headers.get("content-type") || "application/octet-stream";

    const blob = await response.blob();
    return new NextResponse(blob, {
      status: 200,
      headers: {
        "Content-Type": contentType,
        "Content-Disposition": contentDisposition,
      },
    });
  } catch {
    return NextResponse.json(
      { error: "Erro interno ao processar o download" },
      { status: 500 }
    );
  }
}
