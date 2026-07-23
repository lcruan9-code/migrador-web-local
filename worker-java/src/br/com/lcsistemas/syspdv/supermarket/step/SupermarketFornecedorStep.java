package br.com.lcsistemas.syspdv.supermarket.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SUPERMARKET (MySQL supermarketdb.fornecedores) → lc_sistemas.fornecedor
 *
 * <p>SUPERMARKET_mapeamento.txt (STEP Fornecedor):
 * fornecedor→nome fit(80); endereco→endereco fit(80); fone→fone limparTelefone(,14);
 * contato→obs "CONTATO: "+contato; cidade+estado→id_cidade/id_estado (resolver por nome+UF,
 * default se vazio); fixos id_empresa=1, tipo='J', ativo='S'. Filtro TRIM(fornecedor)&lt;&gt;''.
 *
 * <p>Gera {@code ctx["mapaFornecedorSupermarket"]}: codforn(Integer) → fornecedor.id,
 * consumido pelo {@link SupermarketProdutoStep} (mercadorias.codforn).
 */
public class SupermarketFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        SupermarketCidadeResolver cidades = new SupermarketCidadeResolver(my);
        int cidDef = ctx.getConfig().getCidadeDefaultId();
        int estDef = ctx.getConfig().getEstadoDefaultId();

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT codforn, fornecedor, endereco, cidade, estado, fone, contato " +
                "FROM supermarketdb.fornecedores " +
                "WHERE fornecedor IS NOT NULL AND TRIM(fornecedor) <> ''");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, endereco, fone, obs, id_cidade, id_estado, tipo, ativo, id_empresa) " +
                "VALUES (?,?,?,?,?,?,'J','S',1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codforn  = rs.getInt("codforn");
                String nome     = s(rs.getString("fornecedor"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String endereco = s(rs.getString("endereco"));
                String cidade   = s(rs.getString("cidade"));
                String estado   = s(rs.getString("estado"));
                String fone     = s(rs.getString("fone"));
                String contato  = s(rs.getString("contato"));

                String obs = "CONTATO: " + contato;
                int[] ce = cidades.resolver(cidade, estado, cidDef, estDef);

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(endereco, 80));
                    pst.setString(3, limparTelefone(fone, 14));
                    pst.setString(4, obs);                 // obs (longtext)
                    pst.setInt(5, ce[0]);                  // id_cidade
                    pst.setInt(6, ce[1]);                  // id_estado
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codforn, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SupermarketFornecedorStep] codforn=" + codforn + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codforn=" + codforn + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedores: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorSupermarket", mapa);   // codforn(Integer) → id (Produto)
        ctx.setMapaFornecedor(mapa);                    // compat
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback SupermarketFornecedorStep");
    }
}
