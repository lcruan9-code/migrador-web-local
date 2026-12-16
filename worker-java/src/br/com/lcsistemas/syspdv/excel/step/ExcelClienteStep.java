package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;
import br.com.lcsistemas.syspdv.sql.ReferenceData;

import java.sql.*;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * EXCEL (registros normalizados) → lc_sistemas.cliente
 *
 * <p>Uma linha da planilha = um cliente. Campos mapeados no portal (chaveados pelo
 * campo do LC): codigo, nome, apelido, cpf_cnpj, tipo, logradouro, numero,
 * complemento, referencia, bairro, cidade, estado, cep, telefone, email, ativo.
 *
 * <ul>
 *   <li><b>codigo → numero_cartao</b> (padrão do LC p/ código de outros sistemas);</li>
 *   <li>cidade+estado(UF) resolvidos por NOME via {@link ReferenceData} (cache por UF);
 *       sem correspondência → default do portal (UF/cidade da tela);</li>
 *   <li>endereco = logradouro (+ " - " complemento, pois cliente não tem coluna própria);</li>
 *   <li>tipo (F/J) e formatação de CPF/CNPJ são finalizados pelo AjusteGeral (por tamanho do doc).</li>
 * </ul>
 *
 * <p><b>Consumidor final</b> (balcão) não migra — usa o cliente padrão do LC.
 */
@SuppressWarnings("unchecked")
public class ExcelClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    private static final Set<String> EXCLUIR_NOME = new HashSet<>(Arrays.asList(
        "CONSUMIDOR FINAL", "CONSUMIDOR"));

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistrosCliente");
        if (regs == null) regs = Collections.emptyList();

        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        // ── Índices de UF/cidade (a partir do ReferenceData) ──
        Map<String, String[]> ufInfo   = new HashMap<>();   // UF -> {iduf, idEstado}
        Map<String, String>   nomeToUf = new HashMap<>();   // NOME(norm) -> UF
        for (String[] e : ReferenceData.getEstados()) {
            ufInfo.put(e[1].toUpperCase(), new String[]{ e[3], e[0] });
            nomeToUf.put(norm(e[2]), e[1].toUpperCase());
        }
        Map<String, Map<String, Integer>> cidadesPorUf = new HashMap<>();  // UF -> (nomeNorm -> id)

        int ins = 0, err = 0, ign = 0;
        PreparedStatement pst = null;
        try {
            // tel_comercial entrou no FIM da lista de colunas: no meio ela renumeraria os
            // 21 binds daqui para baixo, em silencio.
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, apelido_adi, cpf_cnpj, tipo, " +
                "endereco, numero, referencia, bairro, cep, telefone, email_adi, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa, ativo, " +
                "tel_comercial) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");

            for (Map<String, String> r : regs) {
                String nome = ExcelValores.campo(r, "nome");
                if (nome.isEmpty()) { ign++; continue; }
                if (EXCLUIR_NOME.contains(nome.toUpperCase())) { ign++; continue; }   // consumidor final

                String codigo   = ExcelValores.campo(r, "codigo");
                String apelido  = ExcelValores.campo(r, "apelido");
                String docDig   = ExcelValores.digits(ExcelValores.campo(r, "cpf_cnpj"));
                String logr     = ExcelValores.campo(r, "logradouro");
                String numero   = ExcelValores.campo(r, "numero");
                String compl    = ExcelValores.campo(r, "complemento");
                String refer    = ExcelValores.campo(r, "referencia");
                String bairro   = ExcelValores.campo(r, "bairro");
                String cep      = ExcelValores.campo(r, "cep");
                String fone     = ExcelValores.campo(r, "telefone");
                // O celular vai no campo PROPRIO (tel_comercial), nunca so' na obs: no export
                // do BLING so' 44 dos 295 contatos tem "Fone", mas 165 tem "Celular".
                String celular  = ExcelValores.campo(r, "celular");
                String email    = ExcelValores.campo(r, "email");
                String ativo    = parseAtivo(ExcelValores.campo(r, "ativo"));

                boolean pj = docDig.length() == 14;
                String nomeUp = nome.toUpperCase();
                String razao  = pj ? nomeUp : "";
                String tipo   = docDig.length() == 14 ? "J"
                              : docDig.length() == 11 ? "F"
                              : parseTipo(ExcelValores.campo(r, "tipo"));
                String endereco = compl.isEmpty() ? logr : (logr + " - " + compl);

                // ── Cidade / Estado por nome+UF ──
                String estRaw = ExcelValores.campo(r, "estado");
                String uf = estRaw.length() == 2 ? estRaw.toUpperCase()
                          : nomeToUf.getOrDefault(norm(estRaw), "");
                int idEstado = estadoDef, idCidade = cidadeDef;
                String[] est = ufInfo.get(uf);
                if (est != null) {
                    idEstado = parseIntSafe(est[1], estadoDef);
                    Map<String, Integer> mc = cidadesPorUf.get(uf);
                    if (mc == null) {
                        mc = new HashMap<>();
                        for (String[] c : ReferenceData.getCidadesPorIduf(est[0]))
                            mc.put(norm(c[1]), parseIntSafe(c[0], 0));
                        cidadesPorUf.put(uf, mc);
                    }
                    Integer idc = mc.get(norm(ExcelValores.campo(r, "cidade")));
                    if (idc != null && idc > 0) idCidade = idc;
                }

                try {
                    pst.setString(1,  fit(codigo, 20));
                    pst.setString(2,  fit(nomeUp, 80));
                    pst.setString(3,  fit(razao, 80));
                    pst.setString(4,  fit(apelido, 20));
                    pst.setString(5,  fit(docDig, 19));
                    pst.setString(6,  tipo);
                    pst.setString(7,  fit(endereco, 80));
                    pst.setString(8,  fit(numero, 10));
                    pst.setString(9,  fit(refer, 80));
                    pst.setString(10, fit(bairro, 45));
                    pst.setString(11, fit(cep, 15));
                    pst.setString(12, limparTelefone(fone, 14));
                    pst.setString(13, fit(email, 100));
                    pst.setInt(14, idCidade);
                    pst.setInt(15, idCidade);
                    pst.setInt(16, idEstado);
                    pst.setInt(17, idEstado);
                    pst.setInt(18, ID_PAIS);
                    pst.setInt(19, 0);                // id_clientecanal
                    pst.setInt(20, ID_EMPRESA);
                    pst.setString(21, ativo);
                    pst.setString(22, limparTelefone(celular, 14));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ExcelClienteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 400 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo cliente: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Ativo textual → "1"/"0" (default "1"). */
    private static String parseAtivo(String v) {
        if (v == null) return "1";
        String t = norm(v);
        if (t.isEmpty()) return "1";
        if (t.startsWith("0") || t.startsWith("N") || t.startsWith("INATIV") || t.startsWith("FALS")) return "0";
        return "1";
    }

    /** Tipo pessoa textual → "F"/"J" (default "F"). */
    private static String parseTipo(String v) {
        String t = norm(v);
        if (t.startsWith("J") || t.contains("JURID")) return "J";
        return "F";
    }

    private static int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }

    /** minúsculas, sem acento, trim, UPPER — para casar nomes de cidade/estado. */
    private static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.trim().toUpperCase();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ExcelClienteStep");
    }
}
