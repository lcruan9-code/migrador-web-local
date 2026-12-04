package br.com.lcsistemas.syspdv.pallas.step;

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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * PALLAS ({@code unidade_embalagem}) → {@code lc_sistemas.unidade}
 *
 * <p>O produto liga pela FK {@code produto.cod_uni → unidade_embalagem.cod_uni}. A tabela
 * {@code embalagem} (EMB, LT, GAR, CX, POTE, SACO, VD, GAL) <b>não é unidade</b>: é a
 * embalagem de compra, e vai para a observação do produto, não para {@code id_unidade}.
 *
 * <p>MEDIDO em 03/12/2026 na base KEROBIS (9.257 produtos): 7 unidades cadastradas, 5 em uso
 * — Un 7.294 · g 1.412 · ml 319 · Kg 163 · L 69. Nenhum produto sem unidade.
 *
 * <p>{@code UN}, {@code KG}, {@code G}, {@code L} e {@code ML} já estão entre as 36 fixas do
 * LC (CONTRATO §2) e são <b>reaproveitadas</b>; o AUTO_INCREMENT volta para 37, nunca para 1.
 */
public class PallasUnidadeStep extends StepBase {

    static final String CHAVE_MAPA = "mapaUnidadePallas";

    @Override public String getNome() { return "UnidadeStep"; }

    /** Sigla normalizada: trim + maiúscula. Vazio vira UN — produto sem unidade não vende. */
    static String saneia(String raw) {
        String d = PallasUtil.s(raw).toUpperCase();
        if (d.isEmpty() || d.length() > 10) return "UN";
        return d;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        Set<String> jaExistem = new HashSet<String>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) {
                String d = rf.getString(1);
                if (d != null) jaExistem.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) { LOG.warning("[PallasUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        // cod_uni → sigla saneada, e quantos produtos usam cada uma (log de conferência)
        Map<String, String>  codParaSigla = new LinkedHashMap<String, String>();
        Map<String, Integer> distribuicao = new LinkedHashMap<String, Integer>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT u.cod_uni, u.desc_uni, COUNT(p.cod_prod) AS n "
                + "FROM unidade_embalagem u LEFT JOIN produto p ON p.cod_uni = u.cod_uni "
                + "GROUP BY u.cod_uni, u.desc_uni");
            while (rs.next()) {
                String cod   = PallasUtil.s(rs.getString("cod_uni"));
                String sigla = saneia(rs.getString("desc_uni"));
                if (cod.isEmpty()) continue;
                codParaSigla.put(cod, sigla);
                Integer atual = distribuicao.get(sigla);
                distribuicao.put(sigla, (atual == null ? 0 : atual) + rs.getInt("n"));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade_embalagem: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) "
                + "VALUES (?, '', 1.0, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<String>();
            for (String sigla : codParaSigla.values()) {
                if (jaExistem.contains(sigla)) continue;
                if (!vistos.add(sigla)) continue;
                pst.setString(1, fit(sigla, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        for (Map.Entry<String, Integer> e : distribuicao.entrySet())
            LOG.info("[PallasUnidadeStep] unidade '" + e.getKey() + "' em " + e.getValue() + " produto(s)");

        // sigla → unidade.id no destino
        Map<String, Integer> siglaParaId = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) siglaParaId.put(d.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[PallasUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // o ProdutoStep procura pelo cod_uni da origem, não pela sigla
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        for (Map.Entry<String, String> e : codParaSigla.entrySet()) {
            Integer id = siglaParaId.get(e.getValue());
            if (id != null) mapa.put(e.getKey(), id);
        }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
            "rollback PallasUnidadeStep");
    }
}
