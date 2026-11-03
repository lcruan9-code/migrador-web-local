package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EXCEL (registros normalizados) &rarr; {@code lc_sistemas.pagar} (contas a pagar EM ABERTO).
 *
 * <p>Espelho do {@link ExcelReceberStep}, do outro lado do balcão: uma linha = uma parcela em
 * aberto, ligada ao fornecedor por <b>código</b> (o que o {@link ExcelFornecedorStep} guardou na
 * observação) ou por <b>nome</b>.
 *
 * <p><b>Fornecedor que só existe no contas a pagar é criado aqui.</b> É a regra: no relatório do
 * MEU ERP Online, 18 das 37 contrapartes do contas a pagar não estão na relação de fornecedores
 * — são bancos, impostos e adiantamentos que o sistema antigo não cadastrou como fornecedor.
 * Descartar esses títulos apagaria dívida real; sem nome, aí sim não dá para criar nada e o
 * título é ignorado com amostra de erro.
 *
 * <p><b>Emissão.</b> Sem a data na planilha, ela é o vencimento menos 30 dias — a mesma conta
 * do receber.
 */
@SuppressWarnings("unchecked")
public class ExcelPagarStep extends StepBase {

    /** Sem emissão na planilha, o título nasce 30 dias antes de vencer. */
    private static final int DIAS_EMISSAO_ANTES_DO_VENCIMENTO = 30;

    private static final int FORNECEDORES_FIXOS = 2;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistrosPagar");
        if (regs == null) regs = Collections.emptyList();

        exec(my, "DELETE FROM lc_sistemas.pagar");

