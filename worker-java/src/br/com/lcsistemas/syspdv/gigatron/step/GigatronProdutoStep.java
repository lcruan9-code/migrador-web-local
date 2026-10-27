package br.com.lcsistemas.syspdv.gigatron.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * GIGATRON ({@code PRODUTOS} ⋈ {@code PRODUTOS_GRADE}) → {@code lc_sistemas.produto}.
 *
 * <h3>Um produto do LC para cada par (produto, grade)</h3>
 *
 * <p>Decisão do operador, confirmada na medição: o que importa é a <b>grade</b>. Preço,
 * custo, saldo, unidade, código de barras e referência moram todos em tabelas cuja chave
 * primária inclui {@code COD_GRADE} — e o preço <b>realmente muda</b> entre as grades do
 * mesmo produto em 267 dos 689 produtos multigrade (tabela 1). Migrar por
 * {@code COD_PRODUTO} jogaria fora o preço e o código de barras das outras grades.
 *
 * <p>Como todas as grades de um produto repetem o mesmo {@code DESC_PRODUTO}, o nome sai
 * com a grade entre parênteses — "3210 -FECHADURA P/ PORTA DE ABRIR (PRETO)" — exceto
 * quando a grade é o marcador {@code *}, que significa "produto sem grade".
 *
 * <h3>Filtros</h3>
 *
 * <p>Só entra o que está ativo nas <b>duas</b> pontas: {@code PRODUTOS.FLAG_ATIVO = 1} e
 * {@code PRODUTOS_GRADE.FLAG_ATIVO = 1}. Na base de referência isso dá 3.910 produtos —
 * 598 pares caem pelo produto inativo e 67 pela grade inativa, e os 67 aparecem no log.
 *
 * <h3>O que NÃO vem</h3>
 *
 * <p>O {@code codigo} do LC fica <b>vazio</b>: o operador foi expresso de que o código
 * interno ({@code COD_PRODUTO}) não precisa ser importado. O produto é achado pelo código
 * de barras (apelido 2) e pela referência (apelido 3). {@code COD_BALANCA} existe em
 * {@code PRODUTOS_GRADE} mas é nulo ou zero nas 4.575 linhas, então não há código de
 * balança nenhum para trazer.
 */
public class GigatronProdutoStep extends StepBase {

    static final String TABELA           = "PRODUTOS";
    static final String TABELA_GRADE     = "PRODUTOS_GRADE";
    static final String TABELA_PRECOS    = "PRODUTOS_TAB_PRECOS_PROD";
    static final String TABELA_CUSTO     = "PRODUTOS_CUSTO";
    static final String TABELA_SALDOS    = "PRODUTOS_SALDOS";
    static final String TABELA_UNIDADES  = "PRODUTOS_GRADE_UND";
    static final String TABELA_APELIDOS  = "PRODUTOS_APELIDOS_PROD";
    static final String TABELA_IMPOSTOS  = "IMPOSTOS_VARIACOES";

    /** Apelido 2 = CodBarra, apelido 3 = Referência (tabela {@code PRODUTOS_APELIDOS}). */
    private static final int APELIDO_BARRAS     = 2;
    private static final int APELIDO_REFERENCIA = 3;

    /** As 4 tabelas de preço desta origem: 1 Prazo, 2 Vista, 3 Limite, 4 Promoção. */
    private static final int TAB_PRAZO = 1, TAB_VISTA = 2, TAB_LIMITE = 3, TAB_PROMOCAO = 4;

    private static final int CFOP_PADRAO = 289;
    private static final int CFOP_ST     = 355;

    private static final int CATEGORIA_PADRAO    = 1;
    private static final int SUBCATEGORIA_PADRAO = 1;
    private static final int FABRICANTE_PADRAO   = 1;

