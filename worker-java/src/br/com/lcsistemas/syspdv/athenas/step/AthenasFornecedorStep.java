package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ATHENAS C000009 (FORNECEDOR) → lc_sistemas.fornecedor.
 * razao_social = (len(cnpj)=18 ? nome : ''); cnpj_cpf = cnpj; obs concatena fones/contatos
 * + "MIGRACAO DESTAK SISTEMAS: &lt;data&gt;". Cidade via cod_municipio_ibge (fallback config).
 *
 * <p>NÃO existe coluna {@code codigo} no fornecedor destino — o vínculo cod. origem → id
 * gerado é resolvido por mapa em memória ({@code mapaFornAthenas}) para Produto e Pagar.
 */
public class AthenasFornecedorStep extends AthenasStepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 184;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 14;

        Map<Integer, Integer> mapaForn = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, cnpj, ie, endereco, bairro, cep, numero, telefone1, telefone2, fax, " +
                "contato1, contato2, celular1, celular2, email, cod_municipio_ibge FROM C000009");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, bairro, cep, obs, email_site, " +
                "cnpj_cpf, ie, numero, id_cidade, id_estado, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = agora();
            while (rs.next()) {
                int codigo = iCol(rs, "codigo");   // chave do mapaFornAthenas (Produto/Pagar leem cod via iCol/numVal)
                String nome = sCol(rs, "nome");
                if (nome.isEmpty()) { ign++; continue; }

                String cnpj = sCol(rs, "cnpj");
                String razao = cnpj.length() == 18 ? nome : "";

                int ibge = iCol(rs, "cod_municipio_ibge");
                int[] ce = mapaCidade.get(ibge);
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String obs = "FONE-1: " + sCol(rs, "telefone1") + "\nFONE-2: " + sCol(rs, "telefone2")
                           + "\nFAX: " + sCol(rs, "fax") + "\nCONTATO-1: " + sCol(rs, "contato1")
                           + "\nCONTATO-2: " + sCol(rs, "contato2") + "\nCEL-1: " + sCol(rs, "celular1")
                           + "\nCEL-2: " + sCol(rs, "celular2") + "\nMIGRACAO DESTAK SISTEMAS: " + agora;

                try {
                    pst.setString(1, fit(nome, 80));                   // nome
                    pst.setString(2, fit(razao, 80));                  // razao_social
                    pst.setString(3, fit(sCol(rs, "endereco"), 80));   // endereco
                    pst.setString(4, fit(sCol(rs, "bairro"), 45));     // bairro
                    pst.setString(5, fit(sCol(rs, "cep"), 20));        // cep
                    pst.setString(6, obs);                             // obs (longtext)
                    pst.setString(7, fit(sCol(rs, "email"), 80));      // email_site
                    pst.setString(8, fit(cnpj, 19));                   // cnpj_cpf
                    pst.setString(9, fit(sCol(rs, "ie"), 20));         // ie
                    pst.setString(10, fit(sCol(rs, "numero"), 10));    // numero
                    pst.setInt(11, idCid);                             // id_cidade
                    pst.setInt(12, idEst);                             // id_estado
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0) mapaForn.put(codigo, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "fornecedor cod=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000009 (FORNECEDOR): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornAthenas", mapaForn);
        LOG.info("[AthenasFornecedorStep] mapaFornAthenas: " + mapaForn.size() + " fornecedores");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback FornecedorStep");
    }
}
