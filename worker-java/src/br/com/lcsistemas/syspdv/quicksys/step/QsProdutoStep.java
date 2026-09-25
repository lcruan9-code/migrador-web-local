package br.com.lcsistemas.syspdv.quicksys.step;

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
 * QUICKSYS ({@code safpro} ⋈ {@code safctb} ⋈ {@code safqdt}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT: {@code auto_increment = 100000}, {@code where length(trim(despro))>=1}.
 *
 * <p><b>Tributação.</b> O produto não guarda CST: ele aponta para um grupo tributário
 * ({@code CODCTB → safctb}), e é de lá que saem PIS, COFINS, IPI e o CSOSN
 * ({@code CODCST_SAI}). O script confere {@code codemp = 1} nesse join — a origem é
 * multiempresa. Alíquota de PIS/COFINS entra multiplicada por 100, como no script (que deixou
 * a nota "ANALISAR"): na base de referência as duas são zero, então não dá para confirmar a
 * escala com dado real — se algum cliente vier com PIS 1,65 gravado como 0,0165, é aqui.
 *
 * <p><b>Estoque.</b> Vem de {@code safqdt.CCU001} (o primeiro centro de custo), somado por
 * produto. O script faz um JOIN simples; somar evita duplicar o produto se a origem tiver uma
 * linha por empresa — na base de referência é uma linha por produto, mas a tabela tem
 * {@code CODEMP}.
 */
public class QsProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    /** SCRIPT: {@code pis * 100} e {@code cofins * 100}. */
    private static final double ESCALA_PIS_COFINS = 100.0;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = mapaTexto(ctx, QsUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, QsCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaSub  = mapaTexto(ctx, QsSubcategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaFab  = mapaTexto(ctx, QsFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, QsFornecedorStep.CHAVE_MAPA);

        LOG.info("[QsProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL"));

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT p.CODPRO, p.DESPRO, p.NUMFRN, p.COMPLEMENT, p.CUSCPA, p.CUSMED, p.CUSPRO, "
                + "p.LOCPRO, p.ORMERC, p.EAN, p.ATIVO, p.SERVICO, p.DESCPROD, p.DATCAD, "
                + "p.CODANVISA, p.VLPRO, p.CODFRN, p.CODGPR, p.CODCVE, p.CODNCM, p.CODCEST, "
                + "p.UNIPRO, p.MARCA, "
                + "t.PIS, t.CSTPIS, t.COFINS, t.CSTCOF, t.ALIIPI, t.CSTIPI, t.CODCST_SAI, "
                + "(SELECT SUM(q.CCU001) FROM safqdt q WHERE q.CODPRO = p.CODPRO) AS ESTOQUE "
                + "FROM safpro p "
                + "LEFT JOIN safctb t ON t.CODCTB = p.CODCTB AND t.CODEMP = " + QsUtil.EMPRESA_ORIGEM
                + " WHERE CHAR_LENGTH(TRIM(p.DESPRO)) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, nome, referencia, descricao, "
                + "preco_compra, custo_medio, preco_custo, local, origem_produto, codigo_barras, "
                + "ativo, tipo_produto, desconto_max, datahora_cadastro, rms_med, preco_venda, "
                + "estoque, trib_pisaliqsaida, trib_pissaida, trib_cofinsaliqsaida, "
                + "trib_cofinssaida, trib_ipialiqsaida, trib_ipisaida, id_fornecedor, "
                + "id_categoria, id_subcategoria, id_cst, id_cfop, id_ncm, id_cest, id_unidade, "
                + "id_fabricante, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = QsUtil.txt(rs.getString("DESPRO"));
                if (nome.isEmpty()) { ign++; continue; }

                String ncm  = QsNcmStep.norm(rs.getString("CODNCM"));
                String cest = QsCestStep.norm(rs.getString("CODCEST"));

                Integer idNcm  = ncm.isEmpty()  ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idUnid = mapaUnid.get(QsUtil.unidade(rs.getString("UNIPRO")));
                Integer idCat  = mapaCat.get(QsUtil.txt(rs.getString("CODGPR")));
                Integer idSub  = mapaSub.get(QsUtil.txt(rs.getString("CODCVE")));
                Integer idFab  = mapaFab.get(QsUtil.txt(rs.getString("MARCA")).toUpperCase());
                Integer idForn = mapaForn.get(QsUtil.txt(rs.getString("CODFRN")));

                String csosn = QsUtil.txt(rs.getString("CODCST_SAI"));
                int[] cstCfop = simples ? resolverSimples(csosn, mapaCst)
                                        : resolverNormal(csosn, mapaCst);
                boolean servico = "1".equals(QsUtil.txt(rs.getString("SERVICO")));

                try {
                    pst.setString(1,  fit(QsUtil.txt(rs.getString("CODPRO")), 50));
                    pst.setString(2,  fit(nome, 250));
                    pst.setString(3,  fit(QsUtil.txt(rs.getString("NUMFRN")), 50));
                    pst.setString(4,  fit(QsUtil.txt(rs.getString("COMPLEMENT")), 250));
                    pst.setDouble(5,  numBR(rs, "CUSCPA"));
                    pst.setDouble(6,  numBR(rs, "CUSMED"));
                    pst.setDouble(7,  numBR(rs, "CUSPRO"));
                    pst.setString(8,  fit(QsUtil.txt(rs.getString("LOCPRO")), 30));
                    pst.setString(9,  fit(origemMercadoria(rs.getString("ORMERC")), 1));
                    pst.setString(10, fit(QsUtil.txt(rs.getString("EAN")), 15));
                    pst.setString(11, QsUtil.ativo(rs.getString("ATIVO")) ? "1" : "0");
                    if (servico) pst.setString(12, "SERVICO"); else pst.setNull(12, Types.VARCHAR);
                    pst.setDouble(13, numBR(rs, "DESCPROD"));
                    pst.setString(14, QsUtil.dataHora(rs, "DATCAD"));
                    pst.setString(15, fit(QsUtil.txt(rs.getString("CODANVISA")), 20));
                    pst.setDouble(16, numBR(rs, "VLPRO"));
                    pst.setDouble(17, numBR(rs, "ESTOQUE"));
                    pst.setDouble(18, numBR(rs, "PIS") * ESCALA_PIS_COFINS);
                    pst.setString(19, fit(QsUtil.txt(rs.getString("CSTPIS")), 2));
                    pst.setDouble(20, numBR(rs, "COFINS") * ESCALA_PIS_COFINS);
                    pst.setString(21, fit(QsUtil.txt(rs.getString("CSTCOF")), 2));
                    pst.setDouble(22, numBR(rs, "ALIIPI"));
                    pst.setString(23, fit(QsUtil.txt(rs.getString("CSTIPI")), 2));
                    setIntOrNull(pst, 24, idForn);
                    setIntOrNull(pst, 25, idCat);
                    setIntOrNull(pst, 26, idSub);
                    setIntOrNull(pst, 27, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(28, cstCfop[1]);
                    setIntOrNull(pst, 29, idNcm);
                    setIntOrNull(pst, 30, idCest);
                    setIntOrNull(pst, 31, idUnid);
                    setIntOrNull(pst, 32, idFab);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[QsProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo safpro: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code ORMERC} é double na origem ("0.0000"); no LC é um dígito. */
    static String origemMercadoria(String raw) {
        String v = QsUtil.txt(raw);
        int ponto = v.indexOf('.');
        if (ponto >= 0) v = v.substring(0, ponto);
        v = v.replaceAll("[^0-9]", "");
        return v.isEmpty() ? "0" : v.substring(v.length() - 1);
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

    /**
     * SIMPLES (tabela 'B'): a escada do script — 0/10/20 viram 102, 40/50/51 viram 300, 60 vira
     * 500, 90 vira 900, e o que não existir na tabela cai em 102. O CSOSN "00" do banco de
     * referência entra por aqui como 0 e vira 102.
     */
    static int[] resolverSimples(String csosn, Map<String, Integer> mapaCstB) {
        String v = normalizar(csosn);
        String alvo;
        if (v.isEmpty() || v.equals("10") || v.equals("20"))         alvo = "102";
        else if (v.equals("40") || v.equals("50") || v.equals("51")) alvo = "300";
        else if (v.equals("60"))                                     alvo = "500";
        else if (v.equals("90"))                                     alvo = "900";
        else                                                         alvo = v;
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    /** NORMAL (tabela 'A'): 400 vira 41, 500 vira 60, 102 vira 00, e o resto cai em 00. */
    static int[] resolverNormal(String csosn, Map<String, Integer> mapaCstA) {
        String v = normalizar(csosn);
        String alvo;
        if (v.isEmpty() || v.equals("102")) alvo = "00";
        else if (v.equals("400"))           alvo = "41";
        else if (v.equals("500"))           alvo = "60";
        else                                alvo = v.length() == 1 ? "0" + v : v;
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    /** SCRIPT: {@code case csosn when 60 then 355 when 500 then 355 else 289 end}. */
    private static int cfop(String alvo) {
        return ("500".equals(alvo) || "60".equals(alvo)) ? CFOP_ST : CFOP_PADRAO;
    }

    /** Só dígitos, sem zeros à esquerda ("00" → "", "060" → "60"). */
    static String normalizar(String raw) {
        if (raw == null) return "";
        String v = raw.trim().replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() && v.charAt(i) == '0') i++;
        return v.substring(i);
    }

    @SuppressWarnings("unchecked")
    static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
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
