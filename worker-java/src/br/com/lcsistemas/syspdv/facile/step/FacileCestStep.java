package br.com.lcsistemas.syspdv.facile.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * FACILE ({@code PRODUTOS.CEST} + catálogo {@code CEST}) → {@code lc_sistemas.cest}
 *
 * <p>MEDIDO em 07/12/2026: dos 5.777 produtos, <b>269 têm CEST de 7 dígitos</b> — mas são só
 * <b>7 códigos distintos</b> (1900500, 2803900, 2804300, 2804900, 2805700, 2805900,
 * 2806000). O resto é 5.499 vazios e <b>9 com o valor {@code '00'}</b>.
 *
 * <p>Esses 9 não entram: {@code '00'} tem dois caracteres e o CEST tem sete. São 3 LEGGING e
 * 6 SAPATILHA (produtos 1826-1828 e 3199-3204), todos com CSOSN 102 — ou seja, nem ST têm.
 * É campo preenchido com placeholder, não CEST curto a ser completado.
 *
 * <h3>CEST não é exclusivo de produto com ST</h3>
 * Era a hipótese natural, e <b>está errada</b> nesta base. MEDIDO: dos 434 produtos com
 * CSOSN 500 (ST), só 90 têm CEST; e dos 5.343 com CSOSN 102 (sem ST), <b>188 têm CEST</b>.
 * Por isso este step monta o cadastro a partir do campo do produto, e <b>não</b> deduz o
 * CEST a partir do CSOSN nem o contrário — as duas colunas são independentes aqui.
 */
public class FacileCestStep extends StepBase {

    /** Código do CEST (7 dígitos) → id no destino. */
    static final String CHAVE_MAPA = "mapaCestFacile";

    /** Linhas fixas que o LC já traz na `cest` (CONTRATO §2). */
    private static final int FIXOS = 1;

    private static final int TAMANHO_CEST = 7;

    /** Devolve "" para qualquer coisa que não seja um CEST de 7 dígitos — inclusive o `'00'`. */
    static String limpar(String raw) {
        String c = FacileUtil.digitos(raw);
        if (c.length() != TAMANHO_CEST) return "";
        return c;
    }

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (FIXOS + 1),
            "reset AI cest");

        // código → {descrição, ncm}
        Map<String, String[]> usados = new LinkedHashMap<String, String[]>();
        int descartados = 0;

        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT CEST FROM PRODUTOS "
                + "WHERE CEST IS NOT NULL AND CHAR_LENGTH(TRIM(CEST)) > 0");
            while (rs.next()) {
                String cod = limpar(FacileUtil.txt(rs, "CEST"));
                if (cod.isEmpty()) { descartados++; continue; }
                usados.put(cod, new String[]{"", ""});
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int comDescricao = 0;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CEST, NCM, DESCRICAO_CEST FROM CEST");
            while (rs.next()) {
                String cod = limpar(FacileUtil.txt(rs, "CEST"));
                if (cod.isEmpty() || !usados.containsKey(cod)) continue;
                String[] atual = usados.get(cod);
                if (!atual[0].isEmpty()) continue;
                String desc = FacileUtil.txt(rs, "DESCRICAO_CEST");
                if (desc.isEmpty()) continue;
                atual[0] = desc;
                atual[1] = FacileUtil.digitos(FacileUtil.txt(rs, "NCM"));
                comDescricao++;
            }
        } catch (SQLException e) {
            LOG.warning("[FacileCestStep] catalogo CEST nao lido (" + e.getMessage()
                + ") — os codigos entram sem descricao.");
        } finally { close(rs); close(st); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS);
            for (Map.Entry<String, String[]> e : usados.entrySet()) {
                try {
                    pst.setString(1, fit(e.getKey(), 9));
                    pst.setString(2, fit(e.getValue()[1], 10));
                    pst.setString(3, e.getValue()[0]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next()) mapa.put(e.getKey(), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException ex) {
                    LOG.warning("[FacileCestStep] cest=" + e.getKey() + ": " + ex.getMessage());
                    guardarAmostraErro(ctx, "cest=" + e.getKey() + " → " + ex.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo cest: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[FacileCestStep] inseridos=" + ins + " (com descricao=" + comDescricao + ")"
            + " descartados por nao terem 7 digitos=" + descartados + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, descartados);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > " + FIXOS,
            "rollback FacileCestStep");
    }
}
