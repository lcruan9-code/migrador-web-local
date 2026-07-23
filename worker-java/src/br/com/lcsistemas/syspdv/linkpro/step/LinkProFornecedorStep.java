package br.com.lcsistemas.syspdv.linkpro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * LINK PRO (Postgres public.fornecedor) → lc_sistemas.fornecedor
 *
 * <p>Espelha o bloco FORNECEDOR do script (linhas 135-167). Resolve cidade/estado
 * pelo id_cidade (LinkProCidadeResolver) e monta dois mapas para o LinkProProdutoStep:
 * <ul>
 *   <li>"mapaFornecedorLinkPro": id_fornecedor → fornecedor.id (usado pelo Produto)</li>
 *   <li>"mapaFornecedorRazaoLinkPro": razao_social(UPPER) → fornecedor.id (auxiliar)</li>
 * </ul>
 *
 * <p>Exclui 'FORNECEDOR PADRÃO'. Telefones (se a tabela tiver colunas próprias)
 * vão para os campos próprios fone/fax via limparTelefone — o contato (nome) fica
 * na obs, como no script.
 */
public class LinkProFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        LinkProCidadeResolver cidades = LinkProCidadeResolver.carregar(
            pg, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        // Telefones não estão no .txt — descobre colunas reais de forma adaptativa.
        // No Link PRO, fornecedor.fone é varchar[] (array): indexa [1]→fone, [2]→fax.
        // Fallback defensivo p/ colunas escalares caso o schema varie entre versões.
        Set<String> cols = probeColumns(pg, "fornecedor");
        String cFone = pick(cols, "fone", "telefone", "tel", "fone1", "telefone1");
        String cFax  = pick(cols, "fax", "celular", "cel", "fone2", "telefone2");
        String selFone, selFax;
        if ("fone".equals(cFone)) {
            selFone = "fone[1]";
            selFax  = (cFax != null && !"fone".equals(cFax)) ? cFax : "fone[2]";
        } else {
            selFone = cFone != null ? cFone : "NULL";
            selFax  = cFax  != null ? cFax  : "NULL";
        }

        int ins = 0, err = 0, ign = 0;
        Map<Integer, Integer> mapaForn  = new HashMap<>();
        Map<String, Integer>  mapaRazao = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_fornecedor, razao_social, nome_fantasia, cpf_cnpj, insc_estadual, " +
                "logradouro, complemento, bairro, cep, numero, obs, contato, site, email, id_cidade, " +
                selFone + " AS fone_src, " + selFax + " AS fax_src " +
                "FROM fornecedor WHERE length(trim(razao_social)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "razao_social, nome, endereco, bairro, obs, email_site, cnpj_cpf, ie, cep, " +
                "numero, id_estado, id_cidade, tipo, ativo, id_empresa, fone, fax) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    idForn = rs.getInt("id_fornecedor");
                String razao  = s(rs.getString("razao_social"));
                if (razao.isEmpty()) { ign++; continue; }
                if ("FORNECEDOR PADRÃO".equalsIgnoreCase(razao)) { ign++; continue; }

                String fantasia = s(rs.getString("nome_fantasia"));
                String cpfCnpj  = s(rs.getString("cpf_cnpj"));
                String ie       = s(rs.getString("insc_estadual"));
                String logr     = s(rs.getString("logradouro"));
                String compl    = s(rs.getString("complemento"));
                String bairro   = s(rs.getString("bairro"));
                String cep      = s(rs.getString("cep"));
                String numero   = s(rs.getString("numero"));
                String obsRaw   = s(rs.getString("obs"));
                String contato  = s(rs.getString("contato"));
                String site     = s(rs.getString("site"));
                String email    = s(rs.getString("email"));
                int    idCidade = rs.getInt("id_cidade");
                String foneSrc  = rs.getString("fone_src");
                String faxSrc   = rs.getString("fax_src");

                int[] ce = cidades.resolve(idCidade);

                String nome     = fantasia.isEmpty() ? razao : fantasia;
                String endereco = logr + " - " + compl;
                String obs      = "OBS :" + obsRaw + "\nCONTATO :" + contato + "\nMIGRACAO LINK PRO";
                String emailSite = site + " - " + email;

                try {
                    pst.setString(1,  fit(razao, 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(endereco, 80));
                    pst.setString(4,  fit(bairro, 45));
                    pst.setString(5,  obs);                       // obs é longtext
                    pst.setString(6,  fit(emailSite, 80));
                    pst.setString(7,  fit(cpfCnpj, 19));
                    pst.setString(8,  fit(ie, 20));
                    pst.setString(9,  fit(cep, 20));
                    pst.setString(10, fit(numero, 10));
                    pst.setInt(11, ce[1]);                         // id_estado
                    pst.setInt(12, ce[0]);                         // id_cidade
                    pst.setString(13, "");                         // tipo
                    pst.setString(14, "1");                        // ativo
                    pst.setInt(15, ID_EMPRESA);
                    pst.setString(16, limparTelefone(foneSrc, 14));
                    pst.setString(17, limparTelefone(faxSrc, 14));
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        int novoId = gk.getInt(1);
                        mapaForn.put(idForn, novoId);
                        mapaRazao.put(razao.toUpperCase(), novoId);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LinkProFornecedorStep] id_fornecedor=" + idForn + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor id=" + idForn + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorLinkPro", mapaForn);
        ctx.put("mapaFornecedorRazaoLinkPro", mapaRazao);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback LinkProFornecedorStep");
    }
}
