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
 * RCA FARMA {@code dbo.ProdutoCEST} -> {@code lc_sistemas.cest}.
 *
 * <p>MEDIDO: 984 CESTs no catalogo da origem, <b>5 usados</b> por <b>22 produtos</b> — os
 * mesmos 22 que tem o imposto de substituicao tributaria. Entram so' os usados, pelo mesmo
 * motivo do {@link RcaFarmaNcmStep}. Os 5 tem 7 digitos.
 *
 * <p>{@code cest.ncm} fica no enchimento padrao do destino: a origem guarda CEST e NCM em
 * tabelas separadas e nao diz qual NCM corresponde a qual CEST. O vinculo que importa — o
 * do <b>produto</b> com cada um — e' feito no {@link RcaFarmaProdutoStep}.
 */
public class RcaFarmaCestStep extends StepBase {

    private static final int CEST_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaCestRcaFarma";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (CEST_FIXOS + 1), "reset AI cest");

        Map<String, Integer> mapa      = new HashMap<String, Integer>();
        Map<String, Integer> porCodigo = new HashMap<String, Integer>();
        int ins = 0, err = 0, invalidos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT c.idProdutoCEST, c.CEST, c.Descricao FROM "
                + RcaUtil.SCHEMA + ".ProdutoCEST c WHERE EXISTS (SELECT 1 FROM "
                + RcaUtil.SCHEMA + ".Produto p WHERE p.idProdutoCEST = c.idProdutoCEST) "
                + "ORDER BY c.idProdutoCEST");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', ?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String id     = RcaUtil.txt(rs.getString("idProdutoCEST"));
                String codigo = RcaUtil.soDigitos(rs.getString("CEST"));
                String desc   = RcaUtil.txt(rs.getString("Descricao"));
                if (id.isEmpty() || codigo.length() != 7) { invalidos++; continue; }

                Integer idLc = porCodigo.get(codigo);
                if (idLc == null) {
                    try {
                        pst.setString(1, fit(codigo, 9));
                        pst.setString(2, desc);
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) idLc = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (idLc != null) porCodigo.put(codigo, idLc);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "cest " + codigo + " -> " + e.getMessage());
                        err++;
                    }
                }
                if (idLc != null) mapa.put(id, idLc);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.ProdutoCEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[RcaFarmaCestStep] " + ins + " CEST(s) migrados, " + invalidos
            + " descartado(s) por nao ter 7 digitos.");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, invalidos);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS,
            "rollback RcaFarmaCestStep");
    }
}
