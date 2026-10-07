import { NextResponse } from "next/server";
import { postarMensagem, RESPOSTA_PADRAO } from "@/lib/lcPortal";

// POST /api/solicitacao/{id}/mensagem — posta no chat da solicitação.
// multipart: "arquivo" (o exportacaoTabelas.zip gerado, opcional) e "mensagem" (opcional; usa a padrão).
export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  try {
    const form = await req.formData();
    const texto = (form.get("mensagem") as string) || RESPOSTA_PADRAO;

    const entrada = form.get("arquivo");
    let arquivo: { buffer: Buffer; filename: string } | undefined;
    if (entrada && typeof entrada === "object" && "arrayBuffer" in entrada) {
      const file = entrada as File;
      arquivo = {
        buffer: Buffer.from(await file.arrayBuffer()),
        filename: file.name || `exportacaoTabelas-${id}.zip`,
      };
    }

    const resultado = await postarMensagem(id, texto, arquivo);
    return NextResponse.json({ ok: true, resultado });
  } catch (error: unknown) {
    const message = error instanceof Error ? error.message : "Erro ao postar no Portal LC";
    return NextResponse.json({ error: message }, { status: 500 });
  }
}
