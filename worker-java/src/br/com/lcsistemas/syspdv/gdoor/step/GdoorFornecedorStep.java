package br.com.lcsistemas.syspdv.gdoor.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GDoor (Firebird FORNECEDOR) → lc_sistemas.fornecedor
 * Salva mapaFornecedor: NOME_UPPER → id para uso no GdoorProdutoStep.
 */
public class GdoorFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb  = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();
        int cidadeDef  = ctx.getConfig().getCidadeDefaultId();
        int estadoDef  = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        Map<String, Integer>  mapaFornecedor       = new HashMap<>(); // nome  → id
        Map<Integer, Integer> mapaFornecedorPorCod = new HashMap<>(); // CODIGO → id (usado por PagarStep)

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT CODIGO, " +
                "CASE WHEN CHAR_LENGTH(TRIM(FANTASIA)) >= 1 THEN FANTASIA ELSE NOME END AS nome_exib, " +
                "CASE WHEN CHAR_LENGTH(TRIM(NOME)) >= 1 THEN NOME ELSE FANTASIA END AS razao, " +
                "CNPJ_CNPF, IE_RG, ENDERECO, NUMERO, BAIRRO, CEP, TELEFONE, CELULAR, FAX, CIDADE, UF " +
                "FROM FORNECEDOR " +
                "WHERE CHAR_LENGTH(TRIM(NOME)) >= 1 OR CHAR_LENGTH(TRIM(FANTASIA)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor" +
                "(nome, razao_social, cnpj_cpf, ie, endereco, numero, bairro, cep, " +
                " fone, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codigo   = rs.getInt(1);
                String nome     = rs.getString(2);
                String razao    = rs.getString(3);
                if (nome == null || nome.trim().isEmpty()) continue;
                String cnpj     = rs.getString(4);
                String ie       = rs.getString(5);
                String endereco = rs.getString(6);
                String numero   = rs.getString(7);
                String bairro   = rs.getString(8);
                String cep      = rs.getString(9);
                String tel      = rs.getString(10);
                String cel      = rs.getString(11);
                String fax      = rs.getString(12);
                String cidade   = rs.getString(13);
                String uf       = rs.getString(14);

                // Resolver cidade por nome + UF
                int idCidade = cidadeDef, idEstado = estadoDef;
                if (cidade != null && uf != null && !cidade.trim().isEmpty()) {
                    int[] cid = buscarCidadePorNomeUf(my, cidade.trim(), uf.trim(), mapaCidade);
                    if (cid != null) { idCidade = cid[0]; idEstado = cid[1]; }
                }

                String obs = "FONE: " + s(tel) + "\nCELULAR: " + s(cel) + "\nFAX: " + s(fax);

                try {
                    // Truncamento defensivo (cabeça do schema lc_sistemas.fornecedor):
                    //   nome/razao_social/endereco varchar(80) | bairro varchar(45)
                    //   cnpj_cpf varchar(19) | ie varchar(20)  | numero varchar(10)
                    //   cep/fone varchar(14)
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(razao, 80));
                    pst.setString(3, fit(cnpj, 19));
                    pst.setString(4, fit(ie, 20));
                    pst.setString(5, fit(endereco, 80).toUpperCase());
                    pst.setString(6, fit(numero, 10));
                    pst.setString(7, fit(bairro, 45).toUpperCase());
                    pst.setString(8, fit(cep, 14));
                    pst.setString(9, limparTelefone(tel, 14));
                    pst.setString(10, obs); // obs é longtext — sem limite
                    pst.setInt(11, idCidade);
                    pst.setInt(12, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        int newId = gk.getInt(1);
                        mapaFornecedor.put(nome.trim().toUpperCase(), newId);
                        if (razao != null && !razao.trim().isEmpty())
                            mapaFornecedor.put(razao.trim().toUpperCase(), newId);
                        mapaFornecedorPorCod.put(codigo, newId);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GdoorFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor='" + nome + "' → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // GDoor: mapa por nome (String) — armazenado como chave genérica
        // GdoorProdutoStep usa ctx.get("mapaFornecedorGdoor") para resolver FK
        ctx.put("mapaFornecedorGdoor", mapaFornecedor);
        // GdoorPagarStep usa o mapa por CODIGO (Map<Integer,Integer>) — via setMapaFornecedor
        ctx.setMapaFornecedor(mapaFornecedorPorCod);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Busca id_cidade/id_estado pelo nome da cidade e UF. */
    private int[] buscarCidadePorNomeUf(Connection my, String cidade, String uf,
                                         Map<Integer, int[]> mapaCidade) {
        // Tenta via mapaCidade (IBGE) caso tenhamos o código; senão busca por nome
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, e.id FROM lc_sistemas.cidades c " +
                "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf " +
                "WHERE c.nome = '" + cidade.replace("'", "''") + "' " +
                "AND e.uf = '" + uf.replace("'", "''") + "' LIMIT 1");
            if (rs.next()) return new int[]{rs.getInt(1), rs.getInt(2)};
        } catch (SQLException ignored) {}
        finally { close(rs); close(st); }
        return null;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback GdoorFornecedorStep");
    }
}
