import { NextResponse } from "next/server";
import { baixarBaseAnexo } from "@/lib/lcPortal";

// GET /api/solicitacao/{id}/base — baixa a base ANEXADA na solicitação e devolve para download.
export async function GET(_req: Request, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  try {
    const { buffer, filename, contentType } = await baixarBaseAnexo(id);
    return new NextResponse(new Uint8Array(buffer), {
      headers: {
        "Content-Type": contentType,
        "Content-Disposition": `attachment; filename="${filename}"`,
      },
    });
  } catch (error: unknown) {
    const message = error instanceof Error ? error.message : "Erro ao baixar a base no Portal LC";
    return NextResponse.json({ error: message }, { status: 500 });
  }
}
