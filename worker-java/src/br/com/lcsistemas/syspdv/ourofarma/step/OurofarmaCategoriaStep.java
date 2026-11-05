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
 * VSM ({@code classes}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>São só 7 classes na base de referência. A comissão vem junto, como no script do setor
 * ({@code IF(comissao IS NULL, 0, comissao)}).
 *
 * <p>Deixa {@code ctx["mapaCategoriaOurofarma"]} ligando {@code CODCLASS} ao id do LC.
 */
public class OurofarmaCategoriaStep extends StepBase {

    /** Categorias que o LC já traz na instalação (contrato §2). */
    private static final int CATEGORIA_FIXAS = 1;
    static final String CHAVE_MAPA = "mapaCategoriaOurofarma";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = "
            + (CATEGORIA_FIXAS + 1), "reset AI categoria");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLASS, " + OfUtil.txtSql("NOMECLASS") + " AS NOMECLASS, COMISSAO "
                + "FROM " + OfUtil.SCHEMA + ".classes ORDER BY CODCLASS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("CODCLASS");
                String nome = OfUtil.txt(rs.getString("NOMECLASS"));
                if (nome.isEmpty()) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 45));   // categoria.nome varchar(45)
                    pst.setDouble(2, numBR(rs, "COMISSAO"));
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
            throw new MigracaoException(getNome(), "Erro lendo classes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS,
            "rollback categoria");
    }
}
