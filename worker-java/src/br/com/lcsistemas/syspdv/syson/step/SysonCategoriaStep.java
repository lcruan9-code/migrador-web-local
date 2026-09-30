package br.com.lcsistemas.syspdv.syson.step;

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
 * SYSON ({@code categorias} + {@code cadproduto.grupo}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>São <b>duas fontes</b>, como no script: a tabela {@code categorias} (ligada ao produto por
 * {@code cadproduto.idcategoria}) e o campo de texto {@code cadproduto.grupo}, que é o que
 * versões antigas do PDV preenchiam. Na base de referência a tabela tem 156 nomes e o grupo só
 * traz {@code PADRAO} — mas o step cobre os dois porque a origem varia de cliente para cliente.
 *
 * <p>Deixa dois mapas: {@code ctx["mapaCategoriaSyson"]} (nome em maiúsculas → id) e
 * {@code ctx["mapaCategoriaIdSyson"]} ({@code categorias.id} da origem → id), que é o caminho
 * preciso quando dois produtos apontam para categorias de mesmo nome.
 */
public class SysonCategoriaStep extends StepBase {

    private static final int CATEGORIAS_FIXAS = 1;

    public static final String CHAVE_MAPA    = "mapaCategoriaSyson";
    public static final String CHAVE_MAPA_ID = "mapaCategoriaIdSyson";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIAS_FIXAS + 1),
                   "reset AI categoria");

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Map<Integer, Integer> porId  = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            // 1. a tabela de categorias — guarda também o id da origem
            Statement st = null; ResultSet rs = null;
            try {
                st = origem.createStatement();
                rs = st.executeQuery("SELECT id, nome FROM categorias ORDER BY id");
                while (rs.next()) {
                    String nome = SysonUtil.txt(rs.getString(2));
                    if (SysonUtil.generico(nome)) { ign++; continue; }
                    Integer id = inserir(ctx, pst, porNome, nome);
                    if (id == null) { err++; continue; }
                    porId.put(Integer.valueOf(rs.getInt(1)), id);
                    ins++;
                }
            } finally { close(rs); close(st); }

            // 2. o grupo digitado no produto
            try {
                st = origem.createStatement();
                rs = st.executeQuery("SELECT DISTINCT grupo FROM cadproduto");
                while (rs.next()) {
                    String nome = SysonUtil.txt(rs.getString(1));
                    if (SysonUtil.generico(nome)) { ign++; continue; }
                    if (porNome.containsKey(SysonUtil.upper(nome))) continue;
                    if (inserir(ctx, pst, porNome, nome) == null) err++; else ins++;
                }
            } finally { close(rs); close(st); }

            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo categorias/grupo: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(CHAVE_MAPA, porNome);
        ctx.put(CHAVE_MAPA_ID, porId);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Insere e devolve o id; null quando o banco recusou. Nome repetido reusa o que já entrou. */
    private Integer inserir(MigracaoContext ctx, PreparedStatement pst,
                            Map<String, Integer> porNome, String nome) {
        String chave = SysonUtil.upper(nome);
        Integer existente = porNome.get(chave);
        if (existente != null) return existente;
        try {
            pst.setString(1, fit(nome, 100));
            pst.executeUpdate();
            ResultSet gk = pst.getGeneratedKeys();
            Integer id = gk.next() ? Integer.valueOf(gk.getInt(1)) : null;
            close(gk);
            if (id != null) porNome.put(chave, id);
            return id;
        } catch (SQLException e) {
            guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
            return null;
        }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS, "rollback categoria");
    }
}
