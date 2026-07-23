package br.com.lcsistemas.syspdv.salepro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SALEPRO (Firebird) → lc_sistemas.cliente
 * PESSOA onde CLI='S' e length(RAZAO)>=1. numero_cartao = PESSOA.CODIGO.
 * nome←FANTASIA, razao_social←RAZAO. Cidade por MUNICIPIO+UF. telefone via limparTelefone.
 * Salva mapa PESSOA.CODIGO → cliente.id (para o ReceberStep).
 */
public class SaleproClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb  = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();
        int cidadeDef  = ctx.getConfig().getCidadeDefaultId();
        int estadoDef  = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        SaleproCidadeResolver cidades = new SaleproCidadeResolver(my);

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        Map<Integer, Integer> mapaCliente = new HashMap<>();
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT CODIGO, FANTASIA, RAZAO, CNPJ, IE, ENDERECO, NUMERO, BAIRRO, CEP, " +
                "FONE1, CELULAR1, MUNICIPIO, UF FROM PESSOA WHERE CLI = 'S' AND CHAR_LENGTH(TRIM(RAZAO)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "id_clientecanal, numero_cartao, cpf_cnpj, ie, nome, razao_social, endereco, numero, bairro, cep, " +
                "telefone, obs, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_empresa) " +
                "VALUES (0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 34, 1)",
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
                String tel = !fone1.isEmpty() ? fone1 : cel1;      // SCRIPT: ifnull(fone1, celular1)
                String obs = "TELEFONE: " + fone1 + "\nCELULAR: " + cel1 + "\nFAX: ";

                try {
                    pst.setInt(1, cod);                            // numero_cartao
                    pst.setString(2, fit(cnpj, 19));
                    pst.setString(3, fit(ie, 20));
                    pst.setString(4, fit(fanta, 80));              // nome
                    pst.setString(5, fit(razao, 80));              // razao_social
                    pst.setString(6, fit(end.toUpperCase(), 80));
                    pst.setString(7, fit(num, 10));
                    pst.setString(8, fit(bai.toUpperCase(), 45));
                    pst.setString(9, fit(cep, 15));
                    pst.setString(10, limparTelefone(tel, 14));
                    pst.setString(11, fit(obs, 100));
                    pst.setInt(12, cid[0]); pst.setInt(13, cid[0]);
                    pst.setInt(14, cid[1]); pst.setInt(15, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaCliente.put(cod, gk.getInt(1));
                    close(gk); ins++;
                } catch (SQLException e) {
                    LOG.warning("[SaleproClienteStep] cod=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PESSOA (cli): " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaCliente(mapaCliente);
        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback SaleproClienteStep");
    }
}
