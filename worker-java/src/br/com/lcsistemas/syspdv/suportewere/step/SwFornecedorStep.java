package br.com.lcsistemas.syspdv.suportewere.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SUPORTEWERE (sg01cadastro.dbo.cadfor00) → lc_sistemas.fornecedor.
 *
 * <p>Telefone nos campos próprios: {@code fone} ← DDD + número, limpos. Vale mesmo quando o
 * número vem formatado ({@code (11)5508-...}), que o {@link SwUtil#telefone} trata.
 *
 * <p>Cidade/estado por nome + UF ({@link SwCidadeResolver}), não pelo código IBGE da origem.
 * {@code for00_comple} não tem coluna própria no fornecedor do LC: vai para {@code obs}.
 *
 * <p>Publica {@link SwUtil#MAPA_FORNECEDOR}: {@code for00_codigo} (texto) → {@code fornecedor.id}.
 */
public class SwFornecedorStep extends StepBase {

    /** Linhas fixas do LC nesta tabela. */
    private static final int ID_FIXO_ULTIMO = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + ID_FIXO_ULTIMO);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (ID_FIXO_ULTIMO + 1),
                "reset AI fornecedor");

        SwCidadeResolver cidades = SwCidadeResolver.carregar(
                my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, err = 0, lidas = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(for00_codigo AS VARCHAR(20)) AS codigo, for00_descri, for00_cic, for00_fj, " +
                "for00_ende, for00_endnum, for00_comple, for00_bairro, for00_cep, " +
                "for00_cid, for00_uf, for00_ddd, for00_fone, for00_situacao " +
                "FROM " + SwUtil.DB_CADASTRO + "cadfor00");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(id_empresa, id_estado, id_cidade, tipo, nome, razao_social, " +
                "cnpj_cpf, endereco, numero, bairro, cep, fone, obs, ativo) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidas++;
                String codigo = "";
                try {
                    codigo = SwUtil.s(rs.getString("codigo"));
                    String nome = fit(SwUtil.s(rs.getString("for00_descri")).toUpperCase(), 80);
                    if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                    String tipo  = "J".equalsIgnoreCase(SwUtil.s(rs.getString("for00_fj"))) ? "J" : "F";
                    String cnpj  = fit(SwUtil.soDigitos(rs.getString("for00_cic")), 19);
                    String fone  = limparTelefone(SwUtil.telefone(rs.getString("for00_ddd"),
                            rs.getString("for00_fone"), SwCidadeResolver.DDD_PADRAO), 14);
                    String comple = SwUtil.s(rs.getString("for00_comple"));
                    int[] ce = cidades.resolve(rs.getString("for00_cid"), rs.getString("for00_uf"));
                    pst.setInt(1, ID_EMPRESA);
                    pst.setInt(2, ce[1]);
                    pst.setInt(3, ce[0]);
                    pst.setString(4, tipo);
                    pst.setString(5, nome);
                    pst.setString(6, "J".equals(tipo) ? nome : "");
                    pst.setString(7, cnpj);
                    pst.setString(8, fit(SwUtil.s(rs.getString("for00_ende")).toUpperCase(), 80));
                    pst.setString(9, fit(SwUtil.s(rs.getString("for00_endnum")), 10));
                    pst.setString(10, fit(SwUtil.s(rs.getString("for00_bairro")).toUpperCase(), 45));
                    pst.setString(11, fit(SwUtil.s(rs.getString("for00_cep")), 20));
                    pst.setString(12, fone);
                    pst.setString(13, comple.isEmpty() ? "" : "COMPLEMENTO: " + comple);
                    pst.setString(14, "A".equalsIgnoreCase(SwUtil.s(rs.getString("for00_situacao"))) ? "1" : "0");
                    pst.executeUpdate();
                    try (ResultSet gk = pst.getGeneratedKeys()) {
                        if (!gk.next()) throw new SQLException("fornecedor sem id gerado para " + nome);
                        mapa.put(codigo, gk.getInt(1));
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SwFornecedorStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadfor00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwFornecedorStep] lidas=" + lidas + " inseridos=" + ins + " erros=" + err
                + " cidade sem casamento=" + cidades.getSemCasamento());
        ctx.put(SwUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.fornecedor WHERE id > " + ID_FIXO_ULTIMO, "rollback SwFornecedorStep");
    }
}
