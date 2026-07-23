package br.com.lcsistemas.syspdv.sicnet.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SICNET (SQL Server dbo.tabfor) → lc_sistemas.fornecedor
 *
 * <p>SCRIPT.txt (linhas 46-52): controle→coluna auxiliar (aqui em memória),
 * empresa→nome/razao_social, endereco→upper, cnpj_cpf←cgc,
 * ie←insc, email_site←email, cidade+estado por nome+uf, tipo_fornecedor='Outros'.
 * Filtro length(empresa)&gt;=1.
 *
 * <p>Telefones (padrão HOST-HOTLINE): gravados nos campos próprios via limparTelefone —
 * fone←telefone, fax←fax; e o bloco 'CONTATO:/TELEFONE:/FAX:' é preservado em obs
 * (histórico; contato não tem campo próprio no destino).
 *
 * <p>No worker NÃO alteramos o schema (o SCRIPT adiciona/remove a coluna auxiliar
 * {@code codigo} em lc_sistemas.fornecedor). Em vez disso, guardamos o mapa
 * ctx.setMapaFornecedor: tabfor.controle (String) → fornecedor.id, consumido pelo
 * ProdutoStep (via tabest1.lkfornec) e pelo PagarStep (via tabcp1.lkfornec).
 */
public class SicnetFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        SicnetCidadeResolver cidades = SicnetCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(controle AS VARCHAR(30)) AS controle, empresa, contato, telefone, fax, " +
                "endereco, bairro, cep, cgc, insc, email, cidade, estado " +
                "FROM dbo.tabfor WHERE LEN(LTRIM(RTRIM(ISNULL(empresa,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, obs, endereco, bairro, cep, cnpj_cpf, ie, email_site, " +
                "fone, fax, " +
                "id_cidade, id_estado, id_empresa, tipo_fornecedor) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,1,'Outros')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String controle = s(rs.getString("controle"));
                String empresa  = s(rs.getString("empresa"));
                if (empresa.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String contato  = s(rs.getString("contato"));
                String telefone = s(rs.getString("telefone"));
                String fax      = s(rs.getString("fax"));
                String endereco = s(rs.getString("endereco"));
                String bairro   = s(rs.getString("bairro"));
                String cep      = s(rs.getString("cep"));
                String cgc      = s(rs.getString("cgc"));
                String insc     = s(rs.getString("insc"));
                String email    = s(rs.getString("email"));
                String cidade   = s(rs.getString("cidade"));
                String estado   = s(rs.getString("estado"));

                int[] ce = cidades.resolve(cidade, estado);
                // SCRIPT: obs = concat("CONCATO: ", contato, "\nTELEFONE: ", telefone, "\nFAX: ", fax, "\nMIGRACAO")
                String obs = "CONTATO: " + contato + "\nTELEFONE: " + telefone + "\nFAX: " + fax + "\nMIGRACAO SICNET";

                try {
                    pst.setString(1, fit(empresa, 80));            // nome
                    pst.setString(2, fit(empresa, 80));            // razao_social
                    pst.setString(3, obs);                         // obs (longtext)
                    pst.setString(4, fit(endereco.toUpperCase(), 80));
                    pst.setString(5, fit(bairro, 45));
                    pst.setString(6, fit(cep, 20));
                    pst.setString(7, fit(cgc, 19));                // cnpj_cpf
                    pst.setString(8, fit(insc, 20));               // ie
                    pst.setString(9, fit(email, 80));              // email_site
                    pst.setString(10, limparTelefone(telefone, 14)); // fone varchar(14)
                    pst.setString(11, limparTelefone(fax, 14));      // fax varchar(14)
                    pst.setInt(12, ce[0]);
                    pst.setInt(13, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !controle.isEmpty()) mapa.put(controle, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicnetFornecedorStep] controle=" + controle + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor controle=" + controle + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tabfor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaFornecedor(intKeys(mapa));      // compat: mapaFornecedor (int) — não usado (controle é String)
        ctx.put("mapaFornecedorSicnet", mapa);      // controle(String) → id (Produto + Pagar)
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Converte chaves numéricas quando possível (mantém compat com getMapaFornecedor). */
    private static Map<Integer, Integer> intKeys(Map<String, Integer> src) {
        Map<Integer, Integer> m = new HashMap<>();
        for (Map.Entry<String, Integer> e : src.entrySet()) {
            try { m.put(Integer.parseInt(e.getKey().trim()), e.getValue()); } catch (NumberFormatException ignored) {}
        }
        return m;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback SicnetFornecedorStep");
    }
}
