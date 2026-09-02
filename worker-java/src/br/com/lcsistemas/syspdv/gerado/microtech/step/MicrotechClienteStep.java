package br.com.lcsistemas.syspdv.gerado.microtech.step;

import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import java.sql.*;

/**
 * GERADO PELA MIA a partir do schema de MICROTECH. Origem: cli
 *
 *   nrs                    -> nome
 *   fone                   -> telefone
 *   email                  -> email
 *   num                    -> numero
 *   cpl                    -> complemento
 *
 * REVISE ANTES DE PRODUCAO: a MIA acerta o nome do campo, nao a regra de
 * negocio da origem (registro logicamente excluido, multiempresa, moeda com
 * fator de conversao).
 */
public class MicrotechClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3",
                   "reset AI cliente");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "CAST(nrs AS VARCHAR(255) CHARACTER SET OCTETS) AS nrs, " +
                "CAST(fone AS VARCHAR(255) CHARACTER SET OCTETS) AS fone, " +
                "CAST(email AS VARCHAR(255) CHARACTER SET OCTETS) AS email, " +
                "CAST(num AS VARCHAR(255) CHARACTER SET OCTETS) AS num, " +
                "CAST(cpl AS VARCHAR(255) CHARACTER SET OCTETS) AS cpl " +
                "FROM cli"
            );
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.cliente (`nome`, `telefone`, `email`, `numero`, `complemento`) VALUES (?, ?, ?, ?, ?)");

            while (rs.next()) {
                try {
                    pst.setString(1, octets(rs, "nrs"));
                    pst.setString(2, octets(rs, "fone"));
                    pst.setString(3, octets(rs, "email"));
                    pst.setString(4, octets(rs, "num"));
                    pst.setString(5, octets(rs, "cpl"));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    LOG.warning("[MicrotechClienteStep] linha ignorada: " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente: " + e.getMessage());
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cli: " + e.getMessage(), e);
        } finally {
            close(rs); close(st); close(pst);
        }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                   "DELETE FROM lc_sistemas.cliente WHERE id > 2",
                   "rollback MicrotechClienteStep");
    }
}
