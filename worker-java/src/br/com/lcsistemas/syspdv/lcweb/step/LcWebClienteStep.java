package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * LC WEB (Postgres public.pessoa where is_cliente) → lc_sistemas.cliente
 * Cidade/estado por NOME. numero_cartao ← cod_interno. Mapa pessoa.id → cliente.id.
 */
public class LcWebClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg  = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();
        int cidadeDef  = ctx.getConfig().getCidadeDefaultId();
        int estadoDef  = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        LcWebCidadeResolver cidades = LcWebCidadeResolver.carregar(my, cidadeDef, estadoDef);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        Map<String, Integer> mapaCliente = new HashMap<>();   // chave = pessoa.id (UUID)
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT p.id, p.cod_interno, p.nome, p.razao_social, p.cpf_cnpj, p.ie, p.rg, " +
                "p.endereco, p.numero, p.bairro, p.cep, p.contato1, p.contato2, p.email, " +
                "c.nome AS cidade_nome, e.nome AS estado_nome " +
                "FROM public.pessoa p " +
                "LEFT JOIN public.cidade c ON c.id = p.id_cidade " +
                "LEFT JOIN public.estado e ON e.id = p.id_estado " +
                "WHERE p.is_cliente::text = 'true' AND char_length(trim(p.nome)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, cpf_cnpj, ie, rg, endereco, numero, bairro, cep, " +
                "telefone, tel_comercial, email_adi, id_cidade, id_cidade2, id_estado, id_estado2, " +
                "id_clientecanal, id_pais, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,34,1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                String pid    = rs.getString("id");
                String codInt = s(rs.getString("cod_interno"));
                String nome   = s(rs.getString("nome"));
                if (nome.isEmpty()) continue;
                String razao  = s(rs.getString("razao_social"));
                String cnpj   = s(rs.getString("cpf_cnpj"));
                String ie     = s(rs.getString("ie"));
                String rg     = s(rs.getString("rg"));
                String end    = s(rs.getString("endereco"));
                String num    = s(rs.getString("numero"));
                String bai    = s(rs.getString("bairro"));
                String cep    = s(rs.getString("cep"));
                String ct1    = s(rs.getString("contato1"));
                String ct2    = s(rs.getString("contato2"));
                String email  = s(rs.getString("email"));
                String cidN   = s(rs.getString("cidade_nome"));
                String estN   = s(rs.getString("estado_nome"));

                int[] cid = cidades.resolve(cidN, estN);

                try {
                    Integer numCartao = null;
                    try { numCartao = Integer.valueOf(codInt.replaceAll("[^0-9]", "")); } catch (NumberFormatException ig) {}
                    if (numCartao != null) pst.setInt(1, numCartao); else pst.setNull(1, Types.INTEGER);
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(razao, 80));
                    pst.setString(4, fit(cnpj, 19));
                    pst.setString(5, fit(ie, 20));
                    pst.setString(6, fit(rg, 17));
                    pst.setString(7, fit(end, 80));
                    pst.setString(8, fit(num, 10));
                    pst.setString(9, fit(bai, 45));
                    pst.setString(10, fit(cep, 15));
                    pst.setString(11, limparTelefone(ct1, 14));
                    pst.setString(12, limparTelefone(ct2, 14));
                    pst.setString(13, fit(email, 100));
                    pst.setInt(14, cid[0]); pst.setInt(15, cid[0]);
                    pst.setInt(16, cid[1]); pst.setInt(17, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaCliente.put(pid, gk.getInt(1));
                    close(gk); ins++;
                } catch (SQLException e) {
                    LOG.warning("[LcWebClienteStep] pid=" + pid + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente pid=" + pid + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pessoa (cliente): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteLcWeb", mapaCliente);
        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback LcWebClienteStep");
    }
}
