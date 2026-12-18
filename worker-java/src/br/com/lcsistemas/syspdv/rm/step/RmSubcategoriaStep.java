package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RM SISTEMAS ({@code dbo.tab_estoque.SubGrupoEstoque}) → {@code lc_sistemas.subcategoria}.
 *
 * <p>Roda DEPOIS do {@link RmCategoriaStep}: {@code subcategoria.id_categoria} é NOT NULL, e
 * o pai sai do par (grupo, subgrupo) da MESMA linha de {@code tab_estoque} — no RM a
 * classificação é texto repetido no cadastro do produto, não uma tabela com código.
 *
 * <p>Por isso a chave do mapa é o par, não o subgrupo sozinho: o mesmo nome de subgrupo pode
 * aparecer sob grupos diferentes, e cada combinação é uma subcategoria distinta no LC.
 *
 * <p>Subgrupo cujo grupo não mapeou (linha sem grupo, ou grupo "PADRAO") fica pendurado na
 * categoria 1 em vez de virar órfão — perder a subcategoria seria pior que pendurá-la na
 * padrão, e o {@code id_categoria} não aceita nulo.
 *
 * <p>DESTINO conferido em banco_novo.sql: {@code subcategoria(id_categoria, nome,
 * datahora_alteracao, ativo)}, {@code nome} varchar(45).
 *
 * <p>Monta ctx["mapaSubcategoriaRm"]: "CHAVE_GRUPO|CHAVE_SUBGRUPO" → subcategoria.id.
 */
public class RmSubcategoriaStep extends StepBase {

    static final String MAPA = "mapaSubcategoriaRm";

    /** A chave composta que o ProdutoStep também monta. */
    static String chavePar(String grupo, String subgrupo) {
        return RmColunas.chave(grupo) + "|" + RmColunas.chave(subgrupo);
    }

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        execIgnore(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "limpa subcategoria");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2", "reset AI subcategoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        String colSub = RmColunas.colunaEstoque(ms, "SubGrupoEstoque");
        if (colSub == null) {
            RmColunas.avisaAusente(getNome(), "subcategoria", "SubGrupoEstoque");
            ctx.put(MAPA, mapa);
            contarInseridos(ctx, 0);
            return;
        }
        String colGrupo = RmColunas.colunaEstoque(ms, "GrupoEstoque", "GrupoProd");

        Map<String, Integer> mapaCat = (Map<String, Integer>) ctx.get(RmCategoriaStep.MAPA);
        if (mapaCat == null) mapaCat = new HashMap<String, Integer>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT " + RmColunas.texto(colGrupo, 45) + " AS GRUPO, "
                + RmColunas.texto(colSub, 45) + " AS SUBGRUPO, COUNT(*) AS N "
                + "FROM dbo.tab_estoque e "
                + "WHERE LEN(LTRIM(RTRIM(ISNULL(e." + colSub + ",'')))) >= 1 "
                + "GROUP BY " + RmColunas.texto(colGrupo, 45) + ", " + RmColunas.texto(colSub, 45)
                + " ORDER BY N DESC, GRUPO, SUBGRUPO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (?,?,NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String grupo = rs.getString("GRUPO");
                String sub = rs.getString("SUBGRUPO");
                if (sub == null || sub.trim().isEmpty()) continue;

                String chave = chavePar(grupo, sub);
                // Como na categoria: a grafia que fica e' a mais usada pela loja.
                if (mapa.containsKey(chave)) continue;
                Integer idCat = mapaCat.get(RmColunas.chave(grupo));
                if (idCat == null) idCat = RmCategoriaStep.ID_PADRAO;

                try {
                    pst.setInt(1, idCat.intValue());
                    pst.setString(2, fit(sub.trim(), 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(chave, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "subcategoria=" + fit(sub, 40) + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + colSub + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1",
            "rollback RmSubcategoriaStep");
    }
}
