package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * PROSYSTEM (MySQL prosystem.estoque_lote) → lc_sistemas.lote + lotedet
 *
 * <p>1 - SCRIPT.txt (linhas 313-345): só lotes com saldo &gt; 0 e vencimento não vencido
 * ({@code date(vencimento) >= date(now())}), religados ao produto por
 * {@code estoque_lote.produto = produto.codigo}. lote(id_localestoque=1, data_validade=
 * vencimento (ou hoje se nulo), data_fabricacao=hoje — o .txt usa {@code date(now())} fixo,
 * não a data real de fabricação, replicado aqui fielmente). lotedet(quantidade=saldo,
 * tipo='LE', motivo='MIGRACAO'). Ao final, marca {@code produto.pode_lote='S'} para todo
 * produto que ganhou lote (linha 343-345).
 *
 * <p>Depende de {@code ctx["mapaProdutoProsystem"]} (codigo origem(String) → produto.id),
 * montado pelo {@link ProsystemProdutoStep}.
 */
@SuppressWarnings("unchecked")
public class ProsystemLoteStep extends StepBase {

    @Override public String getNome() { return "LoteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        Map<String, Integer> mapaProduto = (Map<String, Integer>) ctx.get("mapaProdutoProsystem");
        if (mapaProduto == null) {
            LOG.warning("[ProsystemLoteStep] mapaProdutoProsystem ausente — lote vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.lotedet");
        exec(my, "DELETE FROM lc_sistemas.lote");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null;
        PreparedStatement pstLote = null, pstDet = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT produto, lote, vencimento, estoque FROM prosystem.estoque_lote " +
                "WHERE estoque > 0 AND vencimento IS NOT NULL AND vencimento >= CURRENT_DATE()");

            pstLote = prepararInsert(my,
                "INSERT INTO lc_sistemas.lote(id_empresa, id_produto, id_localestoque, nome, " +
                "data_validade, data_fabricacao, saldo, tipo) " +
                "VALUES (1, ?, 1, ?, ?, CURRENT_DATE, ?, 'OK')",
                Statement.RETURN_GENERATED_KEYS);
            pstDet = prepararInsert(my,
                "INSERT INTO lc_sistemas.lotedet(id_lote, id_usuario, quantidade, data_hora, tipo, motivo) " +
                "VALUES (?, 1, ?, CURRENT_TIMESTAMP, 'LE', 'MIGRACAO')");

            while (rs.next()) {
                String codProduto = s(rs.getString("produto"));
                String nomeLote   = s(rs.getString("lote"));
                Date   vencto     = safeGetDate(rs, "vencimento");
                double saldo      = numBR(rs, "estoque");

                Integer idProduto = mapaProduto.get(codProduto);
                if (idProduto == null) { ign++; continue; }

                try {
                    pstLote.setInt(1, idProduto);
                    pstLote.setString(2, fit(nomeLote, 40));
                    if (vencto != null) pstLote.setDate(3, vencto); else pstLote.setNull(3, Types.DATE);
                    pstLote.setDouble(4, saldo);
                    pstLote.executeUpdate();

                    ResultSet gk = pstLote.getGeneratedKeys();
                    int idLote = gk.next() ? gk.getInt(1) : 0;
                    close(gk);

                    if (idLote > 0) {
                        pstDet.setInt(1, idLote);
                        pstDet.setDouble(2, saldo);
                        pstDet.executeUpdate();
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ProsystemLoteStep] produto=" + codProduto + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "lote produto=" + codProduto + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo estoque_lote: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pstLote); close(pstDet); }

        execIgnore(my,
            "UPDATE lc_sistemas.produto SET pode_lote = 'S' " +
            "WHERE id IN (SELECT id_produto FROM lc_sistemas.lote)",
            "marcar pode_lote");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.lotedet", "rollback ProsystemLoteStep (det)");
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.lote", "rollback ProsystemLoteStep");
    }
}
