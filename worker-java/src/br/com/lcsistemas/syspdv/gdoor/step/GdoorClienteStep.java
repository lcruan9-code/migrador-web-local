package br.com.lcsistemas.syspdv.gdoor.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GDoor (Firebird CLIENTE) → lc_sistemas.cliente
 * Salva mapaCliente: CODIGO_GDOOR → id_cliente para ReceberStep.
 */
public class GdoorClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        Map<Integer, Integer> mapaCliente = new HashMap<>();

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT CODIGO, SITUACAO, NOME, FANTASIA, CNPJ_CNPF, IE_RG, IM, " +
                "ENDERECO, NUMERO, COMPLEMENTO, BAIRRO, CEP, " +
                "TELEFONE, CELULAR, FAX, CIDADE, UF, EMAIL, LIMITE_CREDITO, CONTATO " +
                "FROM CLIENTE WHERE CHAR_LENGTH(TRIM(NOME)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, ativo, id_clientecanal, nome, razao_social, apelido_adi, " +
                "cpf_cnpj, ie, rg, endereco, numero, referencia, bairro, cep, " +
                "telefone, tel_comercial, obs, email_adi, limite_credito, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_empresa) " +
                "VALUES (?,?,0,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codigo    = rs.getInt(1);
                String situacao  = rs.getString(2);
                String nome      = rs.getString(3);
                if (nome == null || nome.trim().isEmpty()) continue;
                String fantasia  = rs.getString(4);
                String cnpj      = rs.getString(5);
                String ie        = rs.getString(6);
                String im        = rs.getString(7);
                String endereco  = rs.getString(8);
                String numero    = rs.getString(9);
                String compl     = rs.getString(10);
                String bairro    = rs.getString(11);
                String cep       = rs.getString(12);
                String tel       = rs.getString(13);
                String cel       = rs.getString(14);
                String fax       = rs.getString(15);
                String cidade    = rs.getString(16);
                String uf        = rs.getString(17);
                String email     = rs.getString(18);
                double limite    = rs.getDouble(19);
                String contato   = rs.getString(20);

                int ativo = ("Ativo".equalsIgnoreCase(situacao) || "ATIVO".equalsIgnoreCase(situacao)) ? 1 : 0;

                int idCidade = cidadeDef, idEstado = estadoDef;
                if (cidade != null && uf != null && !cidade.trim().isEmpty()) {
                    int[] cid = buscarCidadePorNomeUf(my, cidade.trim(), uf.trim());
                    if (cid != null) { idCidade = cid[0]; idEstado = cid[1]; }
                }

                String obs = "FONE: " + s(tel) + "\nCELULAR: " + s(cel) + "\nFAX: " + s(fax);
                String apelido = (contato != null && contato.trim().length() > 20)
                               ? contato.trim().substring(0, 20) : s(contato);

                try {
                    // Truncamento defensivo conforme schema lc_sistemas.cliente:
                    //   numero_cartao varchar(20) | nome/razao_social/endereco/referencia varchar(80)
                    //   cpf_cnpj varchar(19) | ie/im varchar(20) | rg varchar(17)
                    //   numero varchar(10) | bairro varchar(45) | cep varchar(15)
                    //   telefone/tel_comercial/fax varchar(14) | obs varchar(100)
                    //   apelido_adi varchar(20) | email_adi varchar(100)
                    String sCnpj   = fit(cnpj, 19);
                    boolean ehPJ   = sCnpj.length() >= 14;          // 14 dígitos sem máscara ou 18 com máscara
                    pst.setString(1,  fit(String.valueOf(codigo), 20));
                    pst.setInt   (2,  ativo);
                    pst.setString(3,  fit(nome, 80));
                    pst.setString(4,  ehPJ ? fit(nome, 80) : "");
                    pst.setString(5,  fit(apelido, 20));
                    pst.setString(6,  sCnpj);
                    pst.setString(7,  ehPJ ? fit(ie, 20) : "");     // ie só faz sentido se PJ
                    pst.setString(8,  ehPJ ? fit(ie, 20) : fit(im, 20));
                    pst.setString(9,  fit(endereco, 80).toUpperCase());
                    pst.setString(10, fit(numero, 10));
                    pst.setString(11, fit(compl, 80).toUpperCase());
                    pst.setString(12, fit(s(bairro).isEmpty() ? "CENTRO" : bairro, 45).toUpperCase());
                    pst.setString(13, fit(cep, 15));
                    pst.setString(14, limparTelefone(tel, 14));
                    pst.setString(15, limparTelefone(cel, 14));
                    pst.setString(16, fit(obs, 100));
                    pst.setString(17, fit(email, 100));
                    pst.setDouble(18, limite);
                    pst.setInt   (19, idCidade);
                    pst.setInt   (20, idCidade);
                    pst.setInt   (21, idEstado);
                    pst.setInt   (22, idEstado);
                    pst.setInt   (23, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaCliente.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GdoorClienteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " nome='" + s(nome) + "' → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTE: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaCliente(mapaCliente);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private int[] buscarCidadePorNomeUf(Connection my, String cidade, String uf) {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, e.id FROM lc_sistemas.cidades c " +
                "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf " +
                "WHERE c.nome = '" + cidade.replace("'","''") + "' " +
                "AND e.uf = '" + uf.replace("'","''") + "' LIMIT 1");
            if (rs.next()) return new int[]{rs.getInt(1), rs.getInt(2)};
        } catch (SQLException ignored) {}
        finally { close(rs); close(st); }
        return null;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback GdoorClienteStep");
    }
}
