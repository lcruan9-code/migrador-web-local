package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.hardclub.HardclubVariante;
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
 * HARDCLUB: o nível que TEM NOME vira {@code lc_sistemas.categoria}.
 *
 * <p>O {@code cadprod} tem dois níveis, {@code COD_GRUPO} e {@code COD_SGRUPO}, e cada
 * geração do sistema nomeia um deles — ver {@link HardclubVariante}:
 *
 * <ul>
 *   <li><b>CUMBICA</b> (mercearia): não existe a tabela {@code grupos}; quem tem nome é
 *       {@code sgrupos} (48 linhas). O <b>subgrupo</b> vira a categoria.</li>
 *   <li><b>TIBURCIO</b> (Neofarma Drogaria): {@code grupos} tem 13 nomes que cobrem
 *       16.929 dos 16.930 produtos, e {@code sgrupos} está <b>vazia</b>. O <b>grupo</b>
 *       vira a categoria.</li>
 * </ul>
 *
 * <p><b>18/12/2026 — o defeito que isto conserta.</b> O step lia {@code sgrupos} e mais
 * nada. Na Tiburcio ela está vazia, então nenhuma categoria era criada e <b>os 16.930
 * produtos caíam na categoria PADRAO</b> do LC. Foi assim que a loja recebeu o cadastro.
 *
 * <p>Com os dois níveis nomeados, o grupo é a categoria e o subgrupo a subcategoria. Sem
 * nome em nenhum, o step avisa no log e tudo fica na padrão — inventar "GRUPO 003" seria
 * pior que não ter.
 *
 * <p>{@code sgrupos} não tem {@code COD_GRUPO} e a coluna de filial chama
 * {@code COD_FILAIL} (typo da origem).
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
            HardclubVariante v = HcUtil.variante(ctx, or);
            // A categoria sai de grupos quando ele tem nome; senao de sgrupos (CUMBICA).
            boolean peloGrupo = v.grupoTemNome();
            String tabela = peloGrupo ? "grupos"     : "sgrupos";
            String colCod = peloGrupo ? "COD_GRUPO"  : "COD_SGRUPO";
            String colNome = peloGrupo ? "DES_GRUPO" : "DES_SGRUPO";

            st = or.createStatement();
            rs = st.executeQuery("SELECT DISTINCT TRIM(" + colCod + ") AS COD, "
                + colNome + " AS NOME FROM " + v.schema() + "." + tabela
                + " ORDER BY 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod = HcUtil.txt(rs.getString("COD"));
                String nome = HcUtil.txt(rs.getString("NOME"));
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
            throw new MigracaoException(getNome(),
                "Erro lendo a tabela de categorias: " + e.getMessage(), e);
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
