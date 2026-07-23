package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ARPA (Postgres public.fornecedores) → lc_sistemas.fornecedor
 *
 * Espelha o bloco FORNECEDOR do script. Resolve cidade/estado por CEP e monta
 * mapa codigo → id_fornecedor (ctx.setMapaFornecedor) para o ArpaPagarStep
 * (em vez da coluna temporária + JOIN por nome do script).
 */
public class ArpaFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        ArpaCidadeResolver cidades = ArpaCidadeResolver.carregar(
            pg, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapaFornecedor = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, cnpj, inscricaoest, nome, endereco, bairro, cep, numero, " +
                "fone, fax, contato, email, datacad " +
                "FROM fornecedores WHERE length(trim(nome)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "cnpj_cpf, ie, razao_social, nome, endereco, bairro, cep, obs, email_site, " +
                "numero, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codigo = rs.getInt(1);
                String cnpj   = s(rs.getString(2));
                String ie     = s(rs.getString(3));
                String nome   = rs.getString(4);
                if (nome == null || nome.trim().isEmpty()) continue;
                String endereco = s(rs.getString(5));
                String bairro   = s(rs.getString(6));
                String cep      = s(rs.getString(7));
                String numero   = s(rs.getString(8));
                String fone     = s(rs.getString(9));
                String fax      = s(rs.getString(10));
                String contato  = s(rs.getString(11));
                String email    = s(rs.getString(12));

                int[] ce = cidades.resolve(cep);

                String obs = "FONE: " + fone + "\nFAX: " + fax
                           + "\nCONTATO: " + contato + "\nMIGRACAO ARPA";
                boolean ehPJ = cnpj.length() == 18;
                String razao = ehPJ ? nome.trim().toUpperCase() : "";

                try {
                    pst.setString(1,  fit(cnpj, 19));
                    pst.setString(2,  fit(ie, 20));
                    pst.setString(3,  fit(razao, 80));
                    pst.setString(4,  fit(nome.toUpperCase(), 80));
                    pst.setString(5,  fit(endereco, 80));
                    pst.setString(6,  fit(bairro, 45));
                    pst.setString(7,  fit(cep, 20));
                    pst.setString(8,  obs);                 // obs é longtext
                    pst.setString(9,  fit(email, 80));
                    pst.setString(10, fit(numero, 10));
                    pst.setInt(11, ce[0]);
                    pst.setInt(12, ce[1]);
                    pst.setInt(13, ID_EMPRESA);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaFornecedor.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ArpaFornecedorStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedores: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaFornecedor(mapaFornecedor);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback ArpaFornecedorStep");
    }
}
