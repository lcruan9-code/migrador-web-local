package br.com.lcsistemas.syspdv.controlaestoque.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * CONTROLA ESTOQUE ({@code tbProduto.unidadeComercial}) → {@code lc_sistemas.unidade}
 *
 * <p>Não existe tabela de unidades na origem: a sigla é digitada no próprio produto.
 * MEDIDO em 04/12/2026 nos 658 produtos: UN 447 · PC 136 · CJ 48 · UNID 18 · UNI 6 ·
 * KIT 1 · vazio 2.
 *
 * <p><b>UNID e UNI não viram UN.</b> São siglas que o cliente digitou e usa nas etiquetas;
 * "consertar" sigla da origem é inventar dado — a lição do SUPERNET. Só a sigla <b>vazia</b>
 * cai em UN, porque produto sem unidade não vende no PDV.
 *
 * <p>UN, PC e CJ já estão entre as 36 unidades fixas do LC (CONTRATO §2) e são
 * reaproveitadas; o AUTO_INCREMENT volta para 37, nunca para 1. Só UNID, UNI e KIT
 * entram como cadastro novo nesta base.
 */
public class ControlaEstoqueUnidadeStep extends StepBase {

    static final String CHAVE_MAPA = "mapaUnidadeControlaEstoque";

    /** Sigla do destino. Vazia vira UN; acima de 10 não cabe na coluna e também vira UN. */
    static String saneia(String raw) {
        String d = ControlaEstoqueUtil.s(raw).toUpperCase();
        if (d.isEmpty() || d.length() > 10) return "UN";
        return d;
    }

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        Set<String> jaExistem = new HashSet<String>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) {
                String d = rf.getString(1);
                if (d != null) jaExistem.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) { LOG.warning("[ControlaEstoqueUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        // sigla crua da origem → sigla saneada, e quantos produtos usam cada uma
        Map<String, String>  cruaParaSigla = new LinkedHashMap<String, String>();
        Map<String, Integer> distribuicao  = new LinkedHashMap<String, Integer>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT ISNULL(unidadeComercial, '') AS u, COUNT(*) AS n "
                + "FROM tbProduto GROUP BY ISNULL(unidadeComercial, '')");
            while (rs.next()) {
                String crua  = ControlaEstoqueUtil.txt(rs, "u");
                String sigla = saneia(crua);
                cruaParaSigla.put(ControlaEstoqueUtil.chaveNome(crua), sigla);
                Integer atual = distribuicao.get(sigla);
                Integer n = toIntOrNull(ControlaEstoqueUtil.txt(rs, "n"));
                distribuicao.put(sigla,
                    (atual == null ? 0 : atual.intValue()) + (n == null ? 0 : n.intValue()));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tbProduto.unidadeComercial: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) "
                + "VALUES (?, '', 1.0, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<String>();
            for (String sigla : cruaParaSigla.values()) {
                if (jaExistem.contains(sigla)) continue;
                if (!vistos.add(sigla)) continue;
                pst.setString(1, fit(sigla, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        for (Map.Entry<String, Integer> e : distribuicao.entrySet())
            LOG.info("[ControlaEstoqueUnidadeStep] unidade '" + e.getKey() + "' em " + e.getValue() + " produto(s)");

        Map<String, Integer> siglaParaId = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) siglaParaId.put(d.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[ControlaEstoqueUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // o ProdutoStep procura pela sigla CRUA que está no produto, não pela saneada
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        for (Map.Entry<String, String> e : cruaParaSigla.entrySet()) {
            Integer id = siglaParaId.get(e.getValue());
            if (id != null) mapa.put(e.getKey(), id);
        }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
            "rollback ControlaEstoqueUnidadeStep");
    }
}
