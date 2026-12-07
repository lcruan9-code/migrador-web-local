package br.com.lcsistemas.syspdv.facile.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * FACILE ({@code PRODUTOS.NCM} + catálogo {@code NCM}) → {@code lc_sistemas.ncm}
 *
 * <p>MEDIDO em 07/12/2026: os 5.777 produtos têm NCM preenchido, <b>todos com 8 dígitos e
 * nenhum com ponto</b> — são <b>69 códigos distintos</b>. Esta origem é a mais limpa que já
 * passou por aqui nesse campo: não há NCM truncado para decidir o que fazer (ao contrário do
 * CONTROLA ESTOQUE, com 5 cortados à direita, e do PALLAS, com zero à esquerda comido).
 *
 * <p>Só <b>um</b> código não é NCM: {@code 00000000}, no produto 2147, que se chama "TESTE".
 * Zero não é capítulo da NCM; entra como "sem NCM" e o produto cai no NCM fixo do LC.
 *
 * <h3>A descrição vem do catálogo do próprio Facile, e é um fragmento</h3>
 * A origem traz uma tabela {@code NCM} com 10.028 linhas (a TIPI inteira). <b>67 dos 69</b>
 * códigos usados estão lá. Os outros 2 são o {@code 00000000} (descartado acima) e o
 * {@code 39233090}, que é NCM válido e simplesmente falta no catálogo do cliente — esse
 * entra <b>sem descrição</b>, nunca inventada.
 *
 * <p>A descrição é hierárquica, no estilo da TIPI ({@code "-- OUTROS"}, {@code "- ASININOS"}),
 * e sozinha diz pouco. Entra assim mesmo: é o que a origem tem, e o LC mostra o código.
 *
 * <p><b>As alíquotas IBPT não entram.</b> MEDIDO: {@code NCM.ALIQ_NAC} é NULL nas
 * <b>10.028</b> linhas, e {@code ALIQ_IMP} também. Copiar zero para
 * {@code aliquota_nacional} faria a tela do LC afirmar "0% de tributo" onde o certo é "não
 * informado" — as colunas ficam no padrão do destino.
 */
public class FacileNcmStep extends StepBase {

    /** Código do NCM (8 dígitos) → id no destino. */
    static final String CHAVE_MAPA = "mapaNcmFacile";

    /** Linhas fixas que o LC já traz na `ncm` (CONTRATO §2). */
    private static final int FIXOS = 1;

    private static final int TAMANHO_NCM = 8;

    /**
     * Normaliza o NCM da origem. Devolve "" quando não é NCM — e <b>não completa com zero</b>
     * em nenhum dos lados: aqui não existe código truncado (os 5.777 têm 8 dígitos), então
     * qualquer coisa fora disso é lixo, não um código a ser consertado.
     */
    static String limpar(String raw) {
        String c = FacileUtil.digitos(raw);
        if (c.length() != TAMANHO_NCM) return "";
        if ("00000000".equals(c)) return "";
        return c;
    }

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (FIXOS + 1),
            "reset AI ncm");

        // código → descrição (vazia quando o catálogo do cliente não tem o código)
        Map<String, String> usados = new LinkedHashMap<String, String>();
        int descartados = 0;

        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT NCM FROM PRODUTOS");
            while (rs.next()) {
                String cod = limpar(FacileUtil.txt(rs, "NCM"));
                if (cod.isEmpty()) { descartados++; continue; }
                usados.put(cod, "");
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.NCM: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int comDescricao = 0;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT NUMERO, DESCRICAO FROM NCM");
            while (rs.next()) {
                String cod = limpar(FacileUtil.txt(rs, "NUMERO"));
                if (cod.isEmpty() || !usados.containsKey(cod)) continue;
                String desc = FacileUtil.txt(rs, "DESCRICAO");
                if (!desc.isEmpty() && usados.get(cod).isEmpty()) {
                    usados.put(cod, desc);
                    comDescricao++;
                }
            }
        } catch (SQLException e) {
            // catálogo ausente não impede a migração: os NCM entram sem descrição
            LOG.warning("[FacileNcmStep] catalogo NCM nao lido (" + e.getMessage()
                + ") — os codigos entram sem descricao.");
        } finally { close(rs); close(st); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, ativo) VALUES (?, '', ?, '1')",
                Statement.RETURN_GENERATED_KEYS);
            for (Map.Entry<String, String> e : usados.entrySet()) {
                try {
                    pst.setString(1, fit(e.getKey(), 10));
                    pst.setString(2, e.getValue());
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next()) mapa.put(e.getKey(), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException ex) {
                    LOG.warning("[FacileNcmStep] ncm=" + e.getKey() + ": " + ex.getMessage());
                    guardarAmostraErro(ctx, "ncm=" + e.getKey() + " → " + ex.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo ncm: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[FacileNcmStep] inseridos=" + ins + " (com descricao do catalogo="
            + comDescricao + ", sem descricao=" + (ins - comDescricao) + ")"
            + " descartados por nao serem NCM=" + descartados + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, descartados);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > " + FIXOS,
            "rollback FacileNcmStep");
    }
}
