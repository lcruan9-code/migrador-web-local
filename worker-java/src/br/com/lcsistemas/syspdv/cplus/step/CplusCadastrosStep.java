package br.com.lcsistemas.syspdv.cplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cadastros de apoio do C-PLUS: fabricante, categoria (SECAO), unidade e NCM.
 *
 * <p>Cada um é uma classe aninhada com o seu próprio {@code getNome()} e os seus contadores, para
 * o portal mostrar step por step em vez de um bloco só — quando um cadastro vem sujo, o operador
 * precisa saber qual.
 *
 * <p><b>Não há step de CEST</b>: esta origem não tem a coluna em lugar nenhum e o script também
 * não insere CEST. O `cest` que aparece no gabarito é a tabela de referência do próprio LC, que
 * já vem no schema.
 *
 * <p>Cada step publica no contexto o mapa {@code código da origem → id do LC} que o
 * {@link CplusProdutoStep} consome — é o equivalente em memória dos
 * {@code UPDATE cplus.produto … SET id_x = …} do script.
 */
public final class CplusCadastrosStep {

    private CplusCadastrosStep() {}

    /* ─────────────────────────── FABRICANTE ─────────────────────────── */

    /**
     * {@code FABRICANTE → lc_sistemas.fabricante}.
     * <pre>nome ← NOMEFABRICANTE   (dedup por nome; 'Geral'/'Diversos'/'Padrao' fora)</pre>
     */
    public static class Fabricante extends CplusStepBase {

        @Override public String getNome() { return "FabricanteStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

            Map<String, Integer> porNome = new HashMap<String, Integer>();   // NOME → id
            Map<String, Integer> porCodigo = new HashMap<String, Integer>(); // CODFABRICANTE → id
            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                // Carrega o que já existe (o registro fixo id=1) para o produto poder casar com ele
                loadStrInt(my, "SELECT nome, id FROM lc_sistemas.fabricante", porNome, true);

                st = fb.createStatement();
                rs = st.executeQuery("SELECT CODFABRICANTE, NOMEFABRICANTE FROM FABRICANTE");
                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?,?,'1')",
                    Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    String cod  = txt(rs, "CODFABRICANTE");
                    String nome = txt(rs, "NOMEFABRICANTE");
                    if (nome.isEmpty() || ehPlaceholder(nome)) { ign++; continue; }

