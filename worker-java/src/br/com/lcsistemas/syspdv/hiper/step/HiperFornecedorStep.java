package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HIPER (SQL Server dbo.entidade flag_fornecedor=1 + pessoa_juridica) → lc_sistemas.fornecedor
 *
 * <p>SCRIPT.txt (linhas 153-178): cnpj_cpf←pj.cnpj, ie←pj.ie, nome←entidade.nome,
 * razao_social←IF(len(cnpj)&gt;=14, nome, ''), endereco←logradouro, numero←numero_endereco,
 * bairro, cep, obs←bloco de fones+MIGRACAO HIPER, email_site←email, id_cidade/id_estado por
 * IBGE (via {@link HiperCidadeResolver}). Filtro length(nome)&gt;=1.
 *
 * <p><b>Telefones nos campos próprios</b> (regra LC, ver feedback_telefones): fone←fone
 * primário, fax←fone secundário (limparTelefone), ALÉM do bloco em obs.
 *
 * <p>Monta ctx["mapaFornecedorHiper"]: entidade.id_entidade (String) → fornecedor.id
 * (consumido pelo ProdutoStep via produto.id_entidade_fornecedor).
 */
public class HiperFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        HiperCidadeResolver cidades = HiperCidadeResolver.carregar(
            ms, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(c.id_entidade AS VARCHAR(30)) AS id_entidade, c.nome, " +
                "f.cnpj, f.ie, c.logradouro, c.numero_endereco, c.bairro, c.cep, c.email, c.id_cidade, " +
                "c.fone_primario_ddd, c.fone_primario_numero, c.fone_secundario_ddd, c.fone_secundario_numero " +
                "FROM dbo.entidade c " +
                "LEFT JOIN dbo.pessoa_juridica f ON f.id_entidade = c.id_entidade " +
                "WHERE c.flag_fornecedor = 1 AND LEN(LTRIM(RTRIM(ISNULL(c.nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "cnpj_cpf, ie, nome, razao_social, endereco, numero, bairro, cep, email_site, " +
                "fone, fax, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String idEnt   = s(rs.getString("id_entidade"));
                String nome    = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String cnpj    = s(rs.getString("cnpj"));
                String ie      = s(rs.getString("ie"));
                String logr    = s(rs.getString("logradouro"));
                String numero  = s(rs.getString("numero_endereco"));
                String bairro  = s(rs.getString("bairro"));
                String cep     = s(rs.getString("cep"));
                String email   = s(rs.getString("email"));
                Integer idCid  = getIntObj(rs, "id_cidade");
                String fone1   = juntarFone(s(rs.getString("fone_primario_ddd")), s(rs.getString("fone_primario_numero")));
                String fone2   = juntarFone(s(rs.getString("fone_secundario_ddd")), s(rs.getString("fone_secundario_numero")));

                String razao = cnpj.replaceAll("[^0-9]", "").length() >= 14 ? nome : "";
                String obs = "FONE-1 : (" + s(rs.getString("fone_primario_ddd")) + ") " + s(rs.getString("fone_primario_numero"))
                    + "\nFONE-2 : (" + s(rs.getString("fone_secundario_ddd")) + ") " + s(rs.getString("fone_secundario_numero"))
                    + "\nMIGRACAO HIPER";
                int[] ce = cidades.resolve(idCid);

                try {
                    pst.setString(1, fit(cnpj, 19));
                    pst.setString(2, fit(ie, 20));
                    pst.setString(3, fit(nome, 80));
                    pst.setString(4, fit(razao, 80));
                    pst.setString(5, fit(logr, 80));
                    pst.setString(6, fit(numero, 10));
                    pst.setString(7, fit(bairro, 45));
                    pst.setString(8, fit(cep, 20));
                    pst.setString(9, fit(email, 80));
                    pst.setString(10, limparTelefone(fone1, 14));
                    pst.setString(11, limparTelefone(fone2, 14));
                    pst.setString(12, obs);
                    pst.setInt(13, ce[0]);
                    pst.setInt(14, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !idEnt.isEmpty()) mapa.put(idEnt, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HiperFornecedorStep] id_entidade=" + idEnt + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor id_entidade=" + idEnt + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo entidade (fornecedor): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorHiper", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String juntarFone(String ddd, String num) {
        String d = ddd == null ? "" : ddd.trim();
        String n = num == null ? "" : num.trim();
        return (d + n).trim();
    }
    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback HiperFornecedorStep");
    }
}
