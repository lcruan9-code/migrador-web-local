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
 * PALLAS ({@code produto.ncm_codigo}, descrição da tabela {@code ncm}) → {@code lc_sistemas.ncm}
 *
 * <p><b>O NCM da origem é {@code int}, não texto</b> — tanto no produto quanto na tabela
 * oficial. MEDIDO em 03/12/2026 na base KEROBIS: os 9.257 produtos têm NCM, mas <b>144 saem
 * com 7 dígitos</b>, porque o zero à esquerda dos capítulos 01..09 não sobrevive a um
 * {@code int}. O zero perdido é o da ESQUERDA, e isso se confere pelo produto: o NCM
 * {@code 4011010} está em "LEITE UHT INTEGRAL MACUCO 1L" e o capítulo de leite é o 04, logo
 * {@code 04011010}; na tabela oficial da origem, {@code 1012100} é "Cavalos reprodutores, de
 * raça pura", que é {@code 01012100}. Completar à direita daria um NCM de outro capítulo.
 * A NF-e exige 8 dígitos sempre.
 *
 * <p>A origem traz a tabela oficial inteira (11.772 linhas com descrição e alíquotas IBPT).
 * Só os NCM <b>usados por produto</b> viram cadastro no LC; a descrição e as alíquotas são
 * aproveitadas de lá quando o código existe na tabela.
 */
public class PallasNcmStep extends StepBase {

    static final String CHAVE_MAPA = "mapaNcmPallas";

    @Override public String getNome() { return "NcmStep"; }

    /**
     * Devolve o NCM de 8 dígitos a partir do inteiro da origem, completando com zero à
     * esquerda. Fora de 7 ou 8 dígitos não é NCM e devolve "".
     */
    static String recompor(String raw) {
        String c = PallasUtil.s(raw).replaceAll("[^0-9]", "");
        if (c.length() == 7) c = "0" + c;
        if (c.length() != 8 || "00000000".equals(c)) return "";
        return c;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        // NCM da tabela oficial da origem: código de 8 dígitos → [descrição, nacional, estadual]
        Map<String, String[]> catalogo = carregarCatalogo(origem);

        int ins = 0, semCatalogo = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT ncm_codigo FROM produto WHERE ncm_codigo IS NOT NULL AND ncm_codigo > 0");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', ?, ?, 0, ?, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String ncm = recompor(rs.getString(1));
                if (ncm.isEmpty() || !vistos.add(ncm)) continue;

                String[] dados = catalogo.get(ncm);
                if (dados == null) semCatalogo++;

                pst.setString(1, ncm);
                pst.setString(2, dados != null ? fit(dados[0], 2000) : "");
                pst.setDouble(3, dados != null ? PallasUtil.clamp(Double.parseDouble(dados[1])) : 0);
                pst.setDouble(4, dados != null ? PallasUtil.clamp(Double.parseDouble(dados[2])) : 0);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.ncm_codigo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) {
                String c = rm.getString(2);
                if (c != null) mapa.put(c.trim(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[PallasNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[PallasNcmStep] inseridos=" + ins + " semDescricaoNoCatalogo=" + semCatalogo);
        contarInseridos(ctx, ins);
    }

    /** Tabela {@code ncm} da origem: código de 8 dígitos → [descrição, alq nacional, alq estadual]. */
    private Map<String, String[]> carregarCatalogo(Connection origem) {
        Map<String, String[]> m = new LinkedHashMap<String, String[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT ncm, MAX(descricao) d, MAX(COALESCE(nacional,0)) n, MAX(COALESCE(estadual,0)) e "
                + "FROM ncm WHERE ncm IS NOT NULL AND ncm > 0 GROUP BY ncm");
            while (rs.next()) {
                String c = recompor(rs.getString("ncm"));
                if (c.isEmpty()) continue;
                m.put(c, new String[]{
                    PallasUtil.s(rs.getString("d")),
                    String.valueOf(rs.getDouble("n")),
                    String.valueOf(rs.getDouble("e"))
                });
            }
        } catch (SQLException e) {
            // a tabela ncm é um bônus: sem ela o NCM entra só com o código, e a migração segue
            LOG.warning("[PallasNcmStep] catálogo de NCM indisponível: " + e.getMessage());
        } finally { close(rs); close(st); }
        LOG.info("[PallasNcmStep] catálogo da origem: " + m.size() + " NCM");
        return m;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
            "rollback PallasNcmStep");
    }
}
