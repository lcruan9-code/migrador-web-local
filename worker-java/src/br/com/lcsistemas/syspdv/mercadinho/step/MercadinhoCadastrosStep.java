package br.com.lcsistemas.syspdv.mercadinho.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Cadastros de apoio do MERCADINHO: categoria (de {@code GRUPO}) e unidade (de
 * {@code PRODUTO.UNIDADE}).
 *
 * <p>Cada um é uma classe aninhada com o seu próprio {@code getNome()} e os seus contadores, para o
 * portal mostrar step por step — quando um cadastro vem sujo, o operador precisa saber qual.
 *
 * <p><b>Não há step de NCM, CEST nem fabricante.</b> O script só faz {@code delete}/{@code alter}
 * nessas tabelas: cria as colunas {@code id_ncm}/{@code id_cest}/{@code id_fabricante} na staging e
 * <b>nunca</b> as preenche, e nenhum {@code INSERT} é emitido para elas. Terminam em zero de
 * propósito, e o produto grava {@code NULL} nas três FKs.
 *
 * <p>Cada step publica no contexto o mapa {@code chave da origem → id do LC} que o
 * {@link MercadinhoProdutoStep} consome — é o equivalente em memória dos
 * {@code UPDATE mercadinho.produto … SET id_x = …} do script.
 */
public final class MercadinhoCadastrosStep {

    private MercadinhoCadastrosStep() {}

    /* ─────────────────────────── CATEGORIA (GRUPO) ─────────────────────────── */

    /**
     * {@code GRUPO → lc_sistemas.categoria}.
     * <pre>nome ← DESCRICAO   comissao ← 0.000   pode_gourmet ← 'SIM'   ativo ← 1</pre>
     *
     * <p>O script insere {@code group by descricao} com
     * {@code where LENGTH(TRIM(descricao))>=1 AND descricao not in('Diversos','Geral','Padrao')},
     * e só depois liga o produto pelo caminho {@code produto.grupo = grupo.codigo} e
     * {@code categoria.nome = grupo.descricao}. Aqui o mapa {@code GRUPO.CODIGO → categoria.id}
     * reproduz esse caminho em um passo só.
     *
     * <p><b>Caixa alta (armadilha medida):</b> a origem grava {@code GERAL} em maiúsculas. No MySQL
     * a colação ignora caixa e o {@code not in} pega; em Java, não — sem {@code UPPER(TRIM(…))} a
     * categoria "GERAL" entraria indevidamente (1 grupo afetado no banco real).
     *
     * <p>As categorias que já existem no destino são carregadas antes do laço: o {@code DELETE} do
     * script é {@code where id > 1}, e o registro fixo id=1 chama-se {@code PADRAO}. Um grupo
     * chamado "Padrao" é excluído do {@code INSERT} mas continua casando com o id=1 no
     * {@code JOIN} do script — quem não casa vai para o padrão, não desaparece (memória §3.5).
     */
    public static class Categoria extends MercadinhoStepBase {

        @Override public String getNome() { return "CategoriaStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

            Map<String, Integer> porNome   = new HashMap<String, Integer>();  // NOME (upper) → id
            Map<String, Integer> porCodigo = new HashMap<String, Integer>();  // GRUPO.CODIGO → id
            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                loadStrInt(my, "SELECT nome, id FROM lc_sistemas.categoria", porNome, true);

                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT CODIGO, DESCRICAO FROM GRUPO WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");

                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) "
                    + "VALUES (?,0.000,'SIM',?,1)", Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    String cod  = chave(txt(rs, "CODIGO"));
                    String nome = txt(rs, "DESCRICAO");
                    if (nome.isEmpty()) { ign++; continue; }

                    Integer id = porNome.get(nome.toUpperCase());
                    if (id == null && ehExcluido(nome)) {
                        // 'Diversos'/'Geral'/'Padrao': o script não insere e o JOIN não acha nada.
                        ign++;
                        continue;
                    }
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
                            LOG.warning("[MercadinhoCategoriaStep] " + nome + ": " + e.getMessage());
                            guardarAmostraErro(ctx, "categoria " + nome + " → " + e.getMessage());
                            err++;
                            continue;
                        }
                    } else {
                        ign++;   // descricao repetida na origem: o script deduplica com GROUP BY
                    }
                    if (!cod.isEmpty() && id != null) porCodigo.put(cod, id);
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo GRUPO: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put("mapaCategoriaMercadinho", porCodigo);
            LOG.info("[MercadinhoCategoriaStep] " + porCodigo.size() + " grupo(s) da origem com categoria.");
            contarInseridos(ctx, ins);
            contarIgnorados(ctx, ign);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                "rollback MercadinhoCategoriaStep");
        }
    }

    /* ─────────────────────────── UNIDADE ─────────────────────────── */

    /**
     * {@code PRODUTO.UNIDADE → lc_sistemas.unidade}.
     * <pre>descricao ← UNIDADE   nome ← ''   fator_conversao ← 1.000   ativo ← 1</pre>
     *
     * <p>A unidade do MERCADINHO é texto livre no próprio produto, não FK. O script insere só as
     * que ainda não estão entre as 36 fixas do LC
     * ({@code where unidade not in (select descricao from lc_sistemas.unidade)}) — e por isso o
     * {@code DELETE} dele é {@code where id > 36}, respeitado aqui. Carregar as preexistentes antes
     * do laço é obrigatório: sem isso o produto sairia sem unidade para tudo que já existia.
     *
     * <p>{@code unidade.descricao} é {@code varchar(10)} no destino, então o {@code fit} pode
     * encurtar. A chave do mapa usa o valor <b>já cortado e em maiúsculas</b>, para o lookup do
     * produto achar exatamente o que foi gravado (o {@code JOIN} do script é case-insensitive
     * porque roda no MySQL).
     */
    public static class Unidade extends MercadinhoStepBase {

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
                    String desc = fit(txt(rs, "UNIDADE"), 10);
                    if (desc.isEmpty()) { ign++; continue; }
                    if (porDescricao.containsKey(desc.toUpperCase())) { ign++; continue; }
                    try {
                        pst.setString(1, desc);
                        pst.setTimestamp(2, agoraTs());
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) porDescricao.put(desc.toUpperCase(), Integer.valueOf(gk.getInt(1)));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[MercadinhoUnidadeStep] " + desc + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "unidade " + desc + " → " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo PRODUTO.UNIDADE: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.put("mapaUnidadeMercadinho", porDescricao);
            contarInseridos(ctx, ins);
            contarIgnorados(ctx, ign);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
                "rollback MercadinhoUnidadeStep");
        }
    }
}