                    Integer id = porNome.get(nome.toUpperCase());
                    if (id == null) {
                        try {
                            pst.setString(1, fit(nome, 150));
                            pst.setTimestamp(2, agoraTs());
                            pst.executeUpdate();
                            ResultSet gk = pst.getGeneratedKeys();
                            if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                            close(gk);
                            if (id != null) porNome.put(nome.toUpperCase(), id);
                            ins++;
                        } catch (SQLException e) {
                            LOG.warning("[CplusFabricanteStep] " + nome + ": " + e.getMessage());
                            guardarAmostraErro(ctx, "fabricante " + nome + " → " + e.getMessage());
                            err++;
                            continue;
                        }
                    } else {
                        ign++;   // nome repetido na origem: o script deduplica com GROUP BY
                    }
                    if (!cod.isEmpty() && id != null) porCodigo.put(cod, id);
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo FABRICANTE: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put("mapaFabricanteCplus", porCodigo);
            contarInseridos(ctx, ins);
            contarIgnorados(ctx, ign);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
                "rollback CplusFabricanteStep");
        }
    }

    /* ─────────────────────────── CATEGORIA (SECAO) ─────────────────────────── */

    /**
     * {@code SECAO → lc_sistemas.categoria}.
     * <pre>nome ← NOMESECAO   comissao ← 0   pode_gourmet ← 'SIM'</pre>
     * {@code CODSEC} é o único código {@code INTEGER} desta origem — o mapa usa a forma textual
     * dele para casar com {@code PRODUTO.CODSEC}, que também é {@code INTEGER}.
     */
    public static class Categoria extends CplusStepBase {

        @Override public String getNome() { return "CategoriaStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

            Map<String, Integer> porNome = new HashMap<String, Integer>();
            Map<String, Integer> porCodigo = new HashMap<String, Integer>();
            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                loadStrInt(my, "SELECT nome, id FROM lc_sistemas.categoria", porNome, true);

                st = fb.createStatement();
                rs = st.executeQuery("SELECT CODSEC, NOMESECAO FROM SECAO");
                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) "
                    + "VALUES (?,0.0,'SIM',?,1)", Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    String cod  = txt(rs, "CODSEC");
                    String nome = txt(rs, "NOMESECAO");
                    if (nome.isEmpty() || ehPlaceholder(nome)) { ign++; continue; }

                    Integer id = porNome.get(nome.toUpperCase());
                    if (id == null) {
                        try {
                            pst.setString(1, fit(nome, 45));
                            pst.setTimestamp(2, agoraTs());
                            pst.executeUpdate();
                            ResultSet gk = pst.getGeneratedKeys();
                            if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                            close(gk);
                            if (id != null) porNome.put(nome.toUpperCase(), id);
                            ins++;
                        } catch (SQLException e) {
                            LOG.warning("[CplusCategoriaStep] " + nome + ": " + e.getMessage());
                            guardarAmostraErro(ctx, "categoria " + nome + " → " + e.getMessage());
                            err++;
                            continue;
                        }
                    } else {
                        ign++;
                    }
                    if (!cod.isEmpty() && id != null) porCodigo.put(cod, id);
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo SECAO: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put("mapaCategoriaCplus", porCodigo);
            contarInseridos(ctx, ins);
            contarIgnorados(ctx, ign);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                "rollback CplusCategoriaStep");
        }
    }

    /* ─────────────────────────── UNIDADE ─────────────────────────── */

    /**
     * {@code PRODUTO.UNIDADE → lc_sistemas.unidade}.
     * <pre>descricao ← UPPER(UNIDADE)   nome ← ''   fator_conversao ← 1.000</pre>
     * A unidade do C-PLUS é texto livre no próprio produto, não FK. O script insere só as que
     * ainda não estão entre as 36 fixas do LC ({@code where unidade not in (select descricao …)})
     * e por isso o {@code DELETE} dele é {@code where id > 36} — respeitado aqui.
     *
     * <p>Nota: {@code PRODUTO.UNIDADE} é {@code VARCHAR(20)} na origem e {@code unidade.descricao}
     * é {@code varchar(10)} no destino, então o {@code fit} pode encurtar. Duas unidades que só
     * diferem depois do 10º caractere colidiriam — a chave do mapa usa o valor <b>já cortado</b>,
     * para o lookup do produto achar exatamente o que foi gravado.
     */
    public static class Unidade extends CplusStepBase {

        @Override public String getNome() { return "UnidadeStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

            Map<String, Integer> porDescricao = new HashMap<String, Integer>();
            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                loadStrInt(my, "SELECT descricao, id FROM lc_sistemas.unidade", porDescricao, true);

                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT UNIDADE FROM PRODUTO WHERE CHAR_LENGTH(TRIM(UNIDADE)) >= 1 GROUP BY UNIDADE");
                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) "
                    + "VALUES (?,'',1.000,?,'1')", Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    String desc = fit(txt(rs, "UNIDADE").toUpperCase(), 10);
                    if (desc.isEmpty()) { ign++; continue; }
                    if (porDescricao.containsKey(desc)) { ign++; continue; }
                    try {
                        pst.setString(1, desc);
                        pst.setTimestamp(2, agoraTs());
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) porDescricao.put(desc, Integer.valueOf(gk.getInt(1)));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[CplusUnidadeStep] " + desc + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "unidade " + desc + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo PRODUTO.UNIDADE: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put("mapaUnidadeCplus", porDescricao);
            contarInseridos(ctx, ins);
            contarIgnorados(ctx, ign);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
                "rollback CplusUnidadeStep");
        }
    }

    /* ─────────────────────────── NCM ─────────────────────────── */

    /**
     * {@code CLASSIFICACAOFISCAL → lc_sistemas.ncm}.
     * <pre>codigo ← CODIGOCLASSIFICACAOFISCAL   (só com 8 dígitos e diferente de zero)</pre>
     * O script chega no NCM em dois passos: primeiro traz
     * {@code CLASSIFICACAOFISCAL.CODIGOCLASSIFICACAOFISCAL} para uma coluna auxiliar do produto,
     * depois insere os distintos. Aqui o primeiro passo é o mapa
     * {@code CODCLASSIFICACAOFISCAL → NCM}, que fica no contexto para o produto usar.
     *
     * <p>No banco entregue esta tabela está <b>vazia</b> — então o step fecha em 0, e é o dado,
     * não falha. O gabarito mostra 10.597 NCMs porque naquele cliente a tabela estava populada.
     */
    public static class Ncm extends CplusStepBase {

        @Override public String getNome() { return "NcmStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

            Map<String, String>  codClassParaNcm = new LinkedHashMap<String, String>();
            Map<String, Integer> ncmParaId       = new HashMap<String, Integer>();
            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT CODCLASSIFICACAOFISCAL, CODIGOCLASSIFICACAOFISCAL FROM CLASSIFICACAOFISCAL");
                while (rs.next()) {
                    String cod = txt(rs, "CODCLASSIFICACAOFISCAL");
                    String ncm = digits(txt(rs, "CODIGOCLASSIFICACAOFISCAL"));
                    if (!cod.isEmpty()) codClassParaNcm.put(cod, ncm);
                }
                close(rs); close(st); rs = null; st = null;

                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                    + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                    + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                    + "VALUES (?,'','',0.000,0.000,0.000,0.000,NULL,NULL,'','','1')",
                    Statement.RETURN_GENERATED_KEYS);

                for (String ncm : new java.util.LinkedHashSet<String>(codClassParaNcm.values())) {
                    // filtro do script: length(ncm)=8 and ncm>0
                    if (ncm.length() != 8 || ncm.matches("0+")) { ign++; continue; }
                    if (ncmParaId.containsKey(ncm)) { ign++; continue; }
                    try {
                        pst.setString(1, fit(ncm, 10));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) ncmParaId.put(ncm, Integer.valueOf(gk.getInt(1)));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[CplusNcmStep] " + ncm + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "ncm " + ncm + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo CLASSIFICACAOFISCAL: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            if (codClassParaNcm.isEmpty()) {
                LOG.info("[CplusNcmStep] CLASSIFICACAOFISCAL vazia nesta origem — os produtos ficam "
                    + "sem NCM e sem trib_genero. É o dado, não falha.");
            }
            ctx.put("mapaClassFiscalCplus", codClassParaNcm);
            ctx.put("mapaNcmCplus", ncmParaId);
            contarInseridos(ctx, ins);
            contarIgnorados(ctx, ign);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
                "rollback CplusNcmStep");
        }
    }
}
