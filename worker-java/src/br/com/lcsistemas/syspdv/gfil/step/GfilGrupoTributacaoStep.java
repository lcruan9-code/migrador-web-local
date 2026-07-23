package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Grupo de tributação do GFIL (classe PRÓPRIA — porta a lógica da procedure NOVOGRUPOTRIB2
 * em JDBC puro, sem CREATE TEMPORARY TABLE / UPDATE correlato, p/ robustez no H2).
 *
 * <p>Não reutiliza o GrupoTributacaoStep compartilhado: cada sistema tem o seu (isolamento).
 * Lê lc_sistemas.produto (já inserido), agrupa por uma assinatura tributária (NCM/CST/ICMS/
 * PIS/COFINS/IPI), cria 1 grupotributacao por assinatura e seta produto.id_grupotributacao.
 * UF e id_estado vêm da seleção do portal ({@link MigracaoConfig#getClienteUf()}).
 */
public class GfilGrupoTributacaoStep extends GfilStepBase {

    @Override public String getNome() { return "GrupoTributacaoStep"; }

    @Override public void prepare(MigracaoContext ctx) throws MigracaoException {
        exec(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.grupotributacao WHERE id > 1");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        String uf = s(cfg.getClienteUf()).toUpperCase();
        int idEstado = buscarIdEstado(my, uf);
        if (idEstado <= 0) idEstado = cfg.getEstadoDefaultId();
        if (idEstado <= 0) {
            throw new MigracaoException(getNome(),
                "UF '" + uf + "' não encontrada em lc_sistemas.estados e sem estado padrão no portal.");
        }

        Map<Integer, String> ncmIdToCod = new HashMap<>();
        Map<Integer, String> cstIdToCod = new HashMap<>();
        carregarIdCod(my, "SELECT id, codigo FROM lc_sistemas.ncm", ncmIdToCod);
        carregarIdCod(my, "SELECT id, codigotributario FROM lc_sistemas.cst", cstIdToCod);

        // Materializa os produtos elegíveis (com NCM/CST/CFOP resolvidos — espelha o inner join)
        List<Object[]> prods = new ArrayList<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT id, id_ncm, id_cest, id_cfop, id_cst, origem_produto, trib_genero, " +
                "trib_icmsaliqsaida, trib_icmsaliqredbasecalcsaida, trib_icmsfcpaliq, " +
                "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, " +
                "trib_ipisaida, trib_ipialiqsaida, id_grupotributacao " +
                "FROM lc_sistemas.produto WHERE id_ncm > 0 AND id_cst > 0 AND id_cfop > 0");
            while (rs.next()) {
                prods.add(new Object[]{
                    rs.getInt("id"), rs.getInt("id_ncm"), rs.getInt("id_cest"), rs.getInt("id_cfop"),
                    rs.getInt("id_cst"), sCol(rs, "origem_produto"), sCol(rs, "trib_genero"),
                    rs.getDouble("trib_icmsaliqsaida"), rs.getDouble("trib_icmsaliqredbasecalcsaida"),
                    rs.getDouble("trib_icmsfcpaliq"), sCol(rs, "trib_pissaida"), rs.getDouble("trib_pisaliqsaida"),
                    sCol(rs, "trib_cofinssaida"), rs.getDouble("trib_cofinsaliqsaida"),
                    sCol(rs, "trib_ipisaida"), rs.getDouble("trib_ipialiqsaida"), rs.getInt("id_grupotributacao")
                });
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        Map<String, Integer> nomeToId = new LinkedHashMap<>();
        List<int[]> prodGrupo = new ArrayList<>();
        PreparedStatement pi = null;
        try {
            pi = my.prepareStatement(
                "INSERT INTO lc_sistemas.grupotributacao(nome, id_estado, uf, id_ncm, id_cest, id_cfop, " +
                "id_cfop_bonificacao, id_cfop_devolucao, id_cfop_transferencia, ncm, origem, genero, id_cst, " +
                "icms_saida_aliquota, icms_saida_aliquota_red_base_calc, pis_saida, cofins_saida, " +
                "pis_saida_aliquota, cofins_saida_aliquota, ipi_cst, ipi_aliquota, ipi_ex, ipi_codigo_enquadramento, " +
                "icms_fcp_aliquota, icms_observacao_fiscal, icms_difererimento_aliquota, icms_pode_desonerado, " +
                "icms_motivo_desonerado, icms_indic_deduz_desonerado, icms_codigo_beneficio_fiscal, pis_nri, " +
                "cofins_nri, preco_cmv, imendes_codigo_grupo, imendes_codigo_regra, datahora_alteracao, ativo) " +
                "VALUES (?, ?, ?, ?, ?, ?, 414, 23, 311, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '', 999, 0, '', 0, " +
                "'NAO', '', '', '', '', '', 0, '', '', ?, '1')",
                Statement.RETURN_GENERATED_KEYS);

            String agora = agora();
            for (Object[] p : prods) {
                int idProd = (Integer) p[0], idNcm = (Integer) p[1], idCest = (Integer) p[2];
                int idCfop = (Integer) p[3], idCst = (Integer) p[4];
                String origem = s((String) p[5]); if (origem.isEmpty()) origem = "0";
                String genero = (String) p[6];
                double icms = (Double) p[7], redbc = (Double) p[8], fcp = (Double) p[9];
                String pisSaida = (String) p[10]; double pisAliq = (Double) p[11];
                String cofinsSaida = (String) p[12]; double cofinsAliq = (Double) p[13];
                String ipiSaida = (String) p[14]; double ipiAliq = (Double) p[15];
                int gt = (Integer) p[16];

                String ncmCod = ncmIdToCod.containsKey(idNcm) ? ncmIdToCod.get(idNcm) : "";
                String cstCod = cstIdToCod.containsKey(idCst) ? cstIdToCod.get(idCst) : "";

                String nome = "NCM " + ncmCod + " CST " + cstCod + " ICMS " + icms
                    + " RED BC ICMS " + redbc + " FCP " + fcp + " PIS " + pisSaida + " " + pisAliq
                    + " COFINS " + cofinsSaida + " " + cofinsAliq + " IPI " + ipiSaida + " " + ipiAliq
                    + " GT: " + (gt > 0 ? gt : 1);

                Integer grupoId = nomeToId.get(nome);
                if (grupoId == null) {
                    pi.setString(1, fit(nome, 200));
                    pi.setInt(2, idEstado);
                    pi.setString(3, uf);
                    pi.setInt(4, idNcm);
                    pi.setInt(5, idCest > 0 ? idCest : 1);
                    pi.setInt(6, idCfop);
                    pi.setString(7, ncmCod);
                    pi.setString(8, origem);
                    pi.setString(9, genero);
                    pi.setInt(10, idCst);
                    pi.setDouble(11, icms);
                    pi.setDouble(12, redbc);
                    pi.setString(13, pisSaida);
                    pi.setString(14, cofinsSaida);
                    pi.setDouble(15, pisAliq);
                    pi.setDouble(16, cofinsAliq);
                    pi.setString(17, ipiSaida);
                    pi.setDouble(18, ipiAliq);
                    pi.setString(19, agora);
                    pi.executeUpdate();
                    int novo = 1;
                    try (ResultSet gk = pi.getGeneratedKeys()) { if (gk.next()) novo = gk.getInt(1); }
                    grupoId = novo;
                    nomeToId.put(nome, grupoId);
                    ins++;
                }
                prodGrupo.add(new int[]{ idProd, grupoId });
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo grupotributacao: " + e.getMessage(), e);
        } finally { close(pi); }

        // Vincula cada produto ao seu grupo
        PreparedStatement pu = null;
        try {
            pu = my.prepareStatement("UPDATE lc_sistemas.produto SET id_grupotributacao = ? WHERE id = ?");
            int n = 0;
            for (int[] pg : prodGrupo) {
                pu.setInt(1, pg[1]); pu.setInt(2, pg[0]); pu.addBatch();
                if (++n % 500 == 0) { pu.executeBatch(); my.commit(); }
            }
            pu.executeBatch(); my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro vinculando produto→grupo: " + e.getMessage(), e);
        } finally { close(pu); }

        LOG.info("[GfilGrupoTributacaoStep] grupos=" + ins + " produtos vinculados=" + prodGrupo.size());
        contarInseridos(ctx, ins);
    }

    private int buscarIdEstado(Connection my, String uf) throws MigracaoException {
        if (uf.isEmpty()) return 0;
        PreparedStatement ps = null; ResultSet rs = null;
        try {
            ps = my.prepareStatement("SELECT id FROM lc_sistemas.estados WHERE uf = ?");
            ps.setString(1, uf);
            rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro buscando id_estado p/ UF '" + uf + "': " + e.getMessage(), e);
        } finally { close(rs); close(ps); }
        return 0;
    }

    private static void carregarIdCod(Connection my, String sql, Map<Integer, String> dest) throws MigracaoException {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement(); rs = st.executeQuery(sql);
            while (rs.next()) dest.put(rs.getInt(1), s(rs.getString(2)));
        } catch (SQLException e) {
            throw new MigracaoException("GrupoTributacaoStep", "Erro carregando lookup: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "UPDATE lc_sistemas.produto SET id_grupotributacao = 1 WHERE id_grupotributacao > 1",
            "rollback id_grupotributacao");
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.grupotributacao WHERE id > 1", "rollback grupotributacao");
    }
}
