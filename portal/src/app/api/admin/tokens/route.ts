import { NextRequest } from "next/server";
import { proxyJson, proxyPost } from "@/lib/relatorioProxy";

/** Lista os tokens de API (sem o segredo — o worker só devolve prefixo e atividade). */
export async function GET(request: NextRequest) {
  return proxyJson(request, "/api/admin/tokens");
}

/** Cria ou revoga token. Só a senha de admin passa aqui — token não gerencia token. */
export async function POST(request: NextRequest) {
  return proxyPost(request, "/api/admin/tokens");
}
