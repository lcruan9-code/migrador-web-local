package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ACMIL (Firebird TB_FABRICANTE) → lc_sistemas.fabricante
 *
 * <p>ORIGEM: {@code TB_FABRICANTE(COD, <nome>)}. O nome do fabricante pode variar de coluna
 * entre bases, então o SELECT é ADAPTATIVO via {@link #probeColumns}/{@link #pick}
 * (FABRICANTE / NOME / DESCRICAO / RAZSOC). Exclui rótulos genéricos.
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code fabricante(nome, datahora_alteracao,
 * ativo)}.
 *
 * <p>Monta ctx["mapaFabricanteAcmil"]: TB_FABRICANTE.COD (String) → fabricante.id. O produto
 * resolve id_fabricante via {@code TB_PRODUTO.CODFAB = TB_FABRICANTE.COD}.
 */
public class AcmilFabricanteStep extends StepBase {

    private static final Set<String> EXCLUIR = new HashSet<>(java.util.Arrays.asList(
        "PADRAO", "PADRÃO", "OUTROS", "GERAL", "DIVERSOS", "SEM FABRICANTE", "NAO INFORMADO"));

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Set<String> cols = probeColumns(fb, "TB_FABRICANTE");
        String cNome = pick(cols, "fabricante", "nome", "descricao", "razsoc", "razaosocial");
        if (cNome == null) {
            // Sem tabela/coluna de nome — nada a migrar (produtos ficam sem fabricante).
            LOG.warning("[AcmilFabricanteStep] coluna de nome não encontrada em TB_FABRICANTE; pulando");
            ctx.put("mapaFabricanteAcmil", new HashMap<String, Integer>());
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT " + cNome + " AS nome FROM TB_FABRICANTE WHERE " + cNome + " IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString("nome"), 150);
                String key = nome.toUpperCase();
                if (nome.isEmpty() || EXCLUIR.contains(key) || !vistos.add(key)) continue;
                pst.setString(1, nome);
                try {
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    String m = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
                    boolean dup = m.contains("duplicat") || m.contains("unique")
                        || m.contains("primary key") || m.contains("violation of primary");
                    if (!dup) { // erro inesperado: não some com a FK do produto silenciosamente
                        LOG.warning("[AcmilFabricanteStep] nome=" + nome + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "fabricante " + nome + " -> " + e.getMessage());
                        contarErros(ctx, 1);
                    }
                    /* duplicado: ignora silenciosamente (comportamento atual) */
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_FABRICANTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[AcmilFabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = fb.createStatement();
            rg = sg.executeQuery("SELECT COD, " + cNome + " AS nome FROM TB_FABRICANTE WHERE " + cNome + " IS NOT NULL");
            while (rg.next()) {
                String cod = String.valueOf(rg.getInt("COD"));
                String nome = fit(rg.getString("nome"), 150).toUpperCase();
                Integer fabId = fabByNome.get(nome);
                if (fabId != null) mapa.put(cod, fabId);
            }
        } catch (SQLException e) { LOG.warning("[AcmilFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteAcmil", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback AcmilFabricanteStep");
    }
}
