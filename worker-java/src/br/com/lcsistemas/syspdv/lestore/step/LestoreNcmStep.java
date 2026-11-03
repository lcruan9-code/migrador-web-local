package br.com.lcsistemas.syspdv.lestore.step;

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
 * LE STORE (Postgres {@code public.materiais.ncm}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O LE STORE não tem tabela de NCM: o código mora no próprio produto. Entram só os de
 * <b>8 dígitos</b>, que é o NCM completo — na base de referência, 162 dos 168 produtos. Os
 * outros <b>6</b> trazem 4 dígitos ({@code 0104}, {@code 0101}), que é capítulo/posição, não
 * NCM; eles ficam com {@code id_ncm} nulo em vez de virarem um NCM inválido no cadastro do
 * cliente. É o {@code where length(ncm)=8} do script do setor.
 */
public class LestoreNcmStep extends StepBase {

    static final String CHAVE_MAPA = "mapaNcmLestore";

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
            rs = st.executeQuery("SELECT DISTINCT ncm FROM materiais WHERE ncm IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String ncm = LeUtil.digitos(rs.getString(1));
                if (ncm.length() != 8) { if (!ncm.isEmpty()) ignorados++; continue; }
                if (!vistos.add(ncm)) continue;
                pst.setString(1, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo materiais.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) mapa.put(rm.getString(2), Integer.valueOf(rm.getInt(1)));
        } catch (SQLException e) {
            LOG.warning("[LestoreNcmStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[LestoreNcmStep] inseridos=" + ins
            + " codigo(s) fora do padrao de 8 digitos=" + ignorados);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ignorados);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
            "rollback LestoreNcmStep");
    }
}
