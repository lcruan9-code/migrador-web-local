package br.com.lcsistemas.syspdv.mercadinho.step;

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
 * {@code PRODUTO → lc_sistemas.produto} — o único {@code INSERT} grande do script do MERCADINHO.
 *
 * <p><b>Mapeamento</b> (bloco PRODUTO do {@code 1 - SCRIPT.txt}):
 * <pre>
 * codigo          ← PREFIXO_BALANCA quando preenchido, senão CODIGO
 * descricao       ← '' (o script seleciona a coluna `principio_ativo`, que ele mesmo cria vazia)
 * nome            ← DESCRICAO        codigo_barras ← CODBARRA     referencia ← REFERENCIA
 * local           ← LOCALIZACAO
 * preco_custo     ← PR_CUSTO         preco_venda   ← PR_VENDA
 * estoque         ← QTD_ATUAL        estoque_minimo ← QTD_MIN
 * trib_icmsaliqsaida ← ALIQ_ICM      trib_pisaliqsaida ← ALIQ_PIS
 * trib_cofinsaliqsaida ← ALIQ_COF    trib_ipialiqsaida ← ALIQ_IPI
 * trib_icmsaliqredbasecalcsaida ← REDUCAO_BASE       trib_icmsfcpaliq ← FCP
 * trib_pissaida / trib_cofinssaida ← CSTS            trib_ipisaida ← CSTIPI
 * trib_genero     ← primeiros 2 dígitos do NCM
 * ativo           ← ATIVO = 'N' ? 0 : 1
 * preco_venda2    ← PRECO_ATACADO
 * qtd_minimapv2 / id_unidadeatacado2 ← só quando PRECO_ATACADO &gt; 0, senão NULL
 * pode_fracionado ← PRODUTO_PESADO preenchido ? 'S' : 'N'
 * pode_balanca    ← PREFIXO_BALANCA preenchido ? 'S' : 'N'
 * tipo_produto    ← SERVICO = 'S' ? 'SERVICO' : 'PRODUTO'
 * datahora_cadastro ← DT_CADASTRO + hora da migração
 * id_categoria / id_unidade ← mapas publicados pelos cadastros
 * id_cst / id_cfop          ← pelo REGIME do job (abaixo)
 * id_empresa      ← 1
 * </pre>
 *
 * <p><b>FKs que ficam NULL de propósito:</b> {@code id_fornecedor}, {@code id_ncm},
 * {@code id_fabricante} e {@code id_cest}. O script cria essas colunas na staging e nunca as
 * preenche — não há {@code INSERT} de fornecedor, NCM, fabricante ou CEST em lugar nenhum dele.
 * Em particular, {@code id_fornecedor} <b>não existe na origem</b>: a coluna real é
 * {@code FK_FORNECEDOR} e o script nunca a lê; tentar selecioná-la quebraria a query. As quatro
 * entram como literal {@code NULL} para o {@code INSERT} ficar coluna a coluna igual ao do
 * {@code .txt}, que é como o supervisor confere.
 *
 * <p><b>Tributação pelo REGIME do job</b> (regra fixa da casa, memória §3.6):
 * <ul>
 *   <li><b>SIMPLES</b> — casa {@code cst.codigotributario} com {@code CSOSN}, restrito a
 *       {@code cst.tabela = 'B'}; {@code CSOSN} nulo ou vazio vira {@code '102'};</li>
 *   <li><b>NORMAL</b> — casa com {@code CSTICMS}: com 3 caracteres usa do 2º ao 3º (o 1º é a
 *       origem da mercadoria), nulo ou vazio vira {@code '00'}. O {@code UPDATE} de NORMAL do
 *       script não filtra tabela; aqui vale {@code cst.tabela = 'A'}, que é o par documentado do
 *       regime e evita casar um código na tabela errada.</li>
 * </ul>
 * Rodar os dois blocos em sequência, como o texto do script faz, jogaria todo cliente do Simples
 * na tabela de CST. O CFOP sai do CST: {@code id_cst 9 ou 22 → 355, senão 289}, e fica
 * {@code NULL} quando não houve CST ({@code where id_cst is not null} do script).
 *
 * <p><b>Pós-ajuste do script:</b> {@code update lc_sistemas.produto set referencia='' where
 * referencia = codigo} — roda no destino, depois do laço.
 */
