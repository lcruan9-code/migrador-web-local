package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Cadastros de apoio do INTERAGE, um step por entidade (o log do portal precisa mostrar
 * "UnidadeStep ins=117" e não um agregado).
 *
 * <p><b>Fonte:</b> {@code Script\INTERAGE\3 - Scrip INTERAGE.txt}. Onde o script usa
 * {@code group by} para deduplicar, aqui a dedup é feita em memória (um {@code Set} de chaves
 * já vistas) — o Firebird 2.5 não tem a mesma folga de {@code GROUP BY} do MySQL.
 *
 * <ul>
 *   <li><b>Fabricante</b> ← {@code TABFAB.NOMFAB} · mantém o registro-padrão fixo
 *       ({@code delete id > 1}) · publica {@code mapaFabricanteInterage}
 *       ({@code CODFAB} int → id).</li>
 *   <li><b>Categoria</b> ← {@code TABGRU.NOMGRU} · o script exclui {@code 'DIVERSOS'} ·
 *       publica {@code mapaCategoriaInterage} ({@code CODGRU} <b>String</b> → id).</li>
 *   <li><b>NCM</b> ← {@code TABPRO.CLASFISCAL} com exatamente 8 dígitos (o script filtra
 *       {@code length(clasfiscal) = 8 and clasfiscal <> 0}, ou seja, também descarta
 *       {@code '00000000'}, que já é o registro-padrão id=1) · publica {@code ctx.mapaNcm}.</li>
 *   <li><b>CEST</b> ← {@code TABPRO.CEST} limpo ({@link InterageStepBase#limparCest}),
 *       descartado com menos de 6 caracteres · grava {@code ncm='00000000'} e
 *       {@code descricao=''} como o script · publica {@code ctx.mapaCest}.</li>
 *   <li><b>Unidade</b> ← {@code (TABPRO.UNIDADE, TABPRO.QTDEMB)} · variante "por quantidade
 *       de embalagem" (o primeiro INSERT do script, e é o que o gabarito mostra:
 *       {@code nome} preenchido em 90% e {@code fator_conversao} com valores):
 *       {@code descricao←UNIDADE}, {@code nome←UNIDADE || ' ' || QTDEMB},
 *       {@code fator_conversao←QTDEMB}, dedup por {@code (UNIDADE, QTDEMB)} ·
 *       mantém as 36 fixas ({@code delete id > 36}) · publica
 *       {@code mapaUnidadeInterage} ({@code DESCRICAO|fator} → id).</li>
 * </ul>
 */
public abstract class InterageCadastrosStep extends InterageStepBase {

    /** FABRICANTE ← TABFAB.NOMFAB. */
    public static class Fabricante extends InterageCadastrosStep {

        @Override public String getNome() { return "FabricanteStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
            execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

            // NOMFAB (upper) → id, para religar CODFAB depois — é o UPDATE ... JOIN do script.
            Map<String, Integer> porNome = new HashMap<String, Integer>();
            Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery("SELECT CODFAB, NOMFAB FROM TABFAB "
                    + "WHERE CHAR_LENGTH(TRIM(NOMFAB)) >= 1");

                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                    + "VALUES (?,?,'1')",
                    Statement.RETURN_GENERATED_KEYS);
                Timestamp agora = agoraTs();

                while (rs.next()) {
                    Integer codfab = toIntOrNull(txt(rs, "CODFAB"));
                    String nome = txt(rs, "NOMFAB");
                    if (nome.isEmpty()) { ign++; continue; }
                    String chave = nome.toUpperCase();

                    Integer id = porNome.get(chave);
                    if (id == null) {                       // group by nomfab do script
                        try {
                            pst.setString(1, fit(nome, 150));
                            pst.setTimestamp(2, agora);
                            pst.executeUpdate();
                            ResultSet gk = pst.getGeneratedKeys();
                            if (gk != null && gk.next()) id = Integer.valueOf(gk.getInt(1));
                            close(gk);
                            porNome.put(chave, id);
                            ins++;
                        } catch (SQLException e) {
                            LOG.warning("[InterageFabricanteStep] nomfab=" + nome + ": " + e.getMessage());
                            guardarAmostraErro(ctx, "fabricante nomfab=" + nome + " → " + e.getMessage());
                            err++;
                            continue;
                        }
                    } else {
                        ign++;
                    }
                    if (codfab != null && id != null) mapa.put(codfab, id);
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo TABFAB: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put("mapaFabricanteInterage", mapa);
            LOG.info("[InterageFabricanteStep] fabricantes=" + ins + " codfab mapeados=" + mapa.size());
            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
                       "rollback InterageFabricanteStep");
        }
    }

    /** CATEGORIA ← TABGRU.NOMGRU (o script exclui 'DIVERSOS'). */
    public static class Categoria extends InterageCadastrosStep {

        @Override public String getNome() { return "CategoriaStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
            execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

            Map<String, Integer> porNome = new HashMap<String, Integer>();
            Map<String, Integer> mapa = new HashMap<String, Integer>();   // CODGRU é VARCHAR

            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                // UPPER(TRIM(...)) porque o Firebird é sensível a maiúsculas (memória §3.1)
                rs = st.executeQuery("SELECT CODGRU, NOMGRU FROM TABGRU "
                    + "WHERE CHAR_LENGTH(TRIM(NOMGRU)) >= 1 AND UPPER(TRIM(NOMGRU)) <> 'DIVERSOS'");

                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.categoria"
                    + "(nome, comissao, pode_gourmet, datahora_alteracao, ativo) "
                    + "VALUES (?,0.0000,'SIM',?,1)",
                    Statement.RETURN_GENERATED_KEYS);
                Timestamp agora = agoraTs();

                while (rs.next()) {
                    String codgru = txt(rs, "CODGRU");
                    String nome = txt(rs, "NOMGRU");            // update categoria set nome = trim(nome)
                    if (nome.isEmpty()) { ign++; continue; }
                    String chave = nome.toUpperCase();

                    Integer id = porNome.get(chave);
                    if (id == null) {
                        try {
                            pst.setString(1, fit(nome, 45));
                            pst.setTimestamp(2, agora);
                            pst.executeUpdate();
                            ResultSet gk = pst.getGeneratedKeys();
                            if (gk != null && gk.next()) id = Integer.valueOf(gk.getInt(1));
                            close(gk);
                            porNome.put(chave, id);
                            ins++;
                        } catch (SQLException e) {
                            LOG.warning("[InterageCategoriaStep] nomgru=" + nome + ": " + e.getMessage());
                            guardarAmostraErro(ctx, "categoria nomgru=" + nome + " → " + e.getMessage());
                            err++;
                            continue;
                        }
                    } else {
                        ign++;
                    }
                    if (!codgru.isEmpty() && id != null) mapa.put(codgru, id);
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo TABGRU: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put("mapaCategoriaInterage", mapa);
            LOG.info("[InterageCategoriaStep] categorias=" + ins + " codgru mapeados=" + mapa.size());
            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                       "rollback InterageCategoriaStep");
        }
    }

    /** NCM ← TABPRO.CLASFISCAL (8 dígitos, sem o '00000000' que já é o padrão fixo). */
    public static class Ncm extends InterageCadastrosStep {

        @Override public String getNome() { return "NcmStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
            execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

            int ins = 0, ign = 0, err = 0;
            Set<String> vistos = new LinkedHashSet<String>();
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery("SELECT DISTINCT CLASFISCAL FROM TABPRO "
                    + "WHERE CLASFISCAL IS NOT NULL AND CHAR_LENGTH(TRIM(CLASFISCAL)) >= 1");

                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                    + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                    + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                    + "VALUES (?,'','',0.0000,0.0000,0.0000,0.0000,NULL,NULL,'','','1')");

                while (rs.next()) {
                    String codigo = digits(txt(rs, "CLASFISCAL"));
                    // script: length(clasfiscal) = 8 and clasfiscal <> 0
                    if (codigo.length() != 8 || "00000000".equals(codigo)) { ign++; continue; }
                    if (!vistos.add(codigo)) { ign++; continue; }
                    try {
                        pst.setString(1, fit(codigo, 10));
                        pst.executeUpdate(); ins++;
                    } catch (SQLException e) {
                        LOG.warning("[InterageNcmStep] ncm=" + codigo + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "ncm codigo=" + codigo + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo TABPRO.CLASFISCAL: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            Map<String, Integer> mapa = new HashMap<String, Integer>();
            try {
                loadStrInt(my, "SELECT codigo, id FROM lc_sistemas.ncm", mapa, false);
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro montando mapa de ncm: " + e.getMessage(), e);
            }
            ctx.setMapaNcm(mapa);
            LOG.info("[InterageNcmStep] ncm inseridos=" + ins + " mapa=" + mapa.size());
            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
                       "rollback InterageNcmStep");
        }
    }

    /** CEST ← TABPRO.CEST limpo; descartado com menos de 6 caracteres. */
    public static class Cest extends InterageCadastrosStep {

        @Override public String getNome() { return "CestStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
            execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

            int ins = 0, ign = 0, err = 0;
            Set<String> vistos = new LinkedHashSet<String>();
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery("SELECT DISTINCT CEST FROM TABPRO "
                    + "WHERE CEST IS NOT NULL AND CHAR_LENGTH(TRIM(CEST)) >= 1");

                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?,'00000000','')");

                while (rs.next()) {
                    String cest = limparCest(txt(rs, "CEST"));
                    // script: where cest <> '' and cest <> 0 and length(cest) >= 6
                    if (cest.length() < 6 || "0000000".equals(cest) || "000000".equals(cest)) { ign++; continue; }
                    if (!vistos.add(cest)) { ign++; continue; }
                    try {
                        pst.setString(1, fit(cest, 9));
                        pst.executeUpdate(); ins++;
                    } catch (SQLException e) {
                        LOG.warning("[InterageCestStep] cest=" + cest + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "cest=" + cest + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo TABPRO.CEST: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            Map<String, Integer> mapa = new HashMap<String, Integer>();
            try {
                loadStrInt(my, "SELECT cest, id FROM lc_sistemas.cest", mapa, false);
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro montando mapa de cest: " + e.getMessage(), e);
            }
            ctx.setMapaCest(mapa);
            LOG.info("[InterageCestStep] cest inseridos=" + ins + " mapa=" + mapa.size());
            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1",
                       "rollback InterageCestStep");
        }
    }

    /** UNIDADE ← (TABPRO.UNIDADE, TABPRO.QTDEMB) — variante por quantidade de embalagem. */
    public static class Unidade extends InterageCadastrosStep {

        @Override public String getNome() { return "UnidadeStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
            execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

            Map<String, Integer> mapa = new HashMap<String, Integer>();
            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery("SELECT DISTINCT UNIDADE, QTDEMB FROM TABPRO "
                    + "WHERE UNIDADE IS NOT NULL AND CHAR_LENGTH(TRIM(UNIDADE)) >= 1");

                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.unidade"
                    + "(descricao, nome, fator_conversao, datahora_alteracao, ativo) "
                    + "VALUES (?,?,?,?,'1')",
                    Statement.RETURN_GENERATED_KEYS);
                Timestamp agora = agoraTs();

                while (rs.next()) {
                    // fit() aqui e no ProdutoStep: a chave do mapa tem de ser a MESMA nos dois
                    // lados, senão o produto perde a unidade em silêncio.
                    String desc = fit(corrigirUnidade(txt(rs, "UNIDADE")), 10);
                    double fator = normalizarQtdEmb(numBR(rs, "QTDEMB"));
                    if (desc.isEmpty()) { ign++; continue; }
                    String chave = chaveUnidade(desc, fator);
                    if (mapa.containsKey(chave)) { ign++; continue; }   // group by unidade, qtdemb
                    try {
                        pst.setString(1, desc);
                        pst.setString(2, fit(nomeUnidade(desc, fator), 30));
                        pst.setDouble(3, fator);
                        pst.setTimestamp(4, agora);
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk != null && gk.next()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[InterageUnidadeStep] unidade=" + desc + " qtdemb=" + fator
                            + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "unidade=" + desc + " qtdemb=" + fator
                            + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo TABPRO (unidade/qtdemb): "
                    + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            // As 36 fixas também entram no mapa: produto com unidade que já existia no LC
            // (ex.: 'UN' fator 1) tem de casar com a fixa, não ficar sem unidade.
            Statement sf = null; ResultSet rf = null;
            try {
                sf = my.createStatement();
                rf = sf.executeQuery("SELECT id, descricao, fator_conversao FROM lc_sistemas.unidade "
                    + "WHERE id <= 36");
                while (rf.next()) {
                    String d = fit(s(rf.getString(2)).toUpperCase(), 10);
                    if (d.isEmpty()) continue;
                    String chave = chaveUnidade(d, normalizarQtdEmb(rf.getDouble(3)));
                    if (!mapa.containsKey(chave)) mapa.put(chave, Integer.valueOf(rf.getInt(1)));
                }
            } catch (SQLException e) {
                LOG.warning("[InterageUnidadeStep] unidades fixas: " + e.getMessage());
            } finally { close(rf); close(sf); }

            // Só o mapa do interage: a chave é composta (DESCRICAO|fator) e não serve aos
            // consumidores genéricos de ctx.getMapaUnidade(), que esperam chave só de descrição.
            ctx.put("mapaUnidadeInterage", mapa);
            LOG.info("[InterageUnidadeStep] unidades inseridas=" + ins + " mapa=" + mapa.size());
            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
                       "rollback InterageUnidadeStep");
        }
    }
}
