package br.com.lcsistemas.syspdv.conectpdv.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * CONECT PDV (Firebird CADASTROFORNECEDOR) → lc_sistemas.fornecedor
 * Monta ctx["mapaFornecedorConect"]: CADASTROFORNECEDOR.CODIGO → fornecedor.id (p/ produto).
 * Cidade por nome+UF.
 */
public class ConectPdvFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        ConectPdvCidadeResolver cidades = ConectPdvCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOMEFORNECEDOR, CNPJ, CPF, ENDERECO, BAIRRO, NUMERO, IE, " +
                "FONE1, FONE2, FAX, CEP, EMAIL, SITE, CIDADE, ESTADO FROM CADASTROFORNECEDOR");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, cnpj_cpf, endereco, bairro, numero, ie, obs, cep, email_site, " +
                "id_cidade, id_estado, id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codigo = rs.getInt("CODIGO");
                String nome   = s(rs.getString("NOMEFORNECEDOR"));
                if (nome.isEmpty()) continue;
                String cnpj   = s(rs.getString("CNPJ"));
                String cpf    = s(rs.getString("CPF"));
                String end    = s(rs.getString("ENDERECO"));
                String bairro = s(rs.getString("BAIRRO"));
                String num    = s(rs.getString("NUMERO"));
                String ie     = s(rs.getString("IE"));
                String fone1  = s(rs.getString("FONE1"));
                String fone2  = s(rs.getString("FONE2"));
                String fax    = s(rs.getString("FAX"));
                String cep    = s(rs.getString("CEP"));
                String email  = s(rs.getString("EMAIL"));
                String site   = s(rs.getString("SITE"));
                String cidade = s(rs.getString("CIDADE"));
                String estado = s(rs.getString("ESTADO"));

                String nomeUp = nome.toUpperCase();
                String razao  = !cnpj.isEmpty() ? nomeUp : "";
                String doc    = cnpj.isEmpty() ? cpf : cnpj;
                String obs = "FONE-1: " + fone1 + " | FONE-2: " + fone2 + " | FAX: " + fax + " | MIGRACAO CONECT PDV";
                String emailSite = email.isEmpty() ? site : email;
                int[] ce = cidades.resolve(cidade, estado);

                try {
                    pst.setString(1, fit(nomeUp, 80));
                    pst.setString(2, fit(razao, 80));
                    pst.setString(3, fit(doc, 19));
                    pst.setString(4, fit(end, 80));
                    pst.setString(5, fit(bairro, 45));
                    pst.setString(6, fit(num, 10));
                    pst.setString(7, fit(ie, 20));
                    pst.setString(8, fit(obs, 200));
                    pst.setString(9, fit(cep, 20));
                    pst.setString(10, fit(emailSite, 100));
                    pst.setInt(11, ce[0]);
                    pst.setInt(12, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ConectPdvFornecedorStep] cod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CADASTROFORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorConect", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback ConectPdvFornecedorStep");
    }
}
