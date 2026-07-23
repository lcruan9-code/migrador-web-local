package br.com.lcsistemas.syspdv.better.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;

/**
 * BETTER DESKTOP (SQL Server dbo.pessoasbd, tipopessoa=fornecedor) → lc_sistemas.fornecedor
 *
 * <p>SCRIPT.txt (linhas 170-181): nome, razao_social←nome, email_site←email,
 * cnpj_cpf←cpfcnpj, numero, endereco←rua, bairro, cep, fone←celular, fax←fixo,
 * ie←IF(ieidentidade='ISENTO','',ieidentidade), obs←'TELEFONE:/CELULAR:/FAX:',
 * id_cidade/id_estado por nome+UF. Filtro length(nome)&gt;=1.
 *
 * <p><b>Endereço:</b> a origem não traz cidade/UF na pessoa — vem por FK
 * (codigorua → ruasbd → bairrosbd → cidadesbd → ufsbd). O JOIN é feito aqui na origem
 * e o {@link BetterCidadeResolver} resolve id_cidade/id_estado por nome+UF (fallback = tela).
 *
 * <p><b>tipopessoa='Todos':</b> neste banco existem pessoas marcadas como "Todos"
 * (cliente E fornecedor). Como "Todos" significa AMBOS, elas entram também aqui
 * (IN ('fornecedor','todos')) — do contrário seriam perdidas (o SCRIPT literal só
 * pega 'fornecedor'). Telefones nos campos próprios (fone/fax) via limparTelefone.
 */
public class BetterFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        BetterCidadeResolver cidades = BetterCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT p.nome, p.cpfcnpj, p.email, p.celular, p.fixo, p.numero, p.ieidentidade, " +
                "r.nomes AS rua, r.cep AS cep, b.nome AS bairro, c.nome AS cidade, u.sigla AS uf " +
                "FROM dbo.pessoasbd p " +
                "LEFT JOIN dbo.ruasbd r    ON r.idruas    = p.codigorua " +
                "LEFT JOIN dbo.bairrosbd b ON b.idbirros  = r.bairrosbdidbirros " +
                "LEFT JOIN dbo.cidadesbd c ON c.idcidades = b.cidadesidcidades " +
                "LEFT JOIN dbo.ufsbd u     ON u.idufs     = c.ufsidufs " +
                "WHERE p.tipopessoa IN ('fornecedor','todos') " +
                "AND LEN(LTRIM(RTRIM(ISNULL(p.nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, email_site, cnpj_cpf, numero, endereco, bairro, cep, " +
                "fone, fax, ie, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String nome    = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String cpfcnpj = s(rs.getString("cpfcnpj"));
                String email   = s(rs.getString("email"));
                String celular = s(rs.getString("celular"));
                String fixo    = s(rs.getString("fixo"));
                String numero  = s(rs.getString("numero"));
                String ie      = s(rs.getString("ieidentidade"));
                String rua     = s(rs.getString("rua"));
                String cep     = s(rs.getString("cep"));
                String bairro  = s(rs.getString("bairro"));
                String cidade  = s(rs.getString("cidade"));
                String uf      = s(rs.getString("uf"));

                if ("ISENTO".equalsIgnoreCase(ie)) ie = "";
                String obs = "TELEFONE: " + fixo + "\nCELULAR: " + celular + "\nFAX: ";
                int[] ce = cidades.resolve(cidade, uf);

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(nome, 80));               // razao_social ← nome
                    pst.setString(3, fit(email, 80));              // email_site
                    pst.setString(4, fit(cpfcnpj, 19));            // cnpj_cpf
                    pst.setString(5, fit(numero, 10));
                    pst.setString(6, fit(rua, 80));                // endereco ← rua
                    pst.setString(7, fit(bairro, 45));
                    pst.setString(8, fit(cep, 20));
                    pst.setString(9, limparTelefone(celular, 14)); // fone ← celular
                    pst.setString(10, limparTelefone(fixo, 14));   // fax ← fixo
                    pst.setString(11, fit(ie, 20));
                    pst.setString(12, obs);                        // obs (longtext)
                    pst.setInt(13, ce[0]);
                    pst.setInt(14, ce[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[BetterFornecedorStep] nome=" + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor nome=" + nome + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pessoasbd (fornecedor): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback BetterFornecedorStep");
    }
}
