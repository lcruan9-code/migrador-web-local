package br.com.lcsistemas.syspdv.cmm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * CMM SISTEMAS (SQL Server dbo.Clientes WHERE CadFor=1) → lc_sistemas.fornecedor
 *
 * <p>O fornecedor mora na MESMA tabela Clientes, marcado por {@code CadFor=1} (padrão comum
 * de sistemas de PDV pequenos). SCRIPT: razao_social=IF(len(CNPJ)=18,Nome,'') — 18 caracteres é
 * o CNPJ formatado (XX.XXX.XXX/XXXX-XX); cnpj_cpf=CNPJ (direto, sem IF(null) como no cliente);
 * fone←Telefone, fax←Celular (nomeação do SCRIPT — celular vira fax no cadastro de fornecedor);
 * id_empresa=1. id_cidade/id_estado por IBGE (CodMun) via {@link CmmCidadeResolver}.
 *
 * <p>Telefones nos campos próprios via {@code limparTelefone} (regra da casa). Monta
 * ctx["mapaFornecedorCmm"]: CodCli → fornecedor.id (consumido pelo PagarStep via CodFor).
 */
public class CmmFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        CmmCidadeResolver cidades = CmmCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CodCli, Nome, CNPJ, Endereco, Bairro, Telefone, Celular, IE, Email, " +
                "Numero, Ativo, CodMun " +
                "FROM dbo.Clientes WHERE CadFor = 1 AND LEN(LTRIM(RTRIM(ISNULL(Nome,'')))) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, endereco, bairro, fone, fax, obs, cep, ie, cnpj_cpf, " +
                "email_site, numero, ativo, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,'',?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String codCli = s(rs.getString("CodCli"));
                String nome = s(rs.getString("Nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String cnpj = s(rs.getString("CNPJ"));
                String endereco = s(rs.getString("Endereco"));
                String bairro = s(rs.getString("Bairro"));
                String telefone = s(rs.getString("Telefone"));
                String celular = s(rs.getString("Celular"));
                String ie = s(rs.getString("IE"));
                String email = s(rs.getString("Email"));
                String numero = s(rs.getString("Numero"));
                boolean ativo = rs.getBoolean("Ativo");
                Integer codMun = getIntObj(rs, "CodMun");

                String razaoSocial = cnpj.length() == 18 ? nome : "";
                String obs = "FONE:  " + telefone + "\nCEL:  " + celular
                           + "\n\nMIGRACAO CMM SISTEMAS:  " + agora;
                int[] ce = cidades.resolve(codMun);

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razaoSocial, 80));
                    pst.setString(i++, fit(endereco, 80));
                    pst.setString(i++, fit(bairro, 45));
                    pst.setString(i++, limparTelefone(telefone, 14));
                    pst.setString(i++, limparTelefone(celular, 14));
                    pst.setString(i++, obs);
                    pst.setString(i++, fit(ie, 20));
                    pst.setString(i++, fit(cnpj, 19));
                    pst.setString(i++, fit(email, 80));
                    pst.setString(i++, fit(numero, 10));
                    pst.setString(i++, ativo ? "1" : "0");
                    pst.setInt(i++, ce[0]);
                    pst.setInt(i++, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codCli.isEmpty()) mapa.put(codCli, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CmmFornecedorStep] CodCli=" + codCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor CodCli=" + codCli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Clientes (CadFor=1): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorCmm", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback CmmFornecedorStep");
    }
}
