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
  } catch (e) {
    // A mensagem antiga era sempre "Falha ao finalizar chunks no worker" — e em
    // 10/11/2026 isso custou caro: o worker recebeu as 47 partes, montou 2,3 GB,
    // extraiu 5,7 GB e tocou a migração, mas a espera aqui estourou antes e o
    // operador leu que o worker tinha falhado. Passou a tarde achando que o
    // servidor estava fora. Timeout e falha de verdade agora têm textos diferentes.
    const timeout = e instanceof Error && (e.name === "TimeoutError" || e.name === "AbortError");
    return NextResponse.json(
      {
        error: timeout
          ? "O worker demorou a responder ao finalizar. A migração pode ter começado mesmo assim — confira a lista de migrações antes de reenviar."
          : "Falha ao finalizar chunks no worker",
      },
      { status: timeout ? 504 : 500 }
    );
  }
}
