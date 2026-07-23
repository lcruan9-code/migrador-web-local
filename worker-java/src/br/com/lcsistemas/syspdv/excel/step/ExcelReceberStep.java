package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;

import java.sql.*;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EXCEL (registros normalizados) → lc_sistemas.receber (contas a receber EM ABERTO)
 *
 * <p>Uma linha = uma parcela em aberto. <b>Ligação com o cliente</b> (o ponto de
 * atenção): a planilha traz uma chave — <b>código do cliente</b> (casa com
 * {@code cliente.numero_cartao}) OU <b>nome do cliente</b> (casa com
 * {@code cliente.nome}). A planilha pode conter só a chave ou nome+outros dados;
 * aqui só usamos a chave para ligar. Os clientes precisam ter sido importados na
 * MESMA geração (ou já existir no destino) — os mapas são lidos de lc_sistemas.cliente.
 *
 * <p>Campos: cliente_codigo/cliente_nome (chave), documento, parcela, emissao,
 * vencimento, valor (→valor_original), obs. Registros sem cliente resolvido são
 * ignorados (com amostra de erro). Defaults/colunas espelham o SicnetReceberStep.
 */
@SuppressWarnings("unchecked")
public class ExcelReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistrosReceber");
        if (regs == null) regs = Collections.emptyList();

        exec(my, "DELETE FROM lc_sistemas.receber");

        // Mapas de ligação a partir dos clientes já no destino.
        Map<String, Integer> porCodigo = new HashMap<>();   // numero_cartao(trim) -> id
        Map<String, Integer> porNome   = new HashMap<>();    // nome(UPPER trim)   -> id
        Statement sc = null; ResultSet rc = null;
        try {
            sc = my.createStatement();
            rc = sc.executeQuery("SELECT id, numero_cartao, nome FROM lc_sistemas.cliente");
            while (rc.next()) {
                int id = rc.getInt(1);
                String cod = s(rc.getString(2));
                String nom = s(rc.getString(3)).toUpperCase();
                if (!cod.isEmpty()) porCodigo.putIfAbsent(cod, id);
                if (!nom.isEmpty()) porNome.putIfAbsent(nom, id);
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelReceberStep] mapas cliente: " + e.getMessage());
        } finally { close(rc); close(sc); }

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, " +
                "lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, " +
                "retencao_rec, valor_arec, valor_desconto, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, " +
                "historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?,0.000,NULL,0.000,0.000, " +
                "        0.000,0.000,0.000, '','','','','', ?,?)");

            for (Map<String, String> r : regs) {
                String codigo = s(ExcelValores.campo(r, "cliente_codigo"));
                String nome   = s(ExcelValores.campo(r, "cliente_nome"));
                double valor  = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "valor")));

                Integer idCli = null;
                if (!codigo.isEmpty()) idCli = porCodigo.get(codigo);
                if (idCli == null && !nome.isEmpty()) idCli = porNome.get(nome.toUpperCase());
                if (idCli == null) {
                    guardarAmostraErro(ctx, "receber sem cliente (codigo='" + codigo + "' nome='" + nome + "')");
                    ign++; continue;
                }
                if (valor <= 0) { ign++; continue; }

                String documento = ExcelValores.campo(r, "documento");
                String parcela   = ExcelValores.campo(r, "parcela");
                String obs       = ExcelValores.campo(r, "obs");
                Date vencto  = parseData(ExcelValores.campo(r, "vencimento"));
                Date emissao = parseData(ExcelValores.campo(r, "emissao"));

                Date lancamento = emissao != null ? emissao : new Date(System.currentTimeMillis());
                String emissaoDt = lancamento.toString() + " 00:00:00";

                try {
                    pst.setInt(1, idCli);
                    pst.setInt(2, ID_EMPRESA);
                    pst.setInt(3, ID_USUARIO);
                    pst.setInt(4, ID_COBRADOR);
                    pst.setInt(5, ID_VENDEDOR);
                    pst.setInt(6, ID_OPERADOR);
                    pst.setInt(7, ID_PAGAMENTO_REC);       // 6
                    pst.setInt(8, ID_PLANOCONTAS_REC);     // 29
                    pst.setInt(9, ID_CONTAMOV_REC);        // 1
                    pst.setInt(10, 0);                     // id_convenio
                    pst.setString(11, "FD");
                    pst.setString(12, "CA");               // status aberto
                    pst.setString(13, "00");               // documento
                    pst.setString(14, fit(documento, 15)); // n_documento
                    pst.setDate(15, lancamento);           // lancamento (date)
                    pst.setString(16, emissaoDt);          // emissao (datetime)
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, parcela.isEmpty() ? "1/1" : fit(parcela, 6));
                    pst.setDouble(19, valor);              // valor_original
                    pst.setString(20, "Migracao Excel: " + stamp);              // historico
                    pst.setString(21, obs);                                     // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ExcelReceberStep] cliente=" + (codigo.isEmpty() ? nome : codigo) + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber " + (codigo.isEmpty() ? nome : codigo) + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo receber: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Aceita ISO (yyyy-mm-dd), dd/mm/yyyy, dd-mm-yyyy e serial do Excel; null se vazio/inválido. */
    private static Date parseData(String raw) {
        if (raw == null) return null;
        String v = raw.trim();
        if (v.isEmpty()) return null;
        try {
            if (v.matches("\\d{4}-\\d{2}-\\d{2}.*")) return Date.valueOf(v.substring(0, 10));
            if (v.matches("\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}")) {
                String[] p = v.split("[/-]");
                int d = Integer.parseInt(p[0]), mo = Integer.parseInt(p[1]), y = Integer.parseInt(p[2]);
                if (y < 100) y += 2000;
                return Date.valueOf(String.format("%04d-%02d-%02d", y, mo, d));
            }
            if (v.matches("\\d+(\\.\\d+)?")) {                 // serial Excel (dias desde 1899-12-30)
                long dias = (long) Double.parseDouble(v);
                if (dias > 20000 && dias < 60000)
                    return Date.valueOf(LocalDate.of(1899, 12, 30).plusDays(dias));
            }
        } catch (Exception e) { return null; }
        return null;
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ExcelReceberStep");
    }
}
