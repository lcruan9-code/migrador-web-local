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
 * LE STORE (Postgres {@code public.unidades}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Na origem {@code uni_003} é a sigla (varchar 6, "UN") e {@code uni_002} o nome por extenso
 * (varchar 15, "UNIDADE") — o inverso do que os nomes sugerem. O script do setor casa por
 * {@code uni_003}, e é isso que vira {@code unidade.descricao} no LC.
 *
 * <p>O destino já vem com <b>36</b> unidades de fábrica (contrato §2): este step só acrescenta as
 * que faltam e reaproveita as existentes.
 *
 * <p><b>Duas unidades da origem podem virar uma só.</b> Na base de referência {@code uni_001} 1 e
 * 4 têm a mesma sigla; o mapa manda as duas para o mesmo id do LC, que é o certo — o script faz o
 * mesmo com o {@code group by uni_003}.
 */
public class LestoreUnidadeStep extends StepBase {

    static final String CHAVE_MAPA = "mapaUnidadeLestore";

    /** {@code unidade.descricao} é varchar(10) no destino; a origem já entrega no máximo 6. */
    private static final int MAX_DESC = 10;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Set<String> existentes = new HashSet<String>();
        Statement se = null; ResultSet re = null;
        try {
            se = my.createStatement();
            re = se.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (re.next()) {
                String d = re.getString(1);
                if (d != null) existentes.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[LestoreUnidadeStep] existentes: " + e.getMessage());
        } finally { close(re); close(se); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT uni_003, uni_002 FROM unidades WHERE length(trim(uni_003)) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 1, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String desc = fit(rs.getString(1), MAX_DESC);
                if (desc.isEmpty()) continue;
                String chave = desc.toUpperCase();
                if (existentes.contains(chave) || !vistos.add(chave)) continue;
                String nome = fit(rs.getString(2), 30);
                pst.setString(1, desc);
                pst.setString(2, nome.isEmpty() ? desc : nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidades: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> porDescricao = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) porDescricao.put(d.trim().toUpperCase(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[LestoreUnidadeStep] porDescricao: " + e.getMessage());
        } finally { close(rm); close(sm); }

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT uni_001, uni_003 FROM unidades WHERE uni_003 IS NOT NULL");
            while (rg.next()) {
                Integer uni = toIntOrNull(rg.getString(1));
                Integer id  = porDescricao.get(fit(rg.getString(2), MAX_DESC).toUpperCase());
                if (uni != null && id != null) mapa.put(uni, id);
            }
        } catch (SQLException e) {
            LOG.warning("[LestoreUnidadeStep] mapa unidades: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[LestoreUnidadeStep] inseridas=" + ins + " mapeadas=" + mapa.size());
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
            "rollback LestoreUnidadeStep");
    }
}
