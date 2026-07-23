package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * YZIDRO (Postgres public.fornecedor) → lc_sistemas.fornecedor
 * Cidade por ci_codigo (IBGE); default = UF da tela. nome = fantasia|nome, razao_social = nome.
 * Mapa for_codigo → fornecedor.id em ctx["mapaFornYzidro"] (para o PagarStep).
 */
public class YzidroFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]>    mapaCidade = carregarMapaCidade(my, getNome());
        Map<Integer, String[]> semBridge  = new HashMap<>();

        int ins = 0, err = 0;
        Map<Integer, Integer> mapaForn = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT for_codigo, for_nomefantasia, for_nome, for_telefone, for_fax, for_celular, for_endereco, " +
                "for_bairro, for_cep, for_cnpj, for_inscricao, for_email, for_home, for_numero, ci_codigo " +
                "FROM public.fornecedor WHERE char_length(trim(coalesce(nullif(trim(for_nomefantasia),''),for_nome))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, fone, fax, obs, endereco, bairro, cep, " +
                "cnpj_cpf, ie, email_site, numero, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod    = rs.getInt("for_codigo");
                String fanta  = s(rs.getString("for_nomefantasia"));
                String forNome= s(rs.getString("for_nome"));
                String nome   = !fanta.isEmpty() ? fanta : forNome;
                if (nome.isEmpty()) continue;
                String tel    = maskFone(rs.getString("for_telefone"));
                String fax    = maskFone(rs.getString("for_fax"));
                String cel    = s(rs.getString("for_celular"));
                String end    = s(rs.getString("for_endereco"));
                String bai    = s(rs.getString("for_bairro"));
                String cep    = s(rs.getString("for_cep"));
                String cnpj   = s(rs.getString("for_cnpj"));
                String ie     = s(rs.getString("for_inscricao"));
                String email  = s(rs.getString("for_email"));
                String home   = s(rs.getString("for_home"));
                String num    = s(rs.getString("for_numero"));
                String ciCod  = s(rs.getString("ci_codigo"));

                int[] cid = resolverCidade(ciCod, semBridge, mapaCidade, cidadeDef, estadoDef);
                String emailSite = !email.isEmpty() ? email : home;
                String obs = "FONE: " + s(rs.getString("for_telefone")) + "\nFAX: " + s(rs.getString("for_fax")) + "\nCELULAR: " + cel;

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(forNome, 80));
                    pst.setString(3, fit(tel, 14));
                    pst.setString(4, fit(fax, 14));
                    pst.setString(5, fit(obs, 255));
                    pst.setString(6, fit(end, 80));
                    pst.setString(7, fit(bai, 45));
                    pst.setString(8, fit(cep, 20));
                    pst.setString(9, fit(cnpj, 19));
                    pst.setString(10, fit(ie, 20));
                    pst.setString(11, fit(emailSite, 80));
                    pst.setString(12, fit(num, 10));
                    pst.setInt(13, cid[0]); pst.setInt(14, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaForn.put(cod, gk.getInt(1));
                    close(gk); ins++;
                } catch (SQLException e) {
                    LOG.warning("[YzidroFornecedorStep] for=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor for=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornYzidro", mapaForn);
        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    private static String maskFone(String v) {
        if (v == null) return "";
        String t = v.trim();
        return t.length() == 15 ? t.replace(") ", ")") : "";
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback YzidroFornecedorStep");
    }
}
