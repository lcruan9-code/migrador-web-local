package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;

import java.sql.*;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * EXCEL (campo "unidade" dos registros) → lc_sistemas.unidade
 *
 * <p>Insere as unidades distintas que ainda não existem (preserva as 36 fixas,
 * inclui "UN" default) e monta o mapa descricao(UPPER) → unidade.id em ctx
 * ("mapaUnidadeExcel"). descricao limitada a 6 (>6 quebra a tela de produtos —
 * lição herdada do ARPA/Link PRO).
 */
public class ExcelUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    private static final int MAX_DESC = 6;

    /**
     * As colunas da planilha que trazem sigla de unidade.
     *
     * <p>Além da unidade do produto, cada tabela de preço do LC pode ser vendida numa unidade
     * diferente — a caixa com 12, o fardo com 6 — e isso vira
     * {@code produto.id_unidadeatacado2..4}. Todas resolvem contra ESTA tabela: o "UN" da
     * coluna de atacado e o "UN" da coluna de unidade são a mesma linha, não duas. Por isso a
     * criação acontece aqui, e não no step de produto: se a sigla do atacado não existisse na
     * {@code unidade}, o produto sairia com a unidade de atacado vazia e o operador só
     * descobriria na tela do PDV.
     */
    static final String[] COLUNAS_UNIDADE = {
        "unidade", "unidade_atacado2", "unidade_atacado3", "unidade_atacado4"
    };

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistros");
        if (regs == null) regs = Collections.emptyList();

        // Unidades já existentes (não duplicar)
        Set<String> existentes = new HashSet<>();
        Statement se = null; ResultSet re = null;
        try {
            se = my.createStatement();
            re = se.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (re.next()) {
                String d = re.getString(1);
                if (d != null) existentes.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelUnidadeStep] existentes: " + e.getMessage());
        } finally { close(re); close(se); }

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, " +
                "datahora_alteracao, ativo) VALUES (?, ?, 1, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            for (Map<String, String> r : regs) {
                for (String coluna : COLUNAS_UNIDADE) {
                    String desc = fit(ExcelValores.campo(r, coluna), MAX_DESC);
                    if (desc.isEmpty()) continue;
                    String key = desc.toUpperCase();
                    if (existentes.contains(key) || !vistos.add(key)) continue;
                    pst.setString(1, desc);
                    pst.setString(2, desc);
                    try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        // descricao(UPPER) → id (inclui as fixas: UN, KG, ...)
        //
        // A `descricao` NÃO é única nas 36 de fábrica do LC — quem distingue é o `nome`.
        // Medido no banco_novo.sql em 12/11/2026: 'CX' aparece 6 vezes (id 4 CAIXA, 32 CX3,
        // 33 CX06, 34 CX12, 35 CX24, 36 CX48) e 'PC' duas (16 PACOTE, 18 PECA). Com um `put`
        // solto, a ÚLTIMA linha vencia e a planilha que dizia "CX" saía como CX48 — caixa com
        // 48 — e "PC" como PEÇA. Ordenando por id e guardando só o primeiro, vence a genérica:
        // as específicas (CX3..CX48) foram acrescentadas depois e têm id mais alto.
        //
        // 'PC' continua sendo um palpite: PACOTE e PEÇA são os dois plausíveis numa planilha
        // de varejo, e o critério do id só garante que a escolha é a mesma toda vez. Se o
        // setor decidir outra, é aqui que muda.
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade ORDER BY id");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d == null) continue;
                String key = d.trim().toUpperCase();
                if (!key.isEmpty() && !mapa.containsKey(key)) mapa.put(key, rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelUnidadeStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaUnidadeExcel", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback ExcelUnidadeStep");
    }
}
