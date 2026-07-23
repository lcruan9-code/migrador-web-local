package br.com.lcsistemas.syspdv.vrsystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * E-Trade/VR System (SQL Server dbo.Cli_For WHERE Tipo='F') → lc_sistemas.fornecedor
 * Monta ctx["vrMapaFornecedor"]: Cli_For.Codigo(bigint) → fornecedor.id (para o produto).
 * Cidade resolvida por nome+UF.
 */
public class VrSystemFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        VrSystemCidadeResolver cidades = VrSystemCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Long, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT Codigo, Nome, Fantasia, FisicaJuridica, CNPJ, Inscricao, Endereco, Numero, " +
                "Bairro, CEP, Cidade, UF, Fone1 " +
                "FROM dbo.Cli_For WHERE Tipo = 'F' AND LEN(LTRIM(RTRIM(ISNULL(Nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, endereco, cnpj_cpf, numero, fone, cep, bairro, " +
                "id_cidade, id_estado, id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                long   codigo = rs.getLong("Codigo");
                String nome   = s(rs.getString("Nome"));
                if (nome.isEmpty()) continue;
                String fant   = s(rs.getString("Fantasia"));
                String pj     = s(rs.getString("FisicaJuridica"));
                String cnpj   = s(rs.getString("CNPJ"));
                String end    = s(rs.getString("Endereco"));
                String num    = s(rs.getString("Numero"));
                String bairro = s(rs.getString("Bairro"));
                String cep    = s(rs.getString("CEP"));
                String cidade = s(rs.getString("Cidade"));
                String uf     = s(rs.getString("UF"));
                String tel    = s(rs.getString("Fone1"));

                String razao = "J".equalsIgnoreCase(pj) ? nome : fant;
                int[] ce = cidades.resolve(cidade, uf);

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(razao, 80));
                    pst.setString(3, fit(end, 80));
                    pst.setString(4, fit(cnpj, 19));
                    pst.setString(5, fit(num, 10));
                    pst.setString(6, limparTelefone(tel, 14));
                    pst.setString(7, fit(cep, 20));
                    pst.setString(8, fit(bairro, 45));
                    pst.setInt(9, ce[0]);
                    pst.setInt(10, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[VrSystemFornecedorStep] cod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Cli_For (F): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("vrMapaFornecedor", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback VrSystemFornecedorStep");
    }
}
