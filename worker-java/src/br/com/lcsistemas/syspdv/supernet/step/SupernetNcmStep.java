package br.com.lcsistemas.syspdv.supernet.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SUPERNET ({@code supernet_produtos.ncm}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O NCM que vale é o gravado no produto, não o da tabela {@code supernet_ncm}: aquela tem
 * 10.076 linhas e é a tabela nacional que o SUPERNET distribui com o sistema, não o cadastro
 * deste cliente.
 *
 * <p><b>"00000000" não é NCM, é a ausência dele.</b> Medido nesta base: dos 6.314 produtos,
 * 4.387 têm {@code ncm = '00000000'}, 1.652 têm um NCM de 8 dígitos de verdade, 221 estão
 * vazios e 54 têm 3 a 7 dígitos (capítulo/posição, não NCM). Entram só os 8 dígitos não-zerados
 * — é o {@code where length(ncm)=8 and ncm > 0} do script do setor. Sem o {@code > 0} o cadastro
 * do cliente ganharia um NCM zerado com 4.387 produtos pendurados nele, que o validador da NF-e
 * rejeita.
 */
public class SupernetNcmStep extends StepBase {

    static final String CHAVE_MAPA = "mapaNcmSupernet";

    private static final int DIGITOS_NCM = 8;

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0, ignorados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT ncm FROM supernet_produtos WHERE "
                + SnUtil.VIVO + " AND ncm IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String ncm = SnUtil.digitos(rs.getString(1));
                if (!SnUtil.codigoUtil(ncm, DIGITOS_NCM)) {
                    if (!ncm.isEmpty()) ignorados++;
                    continue;
                }
                if (!vistos.add(ncm)) continue;
                pst.setString(1, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_produtos.ncm: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) {
                String cod = rm.getString(2);
                if (cod != null) mapa.put(cod.trim(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[SupernetNcmStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[SupernetNcmStep] inseridos=" + ins
            + " codigo(s) descartados (zerados ou fora de 8 digitos)=" + ignorados);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ignorados);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
            "rollback SupernetNcmStep");
    }
}
