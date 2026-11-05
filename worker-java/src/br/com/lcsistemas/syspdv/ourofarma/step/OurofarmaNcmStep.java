package br.com.lcsistemas.syspdv.ourofarma.step;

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
 * VSM ({@code produtos.NBM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>A origem não tem tabela de NCM: o código mora no próprio produto, em {@code NBM}
 * {@code varchar(10)}. Medido: 28.766 produtos com algo preenchido, <b>28.723 com exatamente
 * 8 dígitos</b>, e apenas <b>645 códigos distintos</b>. Os 25.649 produtos sem NCM caem no
 * NCM 1 do LC, que é o padrão.
 *
 * <p><b>As colunas são as do {@code .txt} do setor</b>, conferidas no {@code banco_novo.sql}.
 * Em particular a {@code ncm} <b>não tem</b> {@code datahora_alteracao} — foi exatamente essa
 * coluna, copiada de outro sistema, que derrubou a migração do PRODO.
 *
 * <p>Deixa {@code ctx["mapaNcmOurofarma"]} ligando o <b>código</b> ao id do LC.
 */
public class OurofarmaNcmStep extends StepBase {

    private static final int NCM_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaNcmOurofarma";

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCM_FIXOS + 1),
                   "reset AI ncm");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT TRIM(NBM) AS NBM FROM " + OfUtil.SCHEMA + ".produtos "
                + "WHERE CHAR_LENGTH(TRIM(NBM)) = 8 AND TRIM(NBM) REGEXP '^[0-9]{8}$' "
                + "ORDER BY NBM");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = OfUtil.txt(rs.getString("NBM"));
                if (codigo.isEmpty() || mapa.containsKey(codigo)) continue;
                try {
                    pst.setString(1, fit(codigo, 10));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NBM de produtos: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS, "rollback ncm");
    }
}
