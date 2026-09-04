package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * GALAGO PRODUTOS.CODIGONCM (distinct, 8 dígitos após limpeza) → lc_sistemas.ncm.
 * Espelha o bloco NCM do .txt: padronização
 * {@code replace(replace(replace(replace(replace(replace(codigoncm," ",''),',',''),'.',''),'C',''),'R',''),'G','')}
 * seguida do filtro {@code length(codigoncm)=8}. Só o código; ex/descricao/aliquotas em
 * branco, ativo 1 (sem coluna datahora_alteracao — ncm não tem, conferido em banco_novo.sql).
 */
public class GalagoNcmStep extends GalagoStepBase {

    @Override public String getNome() { return "NcmStep"; }

    /** Mesma padronização do .txt: remove espaço, vírgula, ponto e as letras C/R/G soltas. */
    private static String padronizarNcm(String raw) {
        if (raw == null) return "";
        return raw.trim()
            .replace(" ", "").replace(",", "").replace(".", "")
            .replace("C", "").replace("R", "").replace("G", "");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        Set<String> ncms = new LinkedHashSet<>();
        try (Statement st = fb.createStatement();
             ResultSet rs = st.executeQuery("SELECT CODIGONCM FROM PRODUTOS GROUP BY CODIGONCM")) {
            while (rs.next()) {
                String n = padronizarNcm(sCol(rs, "CODIGONCM"));
                // length(codigoncm)=8 AND codigoncm>0 no .txt: exige 8 dígitos e não-zero.
                if (n.length() == 8 && digits(n).length() == 8 && !"00000000".equals(n)) ncms.add(n);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CODIGONCM: " + e.getMessage(), e);
        }

        int ins = 0, err = 0;
        try (PreparedStatement pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, aliquota_internacional, " +
                "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, null, null, '', '', 1)")) {
            for (String n : ncms) {
                try { pst.setString(1, n); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "ncm " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo ncm: " + e.getMessage(), e);
        }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback NcmStep");
    }
}
