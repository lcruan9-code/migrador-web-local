package br.com.lcsistemas.syspdv.gigatron.step;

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
 * GIGATRON ({@code PRODUTOS.COD_CLASS}) → {@code lc_sistemas.ncm}.
 *
 * <p>O NCM desta origem é o {@code COD_CLASS} do próprio produto, {@code varchar(8)}: 45
 * valores distintos, 3.195 produtos com 8 dígitos, 5 em branco, nenhum com caractere fora
 * de dígito. <b>Não existe tabela mestre de NCM</b> nesta base — só
 * {@code NCM_UNIDADE_EX} (NCM × unidade) e {@code CEST_NCM}, nenhuma das duas com
 * descrição. Por isso o NCM entra sem descrição, igual ao que o setor já fazia à mão.
 */
public class GigatronNcmStep extends StepBase {

    /** Linhas fixas do LC na tabela ncm (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa COD_CLASS → ncm.id, consumido pelo ProdutoStep. */
    static final String MAPA = "mapaNcmGigatron";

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
            rs = st.executeQuery(
                "SELECT DISTINCT COD_CLASS FROM " + GigatronProdutoStep.TABELA + " "
              + "WHERE COD_CLASS IS NOT NULL AND CHAR_LENGTH(TRIM(COD_CLASS)) = 8");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
              + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
              + "vigenciainicio, vigenciafim, chave, versao, ativo) "
              + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = GigatronUtil.soDigitos(GigatronUtil.txt(rs, "COD_CLASS"));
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
            throw new MigracaoException(getNome(), "Erro lendo COD_CLASS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] NCMs distintos: " + mapa.size());
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXAS,
                   "rollback GigatronNcmStep");
    }
}