    private static final String TIPO_MERCADORIA = "PRODUTO";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
                   "reset AI produto");

        boolean simples = regimeSimples(ctx);
        Map<String, Integer> csts = new HashMap<String, Integer>();
        try {
            csts = GigatronUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        }

        Map<String, double[]> precos  = carregarPrecos(fb);
        Map<String, Double>   custos  = carregarValor(fb, TABELA_CUSTO, "PRECO_CUSTO", true);
        Map<String, Double>   saldos  = carregarValor(fb, TABELA_SALDOS, "ESTOQUE", true);
        Map<String, String>   unidPar = carregarUnidadeDoPar(fb);
        Map<String, String>   barras  = carregarApelido(fb, APELIDO_BARRAS);
        Map<String, String>   refs    = carregarApelido(fb, APELIDO_REFERENCIA);
        Map<Integer, String>  impCst  = carregarCstDoImposto(fb);

        Map<Integer, Integer> mapaCategoria = mapaInteiro(ctx, GigatronCategoriaStep.MAPA);
        Map<String, Integer>  mapaNcm       = mapaTexto(ctx, GigatronNcmStep.MAPA);
        Map<String, Integer>  mapaCest      = mapaTexto(ctx, GigatronCestStep.MAPA);
        Map<String, Integer>  mapaUnidade   = mapaTexto(ctx, GigatronUnidadeStep.MAPA);

        int ins = 0, ign = 0, err = 0;
        int gradeInativa = 0, semNome = 0, semBarras = 0, semReferencia = 0, semCodigoNenhum = 0;
        int barrasLongo = 0, semPreco = 0, semSaldo = 0, semUnidade = 0, comSt = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                // DESC_PRODUTO e OBS vêm em OCTETS: esta base tem bytes que o Firebird se
                // recusa a transliterar para WIN-1252 no fetch (ISC 335544565) — a medição
                // bateu nisso em PESSOAS.NOME_FANTASIA. Ver StepBase.octets.
                "SELECT g.COD_PRODUTO, g.COD_GRADE, g.FLAG_ATIVO AS GRADE_ATIVA, "
              + "CAST(p.DESC_PRODUTO AS VARCHAR(120) CHARACTER SET OCTETS) AS DESC_PRODUTO, "
              + "CAST(p.OBS AS VARCHAR(500) CHARACTER SET OCTETS) AS OBS, "
              + "p.COD_GRUPO, p.COD_CLASS, p.COD_CEST, p.COD_IMPOSTO, "
              + "p.FLAG_PESO, p.DATA_CADASTRO, p.DATA_ALTERACAO, "
              + "p.PESO_BRUTO, p.PESO_LIQUIDO "
              + "FROM " + TABELA_GRADE + " g "
              + "INNER JOIN " + TABELA + " p ON p.COD_PRODUTO = g.COD_PRODUTO "
              + "WHERE p.FLAG_ATIVO = 1 "
              + "ORDER BY g.COD_PRODUTO, g.COD_GRADE");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
              + "tipo_produto, codigo, referencia, codigo_barras, nome, descricao, observacoes, "
              + "pode_balanca, pode_fracionado, pode_lerpeso, "
              + "datahora_cadastro, datahora_alteracao, "
              + "preco_custo, preco_venda, preco_venda2, preco_venda3, preco_promocao, "
              + "estoque, peso_bruto, peso_liquido, "
              + "id_cst, id_cfop, id_ncm, id_cest, id_unidade, id_categoria, "
              + "id_subcategoria, id_fabricante, ativo, id_empresa) "
              + "VALUES ('" + TIPO_MERCADORIA + "',?,?,?,?,?,?,"      // codigo..observacoes
              + "?,'S',?,"                                            // balanca, fracionado, lerpeso
              + "?,?,"                                                // cadastro, alteracao
              + "?,?,?,?,?,"                                          // custo + 4 precos
              + "?,?,?,"                                              // estoque, pesos
              + "?,?,?,?,?,?,"                                        // cst..categoria
              + SUBCATEGORIA_PADRAO + "," + FABRICANTE_PADRAO + ",'1'," + ID_EMPRESA + ")");

            while (rs.next()) {
                String codProduto = GigatronUtil.txt(rs, "COD_PRODUTO");
                String grade      = GigatronUtil.txt(rs, "COD_GRADE");
                String par        = GigatronUtil.par(codProduto, grade);

                Integer gradeAtiva = toIntOrNull(rs.getString("GRADE_ATIVA"));
                if (gradeAtiva == null || gradeAtiva.intValue() != 1) {
                    gradeInativa++; ign++; continue;
                }

                String descricao = octets(rs, "DESC_PRODUTO");
                String nome      = GigatronUtil.nomeComGrade(descricao, grade);
                if (nome.isEmpty()) { semNome++; ign++; continue; }

                String barrasCru = GigatronUtil.s(barras.get(par));
                String codBarras = GigatronUtil.codigoBarras(barrasCru);
                if (!barrasCru.isEmpty() && codBarras.isEmpty()) barrasLongo++;
                if (codBarras.isEmpty()) semBarras++;

                String referencia = GigatronUtil.s(refs.get(par));
                if (referencia.isEmpty()) semReferencia++;
                if (codBarras.isEmpty() && referencia.isEmpty()) semCodigoNenhum++;

                double[] preco = precos.get(par);
                if (preco == null) { preco = new double[5]; semPreco++; }

                Double custo = custos.get(par);
                Double saldo = saldos.get(par);
                if (saldo == null) semSaldo++;

                String unidade = GigatronUtil.s(unidPar.get(par)).toUpperCase();
                if (unidade.isEmpty()) { unidade = GigatronUnidadeStep.PADRAO; semUnidade++; }
                Integer idUnidade = mapaUnidade.get(unidade);
                if (idUnidade == null) idUnidade = mapaUnidade.get(GigatronUnidadeStep.PADRAO);

                Integer codImposto = toIntOrNull(rs.getString("COD_IMPOSTO"));
                boolean st2 = codImposto != null
                           && GigatronUtil.ehSubstituicao(impCst.get(codImposto));
                if (st2) comSt++;

                String  codigoTributario = GigatronUtil.codigoTributario(simples, st2);
                Integer idCst  = csts.get(codigoTributario);
                int     idCfop = st2 ? CFOP_ST : CFOP_PADRAO;

                Integer codGrupo = toIntOrNull(rs.getString("COD_GRUPO"));
                Integer idCategoria = codGrupo == null ? null : mapaCategoria.get(codGrupo);
                if (idCategoria == null) idCategoria = Integer.valueOf(CATEGORIA_PADRAO);

                Integer idNcm = mapaNcm.get(
                    GigatronUtil.soDigitos(GigatronUtil.txt(rs, "COD_CLASS")));
                Integer idCest = mapaCest.get(
                    GigatronUtil.soDigitos(GigatronUtil.txt(rs, "COD_CEST")));

                Integer flagPeso = toIntOrNull(rs.getString("FLAG_PESO"));
                String  podeBalanca = (flagPeso != null && flagPeso.intValue() > 0) ? "S" : "N";

                Timestamp cadastro  = rs.getTimestamp("DATA_CADASTRO");
                Timestamp alteracao = rs.getTimestamp("DATA_ALTERACAO");

                try {
                    int i = 1;
                    pst.setString(i++, "");                                  // codigo: nao vem
                    pst.setString(i++, fit(referencia, 50));
                    pst.setString(i++, fit(codBarras, 15));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(descricao, 250));
                    pst.setString(i++, fit(octets(rs, "OBS"), 500));
                    pst.setString(i++, podeBalanca);
                    pst.setString(i++, podeBalanca);                         // pode_lerpeso
                    setTimestamp(pst, i++, cadastro);
                    setTimestamp(pst, i++, alteracao);
                    pst.setDouble(i++, GigatronUtil.clamp(custo == null ? 0.0 : custo.doubleValue()));
                    pst.setDouble(i++, GigatronUtil.clamp(preco[TAB_PRAZO]));
                    pst.setDouble(i++, GigatronUtil.clamp(preco[TAB_VISTA]));
                    pst.setDouble(i++, GigatronUtil.clamp(preco[TAB_LIMITE]));
                    pst.setDouble(i++, GigatronUtil.clamp(preco[TAB_PROMOCAO]));
                    pst.setDouble(i++, GigatronUtil.clamp(saldo == null ? 0.0 : saldo.doubleValue()));
                    pst.setDouble(i++, GigatronUtil.clamp(numBR(rs, "PESO_BRUTO")));
                    pst.setDouble(i++, GigatronUtil.clamp(numBR(rs, "PESO_LIQUIDO")));
                    setInteiro(pst, i++, idCst);
                    pst.setInt(i++, idCfop);
                    setInteiro(pst, i++, idNcm);
                    setInteiro(pst, i++, idCest);
                    setInteiro(pst, i++, idUnidade);
                    pst.setInt(i++, idCategoria.intValue());
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] produto=" + codProduto + " grade=" + grade
                              + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto=" + codProduto + " grade=" + grade
                                          + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " substituicao=" + comSt
               + " | descartados: grade inativa=" + gradeInativa + " sem nome=" + semNome
               + " | sem codigo de barras=" + semBarras + " (longo demais=" + barrasLongo + ")"
               + " sem referencia=" + semReferencia + " sem nenhum dos dois=" + semCodigoNenhum
               + " | sem preco=" + semPreco + " sem saldo=" + semSaldo
               + " sem unidade=" + semUnidade);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code PRODUTOS_TAB_PRECOS_PROD} → par → preço por tabela (índice 1 a 4). */
    private Map<String, double[]> carregarPrecos(Connection fb) throws MigracaoException {
        Map<String, double[]> mapa = new HashMap<String, double[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_PRODUTO, COD_GRADE, COD_TABELA, PRECO FROM " + TABELA_PRECOS
              + " WHERE COD_EMPRESA = " + GigatronUtil.COD_EMPRESA);
            while (rs.next()) {
                Integer tabela = toIntOrNull(rs.getString("COD_TABELA"));
                if (tabela == null || tabela.intValue() < 1 || tabela.intValue() > 4) continue;

                String par = GigatronUtil.par(rs, "COD_PRODUTO", "COD_GRADE");
                double[] v = mapa.get(par);
                if (v == null) { v = new double[5]; mapa.put(par, v); }
                v[tabela.intValue()] = numBR(rs, "PRECO");
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + TABELA_PRECOS + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.info("[" + getNome() + "] pares com preco: " + mapa.size());
        return mapa;
    }

    /** Uma coluna numérica por par, de uma tabela com a grade na chave. */
    private Map<String, Double> carregarValor(Connection fb, String tabela, String coluna,
                                              boolean porEmpresa) throws MigracaoException {
        Map<String, Double> mapa = new HashMap<String, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_PRODUTO, COD_GRADE, " + coluna + " FROM " + tabela
              + (porEmpresa ? " WHERE COD_EMPRESA = " + GigatronUtil.COD_EMPRESA : ""));
            while (rs.next()) {
                mapa.put(GigatronUtil.par(rs, "COD_PRODUTO", "COD_GRADE"),
                         Double.valueOf(numBR(rs, coluna)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + tabela + "." + coluna + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.info("[" + getNome() + "] pares em " + tabela + ": " + mapa.size());
        return mapa;
    }

    /** A unidade padrão de cada par. 27 pares têm duas cadastradas; só a padrão vale. */
    private Map<String, String> carregarUnidadeDoPar(Connection fb) throws MigracaoException {
        Map<String, String> mapa = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_PRODUTO, COD_GRADE, UNIDADE FROM " + TABELA_UNIDADES
              + " WHERE FLAG_PADRAO = 1");
            while (rs.next()) {
                mapa.put(GigatronUtil.par(rs, "COD_PRODUTO", "COD_GRADE"),
                         GigatronUtil.txt(rs, "UNIDADE"));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + TABELA_UNIDADES + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** Os apelidos são por par: a PK é (COD_APELIDO, COD_PRODUTO, COD_GRADE). */
    private Map<String, String> carregarApelido(Connection fb, int codApelido)
            throws MigracaoException {
        Map<String, String> mapa = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_PRODUTO, COD_GRADE, APELIDO FROM " + TABELA_APELIDOS
              + " WHERE COD_APELIDO = " + codApelido);
            while (rs.next()) {
                String v = GigatronUtil.txt(rs, "APELIDO");
                if (!v.isEmpty()) mapa.put(GigatronUtil.par(rs, "COD_PRODUTO", "COD_GRADE"), v);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo apelido " + codApelido + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.info("[" + getNome() + "] apelido " + codApelido + " preenchido em " + mapa.size() + " pares");
        return mapa;
    }

    /**
     * {@code COD_IMPOSTO} → {@code ICMS_CST}.
     *
     * <p>É aqui que mora a tributação de verdade desta origem: {@code PRODUTOS} não tem
     * coluna de CST ({@code PIS_CST} é NULL nos 3.200), e o {@code COD_IMPOSTO} aponta para
     * {@code IMPOSTOS_VARIACOES}, que nesta base traz 102, 500 e 101.
     */
    private Map<Integer, String> carregarCstDoImposto(Connection fb) throws MigracaoException {
        Map<Integer, String> mapa = new HashMap<Integer, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT COD_IMPOSTO, ICMS_CST FROM " + TABELA_IMPOSTOS);
            while (rs.next()) {
                Integer cod = toIntOrNull(rs.getString("COD_IMPOSTO"));
                if (cod != null) mapa.put(cod, GigatronUtil.txt(rs, "ICMS_CST"));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + TABELA_IMPOSTOS + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.info("[" + getNome() + "] impostos da origem: " + mapa);
        return mapa;
    }

    private static void setTimestamp(PreparedStatement pst, int i, Timestamp t) throws SQLException {
        if (t == null) pst.setNull(i, Types.TIMESTAMP); else pst.setTimestamp(i, t);
    }

    private static void setInteiro(PreparedStatement pst, int i, Integer v) throws SQLException {
        if (v == null) pst.setNull(i, Types.INTEGER); else pst.setInt(i, v.intValue());
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaInteiro(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    /** O regime vem do portal, nunca de heurística (contrato, seção 5). */
    private static boolean regimeSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback GigatronProdutoStep");
    }
}
