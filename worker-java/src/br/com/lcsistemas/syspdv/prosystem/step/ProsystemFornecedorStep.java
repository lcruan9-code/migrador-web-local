package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * PROSYSTEM (MySQL prosystem.empresa WHERE tipo_empresa='FORNECEDOR') → lc_sistemas.fornecedor
 *
 * <p>1 - SCRIPT.txt (linhas 97-115): razao_social/nome; cnpj_cpf = cnpj (senão cpf); ie =
 * inscricao; email_site = e_mail (senão home_page); nome = nome_fantasia (senão razao_social);
 * fone = ddd+telefone1 (formatado no .txt como "(DD)9NNNN-NNNN" — aqui via limparTelefone,
 * padrão do projeto); obs = bloco TEL-1/TEL-2/CEL; cidade/estado via nome+uf
 * (ProsystemCidadeResolver). Filtro razao_social não vazio.
 *
 * <p>O .txt cria uma coluna auxiliar {@code lc_sistemas.fornecedor.codigo} (linha 115) só
 * para religar o FK ao produto — NÃO alteramos o schema de destino para isso (regra do
 * projeto): o mapeamento fica em {@code ctx["mapaFornecedorProsystem"]}
 * (empresa.codigo(int) → fornecedor.id), consumido por ProdutoStep e PagarStep.
 */
public class ProsystemFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        ProsystemCidadeResolver cidades = ProsystemCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, razao_social, nome_fantasia, cep, endereco, numero, bairro, " +
                "ddd, telefone1, telefone2, cnpj, cpf, inscricao, home_page, e_mail, cidade, uf " +
                "FROM prosystem.empresa WHERE tipo_empresa = 'FORNECEDOR'");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(" +
                "razao_social, nome, cep, endereco, numero, bairro, fone, obs, cnpj_cpf, ie, " +
                "email_site, id_cidade, id_estado, id_empresa, ativo) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,1,'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codigo    = rs.getInt("codigo");
                String razao     = s(rs.getString("razao_social"));
                if (razao.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fantasia  = s(rs.getString("nome_fantasia"));
                String cep       = s(rs.getString("cep"));
                String endereco  = s(rs.getString("endereco"));
                String numero    = s(rs.getString("numero"));
                String bairro    = s(rs.getString("bairro"));
                String ddd       = s(rs.getString("ddd"));
                String tel1      = s(rs.getString("telefone1"));
                String tel2      = s(rs.getString("telefone2"));
                String cnpj      = s(rs.getString("cnpj"));
                String cpf       = s(rs.getString("cpf"));
                String inscricao = s(rs.getString("inscricao"));
                String homePage  = s(rs.getString("home_page"));
                String email     = s(rs.getString("e_mail"));
                String cidadeNome= s(rs.getString("cidade"));
                String uf        = s(rs.getString("uf"));

                String nome        = fantasia.isEmpty() ? razao : fantasia;
                String cnpjCpf     = cnpj.isEmpty() ? cpf : cnpj;
                String emailSite   = email.isEmpty() ? homePage : email;
                String foneRaw     = ddd + tel1;
                String obs = "TEL-1: " + ddd + tel1 + "\nTEL-2: " + tel2;

                int[] ce = cidades.resolve(cidadeNome, uf);

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(cep, 20));
                    pst.setString(4, fit(endereco, 80));
                    pst.setString(5, fit(numero, 10));
                    pst.setString(6, fit(bairro, 45));
                    pst.setString(7, limparTelefone(foneRaw, 14));
                    pst.setString(8, obs);
                    pst.setString(9, fit(cnpjCpf, 19));
                    pst.setString(10, fit(inscricao, 20));
                    pst.setString(11, fit(emailSite, 80));
                    pst.setInt(12, ce[0]);
                    pst.setInt(13, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ProsystemFornecedorStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo empresa (FORNECEDOR): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorProsystem", mapa);
        ctx.setMapaFornecedor(mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback ProsystemFornecedorStep");
    }
}
