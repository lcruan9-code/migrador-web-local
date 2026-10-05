package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;
import br.com.lcsistemas.syspdv.sql.ReferenceData;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EXCEL (registros normalizados) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Uma linha da planilha = um fornecedor, com os mesmos campos do cliente (o relatório que os
 * sistemas exportam costuma ser o mesmo: no MEU ERP Online, "Cadastros de fornecedores" tem
 * exatamente o layout de "Cadastros de clientes").
 *
 * <p>O fornecedor do LC tem menos colunas que o cliente: <b>telefone vai em {@code fone} e o
 * celular em {@code fax}</b> (os dois campos próprios que existem), e apelido/complemento, que
 * não têm coluna, entram na observação.
 *
 * <p>Cidade e UF são resolvidas por NOME via {@link ReferenceData}, como no
 * {@link ExcelClienteStep}; sem correspondência vale o padrão escolhido na tela.
 */
@SuppressWarnings("unchecked")
public class ExcelFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistrosFornecedor");
        if (regs == null) regs = Collections.emptyList();

        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDORES_FIXOS + 1), "reset AI fornecedor");

        Map<String, String[]> ufInfo   = new HashMap<String, String[]>();   // UF -> {iduf, idEstado}
        Map<String, String>   nomeToUf = new HashMap<String, String>();     // nome do estado -> UF
        for (String[] e : ReferenceData.getEstados()) {
            ufInfo.put(e[1].toUpperCase(), new String[]{ e[3], e[0] });
            nomeToUf.put(norm(e[2]), e[1].toUpperCase());
        }
        Map<String, Map<String, Integer>> cidadesPorUf = new HashMap<String, Map<String, Integer>>();

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, endereco, "
                + "numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, " + ID_EMPRESA + ")");

            for (Map<String, String> r : regs) {
                String nome = ExcelValores.campo(r, "nome");
                if (nome.isEmpty()) { ign++; continue; }

                String apelido = ExcelValores.campo(r, "apelido");
                String doc     = ExcelValores.digits(ExcelValores.campo(r, "cpf_cnpj"));
                String logr    = ExcelValores.campo(r, "logradouro");
                String compl   = ExcelValores.campo(r, "complemento");
                String refer   = ExcelValores.campo(r, "referencia");
                String fone    = ExcelValores.campo(r, "telefone");
                String celular = ExcelValores.campo(r, "celular");
                String endereco = compl.isEmpty() ? logr : (logr + " - " + compl);

                int[] cid = resolver(r, ufInfo, nomeToUf, cidadesPorUf, cidadeDef, estadoDef);

                StringBuilder obs = new StringBuilder();
                obs.append("CODIGO ORIGEM: ").append(ExcelValores.campo(r, "codigo"));
                if (!apelido.isEmpty()) obs.append("\nAPELIDO: ").append(apelido);
                if (!refer.isEmpty())   obs.append("\nREFERENCIA: ").append(refer);
                if (!celular.isEmpty()) obs.append("\nCELULAR: ").append(celular);
                obs.append("\nMIGRACAO EXCEL");

                try {
                    pst.setString(1,  fit(nome.toUpperCase(), 80));
                    pst.setString(2,  fit(apelido.isEmpty() ? nome : apelido, 80));
                    pst.setString(3,  fit(doc, 19));
                    pst.setString(4,  fit(ExcelValores.campo(r, "ie"), 20));
                    pst.setString(5,  fit(endereco, 80));
                    pst.setString(6,  fit(ExcelValores.campo(r, "numero"), 10));
                    pst.setString(7,  fit(ExcelValores.campo(r, "bairro"), 45));
                    pst.setString(8,  fit(ExcelValores.digits(ExcelValores.campo(r, "cep")), 20));
                    pst.setString(9,  limparTelefone(fone, 14));
                    pst.setString(10, limparTelefone(celular, 14));
                    pst.setString(11, fit(ExcelValores.campo(r, "email"), 80));
                    pst.setString(12, obs.toString());
                    pst.setString(13, "1");
                    pst.setInt(14, cid[0]);
                    pst.setInt(15, cid[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ExcelFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** [id_cidade, id_estado] a partir do nome da cidade + UF da linha. */
    private static int[] resolver(Map<String, String> r,
                                  Map<String, String[]> ufInfo,
                                  Map<String, String> nomeToUf,
                                  Map<String, Map<String, Integer>> cidadesPorUf,
                                  int cidadeDef, int estadoDef) {
        String estRaw = ExcelValores.campo(r, "estado");
        String uf = estRaw.length() == 2 ? estRaw.toUpperCase() : nomeToUf.get(norm(estRaw));
        if (uf == null) uf = "";
        int idEstado = estadoDef, idCidade = cidadeDef;
        String[] est = ufInfo.get(uf);
        if (est != null) {
            try { idEstado = Integer.parseInt(est[1].trim()); } catch (NumberFormatException ignored) { }
            Map<String, Integer> mc = cidadesPorUf.get(uf);
            if (mc == null) {
                mc = new HashMap<String, Integer>();
                for (String[] c : ReferenceData.getCidadesPorIduf(est[0])) {
                    try { mc.put(norm(c[1]), Integer.valueOf(Integer.parseInt(c[0].trim()))); }
                    catch (NumberFormatException ignored) { }
                }
                cidadesPorUf.put(uf, mc);
            }
            Integer idc = mc.get(norm(ExcelValores.campo(r, "cidade")));
            if (idc != null && idc.intValue() > 0) idCidade = idc.intValue();
        }
        return new int[]{ idCidade, idEstado };
    }

    /** Sem acento e em maiúsculas — para casar nomes de cidade/estado. */
    private static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.trim().toUpperCase();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback ExcelFornecedorStep");
    }
}
