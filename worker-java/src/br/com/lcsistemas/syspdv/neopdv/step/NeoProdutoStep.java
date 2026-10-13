package br.com.lcsistemas.syspdv.neopdv.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NEOPDV ({@code PRODUTO} + {@code PRODUTO_CODOPCIONAL}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>Um produto do LC por código de barras.</b> No NEOPDV o produto é um só e os códigos de
 * barras ficam na {@code PRODUTO_CODOPCIONAL} — no banco de referência são 1.360 códigos para
 * 737 produtos (um produto chega a ter 8). O LC guarda um código de barras por produto, então
 * o produto é repetido, uma linha por código; produto sem nenhum código entra uma vez, sem
 * barras. São 833 produtos &rarr; 1.360 + 96 = 1.456 linhas.
 *
 * <p><b>O estoque fica só na primeira linha.</b> Repetir o produto repetiria o estoque junto e
 * multiplicaria o inventário pelo número de códigos de barras. Mesma regra do SYSPDV.
 *
 * <p><b>Grade.</b> {@code PRODUTO_CODOPCIONAL.CODGRADETAMANHO} é a posição (1..15) dentro da
 * {@code GRADE} do produto, e o nome da posição está em {@code GRADE.P1..P15}; a cor vem da
 * {@code CORES} por {@code CODCOR}. Quando o código de barras tem posição ou cor, o nome do
 * produto no LC ganha o sufixo — é assim que o cliente distingue as variações. Neste banco só
 * o produto 642 (TEMPEROS) usa grade, com 10 posições (OREGANO, COLORAU, LOURO...).
 *
 * <p><b>Tributação pelo regime.</b> A {@code PRODUTO.SITTRIB} chegou vazia nos 833 produtos e
 * a {@code CODALIQUOTA} é 0 em todos: não há CST na origem. Como no ACMIL e no MODERNIZA, todo
 * produto entra com o padrão do regime escolhido na tela (CSOSN 102 no SIMPLES, CST 00 no
 * NORMAL) e CFOP de venda — senão o {@code GrupoTributacaoStep}, que faz
 * {@code INNER JOIN cst ON cst.id = p.id_cst}, não casa com nada e o cliente fica sem grupo.
 */
public class NeoProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** Posições de grade que o NEOPDV suporta ({@code GRADE.P1..P15}). */
    static final int GRADE_POSICOES = 15;
    /** {@code codigo_barras} do LC é varchar(15). */
    private static final int BARRAS_MAX = 15;

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Integer idCst = cstPadrao(my, simples);
        LOG.info("[NeoProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | a origem nao tem CST: todo produto entra com o padrao do regime (id_cst="
            + idCst + ").");

        Map<String, Integer> mUnid = (Map<String, Integer>) mapa(ctx, NeoUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mNcm  = (Map<String, Integer>) mapa(ctx, NeoNcmStep.CHAVE_MAPA);
        Map<Integer, Integer> mCat  = (Map<Integer, Integer>) mapa(ctx, NeoCategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mForn = (Map<Integer, Integer>) mapa(ctx, NeoFornecedorStep.CHAVE_MAPA);

        Map<Integer, String[]> grades = carregarGrades(fb);
        Map<Integer, String> cores = carregarCores(fb);
        Map<Integer, Double> estoques = carregarEstoque(fb);
        Map<Integer, List<Variacao>> variacoes = carregarVariacoes(fb);

        String agora = new java.sql.Timestamp(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CODGRADE, CODDEPARTAMENTO, CODFORNECEDOR, PRECO1, PRECO2, "
                + "PRECO3, PRECO4, CUSTO, CUSTOMEDIO, ESTOQUEMINIMO, COMISSAOVAREJO, PESO, "
                + "CAST(DESCRICAO AS VARCHAR(100) CHARACTER SET OCTETS) AS DESCRICAO, "
                + "CAST(DESCRED AS VARCHAR(100) CHARACTER SET OCTETS) AS DESCRED, "
                + "CAST(UNIDADE AS VARCHAR(10) CHARACTER SET OCTETS) AS UNIDADE, "
                + "CAST(CODNCM AS VARCHAR(20) CHARACTER SET OCTETS) AS CODNCM, "
                + "CAST(ORIGEMPROD AS VARCHAR(3) CHARACTER SET OCTETS) AS ORIGEMPROD, "
                + "CAST(USABALANCA AS VARCHAR(3) CHARACTER SET OCTETS) AS USABALANCA, "
                + "CAST(OBSERVACAO AS VARCHAR(250) CHARACTER SET OCTETS) AS OBSERVACAO "
                + "FROM PRODUTO ORDER BY CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, descricao, "
                + "estoque, estoque_minimo, preco_custo, custo_medio, preco_venda, "
                + "preco_venda2, preco_venda3, preco_venda4, comissao, peso_bruto, "
                + "origem_produto, trib_genero, pode_balanca, datahora_cadastro, ativo, "
                + "id_fornecedor, id_categoria, id_unidade, id_ncm, id_cst, id_cfop, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?, '1', ?,?,?,?,?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                int cod = rs.getInt("CODIGO");
                String nome = octets(rs, "DESCRICAO").toUpperCase();
                if (nome.isEmpty()) { ign++; continue; }

                String ncm = NeoUtil.normNcm(octets(rs, "CODNCM"));
                String[] grade = grades.get(Integer.valueOf(rs.getInt("CODGRADE")));
                Double estoque = estoques.get(Integer.valueOf(cod));
                List<Variacao> lista = variacoes.get(Integer.valueOf(cod));
                if (lista == null || lista.isEmpty()) {
                    lista = new ArrayList<Variacao>();
                    lista.add(new Variacao("", 0, 0));
                }

                boolean primeira = true;
                for (Variacao v : lista) {
                    try {
                        pst.setString(1,  fit(String.valueOf(cod), 50));
                        pst.setString(2,  fit(NeoUtil.barras(v.barras, BARRAS_MAX), BARRAS_MAX));
                        pst.setString(3,  fit(nomeComVariacao(nome, grade, v, cores), 250));
                        pst.setString(4,  fit(octets(rs, "DESCRED"), 250));
                        // Só a primeira linha leva o estoque: o produto se repete por código
                        // de barras e repetir o estoque multiplicaria o inventário.
                        pst.setDouble(5,  primeira && estoque != null ? estoque.doubleValue() : 0.0);
                        pst.setDouble(6,  numBR(rs, "ESTOQUEMINIMO"));
                        pst.setDouble(7,  numBR(rs, "CUSTO"));
                        pst.setDouble(8,  numBR(rs, "CUSTOMEDIO"));
                        pst.setDouble(9,  numBR(rs, "PRECO1"));
                        pst.setDouble(10, numBR(rs, "PRECO2"));
                        pst.setDouble(11, numBR(rs, "PRECO3"));
                        pst.setDouble(12, numBR(rs, "PRECO4"));
                        pst.setDouble(13, numBR(rs, "COMISSAOVAREJO"));
                        pst.setDouble(14, numBR(rs, "PESO"));
                        pst.setString(15, fit(origem(octets(rs, "ORIGEMPROD")), 1));
                        pst.setString(16, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                        pst.setString(17, balanca(octets(rs, "USABALANCA")));
                        pst.setString(18, agora);
                        setIntOrNull(pst, 19, mForn.get(Integer.valueOf(rs.getInt("CODFORNECEDOR"))));
                        setIntOrNull(pst, 20, mCat.get(Integer.valueOf(rs.getInt("CODDEPARTAMENTO"))));
                        setIntOrNull(pst, 21, mUnid.get(octets(rs, "UNIDADE").toUpperCase()));
                        setIntOrNull(pst, 22, ncm.isEmpty() ? null : mNcm.get(ncm));
                        setIntOrNull(pst, 23, idCst);
                        pst.setInt(24, CFOP_PADRAO);
                        pst.executeUpdate();
                        ins++;
                        primeira = false;
                    } catch (SQLException e) {
                        LOG.warning("[NeoProdutoStep] CODIGO=" + cod + " barras=" + v.barras
                            + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "produto CODIGO=" + cod + " barras=" + v.barras
                            + " -> " + e.getMessage());
                        err++;
                    }
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Um código de barras do produto, com a posição de grade e a cor que ele representa. */
    static final class Variacao {
        final String barras; final int posicaoGrade; final int codCor;
        Variacao(String barras, int posicaoGrade, int codCor) {
            this.barras = barras; this.posicaoGrade = posicaoGrade; this.codCor = codCor;
        }
    }

    /**
     * O nome que vai para o LC: o do produto, mais o tamanho e a cor daquele código de barras.
     *
     * <p>Sem posição de grade nem cor o nome fica igual ao do produto — é o caso de quase todo
     * o banco de referência, onde os vários códigos de barras são do mesmo item.
     */
    static String nomeComVariacao(String nome, String[] grade, Variacao v,
                                  Map<Integer, String> cores) {
        StringBuilder sb = new StringBuilder(nome);
        if (grade != null && v.posicaoGrade >= 1 && v.posicaoGrade <= GRADE_POSICOES) {
            String tam = grade[v.posicaoGrade - 1];
            if (tam != null && !tam.isEmpty()) sb.append(" - ").append(tam);
        }
        if (cores != null && v.codCor > 0) {
            String cor = cores.get(Integer.valueOf(v.codCor));
            if (cor != null && !cor.isEmpty()) sb.append(" - ").append(cor);
        }
        return sb.toString();
    }

    /** {@code GRADE.CODIGO} &rarr; os 15 nomes de posição ({@code P1..P15}). */
    private Map<Integer, String[]> carregarGrades(Connection fb) throws MigracaoException {
        Map<Integer, String[]> m = new HashMap<Integer, String[]>();
        StringBuilder cols = new StringBuilder();
        for (int i = 1; i <= GRADE_POSICOES; i++) {
            cols.append(", CAST(P").append(i).append(" AS VARCHAR(10) CHARACTER SET OCTETS) AS P")
                .append(i);
        }
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO" + cols + " FROM GRADE");
            while (rs.next()) {
                String[] pos = new String[GRADE_POSICOES];
                for (int i = 1; i <= GRADE_POSICOES; i++) {
                    pos[i - 1] = octets(rs, "P" + i).toUpperCase();
                }
                m.put(Integer.valueOf(rs.getInt("CODIGO")), pos);
            }
        } catch (SQLException e) {
            LOG.warning("[NeoProdutoStep] GRADE indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return m;
    }

    /** {@code CORES.CODIGO} &rarr; descrição. */
    private Map<Integer, String> carregarCores(Connection fb) {
        Map<Integer, String> m = new HashMap<Integer, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, "
                + "CAST(DESCRICAO AS VARCHAR(40) CHARACTER SET OCTETS) AS DESCRICAO FROM CORES");
            while (rs.next()) {
                m.put(Integer.valueOf(rs.getInt("CODIGO")), octets(rs, "DESCRICAO").toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[NeoProdutoStep] CORES indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return m;
    }

    /**
     * {@code PRODUTO.CODIGO} &rarr; estoque.
     *
     * <p>Somado: a {@code ESTOQUE} tem uma linha por loja e por cor. A {@code ESTOQUE_TOT}
     * chegou vazia no banco de referência, e as colunas {@code EP1..EP15} (estoque por posição
     * de grade) somam 22 contra 2.306 do {@code ETOTAL} — quem vale é o ETOTAL.
     */
    private Map<Integer, Double> carregarEstoque(Connection fb) {
        Map<Integer, Double> m = new HashMap<Integer, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPRODUTO, SUM(ETOTAL) AS TOTAL FROM ESTOQUE "
                               + "GROUP BY CODPRODUTO");
            while (rs.next()) {
                m.put(Integer.valueOf(rs.getInt("CODPRODUTO")), Double.valueOf(rs.getDouble("TOTAL")));
            }
        } catch (SQLException e) {
            LOG.warning("[NeoProdutoStep] ESTOQUE indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return m;
    }

    /** {@code PRODUTO.CODIGO} &rarr; os códigos de barras, na ordem em que foram cadastrados. */
    private Map<Integer, List<Variacao>> carregarVariacoes(Connection fb) throws MigracaoException {
        Map<Integer, List<Variacao>> m = new HashMap<Integer, List<Variacao>>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODPRODUTO, CODGRADETAMANHO, CODCOR, "
                + "CAST(OPCIONAL AS VARCHAR(20) CHARACTER SET OCTETS) AS OPCIONAL "
                + "FROM PRODUTO_CODOPCIONAL "
                + "WHERE OPCIONAL IS NOT NULL AND TRIM(OPCIONAL) <> '' "
                + "ORDER BY CODPRODUTO, CODIGO");
            while (rs.next()) {
                Integer prod = Integer.valueOf(rs.getInt("CODPRODUTO"));
                List<Variacao> lista = m.get(prod);
                if (lista == null) { lista = new ArrayList<Variacao>(); m.put(prod, lista); }
                lista.add(new Variacao(octets(rs, "OPCIONAL"),
                                       rs.getInt("CODGRADETAMANHO"), rs.getInt("CODCOR")));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo PRODUTO_CODOPCIONAL: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return m;
    }

    /** O CST padrão do regime: CSOSN 102 no SIMPLES, CST 00 no NORMAL. */
    private Integer cstPadrao(Connection my, boolean simples) throws MigracaoException {
        String tabela = simples ? "B" : "A";
        String codigo = simples ? "102" : "00";
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                if (!tabela.equalsIgnoreCase(NeoUtil.txt(rs.getString(3)))) continue;
                if (codigo.equals(NeoUtil.txt(rs.getString(2)))) return Integer.valueOf(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.warning("[NeoProdutoStep] CST " + codigo + " (tabela " + tabela + ") nao existe no destino.");
        return null;
    }

    /** {@code ORIGEMPROD} é o dígito de origem da mercadoria; vazio vira 0 (nacional). */
    static String origem(String bruto) {
        String s = NeoUtil.txt(bruto);
        return s.isEmpty() ? "0" : s.substring(0, 1);
    }

    /** SCRIPT: {@code if(usabalanca='0','N','S')}. */
    static String balanca(String bruto) {
        String s = NeoUtil.txt(bruto);
        return s.isEmpty() || "0".equals(s) || "N".equalsIgnoreCase(s) ? "N" : "S";
    }

    private static Object mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? o : new HashMap<Object, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null && v.intValue() > 0) pst.setInt(idx, v.intValue());
        else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}
