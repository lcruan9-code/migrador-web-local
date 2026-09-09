import { NextRequest } from "next/server";
import { proxyArquivo } from "@/lib/relatorioProxy";

/**
 * Lista de migrações. `formato=json` (padrão), `csv` ou `xlsx`.
 *
 * Usa o proxy binário porque o mesmo caminho pode devolver planilha — tratar .xlsx como texto
 * corromperia o arquivo.
 */
export async function GET(request: NextRequest) {
  return proxyArquivo(request, "/api/relatorio/migracoes");
}
