package br.com.lcsistemas.syspdv.satfacil.step;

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
 * SAT FÁCIL — os cadastros pequenos num arquivo só (mesmo padrão do CPLUS e do INTERAGE).
 *
 * <p>MEDIDO na base do cliente em 17/12/2026 (465 tabelas, 79 com linhas): {@code SECAO} 5,
 * {@code UNIDADES} 2, {@code FABRICANTES} 1, NCM distinto dos produtos e CEST distinto dos
 * produtos. São cadastros minúsculos porque é uma padaria que usa o sistema só como PDV.
 *
 * <p>O SAT FÁCIL <b>não tem subcategoria</b>: a tabela não existe. O destino fica só com a
 * linha 1 de fábrica, e o produto aponta para ela.
 */
public final class SatCadastrosStep {

    private SatCadastrosStep() {}

    /** Chaves com que cada step publica seu mapa no contexto, para o ProdutoStep achar. */
    public static final String MAPA_CATEGORIA  = "mapaCategoriaSat";
    public static final String MAPA_FABRICANTE = "mapaFabricanteSat";
    public static final String MAPA_CEST       = "mapaCestSat";

    // Linhas de fábrica do destino — CONTRATO_MIGRACAO.md §2.
    private static final int CATEGORIAS_FIXAS  = 1;
    private static final int FABRICANTES_FIXOS = 1;
    private static final int NCMS_FIXOS        = 1;
    private static final int CESTS_FIXOS       = 1;
    private static final int UNIDADES_FIXAS    = 36;

    static String txt(String v) { return v == null ? "" : v.trim(); }

    /** Numero da origem, ou null quando o campo esta vazio ou ilegivel. */
    static Double toDoubleOuNull(String v) {
        String s = txt(v);
        if (s.isEmpty()) return null;
        try { return Double.valueOf(s.replace(",", ".")); }
        catch (NumberFormatException e) { return null; }
    }

