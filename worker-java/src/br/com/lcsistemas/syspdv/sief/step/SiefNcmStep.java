package br.com.lcsistemas.syspdv.sief.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * SIEF PRODUTOS.CLASSIFICACAOFISCAL (distinct, length=8 após tirar pontos) → lc_sistemas.ncm.
 * Espelha o bloco NCM do SCRIPT.txt.
 *
 * <p>Colunas do INSERT conferidas em banco_novo.sql: a tabela ncm tem
 * (codigo, ex, descricao, aliquota_nacional, aliquota_internacional, aliquota_estadual,
 * aliquota_municipal, vigenciainicio, vigenciafim, chave, versao, ativo) — NÃO tem
 * datahora_alteracao.
 */
public class SiefNcmStep extends SiefStepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        Set<String> ncms = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CLASSIFICACAOFISCAL FROM PRODUTOS");
            while (rs.next()) {
                String n = digits(sCol(rs, "CLASSIFICACAOFISCAL")); // tira pontos
                if (n.length() == 8 && numVal(n) > 0) ncms.add(n);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CLASSIFICACAOFISCAL: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, aliquota_internacional, " +
                "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, null, null, '', '', 1)");
            for (String n : ncms) {
                try { pst.setString(1, fit(n, 10)); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "ncm " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo ncm: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback NcmStep");
    }
}
