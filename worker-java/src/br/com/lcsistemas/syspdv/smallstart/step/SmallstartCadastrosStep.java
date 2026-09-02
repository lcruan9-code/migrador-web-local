package br.com.lcsistemas.syspdv.smallstart.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Cadastros de apoio do SMALL START, todos derivados de colunas do ESTOQUE — é assim que o
 * script faz: {@code select distinct <coluna> from smallstart.estoque}.
 *
 * <p>Um step por entidade, para o log do portal mostrar cada um separado (o operador precisa ver
 * "UnidadeStep ins=12" e não um agregado). A leitura da origem é comum, então fica aqui.
 *
 * <ul>
 *   <li><b>Unidade</b> ← {@code ESTOQUE.MEDIDA} · mantém as 36 fixas ({@code delete id > 36}).</li>
 *   <li><b>NCM</b> ← {@code ESTOQUE.CF} com 8 dígitos (o script tira o ponto antes).</li>
 *   <li><b>CEST</b> ← {@code ESTOQUE.CEST} com 7 dígitos · ncm '00000000' como no script.</li>
 *   <li><b>Categoria</b> ← {@code ESTOQUE.NOME} · exclui "Diversos", "Geral", "Padrao".</li>
 * </ul>
 */
public abstract class SmallstartCadastrosStep extends SmallstartStepBase {

    /** Valores distintos e não vazios de uma coluna do ESTOQUE, na ordem de aparição. */
    protected Set<String> distintosDoEstoque(Connection fb, String coluna) throws MigracaoException {
        Set<String> out = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT " + coluna + " FROM ESTOQUE "
                + "WHERE CHAR_LENGTH(TRIM(" + coluna + ")) >= 1");
            while (rs.next()) {
                String v = s(rs.getString(1));
                if (!v.isEmpty()) out.add(v);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE." + coluna + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return out;
    }

    /** Chaves já presentes no destino (para não duplicar as fixas). */
    protected Set<String> jaNoDestino(Connection my, String sql) throws MigracaoException {
        Set<String> out = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(sql);
            while (rs.next()) {
                String v = s(rs.getString(1));
                if (!v.isEmpty()) out.add(v.toUpperCase());
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo destino: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return out;
    }

    /** UNIDADE ← ESTOQUE.MEDIDA (mantém as 36 fixas). */
    public static class Unidade extends SmallstartCadastrosStep {
        @Override public String getNome() { return "UnidadeStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();
            exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
            Set<String> existentes = jaNoDestino(my, "SELECT descricao FROM lc_sistemas.unidade");

            int ins = 0, ign = 0, err = 0;
            PreparedStatement pst = null;
            try {
                pst = my.prepareStatement("INSERT INTO lc_sistemas.unidade"
                    + "(descricao, nome, fator_conversao, datahora_alteracao, ativo) VALUES (?, '', 1.000, ?, 1)");
                Timestamp agora = agoraTs();
                for (String medida : distintosDoEstoque(fb, "MEDIDA")) {
                    if (existentes.contains(medida.toUpperCase())) { ign++; continue; }
                    try {
                        pst.setString(1, fit(medida.toUpperCase(), 10));
                        pst.setTimestamp(2, agora);
                        pst.executeUpdate(); ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "unidade " + medida + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
            } finally { close(pst); }

            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback unidade");
        }
    }

    /** NCM ← ESTOQUE.CF (8 dígitos, sem ponto). */
    public static class Ncm extends SmallstartCadastrosStep {
        @Override public String getNome() { return "NcmStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();
            exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
            Set<String> existentes = jaNoDestino(my, "SELECT codigo FROM lc_sistemas.ncm");

            int ins = 0, ign = 0, err = 0;
            PreparedStatement pst = null;
            try {
                pst = my.prepareStatement("INSERT INTO lc_sistemas.ncm"
                    + "(codigo, ex, descricao, aliquota_nacional, aliquota_internacional, "
                    + "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, "
                    + "chave, versao, ativo) VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
                for (String cf : distintosDoEstoque(fb, "CF")) {
                    String codigo = digits(cf);                 // script: replace(cf, '.', '')
                    if (codigo.length() != 8) { ign++; continue; }
                    if (existentes.contains(codigo)) { ign++; continue; }
                    existentes.add(codigo);
                    try {
                        pst.setString(1, codigo);
                        pst.executeUpdate(); ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "ncm " + codigo + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro inserindo ncm: " + e.getMessage(), e);
            } finally { close(pst); }

            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback ncm");
        }
    }

    /** CEST ← ESTOQUE.CEST (7 dígitos). */
    public static class Cest extends SmallstartCadastrosStep {
        @Override public String getNome() { return "CestStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();
            exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
            Set<String> existentes = jaNoDestino(my, "SELECT cest FROM lc_sistemas.cest");

            int ins = 0, ign = 0, err = 0;
            PreparedStatement pst = null;
            try {
                pst = my.prepareStatement(
                    "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
                for (String bruto : distintosDoEstoque(fb, "CEST")) {
                    String cest = digits(bruto);
                    if (cest.length() != 7) { ign++; continue; }
                    if (existentes.contains(cest)) { ign++; continue; }
                    existentes.add(cest);
                    try {
                        pst.setString(1, cest);
                        pst.executeUpdate(); ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "cest " + cest + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro inserindo cest: " + e.getMessage(), e);
            } finally { close(pst); }

            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback cest");
        }
    }

    /** CATEGORIA ← ESTOQUE.NOME (o "grupo" do produto no Small Start). */
    public static class Categoria extends SmallstartCadastrosStep {
        /** Genéricos que o script não migra como categoria. */
        private static final String[] IGNORAR = { "DIVERSOS", "GERAL", "PADRAO" };

        @Override public String getNome() { return "CategoriaStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();
            exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
            Set<String> existentes = jaNoDestino(my, "SELECT nome FROM lc_sistemas.categoria");

            Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
            int ins = 0, ign = 0, err = 0;
            PreparedStatement pst = null;
            try {
                pst = my.prepareStatement("INSERT INTO lc_sistemas.categoria"
                    + "(nome, comissao, pode_gourmet, datahora_alteracao, ativo) "
                    + "VALUES (?, 0.000, 'SIM', ?, 1)", Statement.RETURN_GENERATED_KEYS);
                Timestamp agora = agoraTs();
                for (String nome : distintosDoEstoque(fb, "NOME")) {
                    String chave = nome.toUpperCase();
                    if (generico(chave) || existentes.contains(chave)) { ign++; continue; }
                    existentes.add(chave);
                    try {
                        pst.setString(1, fit(nome, 60));
                        pst.setTimestamp(2, agora);
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk != null && gk.next()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "categoria " + nome + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
            } finally { close(pst); }

            ctx.put("mapaCategoriaSmallstart", mapa);
            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        private static boolean generico(String nomeMaiusculo) {
            for (String x : IGNORAR) if (x.equals(nomeMaiusculo)) return true;
            return false;
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback categoria");
        }
    }
}
