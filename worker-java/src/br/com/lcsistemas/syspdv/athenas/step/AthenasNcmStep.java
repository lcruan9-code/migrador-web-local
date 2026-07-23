package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * ATHENAS C000025.classificacao_fiscal → lc_sistemas.ncm.
 * Remove '.', só insere quando length=8 e numérico&gt;0. DISTINCT por código.
 *
 * <p>ATENÇÃO: a tabela {@code ncm} NÃO tem coluna {@code datahora_alteracao}
 * (conferido em banco_novo.sql) — por isso ela não entra no INSERT.
 */
public class AthenasNcmStep extends AthenasStepBase {

    @Override public String getNome() { return "NcmStep"; }

    /** Remove pontos e mantém só dígitos do NCM. */
    static String normNcm(String raw) {
        return digits(raw);
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        Set<String> ncms = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            // Lê como VARCHAR (NUNCA comparar coluna texto com número no Firebird).
            rs = st.executeQuery("SELECT DISTINCT classificacao_fiscal FROM C000025");
            while (rs.next()) {
                String n = normNcm(sCol(rs, "classificacao_fiscal"));
                if (n.length() == 8 && numVal(n) > 0) ncms.add(n);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000025.classificacao_fiscal: " + e.getMessage(), e);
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
