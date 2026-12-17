package br.com.lcsistemas.syspdv.hiper;

/**
 * Fixa a adaptação do HIPER às duas gerações de schema.
 *
 * <p>O caso que este smoke existe para travar: a geração ANTIGA não tem {@code excluido}
 * em nenhuma das 14 tabelas nem {@code produto.codigo}. Em 16/09/2026 o job 42bc2ae8
 * morreu com {@code Invalid column name 'excluido'} depois de restaurar 549 MB e migrar
 * seis steps. Se alguém reintroduzir o filtro fixo, isto quebra antes de chegar ao cliente.
 *
 * <p>Testa os fragmentos de SQL, não a sondagem: o que decide é o texto que vai para o
 * banco, e ele pode ser verificado sem container nenhum.
 */
public class HiperVarianteSmoke {

    /**
     * O molde da expressao: o campo preferido, e o {@code id_produto} quando ele vem vazio.
     *
     * <p>O id de reserva entrou em 17/12/2026: no backup do cliente de 16/12 a
     * {@code referencia_interna_produto} estava vazia em 7.342 das 7.355 linhas e quase todo
     * o cadastro ia para o LC <b>sem codigo nenhum</b>. O {@code id_produto} e' o que a tela
     * do Hiper mostra como codigo do produto.
     */
    private static final String COALESCE_ID =
        "COALESCE(NULLIF(LTRIM(RTRIM(@)), ''), CAST(p.id_produto AS VARCHAR(60)))";

    private static int falhas = 0;

    public static void main(String[] args) {
        aGeracaoNova();
        aGeracaoAntiga();
        oCasoInesperado();
        oSqlMontadoFechaSintaxe();

        System.out.println(falhas == 0 ? "\nSMOKE OK — variantes do HIPER conformes.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void aGeracaoNova() {
        System.out.println("=== geracao NOVA (tem as duas colunas) ===");
        HiperVariante v = HiperVariante.paraTeste(true, true);
        check(v.temExcluido(), "reconhece que tem excluido");
        check(v.temCodigoProduto(), "reconhece que tem produto.codigo");
        eq(" AND v.excluido = 0 ", v.filtroExcluido("AND", "v."), "filtro com alias");
        eq(" WHERE excluido = 0 ", v.filtroExcluido("WHERE", ""),  "filtro sem alias");
        eq(COALESCE_ID.replace("@", "CAST(p.codigo AS VARCHAR(60))"), v.exprCodigoProduto(),
           "codigo vem de produto.codigo, com id_produto de reserva");
        check(v.descricao().contains("NOVA"), "descricao diz NOVA");
    }

    private static void aGeracaoAntiga() {
        System.out.println("\n=== geracao ANTIGA (o backup que quebrou) ===");
        HiperVariante v = HiperVariante.paraTeste(false, false);
        eq("", v.filtroExcluido("AND", "v."), "sem excluido o filtro SOME (nao vira 'AND 1=1')");
        eq("", v.filtroExcluido("WHERE", ""),  "idem sem alias");
        eq(COALESCE_ID.replace("@", "CAST(p.referencia_interna_produto AS VARCHAR(60))"), v.exprCodigoProduto(),
           "codigo cai em referencia_interna_produto");
        check(v.descricao().contains("ANTIGA"), "descricao diz ANTIGA");
        check(v.descricao().contains("referencia_interna_produto"),
              "descricao diz de onde veio o codigo — o operador precisa saber");
    }

    private static void oCasoInesperado() {
        System.out.println("\n=== combinacao que nenhum backup em maos produz ===");
        HiperVariante v = HiperVariante.paraTeste(true, false);
        eq(" AND excluido = 0 ", v.filtroExcluido("AND", ""), "usa o que achou: filtra");
        eq(COALESCE_ID.replace("@", "CAST(p.referencia_interna_produto AS VARCHAR(60))"), v.exprCodigoProduto(),
           "usa o que achou: sem produto.codigo");
        check(v.descricao().contains("MISTA"), "avisa que e' combinacao desconhecida");
    }

    private static void oSqlMontadoFechaSintaxe() {
        System.out.println("\n=== o SQL montado nas duas geracoes ===");
        // Reproduz a montagem real do carregarEstoque, que e' a mais delicada: o filtro
        // carrega o proprio WHERE, entao some inteiro quando a coluna nao existe.
        for (boolean tem : new boolean[]{true, false}) {
            HiperVariante v = HiperVariante.paraTeste(tem, tem);
            String sql = "SELECT id_produto, SUM(quantidade) q FROM dbo.saldo_estoque"
                       + v.filtroExcluido("WHERE", "") + " "
                       + "GROUP BY id_produto, id_variacao";
            String rot = tem ? "nova" : "antiga";
            check(!sql.contains("WHERE  GROUP"), rot + ": nao sobra WHERE orfao");
            check(!sql.contains("excluidoGROUP") && !sql.contains("0GROUP"),
                  rot + ": nao cola o filtro no GROUP BY");
            check(sql.contains("GROUP BY"), rot + ": GROUP BY preservado");
            check(tem == sql.contains("excluido"), rot + ": filtro presente so' quando a coluna existe");
        }

        // E o JOIN, que fica no meio da consulta e nao pode grudar no WHERE seguinte.
        for (boolean tem : new boolean[]{true, false}) {
            HiperVariante v = HiperVariante.paraTeste(tem, tem);
            String sql = "FROM dbo.produto p LEFT JOIN dbo.produto_variacao v ON v.id_produto = p.id_produto"
                       + v.filtroExcluido("AND", "v.") + " "
                       + "WHERE LEN(p.nome) >= 1";
            String rot = tem ? "nova" : "antiga";
            check(sql.contains(" WHERE LEN"), rot + ": WHERE do join continua separado");
            check(!sql.contains("id_produtoAND"), rot + ": filtro nao cola no ON");
        }
    }

    private static void eq(String esperado, String obtido, String msg) {
        boolean ok = esperado.equals(obtido);
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg
            + (ok ? "" : "  (esperava \"" + esperado + "\", veio \"" + obtido + "\")"));
        if (!ok) falhas++;
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}
