package br.com.lcsistemas.syspdv.uniplus.step;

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
 * UNIPLUS ({@code produto} &#8904; {@code saldoestoque}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>Tributação pelo regime da tela — o script fazia os dois e um sobrescrevia o outro.</b>
 * O script do setor resolve primeiro o SIMPLES por {@code tributacaosn} na tabela 'B' e <b>logo
 * depois</b> roda o NORMAL por {@code situacaotributaria} na tabela 'A', sobrescrevendo tudo que
 * o primeiro gravou. É exatamente o defeito que o contrato §5 proíbe ("nunca resolva as duas
 * tabelas em sequência deixando a segunda sobrescrever" — foi o defeito do LC WEB). Aqui o regime
 * escolhido na tela decide qual coluna é lida e em qual tabela se procura.
 *
 * <p>Medido em 26/11/2026 na base de referência: {@code tributacaosn} é 102 em 3.251 produtos,
 * <b>500 em 124</b> (substituição tributária, que leva CFOP 355) e NULL em 1;
 * {@code situacaotributaria} é '00' nos 3.376. O de-para do NORMAL é o do script
 * (400 &rarr; 41, 500 &rarr; 60, 102 &rarr; 00, o que não existe na tabela &rarr; 00).
 *
 * <p><b>Estoque: a base não tem.</b> O {@code saldoestoque} traz 2.908 linhas, <b>todas
 * negativas</b> (soma −209.158,09). Não é convenção de sinal: o saldo gravado é igual a
 * {@code entradas − saídas} em 2.908 de 2.908, e o {@code movimentoestoque} tem
 * <b>0,00 de entrada</b> contra 209.158,09 de saída — ou seja, este cliente nunca registrou
 * entrada de mercadoria, só vendeu. O {@code AjusteGeralStep} zera os negativos no fim, então o
 * produto chega com estoque 0. É o que a origem tem.
 *
 * <p><b>Código de barras</b>, seguindo o script: o {@code ean} que só repete o {@code codigo} ou a
 * {@code referencia} não é código de barras e sai (medido: 4 repetem a referência, 0 repetem o
 * código); o que passa de 14 caracteres não cabe no destino e vai para a {@code referencia}
 * (medido: 2 produtos); e a {@code referencia} que acabou igual ao código ou à barra também sai.
 *
 * <p><b>O {@code precominimovenda} NÃO vira {@code preco_venda2}</b>, como o script fazia. Aquilo
 * é um <b>piso</b> de preço, não um segundo preço de venda: jogado no {@code preco_venda2} ele
 * vira uma tabela de preço que o PDV pode usar, e a loja venderia pelo mínimo. O LC não tem
 * coluna de preço mínimo, então a informação fica de fora — perder um piso é inofensivo, vender
 * por ele não é.
 */
public class UniProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;
    /** SCRIPT: o saldo vem da filial 1. Na base de referência só existe a filial 1. */
    private static final int FILIAL = 1;
    /** O destino tem varchar(15); acima disso o código vai para a referência. */
    private static final int MAX_BARRA = 14;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUni  = mapaTexto(ctx, UniUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, UniUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, UniUtil.MAPA_FORNECEDOR);
        Map<String, String>  eanExtra = carregarEanExtra(pg);

        LOG.info("[UniProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | tabela CST '" + (simples ? "B" : "A") + "' com " + mapaCst.size() + " codigo(s)"
            + " | unidades=" + mapaUni.size() + " categorias=" + mapaCat.size()
            + " fornecedores=" + mapaForn.size() + " | EAN extra disponivel para "
            + eanExtra.size() + " produto(s)");

        int ins = 0, ign = 0, err = 0, semBarra = 0, barraDoExtra = 0, barraLonga = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT p.id, p.codigo, p.ean, p.referencia, p.nome, p.nomeecf, p.inativo,"
                + "       p.idfornecedor, p.unidademedida, p.idhierarquia, p.preco, p.precocusto,"
                + "       p.customedio, p.precoultimacompra, p.peso, p.pesoliquido,"
                + "       p.quantidademinima, p.quantidademaxima, p.origem, p.pesavel, p.ncm,"
                + "       p.cest, p.comissao, p.datacadastro, p.cstpis, p.cstcofins,"
                + "       p.aliquotapis, p.aliquotacofins, p.aliquotaicmsinterna,"
                + "       p.situacaotributaria, p.tributacaosn, s.quantidade AS estoque"
                + "  FROM produto p"
                + "  LEFT JOIN saldoestoque s ON s.idproduto = p.id AND s.idfilial = " + FILIAL);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "descricao, preco_venda, preco_compra, preco_custo, custo_medio, estoque, "
                + "estoque_minimo, estoque_max, peso_bruto, peso_liquido, comissao, "
                + "pode_balanca, pode_fracionado, origem_produto, tipo_produto, trib_genero, "
                + "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, "
                + "trib_icmsaliqsaida, datahora_cadastro, ativo, id_unidade, id_categoria, "
                + "id_fornecedor, id_ncm, id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,'PRODUTO',?, "
                + "?,?,?,?,?, ?,?, ?,?,?, ?,?, ?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = UniUtil.txt(rs, "nome");
                String nomeEcf = UniUtil.txt(rs, "nomeecf");
                if (nome.isEmpty()) nome = nomeEcf;              // SCRIPT: cai para o nome do ECF
                if (nome.isEmpty()) { ign++; continue; }

                String idProduto = UniUtil.txt(rs, "id");
                String codigo = UniUtil.txt(rs, "codigo");
                String[] barraRef = resolverBarra(UniUtil.txt(rs, "ean"),
                                                  UniUtil.txt(rs, "referencia"), codigo,
                                                  eanExtra.get(idProduto));
                if (barraRef[0].isEmpty()) semBarra++;
                if (barraRef[2].equals("extra")) barraDoExtra++;
                if (barraRef[2].equals("longa")) barraLonga++;

                String ncm = UniUtil.ncm(UniUtil.txt(rs, "ncm"));
                String cest = UniUtil.cest(UniUtil.txt(rs, "cest"));

                Integer idUni = mapaUni.get(UniUtil.upper(rs, "unidademedida"));
                Integer idCat = mapaCat.get(UniUtil.txt(rs, "idhierarquia"));
                Integer idForn = mapaForn.get(UniUtil.txt(rs, "idfornecedor"));
                Integer idNcm = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);

                int[] cstCfop = resolver(
                    UniUtil.txt(rs, simples ? "tributacaosn" : "situacaotributaria"),
                    mapaCst, simples);
                boolean balanca = UniUtil.inteiro(rs, "pesavel") == 1;

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(barraRef[0], 15));
                    pst.setString(3,  fit(barraRef[1], 50));
                    pst.setString(4,  fit(nome, 250));
                    pst.setString(5,  fit(nomeEcf, 250));
                    pst.setDouble(6,  UniUtil.clamp(rs.getDouble("preco")));
                    pst.setDouble(7,  UniUtil.clamp(rs.getDouble("precoultimacompra")));
                    pst.setDouble(8,  UniUtil.clamp(rs.getDouble("precocusto")));
                    pst.setDouble(9,  UniUtil.clamp(rs.getDouble("customedio")));
                    pst.setDouble(10, UniUtil.clamp(rs.getDouble("estoque")));
                    pst.setDouble(11, UniUtil.clamp(rs.getDouble("quantidademinima")));
                    pst.setDouble(12, UniUtil.clamp(rs.getDouble("quantidademaxima")));
                    pst.setDouble(13, UniUtil.clamp(rs.getDouble("peso")));
                    pst.setDouble(14, UniUtil.clamp(rs.getDouble("pesoliquido")));
                    pst.setDouble(15, UniUtil.clamp(rs.getDouble("comissao")));
                    pst.setString(16, balanca ? "S" : "N");
                    pst.setString(17, balanca ? "S" : "N");
                    pst.setString(18, origem(UniUtil.txt(rs, "origem")));
                    pst.setString(19, ncm.isEmpty() ? "" : ncm.substring(0, 2));  // trib_genero
                    pst.setString(20, fit(UniUtil.txt(rs, "cstpis"), 2));
                    pst.setDouble(21, UniUtil.clamp(rs.getDouble("aliquotapis")));
                    pst.setString(22, fit(UniUtil.txt(rs, "cstcofins"), 2));
                    pst.setDouble(23, UniUtil.clamp(rs.getDouble("aliquotacofins")));
                    pst.setDouble(24, UniUtil.clamp(rs.getDouble("aliquotaicmsinterna")));
                    pst.setString(25, UniUtil.data(rs, "datacadastro"));
                    pst.setString(26, UniUtil.inteiro(rs, "inativo") == 0 ? "1" : "0");
                    setIntOrNull(pst, 27, idUni);
                    setIntOrNull(pst, 28, idCat);
                    setIntOrNull(pst, 29, idForn);
                    setIntOrNull(pst, 30, idNcm);
                    setIntOrNull(pst, 31, idCest);
                    setIntOrNull(pst, 32, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(33, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[UniProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[UniProdutoStep] " + ins + " produto(s); " + semBarra + " sem codigo de barras, "
            + barraDoExtra + " com barra vinda do produtoean, " + barraLonga
            + " com barra longa movida para a referencia.");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * A regra de código de barras do SCRIPT, em três passos.
     *
     * @return {@code [codigo_barras, referencia, motivo]}, onde motivo é "" / "extra" / "longa"
     */
    static String[] resolverBarra(String eanBruto, String refBruto, String codigo, String eanExtra) {
        String ean = eanBruto == null ? "" : eanBruto.trim();
        String ref = refBruto == null ? "" : refBruto.trim();
        String cod = codigo == null ? "" : codigo.trim();
        String motivo = "";

        // 1-2. SCRIPT: o ean que so' repete a referencia ou o codigo nao e' codigo de barras
        if (!ean.isEmpty()
            && (semZeros(ean).equals(semZeros(ref)) || semZeros(ean).equals(semZeros(cod)))) {
            ean = "";
        }
        // 3. SCRIPT: completa pelo produtoean quando o produto nao tem barra propria
        if (ean.isEmpty() && eanExtra != null && !eanExtra.trim().isEmpty()) {
            ean = eanExtra.trim();
            motivo = "extra";
        }
        // 4. SCRIPT: barra que nao cabe no destino vira referencia
        String barra = ean;
        if (ean.length() > MAX_BARRA) {
            barra = "";
            ref = ean;
            motivo = "longa";
        }
        // 5. SCRIPT: referencia que so' repete a barra ou o codigo nao serve de referencia
        if (!ref.isEmpty() && (ref.equals(barra) || ref.equals(cod))) ref = "";

        return new String[]{ barra, ref, motivo };
    }

    /** SCRIPT: {@code trim(leading 0 from ...)} — o zero à esquerda não distingue dois códigos. */
    static String semZeros(String v) {
        if (v == null) return "";
        String s = v.trim();
        int i = 0;
        while (i < s.length() - 1 && s.charAt(i) == '0') i++;
        return s.substring(i);
    }

    /** A origem do produto (0 = nacional); vazio vira 0. */
    static String origem(String raw) {
        String so = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        return so.isEmpty() ? "0" : so.substring(0, 1);
    }

    /**
     * O de-para do NORMAL, do SCRIPT: {@code 400 → 41}, {@code 500 → 60}, {@code 102 → 00}, e o
     * que não existe na tabela 'A' do destino → {@code 00}.
     */
    static String cstDoCodigo(String bruto, Map<String, Integer> mapaCst) {
        String so = bruto == null ? "" : bruto.replaceAll("[^0-9]", "");
        if (so.isEmpty()) return "00";
        if ("400".equals(so)) return "41";
        if ("500".equals(so)) return "60";
        if ("102".equals(so)) return "00";
        if (so.length() == 1) so = "0" + so;
        return mapaCst.containsKey(so) ? so : "00";
    }

    /** O par {id_cst, id_cfop} para o regime escolhido na tela. */
    static int[] resolver(String bruto, Map<String, Integer> mapaCst, boolean simples) {
        String alvo;
        if (simples) {
            String so = bruto == null ? "" : bruto.replaceAll("[^0-9]", "");
            alvo = so.isEmpty() ? "102" : so;                 // SCRIPT: vazio/NULL vira 102
            if (!mapaCst.containsKey(alvo)) alvo = "102";
        } else {
            alvo = cstDoCodigo(bruto, mapaCst);
            if (!mapaCst.containsKey(alvo)) alvo = "00";
        }
        Integer id = mapaCst.get(alvo);
        boolean st = "500".equals(alvo) || "201".equals(alvo) || "202".equals(alvo)
                  || "203".equals(alvo) || "60".equals(alvo) || "10".equals(alvo)
                  || "70".equals(alvo);
        return new int[]{ id != null ? id.intValue() : -1, st ? CFOP_ST : CFOP_PADRAO };
    }

    /**
     * {@code produtoean.idproduto → primeiro EAN}.
     *
     * <p><b>O que este step NÃO faz, de propósito:</b> o script do setor, além de completar a
     * barra vazia, <b>cria um produto NOVO para cada EAN extra</b> do {@code produtoean} (é o
     * segundo INSERT gigante dele). Na base de referência a tabela tem <b>0 linhas</b>, então
     * isso não teria o que exercitar — e clonar produto sem nunca ter visto o caso duplicaria o
     * catálogo de um cliente se a regra estivesse errada. Fica como lacuna conhecida: quando
     * chegar base com {@code produtoean} preenchido, implementar com dado real para provar.
     */
    private Map<String, String> carregarEanExtra(Connection pg) {
        Map<String, String> mapa = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT idproduto, MIN(ean) AS ean FROM produtoean"
                + " WHERE ean IS NOT NULL AND LENGTH(TRIM(ean)) > 0 GROUP BY idproduto");
            while (rs.next()) mapa.put(UniUtil.txt(rs, "idproduto"), UniUtil.txt(rs, "ean"));
        } catch (SQLException e) {
            LOG.warning("[UniProdutoStep] lendo produtoean: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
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
