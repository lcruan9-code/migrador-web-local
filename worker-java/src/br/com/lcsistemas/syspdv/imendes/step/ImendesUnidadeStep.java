package br.com.lcsistemas.syspdv.imendes.step;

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
 * iMendes ({@code ESTOQUE.UND_V}) → {@code lc_sistemas.unidade}.
 *
 * <p>Como o NCM, a unidade não tem tabela própria no iMendes: é texto na linha do produto
 * ({@code UN}, {@code KG}, {@code CM}, {@code MT} na base do cliente). O step junta os
 * distintos.
 *
 * <p><b>O {@code DELETE} começa no id 36</b>, e não no 1: o {@code banco_novo.sql} traz 36
 * unidades fixas (as do padrão fiscal) e o LC conta com elas. É o mesmo corte que os outros
 * pacotes do worker usam.
 *
 * <p>Acumula entre as lojas pelo mesmo motivo do NCM — ver {@link ImendesNcmStep}.
 */
public class ImendesUnidadeStep extends StepBase {

    /** Unidades fixas que já vêm no banco_novo.sql. */
    private static final int FIXAS = 36;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int empresa = ImendesEmpresaStep.empresaAtual(ctx);

        Map<String, Integer> mapa = mapaUnidade(ctx);
        if (empresa == 1) {
            exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS);
            mapa.clear();
            carregarExistentes(my, mapa);
        }

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT UND_V FROM ESTOQUE WHERE UND_V IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao,"
                + " datahora_alteracao, ativo) VALUES (?, ?, 1.000, CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String un = ImendesUtil.txt(rs, "UND_V").toUpperCase();
                if (un.isEmpty() || mapa.containsKey(un)) continue;
                try {
                    pst.setString(1, fit(un, 45));
                    pst.setString(2, fit(un, 10));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(un, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "unidade " + un + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo UND_V do ESTOQUE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(ImendesUtil.CHAVE_UNIDADE, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /**
     * Carrega as 36 unidades fixas no mapa.
     *
     * <p>Sem isto, "UN" seria inserida de novo e o produto apontaria para a cópia em vez da
     * unidade padrão do LC.
     */
    private void carregarExistentes(Connection my, Map<String, Integer> mapa) {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome FROM lc_sistemas.unidade WHERE id <= " + FIXAS);
            while (rs.next()) {
                String nome = rs.getString("nome");
                if (nome == null) continue;
                mapa.put(nome.trim().toUpperCase(), Integer.valueOf(rs.getInt("id")));
            }
        } catch (SQLException e) {
            LOG.warning("[ImendesUnidadeStep] unidades fixas: " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Integer> mapaUnidade(MigracaoContext ctx) {
        Object v = ctx.get(ImendesUtil.CHAVE_UNIDADE);
        if (v instanceof Map) return (Map<String, Integer>) v;
        Map<String, Integer> m = new HashMap<String, Integer>();
        ctx.put(ImendesUtil.CHAVE_UNIDADE, m);
        return m;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS,
            "rollback ImendesUnidadeStep");
    }
}