public class MercadinhoProdutoStep extends MercadinhoStepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mapaCateg = (Map<String, Integer>) ctx.get("mapaCategoriaMercadinho");
        Map<String, Integer> mapaUnid  = (Map<String, Integer>) ctx.get("mapaUnidadeMercadinho");
        if (mapaCateg == null) mapaCateg = new HashMap<String, Integer>();
        if (mapaUnid  == null) mapaUnid  = new HashMap<String, Integer>();

        Map<String, Integer> mapaCst = new HashMap<String, Integer>();
        try {
            loadStrInt(my, "SELECT codigotributario, id FROM lc_sistemas.cst WHERE tabela = '"
                + (simples ? "B" : "A") + "'", mapaCst, true);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando CST do destino: " + e.getMessage(), e);
        }

        int ins = 0, ign = 0, err = 0, semCst = 0, semCateg = 0, semUnid = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, PREFIXO_BALANCA, CODBARRA, REFERENCIA, LOCALIZACAO, "
                + "ALIQ_ICM, ALIQ_PIS, ALIQ_COF, ALIQ_IPI, REDUCAO_BASE, FCP, "
                + "PR_CUSTO, PR_VENDA, QTD_ATUAL, QTD_MIN, "
                + "CSTS, CSTIPI, CSOSN, CSTICMS, NCM, ATIVO, "
                + "PRECO_ATACADO, QTD_ATACADO, PRODUTO_PESADO, SERVICO, DT_CADASTRO, "
                + "DESCRICAO, GRUPO, UNIDADE "
                + "FROM PRODUTO WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
                + "codigo, descricao, codigo_barras, referencia, local, "
                + "trib_icmsaliqsaida, trib_pisaliqsaida, trib_cofinsaliqsaida, "
                + "preco_custo, preco_venda, estoque, estoque_minimo, "
                + "trib_pissaida, trib_cofinssaida, trib_ipisaida, trib_genero, ativo, "
                + "preco_venda2, qtd_minimapv2, id_unidadeatacado2, "
                + "trib_ipialiqsaida, trib_icmsaliqredbasecalcsaida, trib_icmsfcpaliq, "
                + "pode_fracionado, tipo_produto, datahora_cadastro, nome, pode_balanca, "
                + "id_categoria, id_unidade, id_fornecedor, id_cst, id_cfop, "
                + "id_ncm, id_fabricante, id_cest, id_empresa) "
                + "VALUES (?,?,?,?,?,"
                + "?,?,?,"
                + "?,?,?,?,"
                + "?,?,?,?,?,"
                + "?,?,?,"
                + "?,?,?,"
                + "?,?,?,?,?,"
                + "?,?,NULL,?,?,"
                + "NULL,NULL,NULL," + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = txt(rs, "DESCRICAO");
                if (nome.isEmpty()) { ign++; continue; }

                String prefixoBalanca = codigoTexto(txt(rs, "PREFIXO_BALANCA"));
                boolean temBalanca    = !prefixoBalanca.isEmpty();
                String codigo         = temBalanca ? prefixoBalanca : codigoTexto(txt(rs, "CODIGO"));

                String ncm = codigoTexto(txt(rs, "NCM"));
                String genero = ncm.length() >= 2 ? ncm.substring(0, 2) : ncm;

                Integer idCateg = mapaCateg.get(chave(txt(rs, "GRUPO")));
                Integer idUnid  = mapaUnid.get(fit(txt(rs, "UNIDADE"), 10).toUpperCase());
                if (idCateg == null) semCateg++;
                if (idUnid  == null) semUnid++;

                Integer idCst = mapaCst.get(chaveCst(rs, simples));
                if (idCst == null) semCst++;

                double precoAtacado = numBR(rs, "PRECO_ATACADO");
                boolean temAtacado  = precoAtacado > 0.0;

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, "");                                   // principio_ativo: vazio na origem
                    pst.setString(3, fit(codigoTexto(txt(rs, "CODBARRA")), 15));
                    pst.setString(4, fit(txt(rs, "REFERENCIA"), 50));
                    pst.setString(5, fit(txt(rs, "LOCALIZACAO"), 80));
                    pst.setDouble(6, numBR(rs, "ALIQ_ICM"));
                    pst.setDouble(7, numBR(rs, "ALIQ_PIS"));
                    pst.setDouble(8, numBR(rs, "ALIQ_COF"));
                    pst.setDouble(9, numBR(rs, "PR_CUSTO"));
                    pst.setDouble(10, numBR(rs, "PR_VENDA"));
                    pst.setDouble(11, numBR(rs, "QTD_ATUAL"));
                    pst.setDouble(12, numBR(rs, "QTD_MIN"));
                    pst.setString(13, fit(txt(rs, "CSTS"), 2));
                    pst.setString(14, fit(txt(rs, "CSTS"), 2));
                    pst.setString(15, fit(txt(rs, "CSTIPI"), 2));
                    pst.setString(16, fit(genero, 3));
                    pst.setString(17, "N".equalsIgnoreCase(txt(rs, "ATIVO")) ? "0" : "1");
                    pst.setDouble(18, precoAtacado);
                    setDoubleOrNull(pst, 19, temAtacado ? Double.valueOf(numBR(rs, "QTD_ATACADO")) : null);
                    setIntOrNull(pst, 20, temAtacado ? idUnid : null);
                    pst.setDouble(21, numBR(rs, "ALIQ_IPI"));
                    pst.setDouble(22, numBR(rs, "REDUCAO_BASE"));
                    pst.setDouble(23, numBR(rs, "FCP"));
                    pst.setString(24, txt(rs, "PRODUTO_PESADO").isEmpty() ? "N" : "S");
                    pst.setString(25, "S".equalsIgnoreCase(txt(rs, "SERVICO")) ? "SERVICO" : "PRODUTO");
                    setTsOrNull(pst, 26, cadastro(rs));
                    pst.setString(27, fit(nome, 250));
                    pst.setString(28, temBalanca ? "S" : "N");
                    setIntOrNull(pst, 29, idCateg);
                    setIntOrNull(pst, 30, idUnid);
                    setIntOrNull(pst, 31, idCst);
                    setIntOrNull(pst, 32, cfopDoCst(idCst));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[MercadinhoProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // "CORRIGIR CODIGO IGUAIS" do script — roda no destino, depois de tudo inserido.
        execIgnore(my, "UPDATE lc_sistemas.produto SET referencia = '' WHERE referencia = codigo",
            "produto: referencia igual ao codigo");

        if (semCst > 0) {
            LOG.info("[MercadinhoProdutoStep] " + semCst + " produto(s) sem CST — o código da origem "
                + "não existe na tabela " + (simples ? "'B' (CSOSN)" : "'A' (CST)")
                + " do LC. Regime do job: " + (simples ? "SIMPLES" : "NORMAL") + ".");
        }
        if (semCateg > 0) {
            LOG.info("[MercadinhoProdutoStep] " + semCateg + " produto(s) sem categoria — grupo vazio "
                + "ou entre os que o script exclui ('Diversos'/'Geral'/'Padrao'). É o mesmo "
                + "resultado do JOIN do script.");
        }
        if (semUnid > 0) {
            LOG.info("[MercadinhoProdutoStep] " + semUnid + " produto(s) sem unidade — UNIDADE vazia na origem.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Chave de lookup em {@code lc_sistemas.cst}, pelo regime do job.
     *
     * <pre>
     * SIMPLES: if(csosn is null,'102',if(csosn='','102',csosn))
     * NORMAL : if(length(csticms)=3, substr(csticms,2,2),
     *              if(csticms is null,'00',if(csticms='','00',csticms)))
     * </pre>
     */
    private static String chaveCst(ResultSet rs, boolean simples) {
        if (simples) {
            String csosn = txt(rs, "CSOSN");
            return csosn.isEmpty() ? "102" : csosn.toUpperCase();
        }
        String cst = txt(rs, "CSTICMS");
        if (cst.isEmpty()) return "00";
        if (cst.length() == 3) return cst.substring(1, 3).toUpperCase();
        return cst.toUpperCase();
    }

    /** {@code concat(dt_cadastro,' ',time(now()))} do script: a data do cadastro com a hora atual. */
    private static Timestamp cadastro(ResultSet rs) {
        java.sql.Date d = data(rs, "DT_CADASTRO");
        if (d == null) return null;   // concat(NULL, …) do MySQL também devolve NULL
        java.util.Calendar agora = java.util.Calendar.getInstance();
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(d.getTime());
        c.set(java.util.Calendar.HOUR_OF_DAY, agora.get(java.util.Calendar.HOUR_OF_DAY));
        c.set(java.util.Calendar.MINUTE,      agora.get(java.util.Calendar.MINUTE));
        c.set(java.util.Calendar.SECOND,      agora.get(java.util.Calendar.SECOND));
        c.set(java.util.Calendar.MILLISECOND, 0);
        return new Timestamp(c.getTimeInMillis());
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback MercadinhoProdutoStep");
    }
}
