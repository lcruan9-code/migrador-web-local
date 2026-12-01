package br.com.lcsistemas.syspdv.imendes.step;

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
 * iMendes ({@code ESTOQUE} + {@code EST_TRIBUTACAO}) → {@code lc_sistemas.produto}.
 *
 * <p><b>Cada produto pertence a uma loja.</b> Por decisão do operador em 30/11/2026 o cadastro
 * NÃO é unificado entre as empresas: o produto entra com o {@code id_empresa} da base de onde
 * veio, e o mesmo item vendido nas duas lojas vira dois cadastros. A medição dá razão à
 * escolha — entre as 2.660 linhas da ALZEMIR e as 498 da PARAISO há apenas <b>3 códigos de
 * barras e 1 nome em comum</b>, então não havia catálogo compartilhado a preservar.
 *
 * <p><b>O estoque do produto é o da sua própria loja</b>, e o mesmo saldo é gravado em
 * {@code estoquesaldo} pelo {@link ImendesEstoqueStep}, com a empresa e o local certos.
 *
 * <p>Pontos do schema que não se adivinham:
 * <ul>
 *   <li><b>Preço é BIGINT com escala −10</b> no iMendes ({@code PRECO_VENDA} de R$ 30,00 vem
 *       como {@code 30.0000000000}). O driver devolve a escala junto, então
 *       {@code getDouble} já entrega o valor certo — mas quem for conferir à mão no isql vê
 *       dez casas decimais e precisa saber disso. {@code QTD} tem escala −4.</li>
 *   <li><b>{@code PRECO_CUSTO_MEDIO} e {@code PRECO_ULTIMA_COMPRA} estão zerados nas duas
 *       bases</b> (0 linhas preenchidas). O custo que existe é o {@code PRECO_CUSTO}, e é ele
 *       que vai para {@code preco_custo} e {@code custo_medio} — o custo médio é
 *       <b>aproximação</b>, não dado da origem.</li>
 *   <li><b>{@code BARRAS} não é código de barras na PARAISO.</b> Lá são 484 valores de até 3
 *       caracteres ("315", "1000") — número de etiqueta interna; só 8 têm 13 dígitos. Na
 *       ALZEMIR são 2.615 EAN-13 de verdade. O campo é gravado como veio e o corretor de GTIN
 *       do {@code AjusteGeralStep} realoca o que não for escaneável, que é o comportamento
 *       padrão da casa.</li>
 *   <li><b>A tabela {@code ESTOQUE_BARRAS} é ignorada.</b> Tem 1 linha na ALZEMIR e 0 na
 *       PARAISO, e essa única linha <b>contradiz</b> o {@code ESTOQUE.BARRAS} do mesmo produto
 *       (código 55: 7897723052156 contra 7892023030125). Uma linha não sustenta um de-para.</li>
 *   <li><b>Não há fornecedor nem CEST.</b> {@code FORNECEDORES}, {@code EST_FORNECEDORES} e
 *       {@code FORNECEDOR_COMPRAS} têm 0 linhas nas duas bases, e o {@code CEST} de
 *       {@code EST_TRIBUTACAO} é {@code '0000000'} em 100% das linhas — preenchimento, não
 *       dado.</li>
 * </ul>
 *
 * <p><b>Tributação pelo regime</b> (contrato §5): o SIMPLES lê {@code EST_TRIBUTACAO.CSOSN} na
 * tabela 'B' do LC; o NORMAL lê {@code EST_TRIBUTACAO.ST} na tabela 'A'. Nunca as duas em
 * sequência. As duas lojas são CRT 1, mas quem manda é o regime escolhido no portal.
 */
public class ImendesProdutoStep extends StepBase {

    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    /** Chave de contexto: mapa "empresa:CODIGO" → produto.id, para o step de estoque. */
    static final String CHAVE_MAPA_PRODUTO = "imendesMapaProduto";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int empresa = ImendesEmpresaStep.empresaAtual(ctx);

