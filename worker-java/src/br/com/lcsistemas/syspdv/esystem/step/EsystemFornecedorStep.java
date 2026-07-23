package br.com.lcsistemas.syspdv.esystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ESYSTEM (SQL Server dbo.fornecedor) → lc_sistemas.fornecedor
 *
 * <p>SCRIPT.txt (linhas 2-31): razao_social←IF(len(cgc)=14,nome,''), nome←IF(fantasia='',nome,fantasia),
 * endereco, bairro, cep, cnpj_cpf←cgc limpo (só dígitos; '0'→''), ie, email_site←email,
 * obs←'CONTATO:/FONE:/FAX:/MIGRACAO AM GERENCIADOR', id_cidade/id_estado por IBGE
 * ({@link EsystemCidadeResolver}). Filtro length(nome)&gt;=1.
 *
 * <p><b>Telefones nos campos próprios</b> (regra LC): fone←fone, fax←fax (limparTelefone),
 * além do bloco em obs. Monta ctx["mapaFornecedorEsystem"]: cdfor (String) → fornecedor.id
 * (consumido pelo ProdutoStep via produto.cdfab).
 */
public class EsystemFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        EsystemCidadeResolver cidades = EsystemCidadeResolver.carregar(
            ms, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(cdfor AS VARCHAR(30)) AS cdfor, nome, fantasia, endereco, bairro, cep, " +
                "CAST(cgc AS VARCHAR(30)) AS cgc, ie, contato, fone, fax, email, cdcidade " +
                "FROM dbo.fornecedor WHERE LEN(LTRIM(RTRIM(ISNULL(nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "razao_social, nome, endereco, bairro, cep, cnpj_cpf, ie, email_site, " +
                "fone, fax, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cdfor  = s(rs.getString("cdfor"));
                String nomeR  = s(rs.getString("nome"));
                if (nomeR.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fant   = s(rs.getString("fantasia"));
                String endereco = s(rs.getString("endereco"));
                String bairro = s(rs.getString("bairro"));
                String cep    = s(rs.getString("cep"));
                String cgcRaw = s(rs.getString("cgc"));
                String ie     = s(rs.getString("ie"));
                String contato = s(rs.getString("contato"));
                String fone   = s(rs.getString("fone"));
                String fax    = s(rs.getString("fax"));
                String email  = s(rs.getString("email"));
                Integer cdcid = getIntObj(rs, "cdcidade");

                String cgc = cgcRaw.replaceAll("[^0-9]", "");
                if ("0".equals(cgc)) cgc = "";
                String nome  = fant.isEmpty() ? nomeR : fant;
                String razao = cgc.length() == 14 ? nomeR : "";
                String obs = "CONTATO: " + contato + "\nFONE: " + fone + "\nFAX: " + fax + "\n\nMIGRACAO AM GERENCIADOR";
                int[] ce = cidades.resolve(cdcid);

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(endereco, 80));
                    pst.setString(4, fit(bairro, 45));
                    pst.setString(5, fit(cep, 20));
                    pst.setString(6, fit(cgc, 19));
                    pst.setString(7, fit(ie, 20));
                    pst.setString(8, fit(email, 80));
                    pst.setString(9, limparTelefone(fone, 14));
                    pst.setString(10, limparTelefone(fax, 14));
                    pst.setString(11, obs);
                    pst.setInt(12, ce[0]);
                    pst.setInt(13, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !cdfor.isEmpty()) mapa.put(cdfor, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EsystemFornecedorStep] cdfor=" + cdfor + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cdfor=" + cdfor + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorEsystem", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback EsystemFornecedorStep");
    }
}
