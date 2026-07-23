package br.com.lcsistemas.syspdv.salepro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SALEPRO (Firebird) → lc_sistemas.fornecedor
 * PESSOA onde FORN='S' e length(RAZAO)>=1. Cidade por MUNICIPIO+UF (SaleproCidadeResolver).
 * Salva mapa PESSOA.CODIGO → fornecedor.id (para o PagarStep).
 */
public class SaleproFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb  = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();
        int cidadeDef  = ctx.getConfig().getCidadeDefaultId();
        int estadoDef  = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        SaleproCidadeResolver cidades = new SaleproCidadeResolver(my);

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        Map<Integer, Integer> mapaFornecedor = new HashMap<>();
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT CODIGO, FANTASIA, RAZAO, CNPJ, IE, ENDERECO, NUMERO, BAIRRO, CEP, " +
                "FONE1, CELULAR1, MUNICIPIO, UF FROM PESSOA WHERE FORN = 'S' AND CHAR_LENGTH(TRIM(RAZAO)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor" +
                "(nome, razao_social, cnpj_cpf, ie, endereco, numero, bairro, cep, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod    = rs.getInt("CODIGO");
                String fanta  = s(rs.getString("FANTASIA"));
                String razao  = s(rs.getString("RAZAO"));
                if (razao.isEmpty()) continue;
                String cnpj   = s(rs.getString("CNPJ"));
                String ie     = s(rs.getString("IE"));
                String end    = s(rs.getString("ENDERECO"));
                String num    = s(rs.getString("NUMERO"));
                String bai    = s(rs.getString("BAIRRO"));
                String cep    = s(rs.getString("CEP"));
                String fone1  = s(rs.getString("FONE1"));
                String cel1   = s(rs.getString("CELULAR1"));
                String munic  = s(rs.getString("MUNICIPIO"));
                String uf     = s(rs.getString("UF"));

                int[] cid = cidades.resolver(munic, uf, cidadeDef, estadoDef);
                String obs = "TELEFONE: " + fone1 + "\nCELULAR: " + cel1 + "\nFAX: ";

                try {
                    pst.setString(1, fit(fanta, 100));
                    pst.setString(2, fit(razao, 100));
                    pst.setString(3, fit(cnpj, 18));
                    pst.setString(4, fit(ie, 20));
                    pst.setString(5, fit(end.toUpperCase(), 100));
                    pst.setString(6, fit(num, 10));
                    pst.setString(7, fit(bai.toUpperCase(), 60));
                    pst.setString(8, fit(cep, 9));
                    pst.setString(9, fit(obs, 100));
                    pst.setInt(10, cid[0]); pst.setInt(11, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaFornecedor.put(cod, gk.getInt(1));
                    close(gk); ins++;
                } catch (SQLException e) {
                    LOG.warning("[SaleproFornecedorStep] cod=" + cod + ": " + e.getMessage());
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback SaleproFornecedorStep");
    }
}
