package br.com.lcsistemas.syspdv.nex.step;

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
import java.util.List;
import java.util.Map;

/**
 * NEX ({@code Produto.nx1}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>Medido no banco de referência (2.377 produtos de uma farmácia): código e descrição em
 * todos, {@code EanGtin} em 2.320, preço em todos, custo unitário e estoque em 1.093.
 *
 * <p><b>Tributação pelo regime, não pela origem.</b> O produto aponta para o grupo tributário
 * por {@code brtrib}, e a tabela {@code BRTrib.nx1} veio <b>vazia</b>: não há CST para migrar.
 * Então o CST sai do regime escolhido no portal — SIMPLES usa a tabela 'B' (CSOSN 102), NORMAL
 * usa a 'A' (CST 00) — e o CFOP acompanha.
 *
 * <p>Categoria, marca e unidade ligam por <b>GUID</b>; quando o cadastro correspondente não
 * existe (é o caso desta base, em que essas tabelas estão vazias), o produto entra sem eles.
 */
public class NexProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;
    private static final int MAX_BARRAS  = 15;
    private static final int MIN_BARRAS  = 8;

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, Object>> linhas = NexUtil.banco(ctx).ler("Produto");

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");
        int[] cstCfop = simples ? resolverSimples(mapaCst) : resolverNormal(mapaCst);
        LOG.info("[NexProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " id_cst=" + cstCfop[0] + " id_cfop=" + cstCfop[1]);

        Map<String, Integer> mapaCat  = mapaGuid(ctx, NexUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaMar  = mapaGuid(ctx, NexUtil.MAPA_MARCA);
        Map<String, Integer> mapaUni  = mapaGuid(ctx, NexUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Object oForn = ctx.get(NexUtil.MAPA_FORNECEDOR);
        Map<Integer, Integer> mapaForn = oForn instanceof Map
            ? (Map<Integer, Integer>) oForn : new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, referencia, "
                + "preco_custo, preco_venda, preco_promocao, estoque, estoque_minimo, local, "
                + "pode_balanca, ativo, observacoes, id_unidade, id_ncm, id_categoria, "
                + "id_fabricante, id_fornecedor, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, " + ID_EMPRESA + ")");

            for (Map<String, Object> r : linhas) {
                String nome = NexUtil.txt(r, "Descricao");
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = NexUtil.txt(r, "Codigo");
                String barras = codigoDeBarras(NexUtil.txt(r, "EanGtin"), codigo);
                String ncm = NexNcmStep.norm(NexUtil.txt(r, "NCM"));

                Integer idUnid = mapaUni.get(NexUtil.txt(r, "uid_unidade"));
                Integer idCat  = mapaCat.get(NexUtil.txt(r, "uid_categoria"));
                Integer idMar  = mapaMar.get(NexUtil.txt(r, "uid_marca"));
                Integer idNcm  = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idForn = mapaForn.get(NexUtil.inteiro(r, "Fornecedor"));

                boolean ativo = !NexUtil.flag(r, "Inativo");
                boolean balanca = NexUtil.flag(r, "BalPreco")
                    || NexUtil.flag(r, "PermiteVendaFracionada");

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(barras, MAX_BARRAS));
                    pst.setString(3,  fit(nome, 250));
                    pst.setString(4,  fit(NexUtil.txt(r, "Ref"), 50));
                    pst.setDouble(5,  NexUtil.num(r, "CustoUnitario"));
                    pst.setDouble(6,  NexUtil.num(r, "Preco"));
                    pst.setDouble(7,  NexUtil.num(r, "PrecoPromo"));
                    pst.setDouble(8,  NexUtil.num(r, "EstoqueAtual"));
                    pst.setDouble(9,  NexUtil.num(r, "EstoqueMin"));
                    pst.setString(10, fit(NexUtil.txt(r, "Localizacao"), 30));
                    pst.setString(11, balanca ? "S" : "N");
                    pst.setString(12, ativo ? "1" : "0");
                    pst.setString(13, observacao(r));
                    setIntOrNull(pst, 14, idUnid);
                    setIntOrNull(pst, 15, idNcm);
                    setIntOrNull(pst, 16, idCat);
                    setIntOrNull(pst, 17, idMar);
                    setIntOrNull(pst, 18, idForn);
                    setIntOrNull(pst, 19, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(20, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NexProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo produto: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O lote e a validade do NEX não têm coluna no produto do LC: ficam na observação. */
    static String observacao(Map<String, Object> r) {
        StringBuilder sb = new StringBuilder();
        String lote = NexUtil.txt(r, "NumeroLote");
        String val  = NexUtil.txt(r, "DataValidade");
        String anvisa = NexUtil.txt(r, "ProdAnvisa");
        if (!lote.isEmpty()) sb.append("LOTE: ").append(lote).append('\n');
        if (!val.isEmpty())  sb.append("VALIDADE: ").append(val).append('\n');
        if (!anvisa.isEmpty()) sb.append("ANVISA: ").append(anvisa).append('\n');
        return sb.length() == 0 ? "" : sb.append("MIGRACAO NEX").toString();
    }

    /**
     * O EAN quando houver; senão o próprio código, e só se tiver cara de código de barras.
     *
     * <p>Código curto é numeração interna do cadastro — gravar isso em {@code codigo_barras}
     * faria o PDV bipar o produto errado.
     */
    static String codigoDeBarras(String ean, String codigo) {
        String a = NexUtil.digitos(ean);
        if (a.length() >= MIN_BARRAS && a.length() <= MAX_BARRAS) return a;
        String b = NexUtil.digitos(codigo);
        if (b.length() >= MIN_BARRAS && b.length() <= MAX_BARRAS) return b;
        return "";
    }

    /** SIMPLES: sem CST na origem, vale o CSOSN 102. */
    static int[] resolverSimples(Map<String, Integer> mapaCstB) {
        Integer id = mapaCstB.get("102");
        return new int[]{ id != null ? id.intValue() : -1, CFOP_PADRAO };
    }

    /** NORMAL: sem CST na origem, vale o CST 00. */
    static int[] resolverNormal(Map<String, Integer> mapaCstA) {
        Integer id = mapaCstA.get("00");
        return new int[]{ id != null ? id.intValue() : -1, CFOP_PADRAO };
    }

    /** O CFOP de substituição tributária, para quando a origem passar a trazer CST. */
    static int cfopSt() { return CFOP_ST; }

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
    private static Map<String, Integer> mapaGuid(MigracaoContext ctx, String chave) {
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
