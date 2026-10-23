package br.com.lcsistemas.syspdv.facilsistemas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * FACIL SISTEMAS ({@code FORNECEDORES} marcados como fabricante) &rarr;
 * {@code lc_sistemas.fabricante}.
 *
 * <p>Não há tabela de fabricante: ele é um <b>fornecedor com a marca ligada</b>. O produto
 * aponta pelo {@code PRODUTOS.FABRICANTES_ID}, que guarda um {@code FORNECEDORES_ID} — por
 * isso a chave do mapa é o id do fornecedor, e o nome vem do {@code FORNECEDOR_NOME1}, como
 * no script.
 *
 * <p><b>O {@code FORNECEDOR_FABRICANTE} é um SMALLINT, não texto.</b> O script do setor
 * compara com {@code '-1'} porque ele roda sobre o banco já convertido para MySQL; na origem
 * Firebird a coluna é numérica e o {@code -1} é o "verdadeiro" da convenção Delphi. Aqui o
 * teste é {@code &lt;&gt; 0}: qualquer valor ligado conta, o que cobre tanto a base que grava
 * {@code -1} quanto a que gravasse {@code 1}.
 *
 * <p><b>Na base de referência o resultado é zero:</b> os 203 fornecedores têm
 * {@code FORNECEDOR_FABRICANTE = 0}, nenhum é fabricante. Os produtos ficam com o fabricante
 * 1 de fábrica. O step registra a distribuição no log justamente porque este {@code WHERE}
 * zera o cadastro inteiro (contrato seção 4) — na migração de onde saiu o gabarito ele trouxe
 * 134 fabricantes.
 */
public class FsFabricanteStep extends FsCadastroStep {

    /** Fabricantes que o LC já traz na instalação. */
    private static final int FABRICANTE_FIXOS = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override String tabelaDestino() { return "fabricante"; }
    @Override int registrosFixos()   { return FABRICANTE_FIXOS; }
    @Override String chaveMapa()     { return FsUtil.MAPA_FABRICANTE; }
    @Override String colunas()       { return "nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT FORNECEDORES_ID, FORNECEDOR_NOME1 FROM FORNECEDORES "
             + "WHERE FORNECEDOR_FABRICANTE IS NOT NULL AND FORNECEDOR_FABRICANTE <> 0 "
             + "ORDER BY FORNECEDOR_NOME1";
    }

    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        if (n.isEmpty() || FsUtil.generico(n, GENERICOS)) return "";
        return fit(n, 150);
    }

    /** Os nomes que não identificam marca nenhuma. */
    private static final String[] GENERICOS = { "PADRAO", "DIVERSOS", "GERAL", "NAO IDENTIFICADO" };

    /**
     * A distribuição do {@code FORNECEDOR_FABRICANTE} antes de rodar.
     *
     * <p>É o {@code WHERE} que pode zerar o step sem que ninguém perceba, e o contrato manda
     * registrá-la (seção 4). Sem isto, "fabricante: 0 inserido" parece defeito do código
     * quando é a cara da origem.
     */
    @Override
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        super.prepare(ctx);
        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT FORNECEDOR_FABRICANTE, COUNT(*) FROM FORNECEDORES "
              + "GROUP BY FORNECEDOR_FABRICANTE ORDER BY 2 DESC");
            StringBuilder sb = new StringBuilder();
            while (rs.next()) {
                if (sb.length() > 0) sb.append(" | ");
                sb.append(rs.getString(1)).append("=").append(rs.getInt(2));
            }
            LOG.info("[FsFabricanteStep] FORNECEDOR_FABRICANTE na origem: "
                   + (sb.length() == 0 ? "(nenhuma linha)" : sb.toString())
                   + " — so' entra quem for diferente de 0.");
        } catch (SQLException e) {
            LOG.warning("[FsFabricanteStep] nao consegui medir FORNECEDOR_FABRICANTE: "
                      + e.getMessage());
        } finally { close(rs); close(st); }
    }
}
