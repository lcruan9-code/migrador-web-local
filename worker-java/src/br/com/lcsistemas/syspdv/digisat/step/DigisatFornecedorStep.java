package br.com.lcsistemas.syspdv.digisat.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DIGISAT (MySQL pessoas) → lc_sistemas.fornecedor.
 *
 * <p>Split aprovado: FORNECEDOR = pessoas com
 * {@code fornecedor_data_ultima_compra IS NOT NULL}; EXCLUI {@code tipo='Matriz'}.
 * Tipo destino: {@code 'F'} se {@code pessoas.tipo='Fisica'}, senão {@code 'J'}.
 *
 * <p>Cidade/estado por IBGE via {@link DigisatCidadeResolver}; fallback default (PA).
 *
 * <p>Salva {@code Map<id_origem(CHAR24) → id_fornecedor>} em
 * {@code ctx.put("mapaFornecedorDigisat", …)}, consumido pelo {@link DigisatProdutoStep}
 * via {@code relacoes_produto_fornecedor.fornecedor_referencia}.
 */
public class DigisatFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection src = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        DigisatCidadeResolver cidades = DigisatCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapaFornecedor = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            // Schema do DIGISAT varia por dump (normalização dinâmica do MongoDB): colunas só
            // existem se algum documento tinha o campo. SELECT adaptativo tolera ausências.
            java.util.Set<String> C = probeColumns(src, "pessoas");

            // Sentinela do split: sem a coluna fornecedor_* NENHUMA pessoa é fornecedor neste dump.
            if (!C.contains("FORNECEDOR_DATA_ULTIMA_COMPRA")) {
                LOG.info("[DigisatFornecedorStep] pessoas sem coluna fornecedor_* — 0 fornecedores neste dump.");
                ctx.put("mapaFornecedorDigisat", mapaFornecedor);
                contarInseridos(ctx, 0);
                return;
            }

            st = src.createStatement();
            rs = st.executeQuery(
                "SELECT p.id, p.tipo, p.nome, " + colExpr(C,"p","nome_fantasia") + " AS nome_fantasia, " +
                "COALESCE(NULLIF(" + colExpr(C,"p","cnpj") + ",''), " + colExpr(C,"p","cpf") + ") AS cnpj_cpf, " +
                colExpr(C,"p","carteira_ie_numero") + " AS ie, " +
                colExpr(C,"p","carteira_endereco_principal_logradouro") + " AS logradouro, " +
                colExpr(C,"p","carteira_endereco_principal_numero") + " AS numero, " +
                colExpr(C,"p","carteira_endereco_principal_bairro") + " AS bairro, " +
                colExpr(C,"p","carteira_endereco_principal_cep") + " AS cep, " +
                colExpr(C,"p","carteira_telefone_principal_numero") + " AS fone, " +
                colExpr(C,"p","carteira_email_principal_endereco") + " AS email, " +
                colExpr(C,"p","carteira_endereco_principal_municipio_codigo_ibge") + " AS ibge, " +
                colExpr(C,"p","ativo") + " AS ativo " +
                "FROM pessoas p " +
                "WHERE p.tipo <> 'Matriz' " +
                "  AND p.fornecedor_data_ultima_compra IS NOT NULL " +
                "  AND CHAR_LENGTH(TRIM(p.nome)) >= 1 " +
                "ORDER BY p.nome");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, cnpj_cpf, ie, endereco, numero, bairro, cep, " +
                "fone, email_site, ativo, tipo, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String idOrigem  = rs.getString(1);
                String tipoJur   = s(rs.getString(2));
                String nome      = rs.getString(3);
                if (nome == null || nome.trim().isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fantasia  = s(rs.getString(4));
                String cnpjCpf   = s(rs.getString(5));
                String ie        = s(rs.getString(6));
                String endereco  = s(rs.getString(7));
                String numero    = s(rs.getString(8));
                String bairro    = s(rs.getString(9));
                String cep       = s(rs.getString(10));
                String fone      = s(rs.getString(11));
                String email     = s(rs.getString(12));
                int    ibge      = rs.getInt(13);
                int    ativoRaw  = rs.getInt(14);

                int[] ce = cidades.resolve(ibge);
                String tipoDest = "Fisica".equalsIgnoreCase(tipoJur) ? "F" : "J";
                String ativo    = ativoRaw == 0 ? "N" : "S";
                String razao    = fantasia.isEmpty() ? nome.trim() : fantasia;

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(razao, 80));
                    pst.setString(3,  fit(extrairNumeros(cnpjCpf), 19));
                    pst.setString(4,  fit(ie, 20));
                    pst.setString(5,  fit(endereco, 80));
                    pst.setString(6,  fit(numero, 10));
                    pst.setString(7,  fit(bairro, 45));
                    pst.setString(8,  fit(extrairNumeros(cep), 20));
                    pst.setString(9,  limparTelefone(fone, 14));
                    pst.setString(10, fit(email, 80));
                    pst.setString(11, ativo);
                    pst.setString(12, tipoDest);
                    pst.setInt(13, ce[0]);
                    pst.setInt(14, ce[1]);
                    pst.setInt(15, ID_EMPRESA);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && idOrigem != null) mapaFornecedor.put(idOrigem, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[DigisatFornecedorStep] id=" + idOrigem + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor id=" + idOrigem + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pessoas (fornecedor): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorDigisat", mapaFornecedor);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback DigisatFornecedorStep");
    }
}
