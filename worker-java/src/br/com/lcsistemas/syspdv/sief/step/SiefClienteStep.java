package br.com.lcsistemas.syspdv.sief.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SIEF CLIENTES → lc_sistemas.cliente. Espelha o bloco CLIENTE do SCRIPT.txt.
 *
 * <p>Campos CHAR fixo no Firebird → TRIM sempre ({@link #sCol}). Cidade/estado por CIDADE + UF
 * via {@link SiefCidadeResolver} (resolver isolado do próprio pacote SIEF). CNPJ_CPF: usa CNPJ_CPF; tipo derivado pelo tamanho
 * (>11 díg → J, senão F).
 *
 * <p>Colunas do INSERT conferidas em banco_novo.sql: cliente
 * (numero_cartao, nome, razao_social, endereco, numero, bairro, cep, cpf_cnpj, ie, email_adi,
 *  tipo, ativo, telefone, tel_comercial, id_cidade, id_cidade2, id_estado, id_estado2,
 *  id_pais, id_clientecanal, id_empresa).
 *
 * <p>Guarda {@code mapaClienteSief} (CLIENTES.CODIGO → cliente.id) — mantido por padrão
 * (não há receber no SIEF).
 */
public class SiefClienteStep extends SiefStepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 184;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 14;
        SiefCidadeResolver cidades = SiefCidadeResolver.carregar(my, cidDef, estDef);

        Map<Integer, Integer> mapaCli = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CNPJ_CPF, NOMEFANTASIA, NOMERAZAOSOCIAL, LOGRADOURO, INSCRICAOESTADUAL, " +
                "NUMERO, BAIRRO, CIDADE, UF, CEP, FONE1, FONE2, FONE3, EMAIL FROM CLIENTES");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, numero, bairro, cep, " +
                "cpf_cnpj, ie, email_adi, tipo, ativo, telefone, tel_comercial, fax, id_cidade, id_cidade2, " +
                "id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?, ?, ?, ?, ?, 34, 0, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int codigo = rs.getInt("CODIGO");
                String fantasia = sCol(rs, "NOMEFANTASIA");
                String razao    = sCol(rs, "NOMERAZAOSOCIAL");
                String nome     = !fantasia.isEmpty() ? fantasia : razao;
                if (nome.isEmpty()) { ign++; continue; }

                String cpfCnpj = digits(sCol(rs, "CNPJ_CPF"));
                String tipo = cpfCnpj.length() > 11 ? "J" : "F";

                int[] ce = cidades.resolve(sCol(rs, "CIDADE"), sCol(rs, "UF"));
                int idCid = ce[0], idEst = ce[1];

                try {
                    pst.setString(1, fit(String.valueOf(codigo), 20));    // numero_cartao
                    pst.setString(2, fit(nome, 80));                      // nome
                    pst.setString(3, "J".equals(tipo) ? fit(razao, 80) : ""); // razao_social
                    pst.setString(4, fit(sCol(rs, "LOGRADOURO"), 80));    // endereco
                    pst.setString(5, fit(sCol(rs, "NUMERO"), 10));        // numero
                    pst.setString(6, fit(sCol(rs, "BAIRRO"), 45));        // bairro
                    pst.setString(7, fit(sCol(rs, "CEP"), 15));           // cep
                    pst.setString(8, fit(cpfCnpj, 19));                   // cpf_cnpj
                    pst.setString(9, fit(sCol(rs, "INSCRICAOESTADUAL"), 20)); // ie
                    pst.setString(10, fit(sCol(rs, "EMAIL"), 100));       // email_adi
                    pst.setString(11, tipo);                              // tipo
                    pst.setString(12, limparTelefone(sCol(rs, "FONE1"), 14)); // telefone
                    pst.setString(13, limparTelefone(sCol(rs, "FONE2"), 25)); // tel_comercial
                    pst.setString(14, limparTelefone(sCol(rs, "FONE3"), 14)); // fax
                    pst.setInt(15, idCid);                                // id_cidade
                    pst.setInt(16, idCid);                                // id_cidade2
                    pst.setInt(17, idEst);                                // id_estado
                    pst.setInt(18, idEst);                                // id_estado2
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0) mapaCli.put(codigo, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "cliente cod=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteSief", mapaCli);
        LOG.info("[SiefClienteStep] mapaClienteSief: " + mapaCli.size() + " clientes");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ClienteStep");
    }
}
