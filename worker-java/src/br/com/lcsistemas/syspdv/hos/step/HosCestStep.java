package br.com.lcsistemas.syspdv.hos.step;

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
 * HOS ({@code PRODUTOS.CODIGO_CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>O CEST sai do próprio produto, não do cadastro de CEST da origem — é o que o script do
 * setor faz, e evita levar para o cliente os 988 CESTs da tabela quando só 1.519 produtos
 * têm algum.
 *
 * <p><b>O zero à esquerda se perde na origem.</b> {@code CODIGO_CEST} é DOUBLE, então
 * {@code 0300504} está gravado como {@code 300504}. Medido em 10/11/2026: 1.507 produtos com
 * 7 dígitos e 11 com 6, que são justamente esses. {@link HosUtil#cest7} devolve os 7 dígitos.
 */
public class HosCestStep extends StepBase {

    static final String CHAVE_MAPA = "mapaCestHos";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0, descartados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT CODIGO_CEST FROM PRODUTOS "
                + "WHERE CODIGO_CEST IS NOT NULL AND CODIGO_CEST > 0 "
                + "ORDER BY 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) "
                + "VALUES (?, '00000000', '')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cest = HosUtil.cest7(HosUtil.numeroInteiro(rs, 1));
                // Fora ficam os que têm mais de 7 dígitos: na base medida são 10 valores
                // como 1300504, que não são CEST. Completar não resolveria — inventaria.
                if (cest.isEmpty()) { descartados++; continue; }
                if (mapa.containsKey(cest)) continue;

                try {
                    pst.setString(1, fit(cest, 9));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cest, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo PRODUTOS.CODIGO_CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[CestStep] " + ins + " CEST criado(s); " + descartados
            + " valor(es) descartado(s) por nao ter forma de CEST.");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, descartados);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1",
            "rollback cest");
    }
}
