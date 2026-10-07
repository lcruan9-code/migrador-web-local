import { NextResponse } from "next/server";
import { getSolicitacao } from "@/lib/lcPortal";

// GET /api/solicitacao/{id} — puxa os dados da solicitação no Portal LC.
export async function GET(_req: Request, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  try {
    const solicitacao = await getSolicitacao(id);
    if (!solicitacao) {
      return NextResponse.json({ error: `Solicitação ${id} não encontrada` }, { status: 404 });
    }
    return NextResponse.json(solicitacao);
  } catch (error: unknown) {
    const message = error instanceof Error ? error.message : "Erro ao consultar o Portal LC";
    return NextResponse.json({ error: message }, { status: 500 });
  }
}
