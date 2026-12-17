package br.com.lcsistemas.syspdv.satfacil.step;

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
 * SAT FÁCIL ({@code PRODUTOS}) → {@code lc_sistemas.produto}.
 *
 * <p>MEDIDO na base do cliente em 17/12/2026: 114 produtos, todos {@code ATIVO='S'}.
 *
 * <h3>Decisões que o número da base obrigou</h3>
 *
 * <ul>
 *   <li><b>Código de barras não é EAN.</b> 113 dos 114 valores de {@code CODIGO_BARRAS} são
 *       o próprio {@code CODIGO} interno (1, 2, 5…) e nenhum tem 13 dígitos; a única
 *       exceção, o código 38, traz 152968, que também não é GTIN. Por decisão do Ruan em
 *       17/12/2026 o valor vai mesmo assim para {@code codigo_barras}, e o corretor de GTIN
 *       do {@code AjusteGeralStep} é que decide: reprovado pelo {@code GtinValidator}, ele
 *       sai do campo e vai para {@code referencia}. Nada se perde e o LC não recusa o
 *       cadastro ao salvar.</li>
 *   <li><b>Tributação não vem do produto.</b> {@code PRODUTOS} não tem CST de ICMS nem CFOP.
 *       Existe {@code PERFIL_FISCAL} (4 perfis, ICMS_CST 102/400/500), mas <b>nenhuma coluna
 *       liga produto a perfil</b> — procurado em todas as 172 colunas. Então o CST sai do
 *       REGIME escolhido no portal, como manda o CONTRATO_MIGRACAO.md §5, nunca de
 *       heurística.</li>
 *   <li><b>Origem da mercadoria</b> existe: {@code ORIGEM='0'} nos 114.</li>
 *   <li><b>Estoque</b> fica em {@code PRODUTOS.ESTOQUE_ATUAL} e em
 *       {@code PRODUTOS_ESTOQUE.ESTOQUE_ATUAL}; os dois batem em 114/114, então lê-se o do
 *       cadastro e dispensa-se o JOIN. 86 dos 114 saldos são NEGATIVOS — o
 *       {@code AjusteGeralStep} zera, e o destino fica com 9 produtos com saldo.</li>
 *   <li><b>Descrição ','</b>: 16 produtos têm a descrição gravada como uma vírgula só.
 *       Por decisão do Ruan em 17/12/2026 migram como estão — o defeito é da origem e o
 *       cliente corrige no LC.</li>
 * </ul>
 */
public class SatProdutoStep extends StepBase {

    /** Sem ST. Com ST seria 355 — ver CONTRATO_MIGRACAO.md §5. */
    private static final int CFOP_VENDA = 289;
    private static final int CFOP_ST    = 355;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mCstA = new HashMap<String, Integer>();
        Map<String, Integer> mCstB = new HashMap<String, Integer>();
        carregarCst(my, mCstA, mCstB);

        Map<String, Integer>  mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer>  mapaUnid = ctx.getMapaUnidade();
        Map<Integer, Integer> mapaCat  = mapaInt(ctx, SatCadastrosStep.MAPA_CATEGORIA);
        Map<Integer, Integer> mapaFab  = mapaInt(ctx, SatCadastrosStep.MAPA_FABRICANTE);
        Map<String, Integer>  mapaCest = mapaStr(ctx, SatCadastrosStep.MAPA_CEST);
        Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();

