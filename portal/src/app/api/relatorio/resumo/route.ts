import { NextRequest } from "next/server";
import { proxyJson } from "@/lib/relatorioProxy";

/** Indicadores agregados do dashboard. Aceita senha de admin ou token de API. */
export async function GET(request: NextRequest) {
  return proxyJson(request, "/api/relatorio/resumo");
}
