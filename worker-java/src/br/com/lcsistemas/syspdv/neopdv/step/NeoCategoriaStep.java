package br.com.lcsistemas.syspdv.neopdv.step;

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
 * NEOPDV ({@code DEPARTAMENTO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p><b>A categoria vem do DEPARTAMENTO, não da SECAO.</b> O script manual manda
 * {@code secao → categoria} e {@code departamento → subcategoria}, mas no NEOPDV a SECAO e a
 * SUBSECAO vêm de fábrica com uma linha de exemplo cada ("DIVISAO DE PRODUTOS EXEMPLO
 * FEMININO" / "... REGATA") e <b>todos</b> os produtos apontam para ela: migrar assim deixa o
 * cliente com uma única categoria sem sentido. Quem agrupa de verdade é o DEPARTAMENTO — 51
 * cadastrados, 49 em uso no banco de referência (TEMPERO, BEBIDAS, CERVEJA, FRIOS...).
 *
 * <p>Deixa {@code ctx["mapaCategoriaNeo"]} (DEPARTAMENTO.CODIGO &rarr; categoria.id).
 */
public class NeoCategoriaStep extends StepBase {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;
    static final String CHAVE_MAPA = "mapaCategoriaNeo";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIA_FIXAS + 1),
                   "reset AI categoria");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, COMISSAOVAREJO, "
                + "CAST(DESCRICAO AS VARCHAR(60) CHARACTER SET OCTETS) AS DESCRICAO "
                + "FROM DEPARTAMENTO ORDER BY CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, datahora_alteracao, ativo) "
                + "VALUES (?,?,NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("CODIGO");
                String nome = octets(rs, "DESCRICAO");
                if (nome.isEmpty()) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.setDouble(2, numBR(rs, "COMISSAOVAREJO"));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo DEPARTAMENTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS, "rollback categoria");
    }
}
