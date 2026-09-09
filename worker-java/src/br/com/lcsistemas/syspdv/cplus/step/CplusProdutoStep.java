package br.com.lcsistemas.syspdv.cplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;

/**
 * {@code PRODUTO (+ PRODUTOESTOQUE, PRODUTOPRECO, CALCULOICMS) → lc_sistemas.produto}
 *
 * <p><b>Mapeamento do script</b> (bloco PRODUTO do {@code 2 - SCRIPT VERSÃO NOVA CPLUS.txt}):
 * <pre>
 * id             ← CODPROD          (o script insere o id explicitamente, com AUTO_INCREMENT=1)
 * codigo_barras  ← CODIGO quando tem até 14 caracteres, senão vazio
 * referencia     ← CODIGO quando tem mais de 14 caracteres, senão vazio
 * nome           ← NOMEPROD         observacoes ← OBS
 * preco_custo    ← PRECUSTO         custo_medio ← CUSTOMEDIO
 * datahora_cadastro ← DATCAD + hora da migração
 * trib_genero    ← substr(NCM,1,2)  (NCM vem de CLASSIFICACAOFISCAL, via NcmStep)
 * preco_venda    ← PRODUTOPRECO onde CODPRECO='000000001'
 * preco_venda2   ← …'000000002'   preco_venda3 ← …'000000004'   preco_venda4 ← …'000000005'
 * estoque        ← SUM(PRODUTOESTOQUE.ESTATU)     (negativo vira 0, como no script)
 * estoque_minimo ← SUM(QTDEMIN)     estoque_max ← SUM(QTDEIDEAL)
 * id_*           ← mapas publicados pelos steps de cadastro e pelo fornecedor
 * </pre>
 *
 * <p><b>Estoque e preço somados em memória.</b> O script cria uma tabela {@code cplus.ESTOQUE} na
 * staging só para agrupar {@code PRODUTOESTOQUE} por produto (a origem tem uma linha por setor de
 * estoque) e faz quatro {@code UPDATE … JOIN} para espalhar os preços. A origem aqui é somente
 * leitura, então as duas coisas viram mapas carregados antes do laço — é o mesmo resultado, sem
 * escrever no banco do cliente.
 *
 * <p><b>Tributação pelo regime</b> (regra fixa da casa, memória §3.6): o C-PLUS não guarda CST no
 * produto, guarda um {@code CODCALCULOICMS} cujo <i>nome</i> é texto livre. O script deduz o
 * código desse texto em dois blocos — um de CSOSN e um de CST — e o segundo sobrescreve o
 * primeiro, o que jogaria todo cliente do Simples na tabela de CST. Aqui a escolha é pelo regime
 * do job: SIMPLES casa {@code cst.tabela='B'} com o CSOSN, NORMAL casa {@code 'A'} com o CST.
 * Ver {@link CplusStepBase#cstDoCalculoIcms}. O CFOP sai do CST:
 * {@code id_cst 9 ou 22 → 355, senão 289}.
 */
public class CplusProdutoStep extends CplusStepBase {

    /** Códigos de tabela de preço do script, na ordem em que viram preco_venda..4. */
    private static final String[] CODPRECO = { "000000001", "000000002", "000000004", "000000005" };

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 1", "reset AI produto");

        Map<String, Integer> mapaFab   = (Map<String, Integer>) ctx.get("mapaFabricanteCplus");
        Map<String, Integer> mapaCateg = (Map<String, Integer>) ctx.get("mapaCategoriaCplus");
        Map<String, Integer> mapaUnid  = (Map<String, Integer>) ctx.get("mapaUnidadeCplus");
        Map<String, Integer> mapaForn  = (Map<String, Integer>) ctx.get("mapaFornecedorCplus");
        Map<String, Integer> mapaNcm   = (Map<String, Integer>) ctx.get("mapaNcmCplus");
        Map<String, String>  mapaClass = (Map<String, String>)  ctx.get("mapaClassFiscalCplus");
        if (mapaFab == null)   mapaFab   = new HashMap<String, Integer>();
        if (mapaCateg == null) mapaCateg = new HashMap<String, Integer>();
        if (mapaUnid == null)  mapaUnid  = new HashMap<String, Integer>();
        if (mapaForn == null)  mapaForn  = new HashMap<String, Integer>();
        if (mapaNcm == null)   mapaNcm   = new HashMap<String, Integer>();
        if (mapaClass == null) mapaClass = new HashMap<String, String>();

