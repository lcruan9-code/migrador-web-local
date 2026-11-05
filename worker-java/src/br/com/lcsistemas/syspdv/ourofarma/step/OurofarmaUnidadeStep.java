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
 * VSM ({@code produtos.UNIAPRESENTA}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>A sigla vem do próprio produto, não da tabela {@code unidades} — que existe (24 linhas)
 * e que o script do setor ignora. Mantido assim de propósito: é {@code UNIAPRESENTA} que o
 * produto aponta, e trazer a outra tabela criaria unidade que nenhum produto usa.
 *
 * <p>Distribuição medida (54.415 produtos): UN 33.966, CP 9.136, FR 4.427, CA 1.839,
 * BG 1.606, FA 1.345, AM 876, DR 300, SE 238, EN 207, SA 176, PA 114, FL 91, VD 38, BL 19,
 * G 6, TB 6, AD 4, CX 1, e 20 produtos com a sigla vazia.
 *
 * <p>Só entra o que o LC ainda não tem: as <b>36</b> unidades de fábrica ficam como estão e o
 * produto aponta para elas (contrato §2).
 *
 * <p>Deixa {@code ctx["mapaUnidadeOurofarma"]} ligando a <b>sigla</b> ao id do LC.
 */
public class OurofarmaUnidadeStep extends StepBase {

    /** Unidades que o LC já traz na instalação — a exceção que mais engana (contrato §2). */
    private static final int UNIDADE_FIXAS = 36;
    static final String CHAVE_MAPA = "mapaUnidadeOurofarma";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADE_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> mapa = carregarExistentes(my);
        int jaExistiam = mapa.size();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT " + OfUtil.txtSql("UNIAPRESENTA") + " AS SIGLA "
                + "FROM " + OfUtil.SCHEMA + ".produtos "
                + "WHERE UNIAPRESENTA IS NOT NULL AND TRIM(UNIAPRESENTA) <> '' "
                + "ORDER BY SIGLA");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, '', 1.000, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String sigla = OfUtil.txt(rs.getString("SIGLA")).toUpperCase();
                if (sigla.isEmpty() || mapa.containsKey(sigla)) continue;
                try {
                    pst.setString(1, fit(sigla, 10));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(sigla, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "unidade " + sigla + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo UNIAPRESENTA de produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[OurofarmaUnidadeStep] " + jaExistiam + " unidades ja existiam no LC, "
            + ins + " criadas.");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** As unidades que o LC já tem — o produto aponta para elas em vez de duplicar. */
    private Map<String, Integer> carregarExistentes(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2);
                if (d == null) continue;
                String chave = d.trim().toUpperCase();
                if (!chave.isEmpty() && !mapa.containsKey(chave)) {
                    mapa.put(chave, Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[OurofarmaUnidadeStep] lendo unidade: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS, "rollback unidade");
    }
}
