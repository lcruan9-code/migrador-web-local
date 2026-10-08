package br.com.lcsistemas.syspdv.gestaoloja.step;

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
 * GESTÃO LOJA / GC ({@code fornecedor}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Tabela própria (diferente do cliente), com {@code fone_for} e {@code fax_for} já
 * separados — vão direto para os campos do LC. Cidade pelo {@code ibge_for}.
 *
 * <p>O script do setor não migra fornecedor; sem ele o produto perde o
 * {@code id_fornecedor} (7 fornecedores distintos aparecem nos 990 produtos do banco de
 * referência).
 *
 * <p>Deixa {@code ctx["mapaFornecedorGc"]} (id_for &rarr; fornecedor.id).
 */
public class GcFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaFornecedorGc";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDOR_FIXOS + 1), "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_for, nom_for, fant_for, cnpj_cpf_for, insc_est_for, cep_for, lagd_for, "
                + "num_for, compl_for, bair_for, ibge_for, fone_for, fax_for, email_for, "
                + "nom_repre_for, sit_for FROM " + GcUtil.SCHEMA + ".fornecedor");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, endereco, "
                + "numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idOrigem = rs.getInt("id_for");
                String nome = GcUtil.txt(rs.getString("nom_for"));
                if (nome.isEmpty()) { ign++; continue; }

                String fantasia = GcUtil.txt(rs.getString("fant_for"));
                if (fantasia.isEmpty()) fantasia = nome;

                int[] ce = mapaCidade.get(Integer.valueOf(
                    GcUtil.inteiro(rs.getString("ibge_for"))));
                int idCidade = ce != null ? ce[0] : cidadeDef;
                int idEstado = ce != null ? ce[1] : estadoDef;

                try {
                    pst.setString(1,  fit(fantasia, 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(extrairNumeros(rs.getString("cnpj_cpf_for")), 19));
                    pst.setString(4,  fit(GcUtil.txt(rs.getString("insc_est_for")), 20));
                    pst.setString(5,  fit(GcUtil.txt(rs.getString("lagd_for")), 80));
                    pst.setString(6,  fit(GcUtil.txt(rs.getString("num_for")), 10));
                    pst.setString(7,  fit(GcUtil.txt(rs.getString("bair_for")), 45));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("cep_for")), 20));
                    pst.setString(9,  limparTelefone(rs.getString("fone_for"), 14));
                    pst.setString(10, limparTelefone(rs.getString("fax_for"), 14));
                    pst.setString(11, fit(GcUtil.txt(rs.getString("email_for")), 80));
                    pst.setString(12, observacao(rs));
                    pst.setString(13, rs.getInt("sit_for") == GcUtil.SITUACAO_ATIVO ? "1" : "0");
                    pst.setInt(14, idCidade);
                    pst.setInt(15, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(idOrigem), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GcFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que não tem campo próprio no LC: o nome do representante e o complemento. */
    private static String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String repre = GcUtil.txt(rs, "nom_repre_for");
        if (!repre.isEmpty()) sb.append("REPRESENTANTE: ").append(repre).append('\n');
        String compl = GcUtil.txt(rs, "compl_for");
        if (!compl.isEmpty()) sb.append("COMPLEMENTO: ").append(compl).append('\n');
        sb.append("MIGRACAO GC SISTEMAS");
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
