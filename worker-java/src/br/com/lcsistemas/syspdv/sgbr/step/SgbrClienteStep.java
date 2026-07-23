package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TCLIENTE) → lc_sistemas.cliente
 * Salva mapaClienteSgbr: controle → id
 *
 * Campos Firebird: controle, cliente, fantasia, tipocliente, cpf, cnpj, rg, ie, im,
 *   ENDERECO, complemento, bairro, cep, numero, cidade, uf,
 *   telefone, celular, email, datanascimento, pai, mae, limitecredito
 */
public class SgbrClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<String, Integer> mapaCliente = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT controle, cliente, fantasia, tipocliente, cpf, cnpj, rg, ie, im, " +
                "ENDERECO, complemento, bairro, cep, numero, cidade, uf, " +
                "telefone, celular, email, datanascimento, limitecredito " +
                "FROM TCLIENTE WHERE CHAR_LENGTH(TRIM(cliente)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, ativo, id_clientecanal, nome, razao_social, apelido_adi, " +
                "cpf_cnpj, ie, rg, endereco, numero, referencia, bairro, cep, " +
                "telefone, tel_comercial, obs, email_adi, limite_credito, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_empresa) " +
                "VALUES (?,1,0,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String controle  = s(rs.getString(1));
                String cliente   = rs.getString(2);
                if (cliente == null || cliente.trim().isEmpty()) continue;
                cliente = cliente.trim();

                String fantasia  = s(rs.getString(3));
                String tipo      = s(rs.getString(4));
                String cpf       = s(rs.getString(5));
                String cnpj      = s(rs.getString(6));
                String rg        = s(rs.getString(7));
                String ie        = s(rs.getString(8));
                String im        = s(rs.getString(9));
                String endereco  = s(rs.getString(10));
                String compl     = s(rs.getString(11));
                String bairro    = s(rs.getString(12));
                String cep       = s(rs.getString(13));
                String numero    = s(rs.getString(14));
                String cidade    = s(rs.getString(15));
                String uf        = s(rs.getString(16));
                String tel       = s(rs.getString(17));
                String cel       = s(rs.getString(18));
                String email     = s(rs.getString(19));
                // datanascimento col 20 — lido mas não usado (sem campo destino)
                double limite    = 0;
                try { limite = rs.getDouble(21); } catch (Exception ignored) {}

                // Determina CNPJ/CPF: pessoa jurídica tem CNPJ ou tipo='J'
                boolean pj = "J".equalsIgnoreCase(tipo) || cnpj.length() >= 18;
                String cnpjCpf  = pj ? cnpj : cpf;
                String ieFinal  = pj ? ie : "";
                String rgFinal  = pj ? im : rg;
                String razao    = pj ? cliente : "";
                String apelidoFin = fantasia.isEmpty() ? "" :
                                    (fantasia.length() > 20 ? fantasia.substring(0, 20) : fantasia);

                // Resolve cidade/estado
                int idCidade = cidadeDef, idEstado = estadoDef;
                if (!cidade.isEmpty() && !uf.isEmpty()) {
                    int[] cid = buscarCidadePorNomeUf(my, cidade, uf, cidadeDef, estadoDef);
                    if (cid != null) { idCidade = cid[0]; idEstado = cid[1]; }
                }

                String obs = "TELEFONE: " + tel + "\nCELULAR: " + cel + "\nMIGRACAO SGBR";
                String bairroFin = bairro.isEmpty() ? "CENTRO" : bairro.toUpperCase();
                String nrCartao  = controle.isEmpty() ? String.valueOf(ins + 100000) : controle;

                try {
                    pst.setString(1, nrCartao);
                    pst.setString(2, cliente.toUpperCase());
                    pst.setString(3, razao);
                    pst.setString(4, apelidoFin);
                    pst.setString(5, cnpjCpf);
                    pst.setString(6, ieFinal);
                    pst.setString(7, rgFinal);
                    pst.setString(8, endereco.toUpperCase());
                    pst.setString(9, numero);
                    pst.setString(10, compl.toUpperCase());
                    pst.setString(11, bairroFin);
                    pst.setString(12, cep);
                    // telefone/tel_comercial: varchar(14) no destino → limpeza completa
                    pst.setString(13, limparTelefone(tel, 14));
                    pst.setString(14, limparTelefone(cel, 14));
                    pst.setString(15, obs);
                    pst.setString(16, email);
                    pst.setDouble(17, limite);
                    pst.setInt(18, idCidade);
                    pst.setInt(19, idCidade);
                    pst.setInt(20, idEstado);
                    pst.setInt(21, idEstado);
                    pst.setInt(22, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !controle.isEmpty())
                        mapaCliente.put(controle, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgbrClienteStep] " + controle + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TCLIENTE: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.put("mapaClienteSgbr", mapaCliente);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private int[] buscarCidadePorNomeUf(Connection my, String cidade, String uf,
                                         int cidadeDef, int estadoDef) {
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback SgbrClienteStep");
    }
}
