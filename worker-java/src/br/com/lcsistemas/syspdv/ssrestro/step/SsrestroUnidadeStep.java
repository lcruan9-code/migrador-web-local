package br.com.lcsistemas.syspdv.ssrestro.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SS RESTRO ({@code dbo.Produtos.UNA}) → {@code lc_sistemas.unidade}.
 *
 * <p><b>Cuidado com o nome "Unidade" nesta origem.</b> A tabela {@code dbo.Unidades} é a
 * <i>loja</i> (RESTAURANTE RECANTO DO SABOR, com CNPJ e endereço), e
 * {@code Produtos_Inventários.Unidade} é a loja do inventário. A unidade de medida mora na
 * coluna {@code Produtos.UNA} ({@code varchar(2)}) — e {@code UNE} é a unidade de entrada.
 *
 * <p>As 36 primeiras unidades são o seed do LC e ficam intactas; só entra o que a origem tem
 * e o seed não (contrato, seção 2). Na base de referência os 276 produtos são todos
 * {@code 'UN'}, que já é de fábrica, então este step insere zero — e isso está certo.
 */
public class SsrestroUnidadeStep extends StepBase {

    /** Linhas fixas do LC na tabela unidade. */
    private static final int FIXAS = 36;

    /** Quando o produto não diz a unidade, assume-se a mais comum do varejo. */
    static final String PADRAO = "UN";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI unidade");

        Set<String> jaExistem = descricoesDoDestino(my);

        Set<String> cols = probeColumns(origem,
            SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(SsrestroProdutoStep.TABELA));

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT " + SsrestroUtil.txt(cols, "p", "UNA", "una", 10)
              + " FROM " + SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(SsrestroProdutoStep.TABELA) + " p");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
              + "datahora_alteracao, ativo) VALUES (?, '', 1, CURRENT_TIMESTAMP, '1')");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String una = SsrestroUtil.txt(rs, "una").toUpperCase();
                if (una.isEmpty()) continue;

                String desc = fit(una, 10);
                if (jaExistem.contains(desc) || !vistos.add(desc)) continue;

                pst.setString(1, desc);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Produtos.UNA: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(UPPER) → unidade.id, relendo o destino para que o seed também case.
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaUnidadeSsrestro", mapa);
        contarInseridos(ctx, ins);
    }

    private Set<String> descricoesDoDestino(Connection my) {
        Set<String> jaExistem = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(1);
                if (d != null) jaExistem.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] unidades fixas: " + e.getMessage());
        } finally { close(rs); close(st); }
        return jaExistem;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS,
                   "rollback SsrestroUnidadeStep");
    }
}