        if (empresa == 1) {
            exec(my, "DELETE FROM lc_sistemas.produto");
            execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
                "reset AI produto");
        }

        boolean simples = ehSimples(ctx);
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");
        Map<String, Integer> mapaNcm = ImendesNcmStep.mapaNcm(ctx);
        Map<String, Integer> mapaUni = ImendesUnidadeStep.mapaUnidade(ctx);
        Map<String, Integer> mapaProduto = mapaProduto(ctx);

        LOG.info("[ImendesProdutoStep] empresa " + empresa + " | regime "
            + (simples ? "SIMPLES (CSOSN, tabela B)" : "NORMAL (CST, tabela A)")
            + " | " + mapaCst.size() + " codigo(s) na tabela de CST do LC.");

        int ins = 0, err = 0, comSt = 0, semSaldo = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            st.setFetchSize(500);
            rs = st.executeQuery(
                "SELECT e.CODIGO, e.BARRAS, e.NOME, e.NCM, e.UND_V, e.ATIVO, e.QTD,"
                + "       e.PRECO_CUSTO, e.PRECO_VENDA,"
                + "       t.ST AS TRIB_ST, t.CSOSN AS TRIB_CSOSN"
                + "  FROM ESTOQUE e"
                + "  LEFT JOIN EST_TRIBUTACAO t ON t.CODIGO = e.CODIGO"
                + " ORDER BY e.CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
                + "codigo, codigo_barras, nome, descricao, ativo, pode_balanca, pode_fracionado,"
                + " preco_custo, custo_medio, preco_compra, preco_venda, estoque,"
                + " id_ncm, id_unidade, id_cst, id_cfop, id_empresa)"
                + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int codigo = rs.getInt("CODIGO");
                String nome = ImendesUtil.txt(rs, "NOME");
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String barras = ImendesUtil.txt(rs, "BARRAS");
                String ncm    = ImendesUtil.ncm(ImendesUtil.txt(rs, "NCM"));
                String und    = ImendesUtil.txt(rs, "UND_V").toUpperCase();
                boolean ativo = !"0".equals(ImendesUtil.txt(rs, "ATIVO"));

                double custo = ImendesUtil.real(rs.getDouble("PRECO_CUSTO"));
                double venda = ImendesUtil.real(rs.getDouble("PRECO_VENDA"));

                // O item genérico de balcão entra com saldo ZERO — ver ImendesUtil.
                double saldo = (codigo == ImendesUtil.CODIGO_GENERICO)
                             ? 0 : ImendesUtil.saldo(rs.getDouble("QTD"));
                if (codigo == ImendesUtil.CODIGO_GENERICO) semSaldo++;

                String cstBruto = simples ? ImendesUtil.txt(rs, "TRIB_CSOSN")
                                          : ImendesUtil.txt(rs, "TRIB_ST");
                int[] cstCfop = resolver(cstBruto, mapaCst, simples);
                if (cstCfop[1] == CFOP_ST) comSt++;

                Integer idNcm = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idUni = und.isEmpty() ? null : mapaUni.get(und);

                try {
                    pst.setString(1, fit(String.valueOf(codigo), 50));
                    pst.setString(2, fit(barras, 15));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(nome, 250));
                    pst.setInt(5, ativo ? 1 : 0);
                    pst.setString(6, "N");                  // pode_balanca
                    pst.setString(7, "N");                  // pode_fracionado
                    pst.setDouble(8, custo);                // preco_custo
                    pst.setDouble(9, custo);                // custo_medio (aproximação)
                    pst.setDouble(10, custo);               // preco_compra
                    pst.setDouble(11, venda);
                    pst.setDouble(12, saldo);
                    setIntOrNull(pst, 13, idNcm);
                    setIntOrNull(pst, 14, idUni);
                    setIntOrNull(pst, 15, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(16, cstCfop[1]);
                    pst.setInt(17, empresa);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        mapaProduto.put(empresa + ":" + codigo, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ImendesProdutoStep] empresa=" + empresa + " CODIGO=" + codigo
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto empresa=" + empresa + " CODIGO=" + codigo
                        + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA_PRODUTO, mapaProduto);
        LOG.info("[ImendesProdutoStep] empresa " + empresa + ": " + ins + " produto(s), "
            + comSt + " com substituicao tributaria (CFOP " + CFOP_ST + "), "
            + semSaldo + " com saldo zerado por ser item generico de balcao.");
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /**
     * Código fiscal da origem → {@code id_cst} do LC e o CFOP que o acompanha.
     *
     * <p>Quando o código não existe na tabela do regime, cai no neutro — {@code 102} no SIMPLES
     * e {@code 00} no NORMAL —, que é o mesmo caminho usado nos outros sistemas: produto sem
     * tributação não entra no PDV.
     */
    static int[] resolver(String bruto, Map<String, Integer> mapaCst, boolean simples) {
        String alvo = ImendesUtil.digitos(bruto);
        // CSOSN tem 3 dígitos (101..900) e CST tem 2 (00..90). O iMendes grava o CSOSN com
        // QUATRO ("0102", "2500"): o primeiro dígito é prefixo interno dele, e o CSOSN são os
        // 3 últimos.
        //
        // MEDIÇÃO que prova o corte (ALZEMIR, 30/11/2026): "2500" (1.973 linhas) + "0500"
        // (544) = 2.517, e a mesma base tem 2.521 produtos com CST "060" e 2.521 com
        // TIPO_TRIBUTACAO = "Substituição Tributária". Ou seja, "2500" É o CSOSN 500 — tratá-lo
        // como código desconhecido jogaria 1.973 produtos na tributação normal, e o PDV
        // cobraria ICMS de mercadoria já retida.
        if (simples && alvo.length() == 4) alvo = alvo.substring(1);
        if (!simples && alvo.length() == 3 && alvo.charAt(0) == '0') alvo = alvo.substring(1);

        String neutro = simples ? "102" : "00";
        if (alvo.isEmpty() || !mapaCst.containsKey(alvo)) alvo = neutro;
        Integer id = mapaCst.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1,
                          ehSubstituicao(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /** Os códigos que indicam mercadoria já tributada por substituição. */
    static boolean ehSubstituicao(String codigo) {
        return "10".equals(codigo) || "30".equals(codigo) || "60".equals(codigo)
            || "70".equals(codigo) || "201".equals(codigo) || "202".equals(codigo)
            || "203".equals(codigo) || "500".equals(codigo);
    }

    static boolean ehSimples(MigracaoContext ctx) {
        String r = ctx.getConfig().getRegimeTributario();
        return r == null || !r.trim().toUpperCase().startsWith("NORMAL");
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
    static Map<String, Integer> mapaProduto(MigracaoContext ctx) {
        Object v = ctx.get(CHAVE_MAPA_PRODUTO);
        if (v instanceof Map) return (Map<String, Integer>) v;
        Map<String, Integer> m = new HashMap<String, Integer>();
        ctx.put(CHAVE_MAPA_PRODUTO, m);
        return m;
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
            "rollback ImendesProdutoStep");
    }
}
