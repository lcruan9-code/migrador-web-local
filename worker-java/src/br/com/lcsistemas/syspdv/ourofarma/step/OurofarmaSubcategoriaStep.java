package br.com.lcsistemas.syspdv.ourofarma.step;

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
 * VSM ({@code seccoes}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>154 seções na base de referência (MEDICAMENTOS, PERFUMARIA, GENÉRICOS…).
 *
 * <p><b>Todas ficam sob a categoria 1.</b> É o que o script do setor faz
 * ({@code select 1, nomesec, ...}) e não é descuido: na origem a seção
 * ({@code produtos.CODSECCAO}) e a classe ({@code produtos.CODCLASSE}) são dimensões
 * <b>independentes</b> — não existe coluna em {@code seccoes} apontando para {@code classes}.
 * Amarrar cada seção a uma classe exigiria escolher uma das 7 por conta própria, e qualquer
 * escolha seria invenção. No LC o produto continua apontando para as duas separadamente.
 *
 * <p>Deixa {@code ctx["mapaSubcategoriaOurofarma"]} ligando {@code CODSEC} ao id do LC.
 */
public class OurofarmaSubcategoriaStep extends StepBase {

    private static final int SUBCATEGORIA_FIXAS = 1;
    /** A categoria que o LC já traz — ver o javadoc da classe. */
    private static final int CATEGORIA_RAIZ = 1;
    static final String CHAVE_MAPA = "mapaSubcategoriaOurofarma";

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = "
            + (SUBCATEGORIA_FIXAS + 1), "reset AI subcategoria");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT CODSEC, " + OfUtil.txtSql("NOMESEC") + " AS NOMESEC "
                + "FROM " + OfUtil.SCHEMA + ".seccoes ORDER BY CODSEC");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, "
                + "ativo) VALUES (" + CATEGORIA_RAIZ + ", ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("CODSEC");
                String nome = OfUtil.txt(rs.getString("NOMESEC"));
                if (nome.isEmpty()) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo seccoes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS,
            "rollback subcategoria");
    }
}
