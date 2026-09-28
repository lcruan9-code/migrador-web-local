package br.com.lcsistemas.syspdv.smallsoft.step;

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
 * SMALLSOFT ({@code ESTOQUE.NOME}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>Não há tabela de categoria: o campo {@code NOME} do estoque é que faz esse papel (o nome
 * do produto é a {@code DESCRICAO}). SCRIPT: só entra o que <b>começa com letra</b>
 * ({@code REGEXP '^[A-Za-z]'}) — é o filtro que descarta lixo numérico.
 *
 * <p>No banco de referência o campo está <b>nulo nos 1.615 produtos</b>: nenhuma categoria
 * entra, e o produto fica sem categoria. É o cadastro do cliente, não defeito.
 *
 * <p>Deixa {@code ctx["mapaCategoriaSm"]} (nome em maiúscula &rarr; categoria.id).
 */
public class SmCategoriaStep extends StepBase {

    public static final String CHAVE_MAPA = "mapaCategoriaSm";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT NOME FROM ESTOQUE");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SmUtil.txt(rs.getString(1));
                if (!comecaComLetra(nome)) continue;
                String chave = nome.toUpperCase();
                if (mapa.containsKey(chave)) continue;
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE.NOME: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SCRIPT: {@code nome REGEXP '^[A-Za-z]'}. */
    static boolean comecaComLetra(String v) {
        String s = SmUtil.txt(v);
        if (s.isEmpty()) return false;
        char c = s.charAt(0);
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                   "rollback categoria");
    }
}
