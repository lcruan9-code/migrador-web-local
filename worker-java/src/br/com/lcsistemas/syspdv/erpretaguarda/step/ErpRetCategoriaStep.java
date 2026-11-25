package br.com.lcsistemas.syspdv.erpretaguarda.step;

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
 * ERP RETAGUARDA ({@code GRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>SCRIPT: {@code descricao not in('Geral','Diversos','padrao')}. Na base de referência são 20
 * grupos e <b>os 2.475 produtos casam</b> por {@code PRODUTO.GRUPO = GRUPO.CODIGO} — mas o grupo 1
 * é "DIVERSOS", que o script considera genérico: esses produtos entram sem categoria, de
 * propósito, e o ajuste final do LC resolve.
 *
 * <p>Deixa {@code ctx["mapaCategoriaErpRet"]} ({@code GRUPO.CODIGO → categoria.id}).
 */
public class ErpRetCategoriaStep extends StepBase {

    private static final int CATEGORIAS_FIXAS = 1;

    public static final String CHAVE_MAPA = ErpRetUtil.MAPA_CATEGORIA;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIAS_FIXAS + 1),
                   "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, DESCRICAO FROM GRUPO");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = ErpRetUtil.txt(rs, "DESCRICAO");
                String codigo = ErpRetUtil.txt(rs, "CODIGO");
                if (ErpRetUtil.generico(nome)) { ign++; continue; }
                try {
                    // categoria.nome e' varchar(45); GRUPO.DESCRICAO e' VARCHAR(35)
                    pst.setString(1, fit(nome.toUpperCase(), 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GRUPO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS, "rollback categoria");
    }
}
