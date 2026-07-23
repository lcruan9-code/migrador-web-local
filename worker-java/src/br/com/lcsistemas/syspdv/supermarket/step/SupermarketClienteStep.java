package br.com.lcsistemas.syspdv.supermarket.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SUPERMARKET (MySQL supermarketdb.clientes ⋈ clientes2) → lc_sistemas.cliente
 *
 * <p>SUPERMARKET_mapeamento.txt (STEP Cliente). JOIN por codcli. Filtro TRIM(cliente)&lt;&gt;''
 * AND UPPER(cliente)&lt;&gt;'CONSUMIDOR FINAL' (regra G5). Telefone em campo próprio (G2).
 * cidade+estado resolvidos por nome+UF (default se vazio).
 *
 * <p>Gera {@code ctx["mapaClienteSupermarket"]}: codcli(String) → cliente.id (para contas,
 * se um dia entrarem no escopo).
 */
public class SupermarketClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        SupermarketCidadeResolver cidades = new SupermarketCidadeResolver(my);
        int cidDef = ctx.getConfig().getCidadeDefaultId();
        int estDef = ctx.getConfig().getEstadoDefaultId();

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT c.codcli, c.cliente, c.cpfcgc, c.fone, c.endereco, c.bairro, c.cidade, " +
                "c.estado, c.datanasc, c.datacad, c.obs, " +
                "c2.ci, c2.ci_orgao, c2.ci_emissao, c2.cep, c2.pai, c2.mae, c2.estcivil, c2.conjuge " +
                "FROM supermarketdb.clientes c " +
                "INNER JOIN supermarketdb.clientes2 c2 ON c2.codcli = c.codcli " +
                "WHERE c.cliente IS NOT NULL AND TRIM(c.cliente) <> '' " +
                "AND UPPER(TRIM(c.cliente)) <> 'CONSUMIDOR FINAL'");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "nome, cpf_cnpj, rg, orgao, emissao, telefone, endereco, bairro, cep, obs, " +
                "nascimento_adi, data_cadastro, pai_adi, mae_adi, estcivil_adi, conjuje, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, tipo, ativo, id_pais, " +
                "id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'F','S',?,1,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codcli   = s(rs.getString("codcli"));
                String nome     = s(rs.getString("cliente"));
                if (nome.isEmpty() || nome.equalsIgnoreCase("CONSUMIDOR FINAL")) { contarIgnorados(ctx, 1); continue; }
                String cpfcgc   = s(rs.getString("cpfcgc"));
                String fone     = s(rs.getString("fone"));
                String endereco = s(rs.getString("endereco"));
                String bairro   = s(rs.getString("bairro"));
                String cidade   = s(rs.getString("cidade"));
                String estado   = s(rs.getString("estado"));
                Date   datanasc = safeGetDate(rs, "datanasc");
                Date   datacad  = safeGetDate(rs, "datacad");
                String obs      = s(rs.getString("obs"));
                String ci       = s(rs.getString("ci"));
                String ciOrgao  = s(rs.getString("ci_orgao"));
                Date   ciEmiss  = safeGetDate(rs, "ci_emissao");
                String cep      = s(rs.getString("cep"));
                String pai      = s(rs.getString("pai"));
                String mae      = s(rs.getString("mae"));
                String estcivil = s(rs.getString("estcivil"));
                String conjuge  = s(rs.getString("conjuge"));

                int[] ce = cidades.resolver(cidade, estado, cidDef, estDef);

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(extrairNumeros(cpfcgc), 19));   // cpf_cnpj
                    pst.setString(3, fit(ci, 17));                       // rg
                    pst.setString(4, fit(ciOrgao, 20));                  // orgao
                    if (ciEmiss != null) pst.setDate(5, ciEmiss); else pst.setNull(5, Types.DATE);  // emissao
                    pst.setString(6, limparTelefone(fone, 14));          // telefone (G2)
                    pst.setString(7, fit(endereco, 80));
                    pst.setString(8, fit(bairro, 45));
                    pst.setString(9, fit(extrairNumeros(cep), 15));      // cep
                    pst.setString(10, fit(obs, 100));                    // obs varchar(100)
                    if (datanasc != null) pst.setDate(11, datanasc); else pst.setNull(11, Types.DATE);   // nascimento_adi
                    if (datacad  != null) pst.setDate(12, datacad);  else pst.setNull(12, Types.DATE);   // data_cadastro
                    pst.setString(13, fit(pai, 100));                    // pai_adi
                    pst.setString(14, fit(mae, 100));                    // mae_adi
                    pst.setString(15, fit(estcivil, 15));                // estcivil_adi
                    pst.setString(16, fit(conjuge, 100));                // conjuje
                    pst.setInt(17, ce[0]);                               // id_cidade
                    pst.setInt(18, ce[0]);                               // id_cidade2
                    pst.setInt(19, ce[1]);                               // id_estado
                    pst.setInt(20, ce[1]);                               // id_estado2
                    pst.setInt(21, ID_PAIS);                             // id_pais
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codcli.isEmpty()) mapa.put(codcli, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SupermarketClienteStep] codcli=" + codcli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codcli=" + codcli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteSupermarket", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback SupermarketClienteStep");
    }
}
