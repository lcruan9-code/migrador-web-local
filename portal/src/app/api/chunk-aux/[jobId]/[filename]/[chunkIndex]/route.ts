import { NextRequest, NextResponse } from "next/server";
import { fetchWorker } from "@/lib/worker";

/**
 * POST /api/chunk-aux/{jobId}/{filename}/{chunkIndex}
 * Parte de um arquivo auxiliar grande (ex.: .LDF do SQL Server) enviada em pedaços de 50 MB,
 * igual ao .MDF. Cada parte bufferiza só 50 MB (arrayBuffer seguro) e é encaminhada ao worker,
 * que anexa (append) as partes >0 ao arquivo. Evita o estouro de memória do Node que ocorria
 * ao bufferizar um .LDF inteiro de vários GB em uma única requisição.
 */
export async function POST(
  request: NextRequest,
  { params }: { params: Promise<{ jobId: string; filename: string; chunkIndex: string }> }
) {
  const { jobId, filename, chunkIndex } = await params;
  try {
    const body = await request.arrayBuffer();
    const response = await fetchWorker(
      `/api/chunk-aux/${jobId}/${encodeURIComponent(filename)}/${chunkIndex}`,
      { method: "POST", headers: { "Content-Type": "application/octet-stream" }, body },
      120_000 // 2 min por parte
    );
    const text = await response.text();
    return new NextResponse(text, { status: response.status });
  } catch {
    return NextResponse.json(
      { error: "Falha ao encaminhar parte do auxiliar ao worker" },
      { status: 500 }
    );
  }
}
