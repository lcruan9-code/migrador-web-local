package br.com.lcsistemas.syspdv.vrsystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * E-Trade/VR System (SQL Server dbo.Cli_For WHERE Tipo='C') → lc_sistemas.cliente
 * Monta ctx["vrMapaCliente"]: Cli_For.Codigo(bigint) → cliente.id (para o receber).
 * Cidade resolvida por nome+UF.
 */
public class VrSystemClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        VrSystemCidadeResolver cidades = VrSystemCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Long, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT Codigo, Nome, Fantasia, FisicaJuridica, CNPJ, Inscricao, Endereco, Numero, " +
                "Bairro, CEP, Cidade, UF, Fone1, Fone2, Fax " +
                "FROM dbo.Cli_For WHERE Tipo = 'C' AND LEN(LTRIM(RTRIM(ISNULL(Nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, id_clientecanal, ie, rg, nome, razao_social, endereco, " +
                "cpf_cnpj, numero, telefone, cep, bairro, obs, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_empresa) " +
                "VALUES (?,0,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                long   codigo = rs.getLong("Codigo");
                String nome   = s(rs.getString("Nome"));
                if (nome.isEmpty()) continue;
                String fant   = s(rs.getString("Fantasia"));
                String pj     = s(rs.getString("FisicaJuridica"));
                String cnpj   = s(rs.getString("CNPJ"));
                String insc   = s(rs.getString("Inscricao"));
                String end    = s(rs.getString("Endereco"));
                String num    = s(rs.getString("Numero"));
                String bairro = s(rs.getString("Bairro"));
                String cep    = s(rs.getString("CEP"));
                String cidade = s(rs.getString("Cidade"));
                String uf     = s(rs.getString("UF"));
                String fone1  = s(rs.getString("Fone1"));
                String fone2  = s(rs.getString("Fone2"));
                String fax    = s(rs.getString("Fax"));

                boolean pjuridica = "J".equalsIgnoreCase(pj);
                String razao = pjuridica ? nome : fant;
                String ie    = pjuridica ? insc : "";
                String rg    = pjuridica ? "" : insc;
                int[] ce = cidades.resolve(cidade, uf);
                String obs = "FONE1: " + fone1 + " | FONE2: " + fone2 + " | FAX: " + fax + " | MIGRACAO VR SYSTEM";

                try {
                    pst.setString(1,  fit(String.valueOf(codigo), 20));
                    pst.setString(2,  fit(ie, 20));
                    pst.setString(3,  fit(rg, 17));
                    pst.setString(4,  fit(nome, 80));
                    pst.setString(5,  fit(razao, 80));
                    pst.setString(6,  fit(end, 80));
                    pst.setString(7,  fit(cnpj, 19));
                    pst.setString(8,  fit(num, 10));
                    pst.setString(9,  limparTelefone(fone1, 14));
                    pst.setString(10, fit(cep, 15));
                    pst.setString(11, fit(bairro, 45));
                    pst.setString(12, fit(obs, 100));
                    pst.setInt(13, ce[0]);
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[1]);
                    pst.setInt(16, ce[1]);
                    pst.setInt(17, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[VrSystemClienteStep] cod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Cli_For (C): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("vrMapaCliente", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback VrSystemClienteStep");
    }
}
