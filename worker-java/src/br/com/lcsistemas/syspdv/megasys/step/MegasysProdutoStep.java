package br.com.lcsistemas.syspdv.megasys.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * MEGASYS ({@code PRODUTOS}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>Sem NCM e sem CEST, porque a origem não tem.</b> Medido em 24/11/2026 na base DROGA MELO:
 * {@code PRO_NCM_SH} é zeros nos <b>10.825</b> produtos ("00000000" em 10.816, e as outras 9 são
 * zeros com 6, 7 ou 9 dígitos) e {@code PRO_CEST} está <b>vazio nos 10.825</b>. As tabelas
 * {@code NCM} (10.434 linhas) e {@code CEST} (1.027) existem como <i>catálogo do sistema</i>, mas
 * nenhum produto chega nelas — e {@code NCM_CST} está vazio em todas as linhas. Por isso não há
 * {@code NcmStep} nem {@code CestStep} neste pacote: encher o LC com 10 mil NCMs que nenhum
 * produto usa é ruído, não migração. O {@code id_ncm}, o {@code id_cest} e o {@code trib_genero}
 * saem vazios, e quem preenche é o saneamento fiscal do LC depois.
 *
 * <p><b>Tributação pelo regime da tela, nunca por heurística</b> (regra do contrato). O
 * {@code PRO_CST} da origem só tem conteúdo em <b>900</b> produtos (valor '102', que é CSOSN) e é
 * NULL nos outros 9.925 — ou seja, a origem praticamente não informa tributação. No
 * <b>SIMPLES</b> o alvo é a tabela 'B' (CSOSN) e o padrão é 102; no <b>NORMAL</b> é a tabela 'A'
 * (CST), onde CSOSN não existe: 500 vira 60 (substituição tributária) e o resto cai em 00.
 * O CFOP acompanha: 355 quando há ST, 289 no resto.
 *
 * <p><b>Estoque do próprio cadastro.</b> {@code PRO_ESTOQ1} soma 13.165,86 e bate com a
 * {@code PRODUTOS_ESTOQUE} (10.792 linhas, todas com {@code PRE_EST} = 1) em <b>todos</b> os
 * produtos — então não vale um JOIN a mais. Há saldo negativo (produto 10216 com -1,000); quem
 * zera é o {@code AjusteGeralStep}, no fim, para todos os sistemas.
 *
 * <p><b>Todo produto entra ativo.</b> {@code PRO_STATUS} vem 'N' em 741, 'F' em 159, 'D' em 1 e
 * <b>NULL em 9.924</b>, e o banco não tem legenda de nenhum desses valores. Adivinhar qual
 * significa "inativo" sumiria com quase 10 mil produtos da tela do cliente.
 */
public class MegasysProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaUni  = mapaTexto(ctx, MegasysUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, MegasysUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaFab  = mapaTexto(ctx, MegasysUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaForn = mapaTexto(ctx, MegasysUtil.MAPA_FORNECEDOR);

        LOG.info("[MegasysProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | tabela CST '" + (simples ? "B" : "A") + "' com " + mapaCst.size() + " codigo(s)"
            + " | unidades=" + mapaUni.size() + " categorias=" + mapaCat.size()
            + " fabricantes=" + mapaFab.size() + " fornecedores=" + mapaForn.size());

        int ins = 0, ign = 0, err = 0, semBarra = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT PRO_CODIGO, PRO_NOME, PRO_NOME_FISCAL, PRO_COD_BARRA, PRO_GRUPO, "
                + "PRO_MARCA, PRO_UNID, PRO_FORNECEDOR, PRO_CUSTO, PRO_PRECO1, PRO_PRECO2, "
                + "PRO_ESTOQ1, PRO_CST, PRO_CST_ORIGEM, PRO_IPI, PRO_BALANCA, "
                + "PRO_DIAS_VALIDADE FROM PRODUTOS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, descricao, "
                + "preco_compra, preco_custo, custo_medio, preco_venda, preco_venda2, estoque, "
                + "ipi, qtd_diasvalidade, pode_balanca, origem_produto, tipo_produto, "
                + "trib_genero, datahora_cadastro, ativo, id_unidade, id_categoria, "
                + "id_fabricante, id_fornecedor, id_ncm, id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,'PRODUTO', '', NOW(), '1', "
                + "?,?,?,?, NULL, NULL, ?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = MegasysUtil.txt(rs, "PRO_NOME");
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = MegasysUtil.txt(rs, "PRO_CODIGO");
                String barra = MegasysUtil.digitos(MegasysUtil.txt(rs, "PRO_COD_BARRA"));
                if (barra.isEmpty()) semBarra++;

                Integer idUni  = mapaUni.get(MegasysUtil.txt(rs, "PRO_UNID"));
                Integer idCat  = mapaCat.get(MegasysUtil.txt(rs, "PRO_GRUPO"));
                Integer idFab  = mapaFab.get(MegasysUtil.txt(rs, "PRO_MARCA"));
                Integer idForn = mapaForn.get(MegasysUtil.txt(rs, "PRO_FORNECEDOR"));

                double custo = MegasysUtil.clamp(rs.getDouble("PRO_CUSTO"));
                int[] cstCfop = resolver(MegasysUtil.txt(rs, "PRO_CST"), mapaCst, simples);

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(barra, 15));
                    pst.setString(3,  fit(nome, 250));
                    pst.setString(4,  fit(MegasysUtil.txt(rs, "PRO_NOME_FISCAL"), 250));
                    pst.setDouble(5,  custo);                                    // preco_compra
                    pst.setDouble(6,  custo);                                    // preco_custo
                    pst.setDouble(7,  custo);                                    // custo_medio
                    pst.setDouble(8,  MegasysUtil.clamp(rs.getDouble("PRO_PRECO1")));
                    pst.setDouble(9,  MegasysUtil.clamp(rs.getDouble("PRO_PRECO2")));
                    pst.setDouble(10, MegasysUtil.clamp(rs.getDouble("PRO_ESTOQ1")));
                    pst.setDouble(11, MegasysUtil.clamp(rs.getDouble("PRO_IPI")));
                    pst.setString(12, fit(MegasysUtil.txt(rs, "PRO_DIAS_VALIDADE"), 4));
                    pst.setString(13, "S".equalsIgnoreCase(MegasysUtil.txt(rs, "PRO_BALANCA"))
                                      ? "S" : "N");
                    pst.setString(14, origem(MegasysUtil.txt(rs, "PRO_CST_ORIGEM")));
                    setIntOrNull(pst, 15, idUni);
                    setIntOrNull(pst, 16, idCat);
                    setIntOrNull(pst, 17, idFab);
                    setIntOrNull(pst, 18, idForn);
                    setIntOrNull(pst, 19, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(20, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[MegasysProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // Na base de referencia nenhum produto esta' sem barra (10.821 de 10.825 sao numericos
        // puros): numero alto aqui quer dizer base diferente, nao defeito do step.
        LOG.info("[MegasysProdutoStep] " + ins + " produto(s); " + semBarra + " sem codigo de barras.");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A origem do produto (0 = nacional) — a origem grava 0 ou NULL, e NULL vira 0. */
    static String origem(String raw) {
        String so = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        return so.isEmpty() ? "0" : so.substring(0, 1);
    }

    /**
     * O par {id_cst, id_cfop} para o regime escolhido na tela.
     *
     * <p>No SIMPLES o código da origem é procurado como CSOSN na tabela 'B'; não achando, 102.
     * No NORMAL a tabela 'A' não tem CSOSN: só a substituição tributária se traduz (500 &rarr;
     * 60), o resto vai para 00.
     */
    static int[] resolver(String cstOrigem, Map<String, Integer> mapaCst, boolean simples) {
        String so = cstOrigem == null ? "" : cstOrigem.replaceAll("[^0-9]", "");
        String alvo = so.isEmpty() ? (simples ? "102" : "00") : so;
        if (!simples) alvo = "500".equals(alvo) || "60".equals(alvo) ? "60" : "00";
        if (!mapaCst.containsKey(alvo)) alvo = simples ? "102" : "00";
        Integer id = mapaCst.get(alvo);
        boolean st = "500".equals(alvo) || "60".equals(alvo) || "201".equals(alvo);
        return new int[]{ id != null ? id.intValue() : -1, st ? CFOP_ST : CFOP_PADRAO };
    }

    private Map<String, Integer> carregarCst(Connection my, String tabela) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod == null || !tabela.equals(rs.getString(3))) continue;
                mapa.put(cod.trim(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}
