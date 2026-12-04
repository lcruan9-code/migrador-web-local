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
 * CONTROLA ESTOQUE ({@code tbProduto.ncm}, descrição da {@code tbNcm}) → {@code lc_sistemas.ncm}
 *
 * <p>MEDIDO em 04/12/2026: dos 658 produtos, <b>651 têm NCM com 8 dígitos</b> (69 códigos
 * distintos) e 7 não têm NCM aproveitável — 2 vazios e 5 errados, listados abaixo.
 *
 * <h3>Por que os 5 errados ficam SEM NCM em vez de "consertados"</h3>
 * <pre>
 *   id 42   ncm=7892946398128  "fogao itaglass plus 5q"  → é o EAN digitado no campo do NCM
 *   id 1063 ncm=852910         "ANTENA VINVENSIS"        → 6 dígitos
 *   id 1064 ncm=8517702        "ANTENA VIVENSIS"         → 7 dígitos
 *   id 1359 ncm=871200         "BICICLETA ARO 16"        → 6 dígitos
 *   id 3491 ncm=841510         "ARCOND SPLIT 12000"      → 6 dígitos
 * </pre>
 * Os quatro curtos são NCM <b>truncados à direita</b> — e não à esquerda como no PALLAS:
 * {@code 8529.10} é antena e o produto é antena, {@code 8712.00} é bicicleta e o produto é
 * bicicleta. Completar com zero à direita produziria {@code 87120000} e {@code 85291000},
 * que não são itens válidos da NCM: a nota sairia com código inexistente e a SEFAZ rejeita.
 * Chutar o item certo ({@code 8712.00.10}?) é adivinhar tributação.
 *
 * <p>Então esses 5 entram <b>sem NCM</b>, e o LC os deixa no NCM fixo (id 1). São 5 produtos
 * para o cliente corrigir na tela — visível e barato — em vez de 5 notas rejeitadas no
 * balcão. <b>Só NCM com 8 dígitos vira cadastro.</b>
 *
 * <p>A {@code tbNcm} da origem é a tabela oficial (10.168 linhas, só código e descrição) e
 * serve para preencher a descrição; as alíquotas IBPT ela não tem.
 */
public class ControlaEstoqueNcmStep extends StepBase {

    static final String CHAVE_MAPA = "mapaNcmControlaEstoque";

    @Override public String getNome() { return "NcmStep"; }

    /**
     * NCM válido para a NF-e: exatamente 8 dígitos. Qualquer outro tamanho devolve "" —
     * ver o javadoc da classe para por que não se completa com zero.
     */
    static String limpar(String raw) {
        String c = ControlaEstoqueUtil.s(raw).replaceAll("[^0-9]", "");
        if (c.length() != 8 || "00000000".equals(c)) return "";
        return c;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        Map<String, String> catalogo = carregarCatalogo(origem);

        int ins = 0, semCatalogo = 0, descartados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT ncm FROM tbProduto WHERE LEN(LTRIM(RTRIM(ISNULL(ncm, '')))) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', ?, 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String bruto = ControlaEstoqueUtil.txt(rs, "ncm");
                String ncm = limpar(bruto);
                if (ncm.isEmpty()) {
                    descartados++;
                    LOG.warning("[ControlaEstoqueNcmStep] NCM descartado (nao tem 8 digitos): [" + bruto + "]");
                    continue;
                }
                if (!vistos.add(ncm)) continue;

                String desc = catalogo.get(ncm);
                if (desc == null) semCatalogo++;

                pst.setString(1, ncm);
                pst.setString(2, desc != null ? fit(desc, 2000) : "");
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tbProduto.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) {
                String c = rm.getString(2);
                if (c != null) mapa.put(c.trim(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[ControlaEstoqueNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[ControlaEstoqueNcmStep] inseridos=" + ins
            + " semDescricaoNoCatalogo=" + semCatalogo
            + " codigosDescartadosPorFormato=" + descartados);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, descartados);
    }

    /** {@code tbNcm} da origem: código de 8 dígitos → descrição. */
    private Map<String, String> carregarCatalogo(Connection origem) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT codigoNcm, MAX(ncmDescricao) AS d FROM tbNcm "
                + "WHERE LEN(LTRIM(RTRIM(ISNULL(codigoNcm, '')))) >= 1 GROUP BY codigoNcm");
            while (rs.next()) {
                String c = limpar(ControlaEstoqueUtil.txt(rs, "codigoNcm"));
                if (c.isEmpty()) continue;
                m.put(c, ControlaEstoqueUtil.txt(rs, "d"));
            }
        } catch (SQLException e) {
            // a tabela é um bônus: sem ela o NCM entra só com o código e a migração segue
            LOG.warning("[ControlaEstoqueNcmStep] catálogo de NCM indisponível: " + e.getMessage());
        } finally { close(rs); close(st); }
        LOG.info("[ControlaEstoqueNcmStep] catálogo da origem: " + m.size() + " NCM");
        return m;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
            "rollback ControlaEstoqueNcmStep");
    }
}
