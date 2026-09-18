package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * INTERAGE {@code TABPRO} (+ {@code TABPROFIL}, {@code TABPROCOD}) → {@code lc_sistemas.produto}
 *
 * <p><b>Mapeamento do script</b> ({@code 3 - Scrip INTERAGE.txt}, bloco do produto):
 * <pre>
 * codigo             ← CODPRO                    codigo_barras ← CODBARUN
 * nome               ← UPPER(DESCPRO)            descricao     ← UPPER(DETALHE)
 * referencia         ← TABPROCOD.CODIGO (o código extra, ver "um produto por CODPRO" abaixo)
 * pode_balanca       ← BALANCA   = 'S' ? 'S' : 'N'
 * pode_fracionado    ← MEIOAMEIO = 'S' ? 'S' : 'N'
 * trib_pissaida      ← CSTPIS    trib_cofinssaida ← CSTCOFINS   trib_icmsaliqsaida ← ICMS
 * trib_genero        ← SUBSTRING(CLASFISCAL FROM 1 FOR 2)
 * id_categoria       ← TABGRU  (GRUPRO   → nomgru → categoria.id)
 * id_fabricante      ← TABFAB  (FABPRO   → nomfab → fabricante.id)
 * id_fornecedor      ← TABFOR  (FORPRO01 → fornecedor.id)
 * id_ncm / id_cest / id_unidade ← mapas dos steps de cadastro
 * </pre>
 *
 * <p><b>Um produto por CODPRO.</b> O script faz {@code LEFT JOIN tabprocod} e geraria uma linha
 * de produto por código extra. Aqui os códigos extras entram por um mapa
 * {@code CODPRO → {CODIGO, VLDESCONTO}} com o <b>primeiro</b> sobrevivente dos descartes do
 * script: {@code CODIGO = CODPRO}, {@code CODIGO} na lista de lixo
 * ({@code , - . '' + " 0,12 0,79}) e {@code TRIM(LEADING 0 FROM CODIGO)} igual ao
 * {@code TRIM(LEADING 0 FROM CODBARUN)} do produto.
 *
 * <p><b>{@code RGEVENTO = '3'} é produto excluído e não migra</b> — o script marca
 * {@code ativo='N'} e depois faz {@code DELETE FROM tabpro WHERE rgevento = 3}. O gabarito
 * confirma: {@code produto.ativo = '1'} em 100% dos registros. Conta como ignorado, com o total
 * no log.
 *
 * <p><b>Preços e estoque vêm de {@code TABPROFIL}, por filial</b> (o script é explícito):
 * de {@code CODFIL=1} saem {@code preco_venda←PRVAPRO}, {@code preco_custo←PRCOMPRAVA},
 * {@code preco_compra←PRCUSTOCOM}, {@code estoque←QTDPRO}, {@code preco_venda2←PRATPRO} e
 * {@code datahora_cadastro←RGDATA}; de {@code CODFIL=2} sai {@code preco_venda3←PRVAPRO}.
 * Depois vêm as correções finais do script, nesta ordem: {@code preco_venda3} recebe
 * {@code TABPROCOD.VLDESCONTO} quando é 0; zera {@code preco_venda3} se igual a
 * {@code preco_venda}; zera {@code preco_venda2} se igual a {@code preco_venda};
 * {@code preco_venda2} recebe {@code preco_venda3} quando é 0; zera {@code preco_venda3} se
 * igual a {@code preco_venda2}; {@code preco_custo = preco_compra} quando o custo é 0.
 *
 * <p><b>CST/CFOP ramifica pelo REGIME do job</b> (regra fixa da casa, memória §3.6): regime
 * NORMAL casa {@code TABPRO.CST} contra {@code cst.tabela='A'}; SIMPLES casa o mesmo campo
 * contra {@code tabela='B'} e usa {@code '102'} quando vem vazio ou não casa. O CFOP sai do
 * {@code CASE} do script: {@code id_cst} 21 ou 10 → 355, qualquer outro → 289 (são <b>ids</b>
 * de {@code lc_sistemas.cst}, não códigos tributários).
 *
 * <p><b>Divergência declarada entre o .txt e o gabarito.</b> O gabarito (migração de 2026-02-03,
 * feita com a variante "BRUNO MARAJO" do script) gravou {@code referencia←CODPRO},
 * {@code codigo_barras←TABPROCOD.CODIGO} e {@code codigo} vazio. Seguimos o
 * {@code 3 - Scrip INTERAGE.txt}, que é a fonte de verdade deste sistema e é coerente com o
 * descarte de {@code TABPROCOD}: {@code codigo←CODPRO}, {@code codigo_barras←CODBARUN},
 * {@code referencia←} código extra — assim os <b>dois</b> códigos de barras da origem
 * sobrevivem, em vez de o {@code CODBARUN} ser perdido. As deduplicações do script vêm depois,
 * na ordem dele: {@code referencia=''} se igual ao {@code codigo_barras}; {@code codigo_barras=''}
 * se igual ao {@code codigo}; {@code codigo_barras} recebe a {@code referencia} quando fica vazio
 * (e então a {@code referencia} é zerada).
 *
 * <p><b>Não setado de propósito:</b> {@code qtd_embalagem}, {@code valor_compra},
 * {@code id_subcategoria}, {@code trib_ipisaida} e {@code observacoes} — todos têm default no
 * {@code AjusteGeralStep} compartilhado, que é também de onde saem
 * {@code estoque}/{@code ajusteestoque}/{@code estoquesaldo} e a tributação do gabarito.
 */
public class InterageProdutoStep extends InterageStepBase {

    /** CFOP do CASE do script (ids de lc_sistemas.cst 21 e 10 → ST). */
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;
    private static final int ID_CST_ST_A = 21;
    private static final int ID_CST_ST_B = 10;

    /** CSOSN padrão do regime SIMPLES, literal do .txt. */
    private static final String CSOSN_PADRAO = "102";
    /** CST padrão do regime NORMAL ("Tributada Integralmente"). */
    private static final String CST_PADRAO = "00";

    /** Lixo que o script apaga de TABPROCOD antes do join. */
    private static final Set<String> CODIGO_LIXO = new HashSet<String>(Arrays.asList(
        ",", "-", ".", "''", "+", "\"", "0,12", "0,79"));

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        // Mapas do destino — o equivalente dos UPDATE ... JOIN que o script faz na staging
        Map<String, Integer> mapaCst = new HashMap<String, Integer>();
        try {
            loadStrInt(my, "SELECT codigotributario, id FROM lc_sistemas.cst WHERE tabela = '"
                + (simples ? "B" : "A") + "'", mapaCst, false);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando lc_sistemas.cst: " + e.getMessage(), e);
        }
        LOG.info("[InterageProdutoStep] regime=" + (simples ? "SIMPLES (cst tabela B)" : "NORMAL (cst tabela A)")
            + " cst carregados=" + mapaCst.size());

        Map<String, Integer>  mapaCategoria  = (Map<String, Integer>)  ctx.get("mapaCategoriaInterage");
        Map<Integer, Integer> mapaFabricante = (Map<Integer, Integer>) ctx.get("mapaFabricanteInterage");
        Map<String, Integer>  mapaUnidade    = (Map<String, Integer>)  ctx.get("mapaUnidadeInterage");
        Map<Integer, Integer> mapaFornecedor = ctx.getMapaFornecedor();
        Map<String, Integer>  mapaNcm        = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest       = ctx.getMapaCest();
        if (mapaCategoria  == null) mapaCategoria  = new HashMap<String, Integer>();
        if (mapaFabricante == null) mapaFabricante = new HashMap<Integer, Integer>();
        if (mapaUnidade    == null) mapaUnidade    = new HashMap<String, Integer>();
        if (mapaFornecedor == null) mapaFornecedor = new HashMap<Integer, Integer>();
        if (mapaNcm        == null) mapaNcm        = new HashMap<String, Integer>();
        if (mapaCest       == null) mapaCest       = new HashMap<String, Integer>();

        Map<String, double[]>  fil1      = carregarFilial(fb, 1);
        Map<String, Double>    fil2      = carregarVenda3(fb);
        Map<String, Timestamp> cadastros = carregarCadastro(fb);
        Map<String, String[]>  prodCod   = carregarProdCod(fb);

        boolean somenteAtivos = ctx.getConfig().isSomenteAtivos();
        LOG.info("[InterageProdutoStep] Produtos: " + (somenteAtivos
            ? "somente ATIVOS — os excluidos na origem (RGEVENTO='3') NAO entram no .sql."
            : "TODOS — os excluidos na origem entram marcados como inativos."));
        int ins = 0, ign = 0, err = 0, excluidos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODPRO, DESCPRO, DETALHE, CODBARUN, UNIDADE, QTDEMB, GRUPRO, FABPRO, "
                + "FORPRO01, CLASFISCAL, CEST, CST, CSTPIS, CSTCOFINS, ICMS, BALANCA, MEIOAMEIO, "
                + "RGEVENTO, DTCADASTRO "
                + "FROM TABPRO WHERE CHAR_LENGTH(TRIM(DESCPRO)) >= 1 ORDER BY CODPRO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
                + "codigo, referencia, codigo_barras, nome, descricao, ativo, pode_balanca, "
                + "pode_fracionado, datahora_cadastro, datahora_alteracao, id_categoria, "
                + "id_fornecedor, id_fabricante, id_ncm, id_cest, id_unidade, id_cst, id_cfop, "
                + "preco_venda, preco_venda2, preco_venda3, preco_custo, preco_compra, estoque, "
                + "trib_pissaida, trib_cofinssaida, trib_icmsaliqsaida, trib_genero, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")");

            Timestamp agora = agoraTs();

            while (rs.next()) {
                String codpro = txt(rs, "CODPRO");
                String descpro = txt(rs, "DESCPRO");
                if (codpro.isEmpty() || descpro.isEmpty()) { ign++; continue; }

                // RGEVENTO='3' e' o produto EXCLUIDO na origem — o script legado marca
                // ativo='N' e depois faz DELETE. Ate' 18/09/2026 isso era incondicional; agora
                // quem decide e' o operador, na tela depois do upload:
                //   so' ativos (padrao, = o que sempre se fez) -> nao entra no .sql final;
                //   todos                                     -> entra, marcado como INATIVO.
                // O padrao continua sendo "so' ativos" de proposito: migracao que ja' rodava
                // nao pode ganhar produto excluido por causa de uma tela nova.
                boolean excluidoNaOrigem = "3".equals(txt(rs, "RGEVENTO"));
                if (excluidoNaOrigem) excluidos++;   // conta nos DOIS caminhos
                if (excluidoNaOrigem && somenteAtivos) { ign++; continue; }

                String codbarun = txt(rs, "CODBARUN");
                String[] extra = prodCod.get(codpro);
                String codigoExtra = (extra != null) ? s(extra[0]) : "";
                String vldesconto  = (extra != null) ? extra[1] : null;

                // codigo / codigo_barras / referencia + as deduplicações do script, na ordem dele
                String codigo = codpro;
                String codigoBarras = codbarun;
                String referencia = codigoExtra;
                if (!referencia.isEmpty() && referencia.equals(codigoBarras)) referencia = "";
                if (!codigoBarras.isEmpty() && codigoBarras.equals(codigo)) codigoBarras = "";
                if (codigoBarras.isEmpty() && !referencia.isEmpty()) {
                    codigoBarras = referencia;
                    referencia = "";
                }

                // Preços/estoque por filial
                double[] p1 = fil1.get(codpro);
                double precoVenda  = (p1 != null) ? p1[0] : 0.0;   // PRVAPRO
                // preco_venda2 = preco de venda com o DESCONTO do produto aplicado (decisao do
                // Ruan, 18/09/2026). Antes vinha de PRATPRO, que nesta base nao e' o preco 2 que
                // o cliente usa. Conferido no produto 031541: 450,00 com 36% -> 288,00.
                double percDesc    = (p1 != null && p1.length > 5) ? p1[5] : 0.0;
                double precoVenda2 = 0.0;
                double precoCusto  = (p1 != null) ? p1[2] : 0.0;   // PRCOMPRAVA
                double precoCompra = (p1 != null) ? p1[3] : 0.0;   // PRCUSTOCOM
                double estoque     = (p1 != null) ? p1[4] : 0.0;   // QTDPRO

                Double v3 = fil2.get(codpro);
                double precoVenda3 = (v3 != null) ? v3.doubleValue() : 0.0;

                // O desconto so' vale entre 0 e 100: fora disso a origem esta' suja e aplicar
                // devolveria preco negativo ou maior que o cheio, que e' pior que nao aplicar.
                if (percDesc > 0.0 && percDesc < 100.0) {
                    precoVenda2 = arredondar2(precoVenda * (1.0 - percDesc / 100.0));
                }

                // Correções finais do script, na ordem
                if (precoVenda3 == 0.0 && vldesconto != null) precoVenda3 = numBR(vldesconto);
                if (precoVenda3 == precoVenda)  precoVenda3 = 0.0;
                if (precoVenda2 == precoVenda)  precoVenda2 = 0.0;
                if (precoVenda2 == 0.0)         precoVenda2 = precoVenda3;
                if (precoVenda3 == precoVenda2) precoVenda3 = 0.0;
                if (precoCusto  == 0.0)         precoCusto  = precoCompra;

                Timestamp cadastro = cadastros.get(codpro);
                if (cadastro == null) cadastro = timestampCol(rs, "DTCADASTRO");
                if (cadastro == null) cadastro = agora;

                // FKs
                Integer idCategoria  = mapaCategoria.get(txt(rs, "GRUPRO"));
                Integer idFabricante = chaveInt(mapaFabricante, txt(rs, "FABPRO"));
                Integer idFornecedor = chaveInt(mapaFornecedor, txt(rs, "FORPRO01"));

                String ncm = digits(txt(rs, "CLASFISCAL"));
                Integer idNcm = (ncm.length() == 8) ? mapaNcm.get(ncm) : null;

                String cest = limparCest(txt(rs, "CEST"));
                Integer idCest = (cest.length() >= 6) ? mapaCest.get(fit(cest, 9)) : null;

                double qtdemb = normalizarQtdEmb(numBR(rs, "QTDEMB"));
                String unidade = corrigirUnidade(txt(rs, "UNIDADE"));
                Integer idUnidade = unidade.isEmpty() ? null
                    : mapaUnidade.get(chaveUnidade(fit(unidade, 10), qtdemb));

                Integer idCst = resolverCst(mapaCst, txt(rs, "CST"), simples);
                int idCfop = (idCst != null
                        && (idCst.intValue() == ID_CST_ST_A || idCst.intValue() == ID_CST_ST_B))
                    ? CFOP_ST : CFOP_PADRAO;

                String genero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(referencia, 50));
                    pst.setString(3, fit(codigoBarras, 15));
                    pst.setString(4, fit(descpro.toUpperCase(), 250));
                    pst.setString(5, fit(txt(rs, "DETALHE").toUpperCase(), 250));
                    pst.setString(6, excluidoNaOrigem ? "0" : "1");                     // ativo
                    pst.setString(7, "S".equalsIgnoreCase(txt(rs, "BALANCA")) ? "S" : "N");
                    pst.setString(8, "S".equalsIgnoreCase(txt(rs, "MEIOAMEIO")) ? "S" : "N");
                    pst.setTimestamp(9, cadastro);
                    pst.setTimestamp(10, agora);
                    setIntOrNull(pst, 11, idCategoria);
                    setIntOrNull(pst, 12, idFornecedor);
                    setIntOrNull(pst, 13, idFabricante);
                    setIntOrNull(pst, 14, idNcm);
                    setIntOrNull(pst, 15, idCest);
                    setIntOrNull(pst, 16, idUnidade);
                    setIntOrNull(pst, 17, idCst);
                    pst.setInt(18, idCfop);
                    pst.setDouble(19, precoVenda);
                    pst.setDouble(20, precoVenda2);
                    pst.setDouble(21, precoVenda3);
                    pst.setDouble(22, precoCusto);
                    pst.setDouble(23, precoCompra);
                    pst.setDouble(24, estoque);
                    pst.setString(25, fit(txt(rs, "CSTPIS"), 2));
                    pst.setString(26, fit(txt(rs, "CSTCOFINS"), 2));
                    pst.setDouble(27, numBR(rs, "ICMS"));
                    pst.setString(28, fit(genero, 3));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageProdutoStep] codpro=" + codpro + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codpro=" + codpro + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABPRO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[InterageProdutoStep] produtos=" + ins
            + (somenteAtivos ? " excluidos na origem que ficaram de FORA (RGEVENTO='3')=" : " excluidos na origem migrados como INATIVOS=") + excluidos
            + " codigos extras de TABPROCOD=" + prodCod.size()
            + " precos da filial 1=" + fil1.size() + " precos da filial 2=" + fil2.size());
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Regime NORMAL: {@code TABPRO.CST} contra {@code cst.tabela='A'}, padrão {@code '00'}.
     * Regime SIMPLES: o mesmo campo contra {@code tabela='B'}, padrão {@code '102'} — como o
     * script faz. Um código de 1 dígito ('0') é normalizado para 2 ('00') antes de desistir:
     * quem não casa vai para o padrão, nunca fica sem CST (memória §3.5).
     */
    private static Integer resolverCst(Map<String, Integer> mapaCst, String cstRaw, boolean simples) {
        String cst = s(cstRaw);
        Integer id = cst.isEmpty() ? null : mapaCst.get(cst);
        if (id == null && !cst.isEmpty()) {
            String d = digits(cst);
            if (d.length() == 1) id = mapaCst.get("0" + d);
            else if (!d.isEmpty()) id = mapaCst.get(d);
        }
        if (id == null) id = mapaCst.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        return id;
    }

    /** Lookup num mapa de chave inteira a partir do texto lido da origem. */
    private static Integer chaveInt(Map<Integer, Integer> mapa, String valor) {
        Integer k = toIntOrNull(valor);
        return (k == null) ? null : mapa.get(k);
    }

    private static Timestamp timestampCol(ResultSet rs, String col) {
        try { return rs.getTimestamp(col); } catch (SQLException e) { return null; }
    }

    /** Duas casas, como preco de venda — senao 450 com 36% viraria 288.00000000000006. */
    static double arredondar2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** TABPROFIL CODFIL=1 → CODPRO → [PRVAPRO, PRATPRO, PRCOMPRAVA, PRCUSTOCOM, QTDPRO, PERCDESCCO]. */
    private Map<String, double[]> carregarFilial(Connection fb, int codfil) {
        Map<String, double[]> mapa = new HashMap<String, double[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            // PERCDESCCO e' o percentual de desconto do produto; nem toda versao tem, entao
            // e' sondada e ausente vira 0 (sem desconto).
            String colDesc = probeColumns(fb, "TABPROFIL").contains("PERCDESCCO")
                ? "PERCDESCCO" : "CAST(0 AS NUMERIC(15,4))";
            rs = st.executeQuery("SELECT CODPRO, PRVAPRO, PRATPRO, PRCOMPRAVA, PRCUSTOCOM, QTDPRO, "
                + colDesc + " AS PERC_DESC FROM TABPROFIL WHERE CODFIL = " + codfil);
            while (rs.next()) {
                String codpro = txt(rs, "CODPRO");
                if (codpro.isEmpty() || mapa.containsKey(codpro)) continue;
                mapa.put(codpro, new double[]{
                    numBR(rs, "PRVAPRO"), numBR(rs, "PRATPRO"), numBR(rs, "PRCOMPRAVA"),
                    numBR(rs, "PRCUSTOCOM"), numBR(rs, "QTDPRO"), numBR(rs, "PERC_DESC") });
            }
        } catch (SQLException e) {
            LOG.warning("[InterageProdutoStep] TABPROFIL codfil=" + codfil + ": " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** TABPROFIL CODFIL=1 → CODPRO → RGDATA (datahora_cadastro). */
    private Map<String, Timestamp> carregarCadastro(Connection fb) {
        Map<String, Timestamp> mapa = new HashMap<String, Timestamp>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPRO, RGDATA FROM TABPROFIL WHERE CODFIL = 1");
            while (rs.next()) {
                String codpro = txt(rs, "CODPRO");
                Timestamp t = rs.getTimestamp("RGDATA");
                if (!codpro.isEmpty() && t != null && !mapa.containsKey(codpro)) mapa.put(codpro, t);
            }
        } catch (SQLException e) {
            LOG.warning("[InterageProdutoStep] TABPROFIL RGDATA: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** TABPROFIL CODFIL=2 → CODPRO → PRVAPRO (preço de venda da outra empresa → preco_venda3). */
    private Map<String, Double> carregarVenda3(Connection fb) {
        Map<String, Double> mapa = new HashMap<String, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPRO, PRVAPRO FROM TABPROFIL WHERE CODFIL = 2");
            while (rs.next()) {
                String codpro = txt(rs, "CODPRO");
                if (!codpro.isEmpty() && !mapa.containsKey(codpro)) {
                    mapa.put(codpro, Double.valueOf(numBR(rs, "PRVAPRO")));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[InterageProdutoStep] TABPROFIL codfil=2: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * TABPROCOD → CODPRO → [CODIGO, VLDESCONTO], o <b>primeiro</b> código extra que sobrevive
     * aos três descartes do script (auto-referência, lixo, e código igual ao CODBARUN).
     */
    private Map<String, String[]> carregarProdCod(Connection fb) {
        Map<String, String[]> mapa = new HashMap<String, String[]>();
        Map<String, String> barrasPorProduto = new HashMap<String, String>();
        Statement stb = null; ResultSet rsb = null;
        try {
            stb = fb.createStatement();
            rsb = stb.executeQuery("SELECT CODPRO, CODBARUN FROM TABPRO");
            while (rsb.next()) {
                String codpro = txt(rsb, "CODPRO");
                if (!codpro.isEmpty()) barrasPorProduto.put(codpro, txt(rsb, "CODBARUN"));
            }
        } catch (SQLException e) {
            LOG.warning("[InterageProdutoStep] TABPRO.CODBARUN: " + e.getMessage());
        } finally { close(rsb); close(stb); }

        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPRO, CODIGO, VLDESCONTO FROM TABPROCOD ORDER BY CODPRO");
            while (rs.next()) {
                String codpro = txt(rs, "CODPRO");
                if (codpro.isEmpty() || mapa.containsKey(codpro)) continue;   // primeiro sobrevivente
                String codigo = txt(rs, "CODIGO");
                if (codigo.isEmpty()) continue;
                if (codigo.equals(codpro)) continue;                          // delete where CODIGO = CODPRO
                if (CODIGO_LIXO.contains(codigo)) continue;                    // delete where CODIGO in (...)
                String codbarun = s(barrasPorProduto.get(codpro));
                if (!codbarun.isEmpty()
                    && semZerosEsquerda(codigo).equals(semZerosEsquerda(codbarun))) continue;
                mapa.put(codpro, new String[]{ codigo, rs.getString("VLDESCONTO") });
            }
        } catch (SQLException e) {
            LOG.warning("[InterageProdutoStep] TABPROCOD: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback InterageProdutoStep");
    }
}
