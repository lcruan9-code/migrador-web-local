package br.com.lcsistemas.syspdv.ecffs.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * ECF FS (MySQL {@code produto.nome_fabricante}) → {@code lc_sistemas.fabricante}
 *
 * <p>A origem não tem tabela de fabricante: o nome mora direto no produto, num
 * {@code varchar(25)} <b>preenchido com espaço à direita</b> ({@code 'PEQUENA TURMA   '}).
 * Daí o TRIM antes de comparar — sem ele o mesmo fabricante entraria várias vezes.
 *
 * <p><b>MEDIDO em 03/12/2026:</b> 6.916 dos 26.806 produtos têm fabricante, em <b>77</b>
 * nomes distintos (SATO 3.605, PULLA BULLA 471, SULTAN 366…).
 *
 * <p><b>Não confundir com {@code produto.codigo_fabricante}</b>: apesar do nome, ele é cópia
 * do {@code codigo_interno} em 19.953 das 26.805 linhas e não aponta para fabricante nenhum
 * — quem usa aquele campo é o {@link EcfFsProdutoStep}, como {@code referencia}.
 *
 * <p>Monta {@code ctx["mapaFabricanteEcfFs"]}: NOME(upper) → fabricante.id.
 */
public class EcfFsFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Set<String> nomes = new TreeSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT nome_fabricante FROM produto WHERE id > 0");
            while (rs.next()) {
                String nome = fit(rs.getString(1), 150).toUpperCase();
                if (!nome.isEmpty()) nomes.add(nome);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.nome_fabricante: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')");
            for (String nome : nomes) {
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fabricante: " + e.getMessage(), e);
        } finally { close(pst); }

        LOG.info("[EcfFsFabricanteStep] " + ins + " fabricante(s). Referência da base do"
            + " cliente em 03/12/2026: 77.");

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) mapa.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[EcfFsFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaFabricanteEcfFs", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
            "rollback EcfFsFabricanteStep");
    }
}
