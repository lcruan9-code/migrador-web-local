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
 * RCA FARMA {@code dbo.ProdutoNCM} -> {@code lc_sistemas.ncm}.
 *
 * <p>MEDIDO: o catalogo da origem tem <b>16.472</b> NCMs, mas so' <b>307</b> sao usados por
 * algum produto, e os 307 tem exatamente 8 digitos. Migrar o catalogo inteiro encheria o
 * cadastro do cliente com 16 mil linhas que ele nunca vai ver, entao entram so' os usados
 * — e' o mesmo criterio do script do setor ({@code inner join produto}).
 *
 * <p>Nenhum produto aponta para NCM inexistente, entao nao ha' orfao a tratar.
 *
 * <p>{@code ProdutoNCM.NCM} e' {@code varchar(max)} no SQL Server, e coluna desse tipo nao
 * aceita ORDER BY nem DISTINCT — por isso a ordem e' por {@code idProdutoNCM} e a
 * deduplicacao por codigo acontece aqui no Java.
 */
public class RcaFarmaNcmStep extends StepBase {

    private static final int NCM_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaNcmRcaFarma";

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCM_FIXOS + 1), "reset AI ncm");

        Map<String, Integer> mapa     = new HashMap<String, Integer>();
        Map<String, Integer> porCodigo = new HashMap<String, Integer>();
        int ins = 0, err = 0, invalidos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT n.idProdutoNCM, n.NCM, n.Descricao FROM "
                + RcaUtil.SCHEMA + ".ProdutoNCM n WHERE EXISTS (SELECT 1 FROM "
                + RcaUtil.SCHEMA + ".Produto p WHERE p.idProdutoNCM = n.idProdutoNCM) "
                + "ORDER BY n.idProdutoNCM");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', ?, 0, 0, 0, 0, NULL, NULL, '', '', 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String id     = RcaUtil.txt(rs.getString("idProdutoNCM"));
                String codigo = RcaUtil.soDigitos(rs.getString("NCM"));
                String desc   = RcaUtil.txt(rs.getString("Descricao"));
                if (id.isEmpty() || codigo.length() != 8) { invalidos++; continue; }

                Integer idLc = porCodigo.get(codigo);
                if (idLc == null) {
                    try {
                        pst.setString(1, fit(codigo, 10));
                        pst.setString(2, desc);
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) idLc = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (idLc != null) porCodigo.put(codigo, idLc);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "ncm " + codigo + " -> " + e.getMessage());
                        err++;
                    }
                }
                if (idLc != null) mapa.put(id, idLc);
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.ProdutoNCM: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[RcaFarmaNcmStep] " + ins + " NCM(s) migrados, " + invalidos
            + " descartado(s) por nao ter 8 digitos.");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, invalidos);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS,
            "rollback RcaFarmaNcmStep");
    }
}
