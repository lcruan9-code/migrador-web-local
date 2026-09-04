package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GALAGO FORNECED → lc_sistemas.fornecedor. Espelha o bloco FORNECEDOR do .txt.
 *
 * <p><b>Desvios (justificados):</b> (1) o .txt adiciona uma coluna auxiliar
 * {@code fornecedor.codigo} — que NÃO existe no destino — só para resolver a FK do
 * PagarStep/ProdutoStep; aqui isso é feito com dois mapas em memória:
 * {@link MigracaoContext#setMapaFornecedor} (FORNECED.CODIGO → id, usado pelo PagarStep,
 * cujo PAGAR.FORNECEDOR já é o mesmo código inteiro) e {@code mapaFornecedorGalagoPorNome}
 * (UPPER(razao_social) → id, usado pelo ProdutoStep para reproduzir o
 * {@code forneced.nome = fornecedor.razao_social} do .txt). (2) Telefone/fax vão nos CAMPOS
 * PRÓPRIOS ({@code fone}=FONE1, {@code fax}=FAX) via limparTelefone, além da obs (que fica
 * complementar, como no .txt).
 *
 * <p>Cidade: FORNECED.CODCIDADE (IBGE, varchar) → mapa de cidades do destino. Default
 * (id_cidade=5471 Formosa/GO, id_estado=9 GOIAS) — mesmo valor do {@code DEFAULT} que o
 * .txt usa no {@code ALTER TABLE ... ADD COLUMN id_cidade INT(11) DEFAULT 5471}.
 */
public class GalagoFornecedorStep extends GalagoStepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 5471;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 9;

        Map<Integer, Integer> mapaForn = new HashMap<>();        // FORNECED.CODIGO → id
        Map<String, Integer> mapaFornPorNome = new HashMap<>();  // UPPER(razao_social) → id
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, FANTASIA, ENDERECO, COMPLEMENTO, BAIRRO, CEP, FONE1, FONE2, FONE3, FAX, " +
                "CONTATO, CNPJ, CPF, RG, INSCRICAO, NUMERO, EMAIL1, CODCIDADE FROM FORNECED");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(id_empresa, id_estado, id_cidade, nome, razao_social, " +
                "cnpj_cpf, ie, endereco, numero, bairro, cep, fone, fax, email_site, obs, ativo) " +
                "VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer codigo = toIntOrNull(sCol(rs, "CODIGO"));
                String nome = sCol(rs, "NOME");
                if (nome.isEmpty()) { ign++; continue; }

                // nome (fantasia): fantasia nula/vazia/1-char/like '**%' → usa nome (regra do .txt)
                String fantasia = sCol(rs, "FANTASIA");
                String nomeFinal = (fantasia.isEmpty() || fantasia.length() == 1 || fantasia.startsWith("**"))
                    ? nome : fantasia;

                String codcidade = sCol(rs, "CODCIDADE");
                Integer ibge = toIntOrNull(digits(codcidade));
                int[] ce = (ibge != null) ? mapaCidade.get(ibge) : null;
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String cnpj = sCol(rs, "CNPJ"), cpf = sCol(rs, "CPF");
                String cnpjCpf = cnpj.isEmpty() ? cpf : cnpj;
                String rg = sCol(rs, "RG"), inscricao = sCol(rs, "INSCRICAO");
                String ie = cnpj.isEmpty() ? rg : inscricao;

                String endereco = sCol(rs, "ENDERECO"), complemento = sCol(rs, "COMPLEMENTO");
                String enderecoFinal = complemento.isEmpty() ? endereco : (endereco + " - " + complemento);

                String fone1 = sCol(rs, "FONE1"), fone2 = sCol(rs, "FONE2"), fone3 = sCol(rs, "FONE3");
                String fax = sCol(rs, "FAX"), contato = sCol(rs, "CONTATO");
                String obs = "FONE-1: " + fone1 + "\nFONE-2: " + fone2 + "\nFONE-3: " + fone3
                    + "\nFAX: " + fax + "\nCONTATO: " + contato + "\nMIGRACAO GALAGO: " + agoraTs();

                try {
                    pst.setInt(1, idEst);
                    pst.setInt(2, idCid);
                    pst.setString(3, fit(nomeFinal, 80));          // nome
                    pst.setString(4, fit(nome, 80));               // razao_social
                    pst.setString(5, fit(cnpjCpf, 19));            // cnpj_cpf
                    pst.setString(6, fit(ie, 20));                 // ie
                    // .txt faz ALTER TABLE fornecedor MODIFY endereco VARCHAR(120) na staging MySQL;
                    // o destino real (banco_novo.sql) mantém varchar(80) — fit() trunca em vez de alterar schema.
                    pst.setString(7, fit(enderecoFinal, 80));      // endereco
                    pst.setString(8, fit(sCol(rs, "NUMERO"), 10)); // numero
                    pst.setString(9, fit(sCol(rs, "BAIRRO"), 45)); // bairro
                    pst.setString(10, fit(sCol(rs, "CEP"), 20));   // cep
                    pst.setString(11, limparTelefone(fone1, 14));  // fone
                    pst.setString(12, limparTelefone(fax, 14));    // fax
                    pst.setString(13, fit(sCol(rs, "EMAIL1"), 80));// email_site
                    pst.setString(14, obs);                        // obs
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0) {
                        if (codigo != null) mapaForn.put(codigo, novoId);
                        mapaFornPorNome.put(nome.toUpperCase(), novoId);
                    }
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "fornecedor codigo=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECED: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaFornecedor(mapaForn);
        ctx.put("mapaFornecedorGalagoPorNome", mapaFornPorNome);
        LOG.info("[GalagoFornecedorStep] mapaFornecedor=" + mapaForn.size()
            + " mapaFornecedorGalagoPorNome=" + mapaFornPorNome.size());
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback FornecedorStep");
    }
}
