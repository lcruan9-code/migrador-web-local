package br.com.lcsistemas.syspdv.gerado.paiv.step;

import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import java.sql.*;

/**
 * GERADO PELA MIA a partir do schema de PAIV. Origem: ENTIDADE
 *
 *   NOME                   -> nome
 *   NOMEFANTAS             -> apelido
 *   CNPJ                   -> cpf_cnpj
 *   CONTATO                -> complemento
 *   EMAIL                  -> email
 *   FONECOMERC             -> telefone
 *   COD_CIDADE01           -> cidade
 *   END01                  -> logradouro
 *   CEP01                  -> cep
 *   UF01                   -> estado
 *   NUM01                  -> numero
 *
 * REVISE ANTES DE PRODUCAO: a MIA acerta o nome do campo, nao a regra de
 * negocio da origem (registro logicamente excluido, multiempresa, moeda com
 * fator de conversao).
 */
public class PaivClienteStep extends StepBase {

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
                "CAST(NOME AS VARCHAR(255) CHARACTER SET OCTETS) AS NOME, " +
                "CAST(NOMEFANTAS AS VARCHAR(255) CHARACTER SET OCTETS) AS NOMEFANTAS, " +
                "CAST(CNPJ AS VARCHAR(255) CHARACTER SET OCTETS) AS CNPJ, " +
                "CAST(CONTATO AS VARCHAR(255) CHARACTER SET OCTETS) AS CONTATO, " +
                "CAST(EMAIL AS VARCHAR(255) CHARACTER SET OCTETS) AS EMAIL, " +
                "CAST(FONECOMERC AS VARCHAR(255) CHARACTER SET OCTETS) AS FONECOMERC, " +
                "CAST(COD_CIDADE01 AS VARCHAR(255) CHARACTER SET OCTETS) AS COD_CIDADE01, " +
                "CAST(END01 AS VARCHAR(255) CHARACTER SET OCTETS) AS END01, " +
                "CAST(CEP01 AS VARCHAR(255) CHARACTER SET OCTETS) AS CEP01, " +
                "CAST(UF01 AS VARCHAR(255) CHARACTER SET OCTETS) AS UF01, " +
                "CAST(NUM01 AS VARCHAR(255) CHARACTER SET OCTETS) AS NUM01 " +
                "FROM ENTIDADE"
            );
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.cliente (`nome`, `apelido`, `cpf_cnpj`, `complemento`, `email`, `telefone`, `cidade`, `logradouro`, `cep`, `estado`, `numero`) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");

            while (rs.next()) {
                try {
                    pst.setString(1, octets(rs, "NOME"));
                    pst.setString(2, octets(rs, "NOMEFANTAS"));
                    pst.setString(3, octets(rs, "CNPJ"));
                    pst.setString(4, octets(rs, "CONTATO"));
                    pst.setString(5, octets(rs, "EMAIL"));
                    pst.setString(6, octets(rs, "FONECOMERC"));
                    pst.setString(7, octets(rs, "COD_CIDADE01"));
                    pst.setString(8, octets(rs, "END01"));
                    pst.setString(9, octets(rs, "CEP01"));
                    pst.setString(10, octets(rs, "UF01"));
                    pst.setString(11, octets(rs, "NUM01"));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    LOG.warning("[PaivClienteStep] linha ignorada: " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente: " + e.getMessage());
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ENTIDADE: " + e.getMessage(), e);
        } finally {
            close(rs); close(st); close(pst);
        }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                   "DELETE FROM lc_sistemas.cliente WHERE id > 2",
                   "rollback PaivClienteStep");
    }
}
