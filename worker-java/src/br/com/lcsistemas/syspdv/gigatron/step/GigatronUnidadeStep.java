package br.com.lcsistemas.syspdv.gigatron.step;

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
 * GIGATRON ({@code PRODUTOS_GRADE_UND}) → {@code lc_sistemas.unidade}.
 *
 * <p><b>A unidade não mora em {@code PRODUTOS}.</b> A tabela de produto tem
 * {@code UND_TRIB}, mas ela é NULL nas 3.200 linhas. A unidade de verdade é
 * {@code PRODUTOS_GRADE_UND.UNIDADE}, por par (produto, grade), com
 * {@code FLAG_PADRAO = 1} marcando a principal — 27 pares têm duas unidades cadastradas e
 * só a padrão interessa.
 *
 * <p>São 8 valores distintos na base de referência ({@code un}, {@code pct}, {@code m2},
 * {@code m}, {@code cx}, {@code kg}, {@code metro}, {@code pc}). As 36 primeiras unidades do
 * LC são seed e ficam intactas (contrato, seção 2): só entra o que a origem tem e o seed
 * não.
 */
public class GigatronUnidadeStep extends StepBase {

    static final String TABELA = "PRODUTOS_GRADE_UND";

    /** Linhas fixas do LC na tabela unidade (contrato, seção 2). */
    private static final int FIXAS = 36;

    /** Unidade assumida quando o par não tem linha padrão. */
    static final String PADRAO = "UN";

    /** Chave do mapa descricao(UPPER) → unidade.id, consumido pelo ProdutoStep. */
    static final String MAPA = "mapaUnidadeGigatron";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI unidade");

        Set<String> jaExistem = descricoesDoDestino(my);
        Set<String> vistos = new HashSet<String>();
        int ins = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT UNIDADE FROM " + TABELA + " WHERE FLAG_PADRAO = 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
              + "datahora_alteracao, ativo) VALUES (?, ?, 1, CURRENT_TIMESTAMP, '1')");

            while (rs.next()) {
                String un = GigatronUtil.txt(rs, "UNIDADE").toUpperCase();
                if (un.isEmpty()) continue;

                String desc = fit(un, 10);
                if (jaExistem.contains(desc) || !vistos.add(desc)) continue;

                pst.setString(1, desc);
                pst.setString(2, fit(un, 30));
                try { pst.executeUpdate(); ins++; } catch (SQLException ignored) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapaDoDestino(my));
        contarInseridos(ctx, ins);
    }

    private Set<String> descricoesDoDestino(Connection my) {
        Set<String> jaExistem = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(1);
                if (d != null) jaExistem.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] unidades fixas: " + e.getMessage());
        } finally { close(rs); close(st); }
        return jaExistem;
    }

    /** Relê o destino para que o seed de fábrica também entre no de-para. */
    private Map<String, Integer> mapaDoDestino(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] mapa: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS,
                   "rollback GigatronUnidadeStep");
    }
}
