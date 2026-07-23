package br.com.lcsistemas.syspdv.trido.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * TRIDO (Postgres public.clientes + clientes_contatos) → lc_sistemas.cliente
 * Telefones/email vêm de clientes_contatos (ddd+telefone). Cidade por nome+UF.
 */
public class TridoClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        TridoCidadeResolver cidades = TridoCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        // Contatos: cod_clientes → [tel1, tel2, email] (1º por cliente)
        Map<Integer, String[]> contatos = new HashMap<>();
        Statement sc = null; ResultSet rc = null;
        try {
            sc = pg.createStatement();
            rc = sc.executeQuery("SELECT cod_clientes, ddd1, telefone1, ddd2, telefone2, email FROM public.clientes_contatos");
            while (rc.next()) {
                int cod = rc.getInt(1);
                if (contatos.containsKey(cod)) continue;
                String t1 = s(rc.getString(2)) + s(rc.getString(3));   // ddd1 + telefone1
                String t2 = s(rc.getString(4)) + s(rc.getString(5));   // ddd2 + telefone2
                contatos.put(cod, new String[]{ t1, t2, s(rc.getString(6)) });
            }
        } catch (SQLException e) { LOG.warning("[TridoClienteStep] contatos: " + e.getMessage()); }
        finally { close(rc); close(sc); }

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cod_clientes, nome, apelido, cpfcnpj, rgie, cep, logr, num, bair, uf, cidade " +
                "FROM public.clientes WHERE length(trim(nome)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, razao_social, nome, cpf_cnpj, ie, rg, cep, telefone, tel_comercial, " +
                "email_adi, endereco, numero, bairro, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_clientecanal, id_pais, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,34,1)");

            while (rs.next()) {
                int    cod    = rs.getInt("cod_clientes");
                String nome   = s(rs.getString("nome"));
                if (nome.isEmpty()) continue;
                String apelido = s(rs.getString("apelido"));
                String cpfcnpj = s(rs.getString("cpfcnpj"));
                String rgie    = s(rs.getString("rgie"));
                String cep     = s(rs.getString("cep"));
                String logr    = s(rs.getString("logr"));
                String num     = s(rs.getString("num"));
                String bair    = s(rs.getString("bair"));
                String uf      = s(rs.getString("uf"));
                String cidade  = s(rs.getString("cidade"));

                String ie = cpfcnpj.length() == 14 ? rgie : "";
                String rg = cpfcnpj.length() == 11 ? rgie : "";
                String[] ct = contatos.get(cod);
                String tel1 = ct != null ? ct[0] : "";
                String tel2 = ct != null ? ct[1] : "";
                String mail = ct != null ? ct[2] : "";
                int[] ce = cidades.resolve(cidade, uf);

                try {
                    pst.setString(1,  fit(String.valueOf(cod), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(apelido, 80));
                    pst.setString(4,  fit(cpfcnpj, 19));
                    pst.setString(5,  fit(ie, 20));
                    pst.setString(6,  fit(rg, 17));
                    pst.setString(7,  fit(cep, 15));
                    pst.setString(8,  limparTelefone(tel1, 14));
                    pst.setString(9,  limparTelefone(tel2, 14));
                    pst.setString(10, fit(mail, 100));
                    pst.setString(11, fit(logr, 80));
                    pst.setString(12, fit(num, 10));
                    pst.setString(13, fit(bair, 45));
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[0]);
                    pst.setInt(16, ce[1]);
                    pst.setInt(17, ce[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TridoClienteStep] cod=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback TridoClienteStep");
    }
}
