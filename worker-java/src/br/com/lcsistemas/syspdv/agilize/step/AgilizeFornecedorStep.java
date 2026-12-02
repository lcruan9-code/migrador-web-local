package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.fornecedor
 * PESSOA onde FORN='S'. CODMUN = IBGE → lc_sistemas.cidades.codigocidade.
 * Salva mapa PESSOA.CODIGO → fornecedor.id (para o PagarStep).
 */
public class AgilizeFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb  = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();
        int cidadeDef  = ctx.getConfig().getCidadeDefaultId();
        int estadoDef  = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]>    mapaCidade = carregarMapaCidade(my, getNome());
        Map<Integer, String[]> semBridge  = new HashMap<>();   // PRODO: CODMUN já é o IBGE

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        Map<Integer, Integer> mapaFornecedor = new HashMap<>();
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT CODIGO, CNPJ, IE, FANTASIA, RAZAO, ENDERECO, NUMERO, BAIRRO, CEP, " +
                "FONE1, FONE2, CELULAR1, CELULAR2, EMAIL1, EMAIL2, CODMUN " +
                "FROM PESSOA WHERE FORN = 'S'");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.fornecedor" +
                "(cnpj_cpf, ie, nome, razao_social, endereco, numero, bairro, cep, obs, email_site," +
                " id_cidade, id_estado, id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod    = rs.getInt("CODIGO");
                String cnpj   = s(rs.getString("CNPJ"));
                String ie     = s(rs.getString("IE"));
                String fanta  = s(rs.getString("FANTASIA"));
                String razao  = s(rs.getString("RAZAO"));
                String nome   = !fanta.isEmpty() ? fanta : razao;
                if (nome.isEmpty()) continue;
                String end    = s(rs.getString("ENDERECO"));
                String num    = s(rs.getString("NUMERO"));
                String bai    = s(rs.getString("BAIRRO"));
                String cep    = s(rs.getString("CEP"));
                String fone1  = s(rs.getString("FONE1"));
                String fone2  = s(rs.getString("FONE2"));
                String cel1   = s(rs.getString("CELULAR1"));
                String cel2   = s(rs.getString("CELULAR2"));
                String email1 = s(rs.getString("EMAIL1"));
                String email2 = s(rs.getString("EMAIL2"));
                String codmun = s(rs.getString("CODMUN"));

                int[] cid    = resolverCidade(codmun, semBridge, mapaCidade, cidadeDef, estadoDef);
                String razaoSocial = (cnpj.length() == 18) ? fanta.toUpperCase() : "";
                String email = !email1.isEmpty() ? email1 : email2;
                String obs = "Fone-1: " + fone1 + "\nFone-2: " + fone2 +
                             "\nCel-1: " + cel1 + "\nCel-2: " + cel2 +
                             "\n\nMigracao PRODO: " + stamp;

                try {
                    pst.setString(1, fit(cnpj, 18));
                    pst.setString(2, fit(ie, 20));
                    pst.setString(3, fit(nome, 100));
                    pst.setString(4, fit(razaoSocial, 100));
                    pst.setString(5, fit(end, 100));
                    pst.setString(6, fit(num, 10));
                    pst.setString(7, fit(bai, 60));
                    pst.setString(8, fit(cep, 9));
                    pst.setString(9, obs);
                    pst.setString(10, fit(email, 100));
                    pst.setInt(11, cid[0]); pst.setInt(12, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaFornecedor.put(cod, gk.getInt(1));
                    close(gk); ins++;
                } catch (SQLException e) {
                    LOG.warning("[AgilizeFornecedorStep] cod=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PESSOA (forn): " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaFornecedor(mapaFornecedor);
        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback AgilizeFornecedorStep");
    }
}