        // Ligação a partir dos fornecedores já no destino: por nome e pelo código da observação.
        Map<String, Integer> porNome   = new HashMap<String, Integer>();
        Map<String, Integer> porCodigo = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome, razao_social, obs FROM lc_sistemas.fornecedor "
                               + "WHERE id > " + FORNECEDORES_FIXOS);
            while (rs.next()) {
                int id = rs.getInt(1);
                String nome  = s(rs.getString(2)).toUpperCase();
                String razao = s(rs.getString(3)).toUpperCase();
                if (!nome.isEmpty())  porNome.put(nome, Integer.valueOf(id));
                if (!razao.isEmpty()) if (!porNome.containsKey(razao)) porNome.put(razao, Integer.valueOf(id));
                String cod = codigoDaObs(rs.getString(4));
                if (!cod.isEmpty() && !porCodigo.containsKey(cod)) porCodigo.put(cod, Integer.valueOf(id));
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelPagarStep] mapas de fornecedor: " + e.getMessage());
        } finally { close(rs); close(st); }

        int ins = 0, ign = 0, err = 0, criados = 0;
        PreparedStatement pst = null, pstForn = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        try {
            pstForn = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, obs, ativo, id_cidade, "
                + "id_estado, id_empresa) VALUES (?,?,?,'1',?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, "
                + "multa, juros, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', '', "
                + "?,?,?,?,?, ?,?,0.000,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','','', ?,0.000,?)");

            int cidadeDef = ctx.getConfig().getCidadeDefaultId();
            int estadoDef = ctx.getConfig().getEstadoDefaultId();

            for (Map<String, String> r : regs) {
                String codigo = s(ExcelValores.campo(r, "fornecedor_codigo"));
                String nome   = s(ExcelValores.campo(r, "fornecedor_nome"));
                double valor  = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "valor")));

                Integer idForn = null;
                if (!codigo.isEmpty()) idForn = porCodigo.get(codigo);
                if (idForn == null && !nome.isEmpty()) idForn = porNome.get(nome.toUpperCase());
                if (idForn == null && !nome.isEmpty()) {
                    try {
                        pstForn.setString(1, fit(nome, 80));
                        pstForn.setString(2, fit(nome.toUpperCase(), 80));
                        pstForn.setString(3, "CODIGO ORIGEM: " + codigo
                            + "\nMIGRACAO EXCEL (fornecedor do contas a pagar): " + stamp.substring(0, 10));
                        pstForn.setInt(4, cidadeDef);
                        pstForn.setInt(5, estadoDef);
                        pstForn.executeUpdate();
                        ResultSet gk = pstForn.getGeneratedKeys();
                        if (gk.next()) idForn = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (idForn != null) {
                            porNome.put(nome.toUpperCase(), idForn);
                            if (!codigo.isEmpty() && !porCodigo.containsKey(codigo))
                                porCodigo.put(codigo, idForn);
                            criados++;
                        }
                    } catch (SQLException e) {
                        LOG.warning("[ExcelPagarStep] criando fornecedor '" + nome + "': " + e.getMessage());
                        guardarAmostraErro(ctx, "fornecedor do pagar '" + nome + "' -> " + e.getMessage());
                    }
                }
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor (codigo='" + codigo + "' nome='" + nome + "')");
                    ign++; continue;
                }
                if (valor <= 0) { ign++; continue; }

                Date vencto  = parseData(ExcelValores.campo(r, "vencimento"));
                Date emissao = parseData(ExcelValores.campo(r, "emissao"));
                // Lancamento e competencia sao campos PROPRIOS quando a planilha os separa.
                // Antes os tres recebiam a emissao, e a revenda via o lancamento errado: no
                // CG7 (solicitacao 5310) so 8 dos 19 titulos tinham lancamento igual a
                // emissao — os outros erravam de 1 a 24 dias, e os de 1 dia apareceram no
                // chamado como "vencimento com um dia de diferenca".
                Date lancOrigem  = parseData(ExcelValores.campo(r, "lancamento"));
                Date compOrigem  = parseData(ExcelValores.campo(r, "competencia"));

                // Planilha que traz SO o lancamento continua preenchendo a emissao, e
                // vice-versa: quem ja funcionava nao muda de resultado.
                Date base = emissao != null ? emissao
                    : lancOrigem != null ? lancOrigem
                    : vencto != null ? menosDias(vencto, DIAS_EMISSAO_ANTES_DO_VENCIMENTO)
                    : new Date(System.currentTimeMillis());
                Date lancamento  = lancOrigem != null ? lancOrigem : base;
                Date competencia = compOrigem != null ? compOrigem : base;
                String parcela = ExcelValores.campo(r, "parcela");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setDate(2, lancamento);                          // lancamento
                    pst.setString(3, base.toString() + " 00:00:00");     // emissao
                    if (vencto != null) pst.setDate(4, vencto); else pst.setNull(4, Types.DATE);
                    pst.setDate(5, competencia);                         // competencia
                    pst.setString(6, parcela.isEmpty() ? "1/1" : fit(parcela, 6));
                    pst.setDouble(7, valor);                             // valor_original
                    pst.setDouble(8, valor);                             // valor
                    pst.setString(9, "Migracao Excel: " + stamp);        // historico
                    pst.setString(10, ExcelValores.campo(r, "obs"));     // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ExcelPagarStep] " + (codigo.isEmpty() ? nome : codigo) + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar " + (codigo.isEmpty() ? nome : codigo) + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo pagar: " + e.getMessage(), e);
        } finally { close(pst); close(pstForn); }

        if (criados > 0) {
            LOG.info("[ExcelPagarStep] " + criados + " fornecedor(es) criado(s) a partir do contas a pagar.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O código que o {@link ExcelFornecedorStep} guardou na observação. */
    static String codigoDaObs(String obs) {
        String v = s(obs);
        int i = v.indexOf("CODIGO ORIGEM:");
        if (i < 0) return "";
        String resto = v.substring(i + "CODIGO ORIGEM:".length());
        int fim = resto.indexOf('\n');
        return (fim >= 0 ? resto.substring(0, fim) : resto).trim();
    }

    /** A data menos N dias — a emissão de quem só tem vencimento. */
    static Date menosDias(Date d, int dias) {
        return Date.valueOf(d.toLocalDate().minusDays(dias));
    }

    /** Aceita ISO (yyyy-mm-dd), dd/mm/yyyy, dd-mm-yyyy e serial do Excel; null se vazio/inválido. */
    static Date parseData(String raw) {
        if (raw == null) return null;
        String v = raw.trim();
        if (v.isEmpty()) return null;
        try {
            if (v.matches("\\d{4}-\\d{2}-\\d{2}.*")) return Date.valueOf(v.substring(0, 10));
            if (v.matches("\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}")) {
                String[] p = v.split("[/-]");
                int d = Integer.parseInt(p[0]), mo = Integer.parseInt(p[1]), y = Integer.parseInt(p[2]);
                if (y < 100) y += 2000;
                return Date.valueOf(String.format("%04d-%02d-%02d", Integer.valueOf(y),
                                                  Integer.valueOf(mo), Integer.valueOf(d)));
            }
            if (v.matches("\\d+(\\.\\d+)?")) {                 // serial Excel (dias desde 1899-12-30)
                long dias = (long) Double.parseDouble(v);
                if (dias > 20000 && dias < 60000)
                    return Date.valueOf(LocalDate.of(1899, 12, 30).plusDays(dias));
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback ExcelPagarStep");
    }
}
