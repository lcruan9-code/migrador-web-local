package br.com.lcsistemas.syspdv.better.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;

/**
 * BETTER DESKTOP (SQL Server dbo.pessoasbd, tipopessoa=cliente) → lc_sistemas.cliente
 *
 * <p>SCRIPT.txt (linhas 183-194): numero_cartao←idpessoas, cpf_cnpj←cpfcnpj, nome,
 * razao_social←nome, email_adi←email, telefone←celular, tel_comercial←fixo, numero,
 * obs←'TELEFONE:/CELULAR:/FAX:', ie←IF(ieidentidade='ISENTO','',ieidentidade),
 * endereco←rua, bairro, cep, id_cidade=id_cidade2, id_estado=id_estado2 (por nome+UF),
 * id_clientecanal=0, id_pais=34. Filtro length(nome)&gt;=1.
 *
 * <p><b>Endereço:</b> resolvido por FK na origem (codigorua → ruasbd → bairrosbd →
 * cidadesbd → ufsbd); {@link BetterCidadeResolver} converte nome+UF em id_cidade/id_estado
 * (fallback = defaults da tela, aplicados também em id_cidade2/id_estado2).
 *
 * <p><b>tipopessoa='Todos':</b> pessoas "Todos" (cliente E fornecedor) entram também
 * aqui (IN ('cliente','todos')) — "Todos" significa AMBOS. Telefones nos campos próprios
 * (telefone/tel_comercial) via limparTelefone; o bloco de telefones fica também em obs (histórico).
 */
public class BetterClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        BetterCidadeResolver cidades = BetterCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(p.idpessoas AS VARCHAR(30)) AS idpessoas, p.nome, p.cpfcnpj, p.email, " +
                "p.celular, p.fixo, p.numero, p.ieidentidade, " +
                "r.nomes AS rua, r.cep AS cep, b.nome AS bairro, c.nome AS cidade, u.sigla AS uf " +
                "FROM dbo.pessoasbd p " +
                "LEFT JOIN dbo.ruasbd r    ON r.idruas    = p.codigorua " +
                "LEFT JOIN dbo.bairrosbd b ON b.idbirros  = r.bairrosbdidbirros " +
                "LEFT JOIN dbo.cidadesbd c ON c.idcidades = b.cidadesidcidades " +
                "LEFT JOIN dbo.ufsbd u     ON u.idufs     = c.ufsidufs " +
                "WHERE p.tipopessoa IN ('cliente','todos') " +
                "AND LEN(LTRIM(RTRIM(ISNULL(p.nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, cpf_cnpj, nome, razao_social, email_adi, telefone, tel_comercial, " +
                "numero, obs, ie, endereco, bairro, cep, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_clientecanal, id_pais, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,?,1)");

            while (rs.next()) {
                String idpessoas = s(rs.getString("idpessoas"));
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
                    pst.setString(1, fit(idpessoas, 20));          // numero_cartao ← idpessoas
                    pst.setString(2, fit(cpfcnpj, 19));            // cpf_cnpj
                    pst.setString(3, fit(nome, 80));
                    pst.setString(4, fit(nome, 80));               // razao_social ← nome
                    pst.setString(5, fit(email, 100));             // email_adi
                    pst.setString(6, limparTelefone(celular, 14)); // telefone ← celular
                    pst.setString(7, limparTelefone(fixo, 25));    // tel_comercial ← fixo
                    pst.setString(8, fit(numero, 10));
                    pst.setString(9, obs);                         // obs (longtext)
                    pst.setString(10, fit(ie, 20));
                    pst.setString(11, fit(rua, 80));               // endereco ← rua
                    pst.setString(12, fit(bairro, 45));
                    pst.setString(13, fit(cep, 15));
                    pst.setInt(14, ce[0]);                         // id_cidade
                    pst.setInt(15, ce[0]);                         // id_cidade2
                    pst.setInt(16, ce[1]);                         // id_estado
                    pst.setInt(17, ce[1]);                         // id_estado2
                    pst.setInt(18, ID_PAIS);                       // id_pais
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[BetterClienteStep] idpessoas=" + idpessoas + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente idpessoas=" + idpessoas + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pessoasbd (cliente): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback BetterClienteStep");
    }
}
