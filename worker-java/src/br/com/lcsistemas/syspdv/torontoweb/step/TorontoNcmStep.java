package br.com.lcsistemas.syspdv.torontoweb.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * TORONTO WEB (MySQL {@code produto.NCM}) → {@code lc_sistemas.ncm}.
 *
 * <p><b>O NCM sai do PRODUTO, não da tabela de referência.</b> A origem traz uma
 * {@code tabelancm} com <b>11.139</b> linhas, que é a tabela oficial inteira — migrá-la
 * encheria o destino com 11 mil NCMs que o cliente não usa. MEDIDO em 16/12/2026: os
 * 1.079 produtos usam <b>80</b> NCMs distintos de 8 dígitos.
 *
 * <p><b>Por que ler do produto e não da tabelancm:</b> 17 produtos usam o NCM
 * {@code 65061090}, que <b>não existe na tabelancm</b> da origem. Lendo da tabela de
 * referência esses 17 ficariam sem NCM; lendo do produto, entram.
 */
public class TorontoNcmStep extends StepBase {

    /** Quantos NCM o LC traz de fábrica. */
    private static final int FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = "
            + (FIXOS + 1), "reset AI ncm");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT TRIM(p.NCM) AS ncm FROM produto p"
              + " WHERE CHAR_LENGTH(TRIM(p.NCM)) = 8 AND TRIM(p.NCM) <> '00000000'"
              + " ORDER BY 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional,"
              + " aliquota_internacional, aliquota_estadual, aliquota_municipal,"
              + " vigenciainicio, vigenciafim, chave, versao, ativo)"
              + " VALUES (?,'','',0.000,0.000,0.000,0.000,NULL,NULL,'','',1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String ncm = TorontoUtil.s(rs.getString(1));
                if (ncm.length() != 8) continue;
                try {
                    pst.setString(1, fit(ncm, 8));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(ncm, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] ncm=" + ncm + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NCM do produto: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaNcmToronto", mapa);
        LOG.info("[" + getNome() + "] NCMs distintos em uso pelos produtos=" + ins);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXOS, "rollback TorontoNcmStep");
    }
}
