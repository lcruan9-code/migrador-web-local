package br.com.lcsistemas.syspdv.ecffs.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * ECF FS (MySQL {@code produto.unidade}) → {@code lc_sistemas.unidade}
 *
 * <p>A origem NÃO tem tabela de unidade: a sigla mora direto no produto, num
 * {@code varchar(6)} preenchido à mão no caixa. Daí a necessidade do filtro abaixo.
 *
 * <p><b>MEDIDO em 03/12/2026</b> na base do cliente (26.806 produtos, 16 valores distintos):
 * {@code UN} 26.629 · vazio/só espaço 157 · e 20 linhas de digitação errada —
 * {@code , . 0 61 40 58 5 39 10 8, + 2 1} e um {@code MT} legítimo. Por isso só vira
 * unidade o valor <b>alfabético</b>: o resto não é sigla, é lixo de digitação, e cadastrar
 * uma unidade chamada "," ou "61" suja a tela do LC para sempre. Produto com valor
 * descartado fica sem {@code id_unidade} (o LC trata como unitário).
 *
 * <p>Reaproveita as 36 fixas do LC (CONTRATO §2) — {@code UN} já é a id 1; {@code MT} não
 * existe e é inserido. Monta {@code ctx.mapaUnidade}: DESCRICAO(upper) → unidade.id.
 */
public class EcfFsUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        // Siglas fixas já existentes (id<=36) — não duplicar.
        Set<String> jaExistem = new HashSet<>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) { String d = rf.getString(1); if (d != null) jaExistem.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[EcfFsUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        // Distribuição real da coluna (LOG obrigatório: é WHERE que pode zerar o step).
        Map<String, Integer> distrib = new TreeMap<>();
        int descartados = 0;
        Set<String> aInserir = new HashSet<>();

        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            // Sem qualificar a tabela: o schema é "ecf-local" (com hífen) e vem do
            // database default da conexão.
            rs = st.executeQuery("SELECT unidade FROM produto WHERE id > 0");
            while (rs.next()) {
                String bruto = rs.getString(1);
                String sigla = bruto == null ? "" : bruto.trim().toUpperCase();
                Integer n = distrib.get(sigla);
                distrib.put(sigla, n == null ? 1 : n + 1);
                if (!ehSigla(sigla)) { descartados++; continue; }
                if (!jaExistem.contains(sigla)) aInserir.add(sigla);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        LOG.info("[EcfFsUnidadeStep] distribuicao de produto.unidade: " + distrib
            + " — descartados (nao alfabeticos ou vazios): " + descartados);

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 1.000, CURRENT_TIMESTAMP, '1')");
            for (String sigla : aInserir) {
                pst.setString(1, fit(sigla, 10));
                pst.setString(2, fit(sigla, 30));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        // DESCRICAO(upper) → id, para o ProdutoStep casar por produto.unidade
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) mapa.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[EcfFsUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaUnidade(mapa);
        contarInseridos(ctx, ins);
    }

    /** Sigla de unidade de verdade: 1 a 6 letras. Ver a medição no javadoc da classe. */
    static boolean ehSigla(String s) {
        if (s == null || s.isEmpty() || s.length() > 6) return false;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isLetter(s.charAt(i))) return false;
        }
        return true;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback EcfFsUnidadeStep");
    }
}
