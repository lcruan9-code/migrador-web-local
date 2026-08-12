package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * MODERNIZA (SQL Server dbo.entidade — TODAS as linhas, sem filtro de flag_fornecedor)
 * → lc_sistemas.cliente
 *
 * <p>SCRIPT MODERNIZA (linhas 246-253 do .txt): {@code entidade} é a MESMA tabela de
 * fornecedor — um fornecedor também pode virar cliente (a única condição é
 * {@code length(nome)>=1}, sem filtrar por {@code flag_fornecedor}).
 * numero_cartao=id_entidade (chave para o {@link ModernizaReceberStep}); tipo/razao_social/
 * nome seguem a MESMA regra do {@link ModernizaFornecedorStep} (fantasiaEfetiva com a
 * CORRECAO de fantasia vazia→nome); referencia=complemento; limite_credito direto;
 * id_cidade=id_cidade2 / id_estado=id_estado2 via {@link ModernizaCidadeResolver} sobre o
 * id_ibge (JOIN entidade→cidade na origem); id_pais=34 (ID_PAIS), id_clientecanal=0,
 * id_empresa=1.
 *
 * <p><b>Telefones nos campos próprios</b> (regra LC): telefone←fone1_ddd+fone1_numero
 * (limparTelefone), além do bloco em obs.
 *
 * <p>Monta ctx["mapaClienteModerniza"]: id_entidade (origem) → cliente.id — usado pelo
 * {@link ModernizaReceberStep} (documento_receber.id_entidade = cliente.numero_cartao,
 * .txt linhas 264-266).
 */
public class ModernizaClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        ModernizaCidadeResolver cidades = ModernizaCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT e.id_entidade, e.tipo_entidade, e.nome, pj.nome_fantasia AS fantasia, " +
                "CAST(e.fone1_ddd AS VARCHAR(10)) AS fone1_ddd, CAST(e.fone1_numero AS VARCHAR(20)) AS fone1_numero, " +
                "e.logradouro, e.numero_endereco, e.bairro, e.complemento, e.cep, e.email_principal, " +
                "CAST(e.limite_credito AS VARCHAR(30)) AS limite_credito, " +
                "pf.cpf AS pf_cpf, pf.rg AS pf_rg, " +
                "pj.cnpj AS pj_cnpj, pj.ie AS pj_ie, " +
                "c.id_ibge " +
                "FROM dbo.entidade e " +
                "LEFT JOIN dbo.pessoa_fisica pf ON pf.id_entidade = e.id_entidade " +
                "LEFT JOIN dbo.pessoa_juridica pj ON pj.id_entidade = e.id_entidade " +
                "LEFT JOIN dbo.cidade c ON c.id_cidade = e.id_cidade " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(e.nome,'')))) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "telefone, numero_cartao, tipo, razao_social, nome, endereco, numero, bairro, " +
                "referencia, cep, email_adi, limite_credito, obs, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_empresa, " +
                "cpf_cnpj, rg, ie, id_clientecanal, ativo) " +
                // id_pais = 34 (literal, ID_PAIS) e id_empresa = 1 literais → sobram 20 '?' (params
                // 1-20). Antes id_pais era '?' sem setInt correspondente → "Parameter #21 not set".
                "VALUES (?,?,?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,34,1, ?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idEntidade = rs.getInt("id_entidade");
                int tipoEntidade = rs.getInt("tipo_entidade");
                String nomeR = s(rs.getString("nome"));
                if (nomeR.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fantasia = rs.getString("fantasia");
                String ddd = s(rs.getString("fone1_ddd"));
                String numeroFone = s(rs.getString("fone1_numero"));
                String logradouro = s(rs.getString("logradouro"));
                String numeroEnd = s(rs.getString("numero_endereco"));
                String bairro = s(rs.getString("bairro"));
                String complemento = s(rs.getString("complemento"));
                String cep = s(rs.getString("cep"));
                String email = s(rs.getString("email_principal"));
                double limiteCredito = clamp(numBR(rs, "limite_credito"));
                String pfCpf = rs.getString("pf_cpf");
                String pfRg  = rs.getString("pf_rg");
                String pjCnpj = rs.getString("pj_cnpj");
                String pjIe   = rs.getString("pj_ie");
                Integer ibge  = getIntObj(rs, "id_ibge");

                // CORRECAO do SCRIPT (linha 75, reaproveitada aqui): fantasia nula/vazia -> nome.
                String fantasiaEfetiva = (fantasia == null || fantasia.trim().isEmpty()) ? nomeR : fantasia.trim();
                String nome  = (tipoEntidade == 2) ? nomeR : fantasiaEfetiva;
                String razao = (tipoEntidade == 2) ? nomeR : "";
                String tipo  = (tipoEntidade == 1) ? "F" : "J";

                String cpfCnpj = pjCnpj != null ? pjCnpj : (pfCpf != null ? pfCpf : "");
                String rg      = pfRg != null ? pfRg : "";
                String ie      = pjIe != null ? pjIe : "";

                String dddOut = ddd.isEmpty() ? "00" : ddd;
                String numOut = numeroFone.isEmpty() ? "-" : numeroFone;
                String obs = "TELEFONE: (" + dddOut + ")" + numOut;
                int[] ce = cidades.resolve(ibge);

                try {
                    pst.setString(1, limparTelefone(ddd + numeroFone, 14));
                    pst.setString(2, fit(String.valueOf(idEntidade), 20));
                    pst.setString(3, tipo);
                    pst.setString(4, fit(razao, 80));
                    pst.setString(5, fit(nome, 80));
                    pst.setString(6, fit(logradouro, 80));
                    pst.setString(7, fit(numeroEnd, 10));
                    pst.setString(8, fit(bairro, 45));
                    pst.setString(9, fit(complemento, 80));
                    pst.setString(10, fit(cep, 15));
                    pst.setString(11, fit(email, 100));
                    pst.setDouble(12, limiteCredito);
                    pst.setString(13, fit(obs, 100));
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[0]);
                    pst.setInt(16, ce[1]);
                    pst.setInt(17, ce[1]);
                    pst.setString(18, fit(cpfCnpj, 19));
                    pst.setString(19, fit(rg, 17));
                    pst.setString(20, fit(ie, 20));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(idEntidade, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ModernizaClienteStep] id_entidade=" + idEntidade + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente id_entidade=" + idEntidade + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.entidade (cliente): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteModerniza", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ModernizaClienteStep");
    }
}
