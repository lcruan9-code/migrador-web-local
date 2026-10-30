package br.com.lcsistemas.syspdv.i9amazon.step;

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
 * I9 ({@code cad_produto.ncm}) → {@code lc_sistemas.ncm}.
 *
 * <p>527 NCMs distintos na base de referência. <b>12 produtos vêm com 7 dígitos</b> —
 * {@code 1041011} e {@code 2099000} —, que é o zero da frente perdido: o
 * {@link I9Util#ncm} devolve o zero e eles viram {@code 01041011} (ovino) e
 * {@code 02099000} (toucinho). Sem isso esses 12 ficariam sem NCM nenhum, que é o que o
 * script do setor fazia (ele exigia {@code length(ncm) = 8}).
 *
 * <p>A base tem uma tabela {@code sis_ncm} com 10.226 linhas, mas ela é o catálogo oficial
 * que o I9 distribui, não o cadastro do cliente — o que vale é o NCM que o produto usa.
 */
public class I9NcmStep extends StepBase {

    /** Linhas fixas do LC na tabela ncm (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa {@code ncm (8 dígitos) → ncm.id}. */
    static final String MAPA = "mapaNcmI9";

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI ncm");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Set<String> vistos = new HashSet<String>();
        int ins = 0, err = 0, completados = 0, invalidos = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT DISTINCT ncm FROM " + I9Produtos.TABELA
                               + " WHERE ncm IS NOT NULL AND ncm <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
              + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
              + "vigenciainicio, vigenciafim, chave, versao, ativo) "
              + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String bruto  = I9Util.s(rs.getString("ncm"));
                String codigo = I9Util.ncm(bruto);
                if (codigo.isEmpty()) { invalidos++; continue; }
                if (I9Util.soDigitos(bruto).length() == 7) completados++;
                if (!vistos.add(codigo)) continue;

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
        LOG.info("[" + getNome() + "] NCMs distintos=" + ins
               + " | com o zero da frente recuperado=" + completados
               + " sem tamanho de NCM=" + invalidos);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXAS,
                   "rollback I9NcmStep");
    }
}
