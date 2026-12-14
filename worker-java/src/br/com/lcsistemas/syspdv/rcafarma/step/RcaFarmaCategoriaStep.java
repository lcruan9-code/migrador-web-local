package br.com.lcsistemas.syspdv.rcafarma.step;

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
 * RCA FARMA {@code dbo.ProdutoGrupo} -> {@code lc_sistemas.categoria}.
 *
 * <p>MEDIDO: a origem tem apenas <b>2 grupos</b>, "GERAL" e "VELA", e a esmagadora maioria
 * dos 8.347 produtos esta' em GERAL. Nomes genericos nao viram categoria — o LC ja' traz a
 * categoria 1 como padrao, e criar outra chamada "GERAL" so' duplicaria. O produto cujo
 * grupo foi descartado fica sem categoria e o ajuste final poe a padrao.
 *
 * <p>Mapa publicado: {@code idGrupo -> categoria.id}, so' com os grupos que viraram
 * categoria de verdade.
 */
public class RcaFarmaCategoriaStep extends StepBase {

    private static final int CATEGORIA_FIXAS = 1;
    static final String CHAVE_MAPA = "mapaCategoriaRcaFarma";

    /** Nomes que nao viram categoria (mesma intencao do script do setor). */
    private static final String[] GENERICOS = { "GERAL", "DIVERSOS", "PADRAO", "PADRÃO" };

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIA_FIXAS + 1),
                   "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0, descartados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idGrupo, Descricao FROM " + RcaUtil.SCHEMA
                + ".ProdutoGrupo ORDER BY Descricao");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String id   = RcaUtil.txt(rs.getString("idGrupo"));
                String nome = RcaUtil.txt(rs.getString("Descricao")).toUpperCase();
                if (id.isEmpty() || nome.isEmpty() || generico(nome)) { descartados++; continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.ProdutoGrupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[RcaFarmaCategoriaStep] " + ins + " categorias criadas, "
            + descartados + " grupo(s) generico(s) descartado(s) (ficam na categoria padrao do LC).");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, descartados);
        contarErros(ctx, err);
    }

    static boolean generico(String nome) {
        for (int i = 0; i < GENERICOS.length; i++) {
            if (GENERICOS[i].equalsIgnoreCase(nome)) return true;
        }
        return false;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS,
            "rollback RcaFarmaCategoriaStep");
    }
}
