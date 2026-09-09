import { NextRequest } from "next/server";
import { proxyJson } from "@/lib/relatorioProxy";

/**
 * Status de um job para consumo externo: responde tanto do que está em execução quanto do que já
 * terminou (o `/api/status/{id}` público só conhece o primeiro caso).
 */
export async function GET(
  request: NextRequest,
  { params }: { params: Promise<{ jobId: string }> }
) {
  const { jobId } = await params;
  return proxyJson(request, `/api/relatorio/status/${encodeURIComponent(jobId)}`);
}
