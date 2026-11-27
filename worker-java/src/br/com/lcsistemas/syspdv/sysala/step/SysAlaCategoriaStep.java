package br.com.lcsistemas.syspdv.sysala.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SYS ALA ({@code sys_classe_produto}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p><b>Por que a CLASSE e não o GRUPO.</b> O SYS ALA tem duas classificações paralelas e
 * independentes — {@code sys_grupo_produto} (4 linhas) e {@code sys_classe_produto} (12) —, e as
 * primeiras linhas das duas são iguais (DIVERSOS, PERFUMARIA, FRUTAS, VERDURAS), o que mostra que
 * nasceram da mesma lista e se separaram. Medido na base de referência em 27/11/2026: a
 * <b>classe classifica 748 produtos</b> (DIVERSOS 234, PERFUMARIA 230, LIMPEZA 154, CEREAIS 60,
 * FRIOS 34, PRODUTOS NATURAIS 14, MÓVEIS 13, e mais 5 com menos de 4 cada) contra <b>361 do
 * grupo</b> (DIVERSOS 319, PERFUMARIA 40, VERDURAS 1, FRUTAS 1). A classe é mais granular e cobre
 * o dobro, então é ela que vira categoria; o grupo fica de fora porque repetiria os mesmos nomes
 * com menos informação.
 *
 * <p><b>O recado desagradável, que tem de ficar escrito:</b> este cliente praticamente não
 * categoriza. São <b>34.871 produtos sem classe</b> de 35.619 — <b>92%</b>. O produto sem classe
 * chega ao LC com {@code id_categoria} nulo, que é o que a origem tem; inventar uma categoria
 * "GERAL" para os 92% seria fabricar informação.
 *
 * <p>DIVERSOS cai pela regra de genérico ({@link SysAlaUtil#GENERICOS}), levando junto os 234
 * produtos que a usavam — eles ficam sem categoria, como os outros 34.871.
 *
 * <p>Deixa {@code ctx["mapaCategoriaSysAla"]} ({@code cprod_codigo} como texto &rarr;
 * {@code categoria.id}).
 */
public class SysAlaCategoriaStep extends StepBase {

    private static final int CATEGORIAS_FIXAS = 1;

    public static final String CHAVE_MAPA = SysAlaUtil.MAPA_CATEGORIA;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIAS_FIXAS + 1),
                   "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cprod_codigo, cprod_nome FROM sys_classe_produto ORDER BY cprod_codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.0000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SysAlaUtil.txt(rs, "cprod_nome");
                String id = SysAlaUtil.txt(rs, "cprod_codigo");
                if (SysAlaUtil.generico(nome)) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo sys_classe_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SysAlaCategoriaStep] " + ins + " categoria(s); " + ign
            + " descartada(s) por nome generico.");

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS,
            "rollback categoria");
    }
}
