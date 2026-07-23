package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.fornecedor) -> lc_sistemas.fornecedor
 *
 * Le fornecedores do host. Resolve id_cidade/id_estado via codigo_municipio.
 * Salva mapaFornecedor: id_fornecedor(host) -> id_fornecedor(lc) para uso no PagarStep.
 *
 * Colunas host: id_fornecedor, fantasia, raz_social, cep, cnpj, ie,
 *               endereco, bairro, numero, email, FONE, FAX, CELULAR, codigo_municipio
 */
public class FornecedorStep extends StepBase {

    @Override
    public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb  = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();
        int cidadeDef  = ctx.getConfig().getCidadeDefaultId();
        int estadoDef  = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;
        Map<Integer, Integer> mapaFornecedor = new HashMap<Integer, Integer>();

        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT id_fornecedor, " +
                "CASE WHEN CHAR_LENGTH(TRIM(fantasia))>=1 THEN fantasia ELSE raz_social END AS nome, " +
                "CASE WHEN CHAR_LENGTH(TRIM(raz_social))>=1 THEN raz_social ELSE fantasia END AS razao, " +
                "cep, cnpj, ie, endereco, bairro, numero, email, " +
                "FONE, FAX, CELULAR, codigo_municipio " +
                "FROM FORNECEDOR " +
                "WHERE CHAR_LENGTH(CASE WHEN CHAR_LENGTH(TRIM(fantasia))>=1 THEN fantasia ELSE raz_social END) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor" +
                "(nome, razao_social, cep, cnpj_cpf, ie, endereco, bairro, numero," +
                " fone, fax, email_site, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    idForn   = rs.getInt(1);
                String nome     = rs.getString(2);
                String razao    = rs.getString(3);
                if (nome == null || nome.trim().isEmpty()) continue;
                String cep      = rs.getString(4);
                String cnpj     = rs.getString(5);
                String ie       = rs.getString(6);
                String endereco = rs.getString(7);
                String bairro   = rs.getString(8);
                String numero   = rs.getString(9);
                String email    = rs.getString(10);
                String fone     = rs.getString(11);
                String fax      = rs.getString(12);
                String celular  = rs.getString(13);
                int    codIbge  = rs.getInt(14);

                int[] cid = mapaCidade.get(codIbge);
                int idCidade = (cid != null) ? cid[0] : cidadeDef;
                int idEstado = (cid != null) ? cid[1] : estadoDef;

                String obs = "FONE: " + (fone != null ? fone : "") +
                             "\nFAX: " + (fax != null ? fax : "") +
                             "\nCELULAR: " + (celular != null ? celular : "");

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(razao != null ? razao : nome, 80));
                    pst.setString(3, fit(cep, 20));
                    pst.setString(4, fit(cnpj, 19));
                    pst.setString(5, fit(ie, 20));
                    pst.setString(6, fit(endereco, 80));
                    pst.setString(7, fit(bairro, 45));
                    pst.setString(8, fit(numero, 10));
                    pst.setString(9, limparTelefone(fone, 14));   // fone <- FONE
                    pst.setString(10, limparTelefone(fax, 14));   // fax  <- FAX
                    pst.setString(11, fit(email, 80));
                    pst.setString(12, obs);                       // obs (longtext) mantem CELULAR + rotulos
                    pst.setInt(13, idCidade);
                    pst.setInt(14, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaFornecedor.put(idForn, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FornecedorStep] Erro id_fornecedor=" + idForn + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaFornecedor(mapaFornecedor);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback FornecedorStep");
    }
}
