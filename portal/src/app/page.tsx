/**
 * Rota principal do portal — agora é o ASSISTENTE guiado em etapas (tema claro LC).
 *
 * A tela anterior continua disponível, intacta, em `/classico`.
 * A implementação vive em `app/_assistente/AssistenteMigracao.tsx` (a pasta com
 * "_" não gera rota), compartilhada com `/assistente`.
 *
 * O back-end (rotas `app/api/*` e o worker Java) NÃO foi alterado.
 */

import AssistenteMigracao from "./_assistente/AssistenteMigracao";

export default function Home() {
  return <AssistenteMigracao />;
}
