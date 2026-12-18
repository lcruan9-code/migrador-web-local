package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RM SISTEMAS ({@code dbo.tab_estoque.GrupoEstoque}) → {@code lc_sistemas.categoria}.
 *
 * <p><b>18/12/2026 — por que este step nasceu.</b> O RM não tinha step de categoria,
 * subcategoria nem fabricante: o {@code RmProdutoStep} não gravava nenhum dos três, então
 * <b>todo produto migrado chegava ao LC na categoria PADRAO</b>. Foi o mesmo defeito que a
 * loja Tiburcio relatou no HARDCLUB, esperando para acontecer na próxima migração do RM.
 *
 * <p>No RM a classificação é texto no próprio cadastro de produto — não há tabela de grupos
 * com código. Então a categoria sai do {@code DISTINCT} do texto, e o produto casa por nome.
 *
 * <p>Nome que já é "PADRAO" não vira linha nova: aponta para a linha 1 de fábrica, senão o
 * LC fica com duas categorias PADRAO.
 *
 * <p>DESTINO conferido em banco_novo.sql: {@code categoria(nome, comissao, pode_gourmet,
 * datahora_alteracao, ativo)}, {@code nome} varchar(45).
 *
 * <p>Monta ctx["mapaCategoriaRm"]: chave do nome ({@link RmColunas#chave}) → categoria.id.
 */
public class RmCategoriaStep extends StepBase {

    static final String MAPA = "mapaCategoriaRm";
    static final int ID_PADRAO = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        execIgnore(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1", "limpa categoria");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        String col = RmColunas.colunaEstoque(ms, "GrupoEstoque", "GrupoProd");
        if (col == null) {
            RmColunas.avisaAusente(getNome(), "categoria", "GrupoEstoque", "GrupoProd");
            ctx.put(MAPA, mapa);
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT " + RmColunas.texto(col, 45) + " AS NOME, COUNT(*) AS N "
                + "FROM dbo.tab_estoque e "
                + "WHERE LEN(LTRIM(RTRIM(ISNULL(e." + col + ",'')))) >= 1 "
                + "GROUP BY " + RmColunas.texto(col, 45) + " ORDER BY N DESC, NOME");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?,0,'SIM',NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = rs.getString("NOME");
                if (nome == null || nome.trim().isEmpty()) continue;
                String chave = RmColunas.chave(nome);
                // A loja escreve o mesmo nome de varias formas ("FERRAMENTAS", " ferramentas ").
                // Sao a mesma categoria — e o nome que fica e' o que ela MAIS usa, nao o
                // primeiro em ordem alfabetica, que deixaria o cadastro do cliente minusculo.
                if (mapa.containsKey(chave)) continue;
                if ("PADRAO".equals(chave) || "PADRÃO".equals(chave)) {
                    mapa.put(chave, ID_PADRAO);   // a linha de fabrica ja' e' essa
                    continue;
                }
                try {
                    pst.setString(1, fit(nome.trim(), 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(chave, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria=" + fit(nome, 40) + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + col + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
            "rollback RmCategoriaStep");
    }
}
