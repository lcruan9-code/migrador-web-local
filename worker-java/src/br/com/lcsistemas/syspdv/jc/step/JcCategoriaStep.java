package br.com.lcsistemas.syspdv.jc.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * JC Sistemas ({@code GRUPOS}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>SCRIPT: entra a {@code DESCGRU} não vazia e fora de 'GERAL'/'PADRAO'; o produto casa por
 * {@code PRODUTOS.CODGRU = GRUPOS.CODGRU}.
 *
 * <p>Deixa {@code ctx["mapaCategoriaJc"]} ({@code CODGRU → categoria.id}).
 */
public class JcCategoriaStep extends StepBase {

    public static final String CHAVE_MAPA = "mapaCategoriaJc";

    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList("GERAL", "PADRAO", "PADRÃO"));

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Map<String, Integer> porCodigo = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT CODGRU, DESCGRU FROM dbo.Grupos");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = JcUtil.txt(rs.getString(1));
                String nome   = JcUtil.txt(rs.getString(2));
                if (codigo.isEmpty() || nome.isEmpty()) { ign++; continue; }
                if (GENERICOS.contains(nome.toUpperCase())) { ign++; continue; }

                String chave = nome.toUpperCase();
                Integer id = porNome.get(chave);
                if (id == null) {
                    try {
                        pst.setString(1, fit(nome, 45));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) porNome.put(chave, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (id != null) porCodigo.put(codigo, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Grupos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porCodigo);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback categoria");
    }
}
