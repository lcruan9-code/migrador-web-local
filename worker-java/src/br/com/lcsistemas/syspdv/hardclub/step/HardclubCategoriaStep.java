package br.com.lcsistemas.syspdv.hardclub.step;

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
 * HARDCLUB {@code sgrupos} → {@code lc_sistemas.categoria}.
 *
 * <p><b>Por que o subgrupo vira categoria, e não o grupo.</b> O {@code cadprod} tem dois
 * níveis: {@code COD_GRUPO} (13 códigos) e {@code COD_SGRUPO} (43). Só o subgrupo tem nome —
 * a tabela {@code sgrupos} (48 linhas, ex.: 997/998/999 especiais). O {@code COD_GRUPO} não
 * tem nome em <b>nenhuma</b> das 11 tabelas do dump: {@code descgrupo} é desconto de convênio
 * por grupo, não cadastro. Criar categoria "GRUPO 003" seria inventar nome; então o nível
 * com nome vira categoria e a subcategoria fica a padrão do LC (id 1).
 *
 * <p>{@code sgrupos} não tem {@code COD_GRUPO} e a coluna de filial chama
 * {@code COD_FILAIL} (typo da origem). 2 dos 43 subgrupos usados no {@code cadprod} não
 * existem em {@code sgrupos}: esses produtos ficam na categoria padrão.
 */
public class HardclubCategoriaStep extends StepBase {

    private static final int CATEGORIA_FIXAS = 1;
    static final String CHAVE_MAPA = "mapaCategoriaHardclub";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = "
            + (CATEGORIA_FIXAS + 1), "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT TRIM(COD_SGRUPO) AS COD, DES_SGRUPO FROM "
                + HcUtil.SCHEMA + ".sgrupos ORDER BY COD_SGRUPO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod = HcUtil.txt(rs.getString("COD"));
                String nome = HcUtil.txt(rs.getString("DES_SGRUPO"));
                if (cod.isEmpty() || nome.isEmpty() || mapa.containsKey(cod)) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + cod + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo sgrupos: " + e.getMessage(), e);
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
