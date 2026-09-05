package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * PROSYSTEM (MySQL prosystem.cliente) → lc_sistemas.cliente
 *
 * <p>1 - SCRIPT.txt (linhas 360-378): numero_cartao=codigo; nome = nome_fantasia (senão
 * nome); razao_social = trim(nome); cpf_cnpj = cpf (senão cnpj); ie = inscricao só se PJ
 * (cnpj preenchido); rg = identidade; orgao = orgao_emissor; nascimento_adi = nascimento
 * (só se &gt;0); conjuje = conjuge; data_cadastro = date(cadastro); email_adi = e_mail;
 * cidade/estado via nome+uf (ProsystemCidadeResolver). Filtro nome não vazio.
 *
 * <p>Telefones (padrão do projeto/skill, mesmo o .txt jogando tudo na obs): telefone ←
 * ddd+telefone1, tel_comercial ← celular, fax ← fax, via {@code limparTelefone}; o bloco
 * TEL-1/TEL-2/FAX/CEL do .txt continua na obs (histórico).
 *
 * <p>Monta {@code ctx["mapaClienteProsystem"]}: cliente.codigo(String) → cliente.id,
 * consumido pelo ReceberStep (via {@code total.cliente = cliente.codigo}, religado ao
 * destino por {@code numero_cartao}).
 */
public class ProsystemClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        ProsystemCidadeResolver cidades = ProsystemCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, nome_fantasia, cep, endereco, numero, complemento, bairro, " +
                "ddd, telefone1, telefone2, fax, celular, mae, pai, sexo, cpf, cnpj, identidade, " +
                "orgao_emissor, nascimento, conjuge, cadastro, e_mail, limite_credito, inscricao, " +
                "cidade, uf " +
                "FROM prosystem.cliente");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, cep, endereco, numero, referencia, bairro, " +
                "obs, mae_adi, pai_adi, sexo_adi, cpf_cnpj, rg, orgao, nascimento_adi, conjuje, " +
                "data_cadastro, email_adi, limite_credito, ie, telefone, tel_comercial, fax, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo    = s(rs.getString("codigo"));
                String nome      = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fantasia  = s(rs.getString("nome_fantasia"));
                String cep       = s(rs.getString("cep"));
                String endereco  = s(rs.getString("endereco"));
                String numero    = s(rs.getString("numero"));
                String compl     = s(rs.getString("complemento"));
                String bairro    = s(rs.getString("bairro"));
                String ddd       = s(rs.getString("ddd"));
                String tel1      = s(rs.getString("telefone1"));
                String tel2      = s(rs.getString("telefone2"));
                String fax       = s(rs.getString("fax"));
                String celular   = s(rs.getString("celular"));
                String mae       = s(rs.getString("mae"));
                String pai       = s(rs.getString("pai"));
                String sexo      = s(rs.getString("sexo"));
                String cpf       = s(rs.getString("cpf"));
                String cnpj      = s(rs.getString("cnpj"));
                String identidade= s(rs.getString("identidade"));
                String orgaoEmis = s(rs.getString("orgao_emissor"));
                Date   nascto    = safeGetDate(rs, "nascimento");
                String conjuge   = s(rs.getString("conjuge"));
                Date   cadastro  = safeGetDate(rs, "cadastro");
                String email     = s(rs.getString("e_mail"));
                double limite    = numBR(rs, "limite_credito");
                String inscricao = s(rs.getString("inscricao"));
                String cidadeNome= s(rs.getString("cidade"));
                String uf        = s(rs.getString("uf"));

                String nomeOut       = fantasia.isEmpty() ? nome : fantasia;
                String cpfCnpj       = cpf.isEmpty() ? cnpj : cpf;
                String ie            = cnpj.isEmpty() ? "" : inscricao;
                String obs = "TEL-1: " + ddd + tel1 + "\nTEL-2: " + tel2
                    + "\nFAX: " + fax + "\nCEL: " + celular;

                int[] ce = cidades.resolve(cidadeNome, uf);

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigo, 20));            // numero_cartao
                    pst.setString(i++, fit(nomeOut, 80));
                    pst.setString(i++, fit(nome, 80));               // razao_social
                    pst.setString(i++, fit(cep, 15));
                    pst.setString(i++, fit(endereco, 80));
                    pst.setString(i++, fit(numero, 10));
                    pst.setString(i++, fit(compl, 80));              // referencia
                    pst.setString(i++, fit(bairro, 45));
                    pst.setString(i++, fit(obs, 100));               // obs varchar(100)
                    pst.setString(i++, fit(mae, 100));
                    pst.setString(i++, fit(pai, 100));
                    pst.setString(i++, fit(sexo, 15));
                    pst.setString(i++, fit(cpfCnpj, 19));
                    pst.setString(i++, fit(identidade, 17));
                    pst.setString(i++, fit(orgaoEmis, 20));
                    if (nascto != null) pst.setDate(i++, nascto); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(conjuge, 100));
                    if (cadastro != null) pst.setDate(i++, cadastro); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(email, 100));
                    pst.setDouble(i++, limite);
                    pst.setString(i++, fit(ie, 20));
                    pst.setString(i++, limparTelefone(ddd + tel1, 14));   // telefone
                    pst.setString(i++, limparTelefone(celular, 25));      // tel_comercial
                    pst.setString(i++, limparTelefone(fax, 14));          // fax
                    pst.setInt(i++, ce[0]);   // id_cidade
                    pst.setInt(i++, ce[0]);   // id_cidade2
                    pst.setInt(i++, ce[1]);   // id_estado
                    pst.setInt(i, ce[1]);     // id_estado2
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ProsystemClienteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteProsystem", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ProsystemClienteStep");
    }
}
