package br.com.lcsistemas.syspdv.lsinsgestor.step;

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
 * LSI NS GESTOR ({@code PRODUTO.NCM}) → {@code lc_sistemas.ncm}.
 *
 * <p>Na base de referência os 116 produtos têm NCM preenchido, 26 distintos, todos com 8
 * dígitos. A base tem uma tabela {@code TABELA_NCM} com 18.770 linhas, mas ela é o
 * catálogo oficial que o NS GESTOR distribui, não o cadastro do cliente — o que vale é o
 * NCM que o produto realmente usa.
 */
public class NsGestorNcmStep extends StepBase {

    /** Linhas fixas do LC na tabela ncm (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa NCM → ncm.id. */
    static final String MAPA = "mapaNcmNsGestor";

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI ncm");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // tamTexto/trimSql: o mesmo step atende a origem Firebird e a SQL Server, e só
            // as funções de texto mudam de dialeto (ver StepBase e o padrão do SYSPDV).
            rs = st.executeQuery(
                "SELECT DISTINCT NCM FROM " + NsGestorProdutoStep.TABELA
              + " WHERE NCM IS NOT NULL AND "
              + tamTexto(ctx, trimSql(ctx, "NCM")) + " = 8");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
              + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
              + "vigenciainicio, vigenciafim, chave, versao, ativo) "
              + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = NsGestorUtil.soDigitos(NsGestorUtil.txt(rs, "NCM"));
                if (codigo.length() != 8) continue;

                try {
                    pst.setString(1, fit(codigo, 10));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] ncm=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "ncm=" + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NCM: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] NCMs distintos: " + mapa.size());
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXAS,
                   "rollback NsGestorNcmStep");
    }
}
