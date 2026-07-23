import { NextRequest, NextResponse } from "next/server";
import { fetchWorker } from "@/lib/worker";

export async function POST(request: NextRequest) {
  try {
    const body = await request.arrayBuffer();
    const response = await fetchWorker(
      "/api/processar",
      {
        method: "POST",
        headers: {
          "Content-Type": request.headers.get("content-type") || "multipart/form-data",
        },
        body,
      },
      600_000 // 10 min — arquivos grandes
    );
    const text = await response.text();
    return new NextResponse(text, {
      status: response.status,
      headers: {
        "Content-Type": response.headers.get("content-type") || "application/json",
      },
    });
  } catch {
    return NextResponse.json(
      { error: "Falha ao encaminhar processamento ao worker" },
      { status: 500 }
    );
  }
}
