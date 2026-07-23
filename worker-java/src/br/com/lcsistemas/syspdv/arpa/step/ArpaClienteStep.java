package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ARPA (Postgres public.clientes) → lc_sistemas.cliente
 *
 * Espelha o bloco CLIENTE do script. Resolve cidade/estado por CEP
 * (ArpaCidadeResolver) e monta mapa codigo → id_cliente (ctx.setMapaCliente)
 * para o ArpaReceberStep.
 */
public class ArpaClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        ArpaCidadeResolver cidades = ArpaCidadeResolver.carregar(
            pg, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapaCliente = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, fantasia, endereco, bairro, cep, numero, complemento, " +
                "cpf_cnpj, inscricaoest, email, fone, fax, celular, datacad " +
                "FROM clientes WHERE length(trim(nome)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, telefone, tel_comercial, obs, nome, razao_social, endereco, bairro, cep, data_cadastro, " +
                "email_adi, cpf_cnpj, ie, rg, referencia, numero, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_empresa, " +
                "id_clientecanal, referencias) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codigo  = rs.getInt(1);
                String nome    = rs.getString(2);
                if (nome == null || nome.trim().isEmpty()) continue;
                String fantasia = s(rs.getString(3));
                String endereco = s(rs.getString(4));
                String bairro   = s(rs.getString(5));
                String cep      = s(rs.getString(6));
                String numero   = s(rs.getString(7));
                String compl    = s(rs.getString(8));
                String cpfCnpj  = s(rs.getString(9));
                String ie       = s(rs.getString(10));
                String email    = s(rs.getString(11));
                String fone     = s(rs.getString(12));
                String fax      = s(rs.getString(13));
                String celular  = s(rs.getString(14));
                Date   datacad  = rs.getDate(15);

                int[] ce = cidades.resolve(cep);

                String obs = "FONE: " + fone + "\nFAX: " + fax
                           + "\nCELULAR: " + celular + "\nMIGRACAO ARPA";
                boolean ehPJ = cpfCnpj.length() == 18;     // CNPJ mascarado

                try {
                    pst.setString(1,  fit(String.valueOf(codigo), 20));
                    pst.setString(2,  limparTelefone(fone, 14));     // telefone ← fone
                    pst.setString(3,  limparTelefone(celular, 14));  // tel_comercial ← celular
                    pst.setString(4,  fit(obs, 100));
                    pst.setString(5,  fit(nome, 80));
                    pst.setString(6,  fit(nome, 80));
                    pst.setString(7,  fit(endereco, 80));
                    pst.setString(8,  fit(bairro, 45));
                    pst.setString(9,  fit(cep, 15));
                    if (datacad != null) pst.setDate(10, datacad); else pst.setNull(10, Types.DATE);
                    pst.setString(11, fit(email, 100));
                    pst.setString(12, fit(cpfCnpj, 19));
                    pst.setString(13, ehPJ ? fit(ie, 20) : "");
                    pst.setString(14, cpfCnpj.length() <= 14 ? fit(ie, 17) : "");
                    pst.setString(15, fit(compl, 80));
                    pst.setString(16, fit(numero, 10));
                    pst.setInt(17, ce[0]);
                    pst.setInt(18, ce[0]);
                    pst.setInt(19, ce[1]);
                    pst.setInt(20, ce[1]);
                    pst.setInt(21, ID_PAIS);
                    pst.setInt(22, ID_EMPRESA);
                    pst.setInt(23, 0);
                    pst.setString(24, fit(fantasia, 200));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaCliente.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ArpaClienteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCliente(mapaCliente);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ArpaClienteStep");
    }
}
