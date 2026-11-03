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
 * LE STORE (Postgres {@code public.materiais.cest}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Como o NCM, o CEST mora no produto. Entram só os de <b>7 dígitos</b> — na base de
 * referência 155 dos 168 produtos têm CEST e 13 não têm nenhum.
 *
 * <p>A origem <i>tem</i> uma tabela {@code ncm_cest} (1.317 linhas) com a descrição oficial, mas
 * ela é a tabela nacional que o LE STORE distribui, não o cadastro do cliente: o que o produto
 * usa é o código gravado nele. O destino recebe o par com {@code ncm = '00000000'} e descrição
 * vazia, como o script do setor faz — quem preenche a descrição depois é a tabela do próprio LC.
 */
public class LestoreCestStep extends StepBase {

    static final String CHAVE_MAPA = "mapaCestLestore";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT cest FROM materiais WHERE cest IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String cest = LeUtil.digitos(rs.getString(1));
                if (cest.length() != 7 || !vistos.add(cest)) continue;
                pst.setString(1, cest);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo materiais.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) mapa.put(rm.getString(2), Integer.valueOf(rm.getInt(1)));
        } catch (SQLException e) {
            LOG.warning("[LestoreCestStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[LestoreCestStep] inseridos=" + ins);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1",
            "rollback LestoreCestStep");
    }
}
