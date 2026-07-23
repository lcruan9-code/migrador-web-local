package br.com.lcsistemas.syspdv.gestores.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GESTORES (Postgres public.pes_pessoa + pes_endereco/telefone/documento) → lc_sistemas.cliente
 *
 * Migra TODAS as pessoas com razão social (espelha o script). Resolve cidade por
 * nome+UF e monta mapa id_pessoa → cliente.id (ctx.setMapaCliente) para o receber.
 */
public class GestoresClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        GestoresCidadeResolver cidades = GestoresCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapaCliente = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(selectPessoa(false));
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, id_clientecanal, ie, rg, nome, razao_social, endereco, " +
                "cpf_cnpj, numero, telefone, cep, bairro, obs, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_empresa) " +
                "VALUES (?,0,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    idPessoa = rs.getInt("id_pessoa");
                String codPessoa = s(rs.getString("cod_pessoa"));
                String razao    = rs.getString("razao_social");
                if (razao == null || razao.trim().isEmpty()) continue;
                String fantasia = s(rs.getString("fantasia"));
                String pessoa   = s(rs.getString("pessoa"));   // J / F
                String endereco = s(rs.getString("endereco"));
                String bairro   = s(rs.getString("bairro"));
                String cep      = s(rs.getString("cep"));
                String cidade   = s(rs.getString("cidade"));
                String uf       = s(rs.getString("uf"));
                String numero   = s(rs.getString("numero"));
                String tel      = s(rs.getString("num_tel"));
                String cpf      = s(rs.getString("cpf"));
                String cnpj     = s(rs.getString("cnpj"));
                String ie       = s(rs.getString("ie"));
                String rg       = s(rs.getString("rg"));

                String cpfCnpj  = "J".equalsIgnoreCase(pessoa) ? cnpj : cpf;
                int[] ce = cidades.resolve(cidade, uf);
                String obs = "TELEFONE: " + tel + "\nDOCUMENTO: " + cpfCnpj + "\nMIGRACAO GESTORES/BRAJAN";

                try {
                    pst.setString(1,  fit(codPessoa.isEmpty() ? String.valueOf(idPessoa) : codPessoa, 20));
                    pst.setString(2,  fit(ie, 20));
                    pst.setString(3,  fit(rg, 17));
                    pst.setString(4,  fit(razao, 80));
                    pst.setString(5,  fit(fantasia, 80));
                    pst.setString(6,  fit(endereco, 80));
                    pst.setString(7,  fit(cpfCnpj, 19));
                    pst.setString(8,  fit(numero, 10));
                    pst.setString(9,  limparTelefone(tel, 14));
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
                    if (gk.next()) mapaCliente.put(idPessoa, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GestoresClienteStep] id_pessoa=" + idPessoa + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente id_pessoa=" + idPessoa + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pes_pessoa: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCliente(mapaCliente);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SELECT de pessoa com endereço/telefone/documentos resolvidos (sem duplicar). */
    static String selectPessoa(boolean apenasFornecedor) {
        return "SELECT p.id_pessoa, p.cod_pessoa, p.razao_social, p.fantasia, p.pessoa, p.tipo, " +
               "e.endereco, e.bairro, e.cep, e.cidade, e.uf, e.complemento, e.numero, t.num_tel, " +
               "(SELECT num_doc FROM pes_documento d WHERE d.id_pessoa=p.id_pessoa AND d.id_tip_documento=2 LIMIT 1) AS cpf, " +
               "(SELECT num_doc FROM pes_documento d WHERE d.id_pessoa=p.id_pessoa AND d.id_tip_documento=3 LIMIT 1) AS cnpj, " +
               "(SELECT num_doc FROM pes_documento d WHERE d.id_pessoa=p.id_pessoa AND d.id_tip_documento=4 LIMIT 1) AS ie, " +
               "(SELECT num_doc FROM pes_documento d WHERE d.id_pessoa=p.id_pessoa AND d.id_tip_documento=1 LIMIT 1) AS rg " +
               "FROM pes_pessoa p " +
               "LEFT JOIN (SELECT DISTINCT ON (id_pessoa) id_pessoa, endereco, bairro, cep, cidade, uf, complemento, numero " +
               "           FROM pes_endereco ORDER BY id_pessoa) e ON e.id_pessoa=p.id_pessoa " +
               "LEFT JOIN (SELECT DISTINCT ON (id_pessoa) id_pessoa, num_tel FROM pes_telefone ORDER BY id_pessoa) t ON t.id_pessoa=p.id_pessoa " +
               "WHERE length(trim(p.razao_social)) >= 1" +
               (apenasFornecedor ? " AND p.tipo = 'F'" : "");
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback GestoresClienteStep");
    }
}
