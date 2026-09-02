package br.com.lcsistemas.syspdv.gerado.paiva.step;

import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import java.sql.*;

/**
 * GERADO PELA MIA a partir do schema de PAIVA. Origem: PRODUTOS
 *
 *   CODIGO                 -> codigo
 *   ESPECI                 -> nome
 *   UNIDADE                -> unidade
 *   REFERENCIA             -> referencia
 *   PRECO_CUSTO            -> preco_custo
 *   PRECO_VENDA            -> preco_venda
 *   GRUPO                  -> categoria
 *   MARCA                  -> fabricante
 *   NCM                    -> ncm
 *   QTD_ESTOQ              -> estoque
 *
 * REVISE ANTES DE PRODUCAO: a MIA acerta o nome do campo, nao a regra de
 * negocio da origem (registro logicamente excluido, multiempresa, moeda com
 * fator de conversao).
 */
public class PaivaProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto WHERE id > 0");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 1",
                   "reset AI produto");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "CAST(CODIGO AS VARCHAR(255) CHARACTER SET OCTETS) AS CODIGO, " +
                "CAST(ESPECI AS VARCHAR(255) CHARACTER SET OCTETS) AS ESPECI, " +
                "CAST(UNIDADE AS VARCHAR(255) CHARACTER SET OCTETS) AS UNIDADE, " +
                "CAST(REFERENCIA AS VARCHAR(255) CHARACTER SET OCTETS) AS REFERENCIA, " +
                "CAST(PRECO_CUSTO AS VARCHAR(255) CHARACTER SET OCTETS) AS PRECO_CUSTO, " +
                "CAST(PRECO_VENDA AS VARCHAR(255) CHARACTER SET OCTETS) AS PRECO_VENDA, " +
                "CAST(GRUPO AS VARCHAR(255) CHARACTER SET OCTETS) AS GRUPO, " +
                "CAST(MARCA AS VARCHAR(255) CHARACTER SET OCTETS) AS MARCA, " +
                "CAST(NCM AS VARCHAR(255) CHARACTER SET OCTETS) AS NCM, " +
                "CAST(QTD_ESTOQ AS VARCHAR(255) CHARACTER SET OCTETS) AS QTD_ESTOQ " +
                "FROM PRODUTOS"
            );
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto (`codigo`, `nome`, `unidade`, `referencia`, `preco_custo`, `preco_venda`, `categoria`, `fabricante`, `ncm`, `estoque`) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");

            while (rs.next()) {
                try {
                    pst.setString(1, octets(rs, "CODIGO"));
                    pst.setString(2, octets(rs, "ESPECI"));
                    pst.setString(3, octets(rs, "UNIDADE"));
                    pst.setString(4, octets(rs, "REFERENCIA"));
                    pst.setString(5, octets(rs, "PRECO_CUSTO"));
                    pst.setString(6, octets(rs, "PRECO_VENDA"));
                    pst.setString(7, octets(rs, "GRUPO"));
                    pst.setString(8, octets(rs, "MARCA"));
                    pst.setString(9, octets(rs, "NCM"));
                    pst.setString(10, octets(rs, "QTD_ESTOQ"));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    LOG.warning("[PaivaProdutoStep] linha ignorada: " + e.getMessage());
                    guardarAmostraErro(ctx, "produto: " + e.getMessage());
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally {
            close(rs); close(st); close(pst);
        }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                   "DELETE FROM lc_sistemas.produto WHERE id > 0",
                   "rollback PaivaProdutoStep");
    }
}
