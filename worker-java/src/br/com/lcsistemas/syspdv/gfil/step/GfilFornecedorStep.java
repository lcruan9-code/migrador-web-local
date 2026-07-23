package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GFIL FORNECEDORES → lc_sistemas.fornecedor. Espelha o bloco FORNECEDOR do .txt:
 * cnpj_cpf conforme PF/PJ; ie = ie(J) ou rg(F); email_site = email ?? site; obs com telefones.
 *
 * <p>Guarda {@code mapaFornGfil} (FORNECEDORES.CODIGO → fornecedor.id) para o PagarStep.
 */
public class GfilFornecedorStep extends GfilStepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 5191;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 13;

        Map<Integer, Integer> mapaForn = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, TIPOPESSOA, ENDERECO, BAIRRO, CEP, CPF, CNPJ, IE, RG, EMAIL, SITE, " +
                "FONE1, FONE2, FONE3, FAX, CONTATO, CELULAR, ATIVO, NUMERO_RUA, COD_MUN_IBGE FROM FORNECEDORES");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, bairro, cep, cnpj_cpf, ie, " +
                "email_site, obs, tipo, ativo, numero, id_cidade, id_estado, fone, fax, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = agora();
            while (rs.next()) {
                int codigo = rs.getInt("CODIGO");
                String nome = sCol(rs, "NOME");
                if (nome.isEmpty()) { ign++; continue; }

                String tipo = tipoPF(sCol(rs, "TIPOPESSOA"));
                String cpf = sCol(rs, "CPF"), cnpj = sCol(rs, "CNPJ");
                String cnpjCpf = "F".equals(tipo) ? cpf : cnpj;
                String ie = "J".equals(tipo) ? sCol(rs, "IE") : sCol(rs, "RG");
                String email = sCol(rs, "EMAIL");
                String emailSite = email.isEmpty() ? sCol(rs, "SITE") : email;

                int ibge = rs.getInt("COD_MUN_IBGE");
                int[] ce = mapaCidade.get(ibge);
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String obs = "FONE-1: " + sCol(rs, "FONE1") + "\nFONE-3: " + sCol(rs, "FONE3")
                           + "\nFAX: " + sCol(rs, "FAX") + "\nCONTATO: " + sCol(rs, "CONTATO")
                           + "\nCELULAR: " + sCol(rs, "CELULAR") + "\nMIGRADO EM: " + agora;

                try {
                    pst.setString(1, fit(nome, 60));                    // nome
                    pst.setString(2, "J".equals(tipo) ? fit(nome, 60) : ""); // razao_social
                    pst.setString(3, fit(sCol(rs, "ENDERECO"), 60));    // endereco
                    pst.setString(4, fit(sCol(rs, "BAIRRO"), 60));      // bairro
                    pst.setString(5, fit(sCol(rs, "CEP"), 10));         // cep
                    pst.setString(6, fit(cnpjCpf, 18));                 // cnpj_cpf
                    pst.setString(7, fit(ie, 18));                      // ie
                    pst.setString(8, fit(emailSite, 60));               // email_site
                    pst.setString(9, fit(obs, 255));                    // obs
                    pst.setString(10, tipo);                            // tipo
                    pst.setInt(11, "S".equalsIgnoreCase(sCol(rs, "ATIVO")) ? 1 : 0); // ativo
                    pst.setString(12, fit(sCol(rs, "NUMERO_RUA"), 50)); // numero
                    pst.setInt(13, idCid);                              // id_cidade
                    pst.setInt(14, idEst);                              // id_estado
                    pst.setString(15, limparTelefone(sCol(rs, "FONE1"), 14)); // fone
                    pst.setString(16, limparTelefone(sCol(rs, "FONE2"), 14)); // fax
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0) mapaForn.put(codigo, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "fornecedor cod=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECEDORES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornGfil", mapaForn);
        LOG.info("[GfilFornecedorStep] mapaFornGfil: " + mapaForn.size() + " fornecedores");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    private static String tipoPF(String tp) {
        String t = s(tp);
        if (t.isEmpty()) return "F";
        char c = Character.toUpperCase(t.charAt(0));
        return c == 'J' ? "J" : "F";
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback FornecedorStep");
    }
}