        Map<String, Integer> mapaCst = new HashMap<String, Integer>();
        try {
            loadStrInt(my, "SELECT codigotributario, id FROM lc_sistemas.cst WHERE tabela = '"
                + (simples ? "B" : "A") + "'", mapaCst, false);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando CST do destino: " + e.getMessage(), e);
        }

        Map<String, double[]> estoques;
        Map<String, double[]> precos;
        Map<String, String>   calculoIcms;
        try {
            estoques    = carregarEstoques(fb);
            precos      = carregarPrecos(fb);
            calculoIcms = loadStrStr(fb, "SELECT CODCALCULOICMS, NOMECALCULOICMS FROM CALCULOICMS");
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tabelas de apoio do produto: " + e.getMessage(), e);
        }

        int ins = 0, ign = 0, err = 0, semCst = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODPROD, CODIGO, NOMEPROD, OBS, PRECUSTO, CUSTOMEDIO, DATCAD, UNIDADE, "
                + "CODFABRICANTE, CODSEC, CODFORN, CODCALCULOICMS, CODCLASSIFICACAOFISCAL "
                + "FROM PRODUTO WHERE CHAR_LENGTH(TRIM(NOMEPROD)) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
                + "id, trib_genero, codigo_barras, referencia, nome, observacoes, "
                + "preco_custo, custo_medio, datahora_cadastro, "
                + "id_fabricante, id_categoria, id_fornecedor, id_unidade, "
                + "preco_venda, preco_venda2, preco_venda3, preco_venda4, "
                + "id_ncm, id_cst, id_cfop, estoque, estoque_minimo, estoque_max, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")");

            while (rs.next()) {
                String codprod = txt(rs, "CODPROD");
                String nome    = txt(rs, "NOMEPROD");
                Integer id     = toIntOrNull(codprod);
                if (nome.isEmpty() || id == null) { ign++; continue; }

                String codigo = txt(rs, "CODIGO");
                boolean longo = codigo.length() > 14;      // regra do script
                String ncm    = s(mapaClass.get(txt(rs, "CODCLASSIFICACAOFISCAL")));

                String chaveCst = cstDoCalculoIcms(calculoIcms.get(txt(rs, "CODCALCULOICMS")), simples);
                Integer idCst   = chaveCst.isEmpty() ? null : mapaCst.get(chaveCst);
                if (idCst == null) semCst++;

                double[] est = estoques.get(codprod);
                double[] prc = precos.get(codprod);
                if (est == null) est = new double[3];
                if (prc == null) prc = new double[4];

                try {
                    pst.setInt(1, id.intValue());
                    pst.setString(2, fit(ncm.length() >= 2 ? ncm.substring(0, 2) : "", 3));
                    pst.setString(3, longo ? "" : fit(codigo, 15));
                    pst.setString(4, longo ? fit(codigo, 50) : "");
                    pst.setString(5, fit(nome, 250));
                    pst.setString(6, blobTexto(rs, "OBS"));
                    pst.setDouble(7, num(rs, "PRECUSTO"));
                    pst.setDouble(8, num(rs, "CUSTOMEDIO"));
                    setTsOrNull(pst, 9, cadastro(rs));
                    setIntOrNull(pst, 10, mapaFab.get(txt(rs, "CODFABRICANTE")));
                    setIntOrNull(pst, 11, mapaCateg.get(txt(rs, "CODSEC")));
                    setIntOrNull(pst, 12, mapaForn.get(txt(rs, "CODFORN")));
                    setIntOrNull(pst, 13, mapaUnid.get(fit(txt(rs, "UNIDADE").toUpperCase(), 10)));
                    pst.setDouble(14, prc[0]);
                    pst.setDouble(15, prc[1]);
                    pst.setDouble(16, prc[2]);
                    pst.setDouble(17, prc[3]);
                    setIntOrNull(pst, 18, ncm.isEmpty() ? null : mapaNcm.get(ncm));
                    setIntOrNull(pst, 19, idCst);
                    setIntOrNull(pst, 20, cfopDoCst(idCst));
                    pst.setDouble(21, est[0]);
                    pst.setDouble(22, est[1]);
                    pst.setDouble(23, est[2]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CplusProdutoStep] codprod=" + codprod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codprod=" + codprod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCst > 0) {
            LOG.info("[CplusProdutoStep] " + semCst + " produto(s) sem CST: o nome do cálculo de ICMS "
                + "da origem não casou com Padrão/Substituição/Não Tributado. Regime do job: "
                + (simples ? "SIMPLES" : "NORMAL") + ". É o mesmo resultado do script.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code concat(datcad," ",time(now()))} do script: a data do cadastro com a hora da migração. */
    private Timestamp cadastro(ResultSet rs) {
        java.sql.Date d = data(rs, "DATCAD");
        if (d == null) return agoraTs();
        java.util.Calendar agora = java.util.Calendar.getInstance();
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(d.getTime());
        c.set(java.util.Calendar.HOUR_OF_DAY, agora.get(java.util.Calendar.HOUR_OF_DAY));
        c.set(java.util.Calendar.MINUTE,      agora.get(java.util.Calendar.MINUTE));
        c.set(java.util.Calendar.SECOND,      agora.get(java.util.Calendar.SECOND));
        c.set(java.util.Calendar.MILLISECOND, 0);
        return new Timestamp(c.getTimeInMillis());
    }

    /**
     * {@code PRODUTO.OBS} é BLOB <b>binário</b> nesta origem (sub_type 0), não BLOB de texto.
     * Ler como string pode devolver lixo ou estourar, e observação de produto não vale derrubar
     * um registro — então falha aqui vira observação vazia.
     */
    private String blobTexto(ResultSet rs, String col) {
        try {
            String v = rs.getString(col);
            return v == null ? "" : v.trim();
        } catch (SQLException e) {
            return "";
        }
    }

    /**
     * {@code SELECT codprod, SUM(estatu), SUM(qtdemin), SUM(qtdeideal) FROM produtoestoque
     * GROUP BY codprod}, com {@code estatu} negativo tratado como 0 — é o
     * {@code update produtoestoque set estatu = 0 where estatu < 0} do script, feito na leitura
     * porque não escrevemos na origem.
     */
    private Map<String, double[]> carregarEstoques(Connection fb) throws SQLException {
        Map<String, double[]> out = new HashMap<String, double[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODPROD, ESTATU, QTDEMIN, QTDEIDEAL FROM PRODUTOESTOQUE");
            while (rs.next()) {
                String cod = txt(rs, "CODPROD");
                if (cod.isEmpty()) continue;
                double[] acc = out.get(cod);
                if (acc == null) { acc = new double[3]; out.put(cod, acc); }
                double atual = num(rs, "ESTATU");
                acc[0] += (atual < 0 ? 0.0 : atual);
                acc[1] += num(rs, "QTDEMIN");
                acc[2] += num(rs, "QTDEIDEAL");
            }
        } finally { close(rs); close(st); }
        return out;
    }

    /** PRODUTOPRECO por produto, nas quatro tabelas de preço que o script usa. */
    private Map<String, double[]> carregarPrecos(Connection fb) throws SQLException {
        Map<String, double[]> out = new HashMap<String, double[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPROD, CODPRECO, PRECO FROM PRODUTOPRECO");
            while (rs.next()) {
                String cod = txt(rs, "CODPROD");
                String tab = txt(rs, "CODPRECO");
                if (cod.isEmpty()) continue;
                int idx = -1;
                for (int i = 0; i < CODPRECO.length; i++) if (CODPRECO[i].equals(tab)) { idx = i; break; }
                if (idx < 0) continue;   // tabela de preço que o script não mapeia
                double[] acc = out.get(cod);
                if (acc == null) { acc = new double[4]; out.put(cod, acc); }
                acc[idx] = num(rs, "PRECO");
            }
        } finally { close(rs); close(st); }
        return out;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback CplusProdutoStep");
    }
}