    /** Inteiro da origem, ou 0. Nao usa o helper do StepBase: aqui nao ha heranca. */
    static int toIntOuZero(String v) {
        String s = somenteDigitos(txt(v));
        if (s.isEmpty()) return 0;
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    /** Trunca ao tamanho da coluna. Mesmo papel do fit() do StepBase, acessivel aqui. */
    static String corta(String v, int max) {
        String s = txt(v);
        return s.length() <= max ? s : s.substring(0, max);
    }

    // =========================================================================
    //  SECAO → categoria
    // =========================================================================
    public static class Categoria extends StepBase {

        @Override public String getNome() { return "CategoriaStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS);
            execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIAS_FIXAS + 1),
                       "reset AI categoria");

            Map<Integer, Integer> porCodigo = new HashMap<Integer, Integer>();
            int ins = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery("SELECT CODIGO, SECAO FROM SECAO ORDER BY CODIGO");
                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.categoria(nome, comissao, datahora_alteracao, ativo) "
                    + "VALUES (?, 0.000, NOW(), 1)", Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    Integer cod = toIntOrNull(rs.getString("CODIGO"));
                    String nome = txt(rs.getString("SECAO"));
                    if (cod == null || nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                    try {
                        pst.setString(1, fit(nome, 45));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) porCodigo.put(cod, gk.getInt(1));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "categoria " + cod + " -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo SECAO: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put(MAPA_CATEGORIA, porCodigo);
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS, "rollback categoria");
        }
    }

    // =========================================================================
    //  UNIDADES → unidade
    // =========================================================================
    public static class Unidade extends StepBase {

        @Override public String getNome() { return "UnidadeStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS);
            execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADES_FIXAS + 1),
                       "reset AI unidade");

            // As 36 de fábrica ficam: KG e UN, que é o que esta base usa, já estão lá.
            Map<String, Integer> mapa = carregarUnidadesDoDestino(my);

            int ins = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery("SELECT CODIGO, UNIDADE FROM UNIDADES");
                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                    + "datahora_alteracao, ativo) VALUES (?, ?, 1.000, NOW(), 1)",
                    Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    String sigla = txt(rs.getString("CODIGO")).toUpperCase();
                    String nome  = txt(rs.getString("UNIDADE"));
                    if (sigla.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                    if (mapa.containsKey(sigla)) { contarIgnorados(ctx, 1); continue; }
                    try {
                        pst.setString(1, fit(sigla, 10));
                        pst.setString(2, fit(nome.isEmpty() ? sigla : nome, 30));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) mapa.put(sigla, gk.getInt(1));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "unidade " + sigla + " -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo UNIDADES: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.setMapaUnidade(mapa);
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        /** Sigla (maiúscula) → id, lendo o destino: as 36 de fábrica inclusive. */
        private Map<String, Integer> carregarUnidadesDoDestino(Connection my) throws MigracaoException {
            Map<String, Integer> mapa = new HashMap<String, Integer>();
            Statement st = null; ResultSet rs = null;
            try {
                st = my.createStatement();
                rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
                while (rs.next()) {
                    String d = txt(rs.getString(2)).toUpperCase();
                    if (!d.isEmpty() && !mapa.containsKey(d)) mapa.put(d, rs.getInt(1));
                }
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.unidade: " + e.getMessage(), e);
            } finally { close(rs); close(st); }
            return mapa;
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS, "rollback unidade");
        }
    }

    // =========================================================================
    //  FABRICANTES → fabricante
    // =========================================================================
    public static class Fabricante extends StepBase {

        @Override public String getNome() { return "FabricanteStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTES_FIXOS);
            execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = " + (FABRICANTES_FIXOS + 1),
                       "reset AI fabricante");

            Map<Integer, Integer> porCodigo = new HashMap<Integer, Integer>();
            int ins = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery("SELECT CODIGO, FABRICANTE FROM FABRICANTES ORDER BY CODIGO");
                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                    + "VALUES (?, NOW(), 1)", Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    Integer cod = toIntOrNull(rs.getString("CODIGO"));
                    String nome = txt(rs.getString("FABRICANTE"));
                    if (cod == null || nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                    try {
                        pst.setString(1, fit(nome, 150));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) porCodigo.put(cod, gk.getInt(1));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "fabricante " + cod + " -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo FABRICANTES: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put(MAPA_FABRICANTE, porCodigo);
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTES_FIXOS, "rollback fabricante");
        }
    }

    // =========================================================================
    //  PRODUTOS.CODIGO_NCM → ncm
    // =========================================================================
    public static class Ncm extends StepBase {

        @Override public String getNome() { return "NcmStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCMS_FIXOS);
            execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCMS_FIXOS + 1),
                       "reset AI ncm");

            // O NCM só existe no cadastro do produto — não há tabela de NCM do cliente.
            // MEDIDO: 114 de 114 produtos têm CODIGO_NCM, todos com 8 caracteres.
            Map<String, Integer> mapa = new HashMap<String, Integer>();
            int ins = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT DISTINCT CODIGO_NCM FROM PRODUTOS "
                    + "WHERE CODIGO_NCM IS NOT NULL AND CHAR_LENGTH(TRIM(CODIGO_NCM)) > 0");
                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                    + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                    + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                    + "VALUES (?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1)",
                    Statement.RETURN_GENERATED_KEYS);

                Set<String> vistos = new HashSet<String>();
                while (rs.next()) {
                    String ncm = somenteDigitos(txt(rs.getString(1)));
                    if (ncm.isEmpty() || !vistos.add(ncm)) continue;
                    try {
                        pst.setString(1, fit(ncm, 10));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) mapa.put(ncm, gk.getInt(1));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CODIGO_NCM: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.setMapaNcm(mapa);
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.ncm WHERE id > " + NCMS_FIXOS, "rollback ncm");
        }
    }

    // =========================================================================
    //  PRODUTOS.CEST → cest (descrição vem da TABELA_CEST da origem)
    // =========================================================================
    public static class Cest extends StepBase {

        @Override public String getNome() { return "CestStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + CESTS_FIXOS);
            execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (CESTS_FIXOS + 1),
                       "reset AI cest");

            // MEDIDO: 110 de 114 produtos têm CEST; 101 desses existem na TABELA_CEST da
            // própria origem (1.260 linhas), que é de onde sai a descrição. Os que não
            // existem lá entram com descrição vazia — o código é o que importa no LC.
            Map<String, String> descricoes = carregarDescricoes(fb);

            Map<String, Integer> mapa = new HashMap<String, Integer>();
            int ins = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT DISTINCT CEST, CODIGO_NCM FROM PRODUTOS "
                    + "WHERE CEST IS NOT NULL AND CHAR_LENGTH(TRIM(CEST)) > 0");
                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);

                Set<String> vistos = new HashSet<String>();
                while (rs.next()) {
                    String cest = somenteDigitos(txt(rs.getString(1)));
                    String ncm  = somenteDigitos(txt(rs.getString(2)));
                    if (cest.isEmpty() || !vistos.add(cest)) continue;
                    try {
                        pst.setString(1, fit(cest, 9));
                        pst.setString(2, fit(ncm, 10));
                        String d = descricoes.get(cest);
                        pst.setString(3, d == null ? "" : d);
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) mapa.put(cest, gk.getInt(1));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CEST: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put(MAPA_CEST, mapa);
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        private Map<String, String> carregarDescricoes(Connection fb) {
            Map<String, String> mapa = new HashMap<String, String>();
            Statement st = null; ResultSet rs = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery("SELECT CEST, DESCRICAO FROM TABELA_CEST");
                while (rs.next()) {
                    String c = somenteDigitos(txt(rs.getString(1)));
                    if (!c.isEmpty() && !mapa.containsKey(c)) mapa.put(c, txt(rs.getString(2)));
                }
            } catch (SQLException e) {
                // A tabela de apoio pode não existir numa versão mais velha: segue sem descrição.
                LOG.warning("[CestStep] TABELA_CEST indisponivel: " + e.getMessage());
            } finally { close(rs); close(st); }
            return mapa;
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.cest WHERE id > " + CESTS_FIXOS, "rollback cest");
        }
    }

    /** Só os dígitos — o CEST da origem pode vir com ponto, o do LC nunca tem. */
    static String somenteDigitos(String v) {
        if (v == null) return "";
        StringBuilder sb = new StringBuilder(v.length());
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }
}
