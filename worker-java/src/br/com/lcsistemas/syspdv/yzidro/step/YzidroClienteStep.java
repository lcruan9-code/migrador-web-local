package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * YZIDRO (Postgres public.clientes) → lc_sistemas.cliente
 * Cidade por ci_codigo (IBGE) → cidades.codigocidade; default = UF da tela (config).
 * numero_cartao = cli_codigo. Limite via cli_limite_credito_old. Telefone mascarado (15→14).
 * Mapa cli_codigo → cliente.id em ctx["mapaClienteYzidro"].
 */
public class YzidroClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<Integer, int[]>    mapaCidade = carregarMapaCidade(my, getNome());
        Map<Integer, String[]> semBridge  = new HashMap<>();

        int ins = 0, err = 0;
        Map<Integer, Integer> mapaCliente = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cli_codigo, cli_nome, cli_cnpj_cpf, cli_telefone, cli_fax, cli_celular, cli_contato, " +
                "cli_endereco, cli_bairro, cli_cep, cli_rg, cli_insc_est, cli_complemento, cli_data_nasc, " +
                "cli_limite_credito_old, cli_email, cli_tipo, cli_numero, cli_nome_fantasia, ci_codigo, da " +
                "FROM public.clientes WHERE char_length(trim(cli_nome)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, telefone, fax, tel_comercial, obs, " +
                "endereco, bairro, cep, rg, cpf_cnpj, ie, referencia, nascimento_adi, limite_credito, email_adi, tipo, " +
                "numero, apelido_adi, data_cadastro, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod    = rs.getInt("cli_codigo");
                String nome   = s(rs.getString("cli_nome"));
                if (nome.isEmpty()) continue;
                String cnpj   = s(rs.getString("cli_cnpj_cpf"));
                String tel    = maskFone(rs.getString("cli_telefone"));
                String fax    = maskFone(rs.getString("cli_fax"));
                String cel    = maskFone(rs.getString("cli_celular"));
                String contato= s(rs.getString("cli_contato"));
                String end    = s(rs.getString("cli_endereco"));
                String bai    = s(rs.getString("cli_bairro"));
                String cep    = s(rs.getString("cli_cep"));
                String rg     = s(rs.getString("cli_rg"));
                String ie     = s(rs.getString("cli_insc_est"));
                String compl  = s(rs.getString("cli_complemento"));
                Date   dtNasc = safeGetDate(rs, "cli_data_nasc");
                double limite = clamp(rs.getDouble("cli_limite_credito_old"));
                String email  = s(rs.getString("cli_email"));
                String tipo   = s(rs.getString("cli_tipo"));
                String num    = s(rs.getString("cli_numero"));
                String fanta  = s(rs.getString("cli_nome_fantasia"));
                String ciCod  = s(rs.getString("ci_codigo"));
                Date   da     = safeGetDate(rs, "da");

                int[] cid = resolverCidade(ciCod, semBridge, mapaCidade, cidadeDef, estadoDef);
                String razao = (cnpj.length() == 14) ? nome : "";
                String fones = "FONE: " + s(rs.getString("cli_telefone")) + "\nFAX: " + s(rs.getString("cli_fax")) +
                               "\nCELULAR: " + s(rs.getString("cli_celular")) + "\nCONTATO: " + contato;
                String apelido = fanta.length() > 20 ? fanta.substring(0, 20) : fanta;

                try {
                    pst.setInt(1, cod);
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(razao, 80));
                    pst.setString(4, fit(tel, 14));
                    pst.setString(5, fit(fax, 14));
                    pst.setString(6, fit(cel, 14));
                    pst.setString(7, fit(fones, 100));
                    pst.setString(8, fit(end, 80));
                    pst.setString(9, fit(bai, 45));
                    pst.setString(10, fit(cep, 15));
                    pst.setString(11, fit(rg, 17));
                    pst.setString(12, fit(cnpj, 19));
                    pst.setString(13, fit(ie, 20));
                    pst.setString(14, fit(compl, 80));
                    if (dtNasc != null) pst.setDate(15, dtNasc); else pst.setNull(15, Types.DATE);
                    pst.setDouble(16, limite);
                    pst.setString(17, fit(email, 100));
                    pst.setString(18, fit(tipo, 1));
                    pst.setString(19, fit(num, 10));
                    pst.setString(20, fit(apelido, 150));
                    if (da != null) pst.setDate(21, da); else pst.setNull(21, Types.DATE);
                    pst.setInt(22, cid[0]); pst.setInt(23, cid[0]);
                    pst.setInt(24, cid[1]); pst.setInt(25, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaCliente.put(cod, gk.getInt(1));
                    close(gk); ins++;
                } catch (SQLException e) {
                    LOG.warning("[YzidroClienteStep] cli=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cli=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteYzidro", mapaCliente);
        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    /** Mantém telefone mascarado só quando completo (15 chars), removendo o espaço após ')'. SCRIPT. */
    private static String maskFone(String v) {
        if (v == null) return "";
        String t = v.trim();
        return t.length() == 15 ? t.replace(") ", ")") : "";
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback YzidroClienteStep");
    }
}
