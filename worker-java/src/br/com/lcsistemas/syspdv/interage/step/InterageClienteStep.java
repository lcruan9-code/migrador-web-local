package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * INTERAGE (Firebird TABCLI) → lc_sistemas.cliente
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 169-184): numero_cartao=codcli; nome=nomcli;
 * razao_social = upper(nomcli) só se documento (cgc) tiver mais de 14 dígitos (indício de
 * pessoa jurídica sem CPF/CNPJ formatado corretamente — regra literal do .txt), senão vazio;
 * apelido_adi = substring(fancli,1,20); cpf_cnpj = cgc (null se '0'); ie = inscest só se
 * fisjur='J'; rg = inscest só se fisjur='F' (campo compartilhado na origem); demais campos
 * 1:1. Cidade/estado via nome+uf (InterageCidadeResolver, já que TABCLI não guarda
 * id_cidade/id_estado prontos — essas colunas só existiam depois do ALTER+UPDATE feito em
 * MySQL no .txt original, linhas 24-37).
 *
 * <p>Telefones (regra obrigatória do projeto, mesmo o .txt só jogando tudo em obs): telefone
 * ← FONE1, tel_comercial ← FONE2, fax ← FAX, via {@code limparTelefone}; o bloco
 * FONE-1/FONE-2/FAX/CONTATO do .txt permanece na obs (histórico).
 *
 * <p>Monta {@code ctx.mapaCliente} (codcli(int) → cliente.id), consumido pelo
 * {@link InterageReceberStep} (titulor.codcli).
 */
public class InterageClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        InterageCidadeResolver cidades = InterageCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLI, NOMCLI, CGC, FISJUR, FANCLI, DTCADASTRO, DTNASC, ENDCLI, BAICLI, " +
                "CEP, FONE1, FONE2, FAX, CONTATO, EMAIL, INSCEST, PONTOREF, NMPAI, NMMAE, " +
                "NMFIADOR, RGFIADOR, CPFFIADOR, ENDFIADOR, VLMTCLI, NRENDCLI, CIDADE, UF " +
                "FROM TABCLI WHERE CHAR_LENGTH(TRIM(NOMCLI)) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, apelido_adi, data_cadastro, nascimento_adi, " +
                "endereco, bairro, cep, obs, email_adi, cpf_cnpj, ie, rg, referencia, pai_adi, " +
                "mae_adi, avalista_nome, avalista_rg, avalista_cpf, avalista_endereco, " +
                "limite_credito, numero, telefone, tel_comercial, fax, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa, tipo) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codcli   = rs.getInt("CODCLI");
                String nome     = s(rs.getString("NOMCLI"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String cgc      = s(rs.getString("CGC"));
                String fisjur   = s(rs.getString("FISJUR"));
                String fancli   = s(rs.getString("FANCLI"));
                Date   dtCad    = safeGetDate(rs, "DTCADASTRO");
                Date   dtNasc   = safeGetDate(rs, "DTNASC");
                String endereco = s(rs.getString("ENDCLI"));
                String bairro   = s(rs.getString("BAICLI"));
                String cep      = s(rs.getString("CEP"));
                String fone1    = s(rs.getString("FONE1"));
                String fone2    = s(rs.getString("FONE2"));
                String fax      = s(rs.getString("FAX"));
                String contato  = s(rs.getString("CONTATO"));
                String email    = s(rs.getString("EMAIL"));
                String inscest  = s(rs.getString("INSCEST"));
                String pontoref = s(rs.getString("PONTOREF"));
                String nmpai    = s(rs.getString("NMPAI"));
                String nmmae    = s(rs.getString("NMMAE"));
                String nmfiador = s(rs.getString("NMFIADOR"));
                String rgfiador = s(rs.getString("RGFIADOR"));
                String cpffiador= s(rs.getString("CPFFIADOR"));
                String endfiador= s(rs.getString("ENDFIADOR"));
                double vlmtcli  = numBR(rs, "VLMTCLI");
                String nrendcli = s(rs.getString("NRENDCLI"));
                String cidadeNome = s(rs.getString("CIDADE"));
                String uf         = s(rs.getString("UF"));

                String razaoSocial = cgc.length() <= 14 ? "" : nome.toUpperCase();
                String cpfCnpj = "0".equals(cgc) ? null : cgc;
                String ie = "J".equalsIgnoreCase(fisjur) ? inscest : "";
                String rg = "F".equalsIgnoreCase(fisjur) ? inscest : "";
                String obs = "FONE-1 :" + fone1 + "\nFONE-2 :" + fone2 + "\nFAX :" + fax
                    + "\nCONTATO :" + contato + "\nMIGRACAO INTERAGE";
                String tipo = fisjur.isEmpty() ? "F" : fisjur;

                int[] ce = cidades.resolve(cidadeNome, uf);

                try {
                    int i = 1;
                    pst.setString(i++, fit(String.valueOf(codcli), 20));  // numero_cartao
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razaoSocial, 80));
                    pst.setString(i++, fit(fancli, 20));                  // apelido_adi
                    if (dtCad != null) pst.setDate(i++, dtCad); else pst.setNull(i++, Types.DATE);
                    if (dtNasc != null) pst.setDate(i++, dtNasc); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(endereco, 80));
                    pst.setString(i++, fit(bairro, 45));
                    pst.setString(i++, fit(cep, 15));
                    pst.setString(i++, fit(obs, 100));
                    pst.setString(i++, fit(email, 100));
                    if (cpfCnpj != null) pst.setString(i++, fit(cpfCnpj, 19)); else pst.setNull(i++, Types.VARCHAR);
                    pst.setString(i++, fit(ie, 20));
                    pst.setString(i++, fit(rg, 17));
                    pst.setString(i++, fit(pontoref, 80));                // referencia
                    pst.setString(i++, fit(nmpai, 100));
                    pst.setString(i++, fit(nmmae, 100));
                    pst.setString(i++, fit(nmfiador, 150));               // avalista_nome
                    pst.setString(i++, fit(rgfiador, 20));                // avalista_rg
                    pst.setString(i++, fit(cpffiador, 15));               // avalista_cpf
                    pst.setString(i++, fit(endfiador, 150));              // avalista_endereco
                    pst.setDouble(i++, vlmtcli);                          // limite_credito
                    pst.setString(i++, fit(nrendcli, 10));                // numero
                    pst.setString(i++, limparTelefone(fone1, 14));        // telefone
                    pst.setString(i++, limparTelefone(fone2, 25));        // tel_comercial
                    pst.setString(i++, limparTelefone(fax, 14));          // fax
                    pst.setInt(i++, ce[0]);   // id_cidade
                    pst.setInt(i++, ce[0]);   // id_cidade2
                    pst.setInt(i++, ce[1]);   // id_estado
                    pst.setInt(i++, ce[1]);   // id_estado2
                    pst.setString(i, fit(tipo, 1));
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codcli, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageClienteStep] codcli=" + codcli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codcli=" + codcli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABCLI: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCliente(mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback InterageClienteStep");
    }
}
