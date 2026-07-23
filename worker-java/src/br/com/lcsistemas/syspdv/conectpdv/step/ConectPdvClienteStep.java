package br.com.lcsistemas.syspdv.conectpdv.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * CONECT PDV (Firebird CADASTROCLIENTE) → lc_sistemas.cliente
 * Monta ctx["mapaClienteConect"]: CADASTROCLIENTE.CODIGO → cliente.id (p/ o receber).
 * telefone ← telefoneres; tel_comercial ← celular. Cidade por nome+UF.
 */
public class ConectPdvClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        ConectPdvCidadeResolver cidades = ConectPdvCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOMECLIENTE, FISICAOUJURIDICA, ENDERECO, PROXIMOA, NUMERO, BAIRRO, CEP, " +
                "EMAIL, DATANASCI, DATACAD, TELEFONERES, TELEFONECOM, FAX, CELULAR, CPF, CNPJ, RG, " +
                "PAI, MAE, APELIDO, INSCESTADUAL, INSCMUNICIPAL, CIDADE, ESTADO FROM CADASTROCLIENTE");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "telefone, tel_comercial, numero_cartao, nome, razao_social, endereco, referencia, " +
                "numero, bairro, cep, email_adi, nascimento_adi, data_cadastro, obs, cpf_cnpj, rg, " +
                "pai_adi, mae_adi, apelido_adi, ie, im, id_cidade, id_cidade2, id_estado, id_estado2, " +
                "id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?, ?,?,?,?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, 34, 0, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codigo = rs.getInt("CODIGO");
                String nome   = s(rs.getString("NOMECLIENTE"));
                if (nome.isEmpty()) continue;
                String fisjur = s(rs.getString("FISICAOUJURIDICA"));
                boolean pf    = fisjur.toUpperCase().contains("FÍSICA") || fisjur.toUpperCase().contains("FISICA");
                String end    = s(rs.getString("ENDERECO"));
                String prox   = s(rs.getString("PROXIMOA"));
                String num    = s(rs.getString("NUMERO"));
                String bairro = s(rs.getString("BAIRRO"));
                String cep    = s(rs.getString("CEP"));
                String email  = s(rs.getString("EMAIL"));
                Date   nasc   = safeGetDate(rs, "DATANASCI");
                Date   cad    = safeGetDate(rs, "DATACAD");
                String telres = s(rs.getString("TELEFONERES"));
                String telcom = s(rs.getString("TELEFONECOM"));
                String fax    = s(rs.getString("FAX"));
                String cel    = s(rs.getString("CELULAR"));
                String cpf    = s(rs.getString("CPF"));
                String cnpj   = s(rs.getString("CNPJ"));
                String rg     = s(rs.getString("RG"));
                String pai    = s(rs.getString("PAI"));
                String mae    = s(rs.getString("MAE"));
                String apel   = s(rs.getString("APELIDO"));
                String insce  = s(rs.getString("INSCESTADUAL"));
                String inscm  = s(rs.getString("INSCMUNICIPAL"));
                String cidade = s(rs.getString("CIDADE"));
                String estado = s(rs.getString("ESTADO"));

                String nomeUp = nome.toUpperCase();
                String razao  = pf ? "" : nomeUp;
                String doc    = pf ? cpf : cnpj;
                String obs = "TEL-1: " + telres + " | TEL-2: " + telcom + " | FAX: " + fax
                           + " | CEL: " + cel + " | MIGRACAO CONECT PDV";
                int[] ce = cidades.resolve(cidade, estado);

                try {
                    pst.setString(1,  limparTelefone(telres, 14));
                    pst.setString(2,  limparTelefone(cel, 14));
                    pst.setString(3,  fit(String.valueOf(codigo), 20));
                    pst.setString(4,  fit(nomeUp, 80));
                    pst.setString(5,  fit(razao, 80));
                    pst.setString(6,  fit(end.toUpperCase(), 80));
                    pst.setString(7,  fit(prox, 45));
                    pst.setString(8,  fit(num, 10));
                    pst.setString(9,  fit(bairro.toUpperCase(), 45));
                    pst.setString(10, fit(cep, 15));
                    pst.setString(11, fit(email, 100));
                    if (nasc != null) pst.setDate(12, nasc); else pst.setNull(12, Types.DATE);
                    if (cad  != null) pst.setDate(13, cad);  else pst.setNull(13, Types.DATE);
                    pst.setString(14, fit(obs, 255));
                    pst.setString(15, fit(doc, 19));
                    pst.setString(16, fit(rg, 17));
                    pst.setString(17, fit(pai, 80));
                    pst.setString(18, fit(mae, 80));
                    pst.setString(19, fit(apel.toUpperCase(), 150));
                    pst.setString(20, fit(insce, 20));
                    pst.setString(21, fit(inscm, 20));
                    pst.setInt(22, ce[0]);
                    pst.setInt(23, ce[0]);
                    pst.setInt(24, ce[1]);
                    pst.setInt(25, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ConectPdvClienteStep] cod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CADASTROCLIENTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteConect", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ConectPdvClienteStep");
    }
}
