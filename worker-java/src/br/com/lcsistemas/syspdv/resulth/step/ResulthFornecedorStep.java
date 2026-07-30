package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RESULTH FORNECE → lc_sistemas.fornecedor. Espelha o bloco FORNECEDOR do .txt.
 *
 * <p><b>Desvios (justificados) do .txt:</b> (1) o .txt adiciona uma coluna auxiliar
 * {@code fornecedor.codigo} — que NÃO existe no destino — só para resolver a FK do PagarStep;
 * aqui isso é feito com o mapa em memória {@code mapaFornResulth} (CODFORNEC → id), sem alterar
 * o schema. (2) Telefone/fax vão nos CAMPOS PRÓPRIOS ({@code fone}/{@code fax}) via
 * limparTelefone, além da obs (que fica complementar, como no .txt).
 *
 * <p>Cidade: FORNECE.CODCIDADE → CIDADES.CODMUNICIPIO (IBGE) → mapaCidade do destino.
 */
public class ResulthFornecedorStep extends ResulthStepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 207;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 14;

        // CODCIDADE (origem) → CODMUNICIPIO (IBGE)
        Map<String, Integer> codcidToIbge = new HashMap<>();
        Statement stc = null; ResultSet rsc = null;
        try {
            stc = fb.createStatement();
            rsc = stc.executeQuery("SELECT CODCIDADE, CODMUNICIPIO FROM CIDADES");
            while (rsc.next()) {
                String cc = sCol(rsc, "CODCIDADE");
                Integer ibge = toIntOrNull(digits(sCol(rsc, "CODMUNICIPIO")));
                if (!cc.isEmpty() && ibge != null) codcidToIbge.put(cc, ibge);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CIDADES: " + e.getMessage(), e);
        } finally { close(rsc); close(stc); }

        Map<String, Integer> mapaForn = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODFORNEC, NOME, NOMEFANTASIA, BAIRRO, CEP, CGCCPF, CODCIDADE, CONTATO, ENDERECO, " +
                "ESTADO, FAX, FONE, INSCEST, PESSOA_FJ, EMAIL, ATIVO, CELULAR, NUMERO FROM FORNECE");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(id_empresa, id_estado, id_cidade, tipo, nome, razao_social, " +
                "cnpj_cpf, ie, endereco, numero, bairro, cep, fone, fax, email_site, obs, ativo) " +
                "VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codfornec = sCol(rs, "CODFORNEC");
                String nome = sCol(rs, "NOME");
                if (nome.isEmpty()) { ign++; continue; }

                String fantasia = sCol(rs, "NOMEFANTASIA");
                String nomeFinal = fantasia.length() >= 1 ? fantasia : nome;

                int[] ce = mapaCidade.get(codcidToIbge.getOrDefault(sCol(rs, "CODCIDADE"), -1));
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String fone = sCol(rs, "FONE"), contato = sCol(rs, "CONTATO"), celular = sCol(rs, "CELULAR");
                String obs = "FONE: " + fone + "\nCONTATO: " + contato + "\nCEL: " + celular;

                try {
                    pst.setInt(1, idEst);
                    pst.setInt(2, idCid);
                    pst.setString(3, fit(sCol(rs, "PESSOA_FJ"), 1));      // tipo
                    pst.setString(4, fit(nomeFinal, 80));                 // nome
                    pst.setString(5, fit(nome, 80));                      // razao_social
                    pst.setString(6, fit(sCol(rs, "CGCCPF"), 19));        // cnpj_cpf
                    pst.setString(7, fit(sCol(rs, "INSCEST"), 20));       // ie
                    pst.setString(8, fit(sCol(rs, "ENDERECO"), 80));      // endereco
                    pst.setString(9, fit(sCol(rs, "NUMERO"), 10));        // numero
                    pst.setString(10, fit(sCol(rs, "BAIRRO"), 45));       // bairro
                    pst.setString(11, fit(sCol(rs, "CEP"), 20));          // cep
                    pst.setString(12, limparTelefone(fone, 14));          // fone
                    pst.setString(13, limparTelefone(sCol(rs, "FAX"), 14)); // fax
                    pst.setString(14, fit(sCol(rs, "EMAIL"), 80));        // email_site
                    pst.setString(15, obs);                               // obs (longtext)
                    pst.setString(16, "S".equalsIgnoreCase(sCol(rs, "ATIVO")) ? "1" : "0"); // ativo
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0 && !codfornec.isEmpty()) mapaForn.put(codfornec, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "fornecedor cod=" + codfornec + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornResulth", mapaForn);
        LOG.info("[ResulthFornecedorStep] mapaFornResulth: " + mapaForn.size() + " fornecedores");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback FornecedorStep");
    }
}
