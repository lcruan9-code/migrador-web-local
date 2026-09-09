import { NextRequest } from "next/server";
import { proxyJson } from "@/lib/relatorioProxy";

/** Uma migração do histórico, com a quebra por step. */
export async function GET(
  request: NextRequest,
  { params }: { params: Promise<{ jobId: string }> }
) {
  const { jobId } = await params;
  return proxyJson(request, `/api/relatorio/migracao/${encodeURIComponent(jobId)}`);
}
