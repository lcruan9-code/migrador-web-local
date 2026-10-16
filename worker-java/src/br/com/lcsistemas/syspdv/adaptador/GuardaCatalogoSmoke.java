package br.com.lcsistemas.syspdv.adaptador;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.versao.VersaoFirebird;

import java.util.List;

/**
 * Smoke da guarda de integridade do {@link FabricaMigracao}.
 *
 * <p>O portal passou a listar também os sistemas do CATÁLOGO (conhecidos por
 * script manual, ainda sem mapeamento em Java). Antes, um nome desconhecido caía
 * no adaptador padrão e rodava os steps do SYSPDV num banco de outro sistema —
 * o pior desfecho possível: dado errado com cara de migração bem-sucedida.
 * Este teste fixa as duas pontas: SYSPDV continua usando o caminho padrão e
 * qualquer outro nome falha na hora, com recado claro.
 */
public class GuardaCatalogoSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        // 1) SYSPDV — único que legitimamente usa o adaptador padrão
        try {
            List<AdaptadorMigracao> m = montar("syspdv");
            check(m != null && m.size() == 1, "syspdv monta 1 adaptador (caminho padrão preservado)");
            check(m.get(0) instanceof MigracaoSyspdv, "syspdv -> MigracaoSyspdv");
        } catch (Exception e) {
            check(false, "syspdv NAO deveria falhar, mas veio: " + e.getMessage());
        }

        // 2) Sistemas do catálogo — devem falhar imediatamente, com mensagem clara
        // "interage" saiu desta lista em 2026-09, "nex" e "alterdata" em 2026-10: passaram a
        // ter steps proprios e foram promovidos (fora de SEM_VALIDACAO_EM_BANCO_REAL no worker
        // + status "ok" no catalogo do portal). Sistema promovido tem que sair daqui, senao o
        // smoke cobra do worker que ele recuse o que agora sabe migrar.
        for (String catalogado : new String[]{"nextsoft", "shop9", "acesse", "hipermini"}) {
            try {
                montar(catalogado);
                check(false, catalogado + " deveria ter sido recusado pela guarda");
            } catch (IllegalStateException e) {
                String msg = e.getMessage() == null ? "" : e.getMessage();
                check(msg.contains("catálogo") && msg.contains("setor de migração"),
                      catalogado + " recusado com recado claro");
            } catch (Exception e) {
                check(false, catalogado + " falhou com exceção inesperada: " + e);
            }
        }

        // 3) Sistema vazio (job antigo sem o campo) mantém o comportamento antigo
        try {
            List<AdaptadorMigracao> m = montar("");
            check(m != null && m.size() == 1, "sistema vazio continua no adaptador padrão");
        } catch (Exception e) {
            check(false, "sistema vazio NAO deveria falhar: " + e.getMessage());
        }

        conferirCoerenciaComOCatalogo();

        System.out.println(falhas == 0 ? "\nSMOKE OK — guarda do catálogo conforme.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static List<AdaptadorMigracao> montar(String sistema) {
        MigracaoConfig cfg = new MigracaoConfig();
        cfg.setSistema(sistema);
        return FabricaMigracao.getMigradores(
            VersaoFirebird.DESCONHECIDA, new MigracaoContext(cfg), null, null);
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }

    /**
     * O worker e o portal precisam contar a mesma historia sobre cada sistema.
     *
     * Sao duas fontes separadas: a lista SEM_VALIDACAO_EM_BANCO_REAL no Java e o
     * status no catalogo do portal. Se alguem promove um sistema num lugar e esquece
     * do outro, o portal anuncia migracao automatica e o worker recusa — ou mostra
     * tarja de script manual num sistema que ja migra sozinho. Nos dois casos quem
     * descobre e o operador, no meio do trabalho.
     *
     * Sem o portal por perto (worker espelhado sozinho), a checagem e pulada: nao e
     * motivo para reprovar um deploy.
     */
    private static void conferirCoerenciaComOCatalogo() {
        java.io.File catalogo = new java.io.File("../portal/src/lib/sistemasCatalogados.ts");
        if (!catalogo.isFile()) {
            System.out.println("  --   catalogo do portal nao encontrado aqui; coerencia nao conferida");
            return;
        }
        try {
            String texto = new String(java.nio.file.Files.readAllBytes(catalogo.toPath()),
                                      java.nio.charset.StandardCharsets.UTF_8);
            for (String sis : FabricaMigracao.sistemasSemValidacaoEmBancoReal()) {
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("value:\\s*\"" + sis + "\"[^\\n]*")
                        .matcher(texto);
                if (!m.find()) {
                    check(false, sis + " bloqueado no worker mas ausente do catalogo do portal");
                    continue;
                }
                check(!m.group().contains("status: \"ok\""),
                      sis + " bloqueado no worker e sem tarja de pronto no portal");
            }
        } catch (Exception e) {
            check(false, "nao consegui ler o catalogo do portal: " + e.getMessage());
        }
    }
}
