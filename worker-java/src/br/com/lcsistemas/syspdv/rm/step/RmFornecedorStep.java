package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RM SISTEMAS (SQL Server dbo.tab_fornecedor) → lc_sistemas.fornecedor
 *
 * <p>SCRIPT RM: source onde empresafor IS NOT NULL. cgcfor limpo (remove '/','.','-').
 * nome=upper(empresafor); razao_social=IF(len(cgc)=14, upper(empresafor), '');
 * endereco=upper(enderecofor); bairro=upper(bairrofor); cep=cepfor;
 * obs='CONTATO/TEL/FAX/MIGRACAO RM SISTEMAS'; cnpj_cpf=cgcfor; ie=inscestadfor;
 * email_site=emailfor; numero=numerofor; id_empresa=1; id_cidade/id_estado por IBGE
 * ({@link RmCidadeResolver} sobre codmunicipiofor).
 *
 * <p><b>Telefones nos campos próprios</b> (regra LC): fone←telefonefor, fax←faxfor
 * (limparTelefone), além do bloco em obs. Monta dois mapas:
 * ctx["mapaFornecedorRmNome"] upper(empresafor)→id (Produto) e
 * ctx["mapaFornecedorRmControle"] controlefor→id (Pagar).
 */
public class RmFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        RmCidadeResolver cidades = RmCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapaNome     = new HashMap<>();
        Map<String, Integer> mapaControle = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(controlefor AS VARCHAR(30)) AS controlefor, empresafor, " +
                "CAST(cgcfor AS VARCHAR(30)) AS cgcfor, enderecofor, bairrofor, cepfor, " +
                "contatofor, telefonefor, faxfor, inscestadfor, emailfor, numerofor, codmunicipiofor " +
                "FROM dbo.tab_fornecedor WHERE empresafor IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, endereco, bairro, cep, cnpj_cpf, ie, email_site, numero, " +
                "fone, fax, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String controle = s(rs.getString("controlefor"));
                String empresa  = s(rs.getString("empresafor"));
                if (empresa.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String cgcRaw   = s(rs.getString("cgcfor"));
                String endereco = s(rs.getString("enderecofor"));
                String bairro   = s(rs.getString("bairrofor"));
                String cep      = s(rs.getString("cepfor"));
                String contato  = s(rs.getString("contatofor"));
                String telefone = s(rs.getString("telefonefor"));
                String fax      = s(rs.getString("faxfor"));
                String ie       = s(rs.getString("inscestadfor"));
                String email    = s(rs.getString("emailfor"));
                String numero   = s(rs.getString("numerofor"));
                Integer codMun  = getIntObj(rs, "codmunicipiofor");

                String cgc   = cgcRaw.replace("/", "").replace(".", "").replace("-", "").trim();
                String nome  = empresa.toUpperCase();
                String razao = cgc.length() == 14 ? nome : "";
                String obs = "CONTATO:  " + contato + "\nTEL:  " + telefone + "\nFAX:  " + fax
                           + "\n\nMIGRACAO RM SISTEMAS:  " + agora;
                int[] ce = cidades.resolve(codMun);

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(razao, 80));
                    pst.setString(3, fit(endereco.toUpperCase(), 80));
                    pst.setString(4, fit(bairro.toUpperCase(), 45));
                    pst.setString(5, fit(cep, 20));
                    pst.setString(6, fit(cgc, 19));
                    pst.setString(7, fit(ie, 20));
                    pst.setString(8, fit(email, 80));
                    pst.setString(9, fit(numero, 10));
                    pst.setString(10, limparTelefone(telefone, 14));
                    pst.setString(11, limparTelefone(fax, 14));
                    pst.setString(12, obs);
                    pst.setInt(13, ce[0]);
                    pst.setInt(14, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        int id = gk.getInt(1);
                        mapaNome.put(nome, id);
                        if (!controle.isEmpty()) mapaControle.put(controle, id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[RmFornecedorStep] controle=" + controle + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor controle=" + controle + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tab_fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorRmNome", mapaNome);
        ctx.put("mapaFornecedorRmControle", mapaControle);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback RmFornecedorStep");
    }
}
