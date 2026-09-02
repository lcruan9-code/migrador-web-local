package br.com.lcsistemas.syspdv.gerado.microtec_teste.step;

import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import java.sql.*;

/**
 * GERADO PELA MIA a partir do schema de MICROTEC_TESTE. Origem: produtos
 *
 *   descricao              -> nome
 *
 * REVISE ANTES DE PRODUCAO: a MIA acerta o nome do campo, nao a regra de
 * negocio da origem (registro logicamente excluido, multiempresa, moeda com
 * fator de conversao).
 */
public class Microtec_testeProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto WHERE id > 0");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 1",
                   "reset AI produto");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "CAST(descricao AS VARCHAR(255) CHARACTER SET OCTETS) AS descricao " +
                "FROM produtos"
            );
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto (`nome`) VALUES (?)");

            while (rs.next()) {
                try {
                    pst.setString(1, octets(rs, "descricao"));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    LOG.warning("[Microtec_testeProdutoStep] linha ignorada: " + e.getMessage());
                    guardarAmostraErro(ctx, "produto: " + e.getMessage());
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos: " + e.getMessage(), e);
        } finally {
            close(rs); close(st); close(pst);
        }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                   "DELETE FROM lc_sistemas.produto WHERE id > 0",
                   "rollback Microtec_testeProdutoStep");
    }
}