        Integer idCst  = resolverCst(simples, mCstA, mCstB);
        Integer idCfop = idCst == null ? null : ((idCst == 9 || idCst == 22) ? CFOP_ST : CFOP_VENDA);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, DESCRICAO, CODIGO_BARRAS, CODIGO_NCM, CEST, CODIGO_UNIDADE, "
                + "CODIGO_SECAO, CODIGO_FABRICANTE, CODIGO_FORNECEDOR, VALOR_CUSTO, "
                + "VALOR_VENDA_1, VALOR_VENDA_2, ESTOQUE_ATUAL, ESTOQUE_MINIMO, ORIGEM, "
                + "ATIVO, DATA_CADASTRO, INCLUIR_BALANCA, CONTROLAR_ESTOQUE "
                + "FROM PRODUTOS ORDER BY CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, nome, descricao, codigo_barras, "
                + "datahora_cadastro, preco_custo, custo_medio, preco_venda, preco_venda2, "
                + "estoque, estoque_minimo, origem_produto, ativo, pode_desconto, "
                + "pode_fracionado, pode_balanca, id_fabricante, id_fornecedor, id_ncm, "
                + "id_cest, id_cst, id_cfop, id_unidade, id_categoria, id_subcategoria, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,'S','S',?, ?,?,?,?, ?,?,?,?,1, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                Integer cod = toIntOrNull(rs.getString("CODIGO"));
                String nome = SatCadastrosStep.txt(rs.getString("DESCRICAO"));
                if (cod == null) { contarIgnorados(ctx, 1); continue; }
                // Nome vazio o LC não aceita; a vírgula dos 16 placeholders NÃO é vazio e passa.
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                try {
                    String barras = SatCadastrosStep.somenteDigitos(
                        SatCadastrosStep.txt(rs.getString("CODIGO_BARRAS")));
                    String ncm  = SatCadastrosStep.somenteDigitos(
                        SatCadastrosStep.txt(rs.getString("CODIGO_NCM")));
                    String cest = SatCadastrosStep.somenteDigitos(
                        SatCadastrosStep.txt(rs.getString("CEST")));
                    String sigla = SatCadastrosStep.txt(rs.getString("CODIGO_UNIDADE")).toUpperCase();

                    Integer idCat  = mapaCat.get(SatCadastrosStep.toIntOuZero(rs.getString("CODIGO_SECAO")));
                    Integer idFab  = mapaFab.get(SatCadastrosStep.toIntOuZero(rs.getString("CODIGO_FABRICANTE")));
                    Integer idForn = mapaForn == null ? null
                                   : mapaForn.get(SatCadastrosStep.toIntOuZero(rs.getString("CODIGO_FORNECEDOR")));
                    Integer idNcm  = ncm.isEmpty()  ? null : mapaNcm.get(ncm);
                    Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                    Integer idUnid = sigla.isEmpty() ? null : mapaUnid.get(sigla);

                    pst.setString(1, fit(String.valueOf(cod), 50));
                    pst.setString(2, fit(nome, 250));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(barras, 15));
                    String cad = dataOuVazio(rs.getString("DATA_CADASTRO"));
                    // datahora_cadastro e' datetime: string vazia nao passa no H2.
                    if (cad.isEmpty()) pst.setNull(5, Types.TIMESTAMP);
                    else               pst.setString(5, cad);
                    setDoubleOrNull(pst, 6, SatCadastrosStep.toDoubleOuNull(rs.getString("VALOR_CUSTO")));
                    setDoubleOrNull(pst, 7, SatCadastrosStep.toDoubleOuNull(rs.getString("VALOR_CUSTO")));
                    setDoubleOrNull(pst, 8, SatCadastrosStep.toDoubleOuNull(rs.getString("VALOR_VENDA_1")));
                    setDoubleOrNull(pst, 9, SatCadastrosStep.toDoubleOuNull(rs.getString("VALOR_VENDA_2")));
                    setDoubleOrNull(pst, 10, SatCadastrosStep.toDoubleOuNull(rs.getString("ESTOQUE_ATUAL")));
                    setDoubleOrNull(pst, 11, SatCadastrosStep.toDoubleOuNull(rs.getString("ESTOQUE_MINIMO")));
                    pst.setString(12, origemProduto(rs.getString("ORIGEM")));
                    // ativo e' varchar(1) no destino, nao inteiro.
                    pst.setString(13, "N".equalsIgnoreCase(
                        SatCadastrosStep.txt(rs.getString("ATIVO"))) ? "0" : "1");
                    pst.setString(14, "S".equalsIgnoreCase(
                        SatCadastrosStep.txt(rs.getString("INCLUIR_BALANCA"))) ? "S" : "N");
                    setIntOrNull(pst, 15, idFab);
                    setIntOrNull(pst, 16, idForn);
                    setIntOrNull(pst, 17, idNcm);
                    setIntOrNull(pst, 18, idCest);
                    setIntOrNull(pst, 19, idCst);
                    setIntOrNull(pst, 20, idCfop);
                    setIntOrNull(pst, 21, idUnid);
                    setIntOrNull(pst, 22, idCat);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] codigo=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + cod + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) {
                    try { my.commit(); } catch (SQLException ignored) {}
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /**
     * O CST sai do REGIME, não do produto: a origem não tem CST de ICMS nem liga o produto
     * ao PERFIL_FISCAL. SIMPLES usa a tabela 'B' (CSOSN 102); NORMAL usa a 'A' (CST 00).
     */
    private static Integer resolverCst(boolean simples,
                                       Map<String, Integer> mCstA, Map<String, Integer> mCstB) {
        return simples ? mCstB.get("102") : mCstA.get("00");
    }

    private void carregarCst(Connection my, Map<String, Integer> a, Map<String, Integer> b)
            throws MigracaoException {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod == null) continue;
                cod = cod.trim();
                String tab = rs.getString(3);
                if ("A".equalsIgnoreCase(tab))      a.put(cod, rs.getInt(1));
                else if ("B".equalsIgnoreCase(tab)) b.put(cod, rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
    }

    /** Um dígito de 0 a 8; qualquer outra coisa vira "0" (nacional). */
    static String origemProduto(String bruto) {
        String s = SatCadastrosStep.somenteDigitos(SatCadastrosStep.txt(bruto));
        if (s.length() == 1 && s.charAt(0) >= '0' && s.charAt(0) <= '8') return s;
        return "0";
    }

    /** {@code yyyy-MM-dd} do Firebird; vazio quando não há data. */
    static String dataOuVazio(String bruto) {
        String s = SatCadastrosStep.txt(bruto);
        if (s.length() < 10) return "";
        return s.substring(0, 10);
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Object m = ctx.get(chave);
        return m != null ? (Map<Integer, Integer>) m : new HashMap<Integer, Integer>();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaStr(MigracaoContext ctx, String chave) {
        Object m = ctx.get(chave);
        return m != null ? (Map<String, Integer>) m : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    private static void setDoubleOrNull(PreparedStatement pst, int idx, Double v) throws SQLException {
        if (v != null) pst.setDouble(idx, v); else pst.setNull(idx, Types.DOUBLE);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}
