package br.com.lcsistemas.syspdv.gerado.microtech.step;

import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import java.sql.*;

/**
 * GERADO PELA MIA a partir do schema de MICROTECH. Origem: frn
 *
 *   rs                     -> nome
 *   fn                     -> apelido
 *   cnpj                   -> cpf_cnpj
 *   fone1                  -> telefone
 *   email                  -> email
 *   num                    -> numero
 *
 * REVISE ANTES DE PRODUCAO: a MIA acerta o nome do campo, nao a regra de
 * negocio da origem (registro logicamente excluido, multiempresa, moeda com
 * fator de conversao).
 */
public class MicrotechFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 0");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 1",
                   "reset AI fornecedor");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "CAST(rs AS VARCHAR(255) CHARACTER SET OCTETS) AS rs, " +
                "CAST(fn AS VARCHAR(255) CHARACTER SET OCTETS) AS fn, " +
                "CAST(cnpj AS VARCHAR(255) CHARACTER SET OCTETS) AS cnpj, " +
                "CAST(fone1 AS VARCHAR(255) CHARACTER SET OCTETS) AS fone1, " +
                "CAST(email AS VARCHAR(255) CHARACTER SET OCTETS) AS email, " +
                "CAST(num AS VARCHAR(255) CHARACTER SET OCTETS) AS num " +
                "FROM frn"
            );
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.fornecedor (`nome`, `apelido`, `cpf_cnpj`, `telefone`, `email`, `numero`) VALUES (?, ?, ?, ?, ?, ?)");

            while (rs.next()) {
                try {
                    pst.setString(1, octets(rs, "rs"));
                    pst.setString(2, octets(rs, "fn"));
                    pst.setString(3, octets(rs, "cnpj"));
                    pst.setString(4, octets(rs, "fone1"));
                    pst.setString(5, octets(rs, "email"));
                    pst.setString(6, octets(rs, "num"));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    LOG.warning("[MicrotechFornecedorStep] linha ignorada: " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor: " + e.getMessage());
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo frn: " + e.getMessage(), e);
        } finally {
            close(rs); close(st); close(pst);
        }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                   "DELETE FROM lc_sistemas.fornecedor WHERE id > 0",
                   "rollback MicrotechFornecedorStep");
    }
}
