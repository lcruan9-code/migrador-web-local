package br.com.lcsistemas.syspdv.pontti.step;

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
 * PONTTI ({@code categoria_produto}) → {@code lc_sistemas.categoria}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.categoria(nome, comissao, pode_gourmet,
 * datahora_alteracao, ativo) select upper(titulo), 0.000, 'SIM', now(), 1 from
 * categoria_produto where length(titulo)>=1 and titulo not in('Geral','Diversos','padrao')
 * group by titulo} — o nome vai em MAIÚSCULA, e o produto casa por
 * {@code produto.Id_Categoria_Produto = categoria_produto.Id}.
 */
public class PonttiCategoriaStep extends StepBase {

    private static final String[] IGNORADOS = { "GERAL", "DIVERSOS", "PADRAO" };

    public static final String CHAVE_MAPA = "mapaCategoriaPontti";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<String, Integer> porNome  = new HashMap<String, Integer>();
        Map<String, Integer> porChave = new HashMap<String, Integer>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT Id, Titulo FROM categoria_produto");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String id   = PonttiUtil.txt(rs.getString(1));
                String nome = PonttiUtil.chave(rs.getString(2));   // SCRIPT: upper(titulo)
                if (id.isEmpty() || nome.isEmpty() || ignorado(nome)) continue;

                Integer idCat = porNome.get(nome);
                if (idCat == null) {
                    try {
                        pst.setString(1, fit(nome, 45));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) idCat = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (idCat != null) porNome.put(nome, idCat);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (idCat != null) porChave.put(id, idCat);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo categoria_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porChave);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static boolean ignorado(String nome) {
        for (String i : IGNORADOS) if (i.equalsIgnoreCase(nome)) return true;
        return false;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                   "rollback categoria");
    }
}
