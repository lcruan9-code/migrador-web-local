package br.com.lcsistemas.syspdv.sysala.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SYS ALA ({@code sys_produto.prod_cod_ncm}, descrito pelo {@code sys_ncm}) &rarr;
 * {@code lc_sistemas.ncm}.
 *
 * <p><b>Entra só o NCM que algum produto usa, não a tabela inteira.</b> O {@code sys_ncm} do SYS
 * ALA é a tabela oficial da Receita embutida no sistema: <b>11.088 linhas</b>, das quais o
 * cliente usa uma fração. Migrar as 11.088 encheria o cadastro do LC de NCM que ninguém
 * referencia; o {@code DISTINCT} sobre o produto traz exatamente o que o catálogo precisa.
 *
 * <p><b>A descrição vem junto</b>, o que nem todo sistema permite: o {@code LEFT JOIN} com o
 * {@code sys_ncm} dá o texto oficial. NCM que o produto usa mas não existe no {@code sys_ncm}
 * entra assim mesmo, só que sem descrição — o código é o que importa para o fiscal.
 *
 * <p>Medido na base de referência em 27/11/2026: {@code prod_cod_ncm} está preenchido nos
 * <b>35.619 produtos</b> (a coluna é NOT NULL na origem), então nenhum produto fica sem NCM.
 */
public class SysAlaNcmStep extends StepBase {

    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCM_FIXOS + 1),
                   "reset AI ncm");

        int ins = 0, err = 0, semDescricao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT TRIM(p.prod_cod_ncm) AS ncm, MAX(n.ncm_descricao) AS descricao"
                + "  FROM sys_produto p"
                + "  LEFT JOIN sys_ncm n ON TRIM(n.ncm_codigo) = TRIM(p.prod_cod_ncm)"
                + " WHERE p.prod_cod_ncm IS NOT NULL"
                + " GROUP BY TRIM(p.prod_cod_ncm)");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, vigenciainicio, "
                + "vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', ?, 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1)");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String ncm = SysAlaUtil.ncm(SysAlaUtil.txt(rs, "ncm"));
                if (ncm.isEmpty() || !vistos.add(ncm)) continue;
                String descricao = SysAlaUtil.txt(rs, "descricao");
                if (descricao.isEmpty()) semDescricao++;
                try {
                    pst.setString(1, ncm);
                    pst.setString(2, fit(descricao, 255));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo sys_produto.prod_cod_ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SysAlaNcmStep] " + ins + " NCM usado(s) pelo catalogo; " + semDescricao
            + " sem descricao no sys_ncm.");

        ctx.setMapaNcm(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rs.next()) {
                String c = rs.getString(2);
                if (c != null && !c.trim().isEmpty() && !mapa.containsKey(c.trim())) {
                    mapa.put(c.trim(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo lc_sistemas.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS, "rollback ncm");
    }
}
