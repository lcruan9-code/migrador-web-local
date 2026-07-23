package br.com.lcsistemas.syspdv.sti3.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * STI3 (MySQL sti3database.fornecedores) → lc_sistemas.fornecedor
 *
 * <p>SCRIPT.txt (linhas 291-311): razao = COALESCE(razao vazia → fantasia);
 * razao_social = IF(length(cnpj)=18, razao, ''); nome = razao; endereco/numero/bairro/cep;
 * cnpj_cpf = cnpj; ie = insc_est; email_site = email; obs = FONE/FAX/CONTATO/CEL;
 * cidade/estado via ponte codCidade; id_empresa=1. Filtro razao não vazio.
 *
 * <p>Telefones (padrão do projeto/skill): fone/fax vão nos campos próprios via
 * {@code limparTelefone} — o bloco textual continua na obs (histórico). O .txt usava uma
 * coluna auxiliar {@code codigo} em lc_sistemas.fornecedor; aqui NÃO alteramos o schema —
 * guardamos {@code ctx["mapaFornecedorSti3"]}: fornecedores.codigo(String) → fornecedor.id,
 * consumido pelo PagarStep (via contas_pagar.codFor).
 */
public class Sti3FornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        Sti3CidadeResolver cidades = Sti3CidadeResolver.carregar(
            origem, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, razao, fantasia, endereco, numero, bairro, cep, cnpj, insc_est, " +
                "fone, fax, contato, celular, email, codCidade " +
                "FROM sti3database.fornecedores");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "razao_social, nome, endereco, numero, bairro, cep, cnpj_cpf, ie, obs, email_site, " +
                "fone, fax, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo   = s(rs.getString("codigo"));
                String razao    = s(rs.getString("razao"));
                String fantasia = s(rs.getString("fantasia"));
                if (razao.isEmpty()) razao = fantasia;   // SCRIPT: razao null/'' → fantasia
                if (razao.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String endereco = s(rs.getString("endereco"));
                String numero   = s(rs.getString("numero"));
                String bairro   = s(rs.getString("bairro"));
                String cep      = s(rs.getString("cep"));
                String cnpj     = s(rs.getString("cnpj"));
                String inscEst  = s(rs.getString("insc_est"));
                String fone     = s(rs.getString("fone"));
                String fax      = s(rs.getString("fax"));
                String contato  = s(rs.getString("contato"));
                String celular  = s(rs.getString("celular"));
                String email    = s(rs.getString("email"));
                int    codCid   = rs.getInt("codCidade");

                String razaoSocial = cnpj.length() == 18 ? razao : "";   // PJ
                String obs = "FONE: " + fone + "\nFAX: " + fax + "\nCONTATO: " + contato + "\nCEL: " + celular;

                int[] ce = cidades.resolve(codCid);

                try {
                    pst.setString(1, fit(razaoSocial, 80));
                    pst.setString(2, fit(razao, 80));            // nome
                    pst.setString(3, fit(endereco, 80));
                    pst.setString(4, fit(numero, 10));
                    pst.setString(5, fit(bairro, 45));
                    pst.setString(6, fit(cep, 20));
                    pst.setString(7, fit(cnpj, 19));             // cnpj_cpf
                    pst.setString(8, fit(inscEst, 20));          // ie
                    pst.setString(9, obs);                       // obs (longtext)
                    pst.setString(10, fit(email, 80));           // email_site
                    pst.setString(11, limparTelefone(fone, 14)); // fone
                    pst.setString(12, limparTelefone(fax, 14));  // fax
                    pst.setInt(13, ce[0]);
                    pst.setInt(14, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[Sti3FornecedorStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedores: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorSti3", mapa);          // codigo(String) → id (Pagar)
        ctx.setMapaFornecedor(intKeys(mapa));          // compat
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Map<Integer, Integer> intKeys(Map<String, Integer> src) {
        Map<Integer, Integer> m = new HashMap<>();
        for (Map.Entry<String, Integer> e : src.entrySet()) {
            try { m.put(Integer.parseInt(e.getKey().trim()), e.getValue()); } catch (NumberFormatException ignored) {}
        }
        return m;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback Sti3FornecedorStep");
    }
}
