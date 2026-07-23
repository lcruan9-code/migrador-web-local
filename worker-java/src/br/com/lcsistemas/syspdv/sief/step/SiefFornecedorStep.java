package br.com.lcsistemas.syspdv.sief.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SIEF FORNECEDORES → lc_sistemas.fornecedor. Espelha o bloco FORNECEDOR do SCRIPT.txt.
 *
 * <p>Campos CHAR fixo no Firebird → TRIM sempre ({@link #sCol}). Cidade/estado resolvidos
 * por CIDADE + UF via {@link SiefCidadeResolver} (resolver isolado do próprio pacote SIEF).
 *
 * <p>Colunas do INSERT conferidas em banco_novo.sql: fornecedor
 * (nome, razao_social, endereco, bairro, cep, cnpj_cpf, ie, email_site, obs, tipo, ativo,
 *  numero, id_cidade, id_estado, fone, fax, id_empresa).
 *
 * <p>Guarda {@code mapaFornCnpjSief} (CNPJ dígitos → fornecedor.id) e
 * {@code mapaFornNomeSief} (UPPER(NOMEFANTASIA) → fornecedor.id) para o ProdutoStep.
 */
public class SiefFornecedorStep extends SiefStepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 184;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 14;
        SiefCidadeResolver cidades = SiefCidadeResolver.carregar(my, cidDef, estDef);

        Map<String, Integer> mapaCnpj = new HashMap<>();
        Map<String, Integer> mapaNome = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CNPJ, NOMEFANTASIA, NOMERAZAOSOCIAL, LOGRADOURO, NUMERO, BAIRRO, CIDADE, UF, CEP, FONE1 " +
                "FROM FORNECEDORES");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, bairro, cep, cnpj_cpf, ie, " +
                "email_site, obs, tipo, ativo, numero, id_cidade, id_estado, fone, fax, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, '', '', '', 'J', 1, ?, ?, ?, ?, '', 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String fantasia = sCol(rs, "NOMEFANTASIA");
                String razao    = sCol(rs, "NOMERAZAOSOCIAL");
                String nome     = !fantasia.isEmpty() ? fantasia : razao;
                if (nome.isEmpty()) { ign++; continue; }

                String cnpj = digits(sCol(rs, "CNPJ"));
                int[] ce = cidades.resolve(sCol(rs, "CIDADE"), sCol(rs, "UF"));
                int idCid = ce[0], idEst = ce[1];

                try {
                    pst.setString(1, fit(nome, 80));                 // nome
                    pst.setString(2, fit(razao, 80));                // razao_social
                    pst.setString(3, fit(sCol(rs, "LOGRADOURO"), 80)); // endereco
                    pst.setString(4, fit(sCol(rs, "BAIRRO"), 45));   // bairro
                    pst.setString(5, fit(sCol(rs, "CEP"), 20));      // cep
                    pst.setString(6, fit(cnpj, 19));                 // cnpj_cpf
                    pst.setString(7, fit(sCol(rs, "NUMERO"), 10));   // numero
                    pst.setInt(8, idCid);                            // id_cidade
                    pst.setInt(9, idEst);                            // id_estado
                    pst.setString(10, limparTelefone(sCol(rs, "FONE1"), 14)); // fone
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0) {
                        if (!cnpj.isEmpty()) mapaCnpj.put(cnpj, novoId);
                        if (!fantasia.isEmpty()) mapaNome.put(fantasia.toUpperCase(), novoId);
                    }
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "fornecedor cnpj=" + cnpj + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECEDORES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornCnpjSief", mapaCnpj);
        ctx.put("mapaFornNomeSief", mapaNome);
        LOG.info("[SiefFornecedorStep] fornecedores=" + ins + " mapaCnpj=" + mapaCnpj.size()
            + " mapaNome=" + mapaNome.size());
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback FornecedorStep");
    }
}
