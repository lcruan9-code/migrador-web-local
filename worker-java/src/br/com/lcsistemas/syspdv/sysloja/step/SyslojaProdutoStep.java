package br.com.lcsistemas.syspdv.sysloja.step;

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
 * SYS LOJA / TK2000 ({@code produtos} + {@code codbarra}) → {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT (bloco PRODUTO): {@code insert into lc_sistemas.produto(pode_balanca,
 * pode_fracionado, codigo, nome, codigo_barras, referencia, descricao, preco_custo,
 * preco_compra, preco_venda, preco_venda2, datahora_cadastro, estoque, pode_lerpeso, local,
 * ativo, trib_genero, comb_cprodanp, trib_pisaliqsaida, trib_cofinsaliqsaida, trib_pissaida,
 * trib_cofinssaida, id_*, id_empresa) ... where length(trim(despro))>=1}, com
 * {@code auto_increment = 100000} — o primeiro produto migrado é o id 100000.
 *
 * <p><b>Produto de balança.</b> {@code if(unidade='KG', ...)} decide três coisas de uma vez:
 * {@code pode_balanca}, {@code pode_fracionado} e o código zero-preenchido em 6 dígitos
 * ({@code lpad(codpro,6,0)}), que é o formato que a balança lê.
 *
 * <p><b>Código de barras.</b> O script apaga de {@code codbarra} as linhas em que a "barra" é
 * o próprio código interno ({@code delete where cast(codpro as char) = codbar}) e depois manda
 * barra de até 14 caracteres para {@code codigo_barras} e a maior que isso para
 * {@code referencia}. Aqui a origem é só-leitura: a linha lixo é descartada na leitura, e
 * quando o produto tem mais de uma barra vale a de melhor formato (EAN-13, depois DUN-14,
 * UPC-12, EAN-8) — sem isso a barra escolhida seria a que viesse primeiro.
 *
 * <p><b>Referência.</b> A regra do script só preenche {@code referencia} quando existe barra
 * com mais de 14 caracteres; quando não existe, fica a {@code Referencia} que o próprio
 * produto já tem na origem — o script a sobrescrevia com vazio porque assumia que a coluna
 * não existia (ele faz {@code ADD COLUMN referencia}, que numa base com a coluna daria erro).
 *
 * <p><b>Tributação por regime.</b> O script só escreveu o ramo SIMPLES (tabela 'B' de
 * {@code lc_sistemas.cst}, a partir de {@code CSOSimples}); o ramo NORMAL (tabela 'A', a
 * partir de {@code CST}) segue a regra padrão do worker. O CFOP acompanha: substituição
 * tributária ({@code '60'} no normal, {@code '500'} no simples) vai para o CFOP de ST, o
 * resto para o CFOP padrão.
 */
public class SyslojaProdutoStep extends StepBase {

    /** SCRIPT: {@code alter table lc_sistemas.produto auto_increment = 100000}. */
    private static final int AUTO_INCREMENT_INICIAL = 100000;

    /** Unidade que marca produto pesado na balança. */
    private static final String UNIDADE_BALANCA = "KG";

    /** Largura do código de balança — {@code lpad(codpro,6,0)} do script. */
    private static final int DIGITOS_CODIGO_BALANCA = 6;

    /** Acima disso a "barra" não é GTIN: o script manda para a referência. */
    private static final int MAX_CODIGO_BARRAS = 14;

    /** ids de {@code lc_sistemas.cfop}: substituição tributária e operação comum. */
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        boolean somenteAtivos = ctx.getConfig().isSomenteAtivos();
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer>  mapaNcm      = ctx.getMapaNcm();
        Map<String, Integer>  mapaUnidade  = ctx.getMapaUnidade();
        Map<String, Integer>  mapaCest     = ctx.getMapaCest();
        Map<Integer, Integer> mapaCat      = mapaInt(ctx, SyslojaCategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaFab      = mapaInt(ctx, SyslojaFabricanteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaForn     = ctx.getMapaFornecedor();
        Map<Integer, String[]> barras      = carregarBarras(ctx, origem);

        LOG.info("[SyslojaProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | somenteAtivos=" + somenteAtivos + " | barras=" + barras.size() + " produto(s)");

        int ins = 0, ign = 0, err = 0, inativos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT CodPro, DesPro, NomeAdicional, Referencia, MED_PRINCI, PcoCus, PcoCom, "
                + "PcoVen, PcoAta, DataCadastro, EstAtu, LerPeso, Local, Inativo, NCM_SH, "
                + "CProdANP, PerPis, PerConfins, CSTPis, CSTCofins, Unidade, CodGru, MED_LAB, "
                + "CodFor, cest, CST, CSOSimples "
                + "FROM " + SyslojaEsquema.tabela(ctx, origem, "produtos"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(pode_balanca, pode_fracionado, codigo, nome, "
                + "codigo_barras, referencia, descricao, preco_custo, preco_compra, preco_venda, "
                + "preco_venda2, datahora_cadastro, estoque, pode_lerpeso, local, ativo, "
                + "trib_genero, comb_cprodanp, trib_pisaliqsaida, trib_cofinsaliqsaida, "
                + "trib_pissaida, trib_cofinssaida, id_ncm, id_unidade, id_categoria, "
                + "id_fabricante, id_fornecedor, id_cst, id_cfop, id_cest, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = txt(rs.getString("DesPro"));
                if (nome.isEmpty()) { ign++; continue; }        // SCRIPT: length(trim(despro))>=1

                boolean inativo = !"0".equals(txt(rs.getString("Inativo")));
                if (inativo) inativos++;
                if (inativo && somenteAtivos) { ign++; continue; }

                Integer codPro  = toIntOrNull(rs.getString("CodPro"));
                String unidade  = SyslojaUnidadeStep.norm(rs.getString("Unidade"));
                boolean balanca = UNIDADE_BALANCA.equals(unidade);

                String codigo = codPro == null ? "" : String.valueOf(codPro);
                if (balanca) codigo = zeros(codigo, DIGITOS_CODIGO_BALANCA);

                String principio = txt(rs.getString("MED_PRINCI"));
                String descricao = !principio.isEmpty() ? principio : txt(rs.getString("NomeAdicional"));

                String[] b = codPro != null ? barras.get(codPro) : null;
                String codigoBarras = b != null ? b[0] : "";
                String referencia   = b != null && !b[1].isEmpty() ? b[1] : txt(rs.getString("Referencia"));

                String ncm = SyslojaNcmStep.norm(rs.getString("NCM_SH"));
                String genero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                Integer idNcm  = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idUnid = unidade.isEmpty() ? null : mapaUnidade.get(unidade);
                String cest    = SyslojaCestStep.norm(rs.getString("cest"));
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idCat  = chave(mapaCat,  rs.getString("CodGru"));
                Integer idFab  = chave(mapaFab,  rs.getString("MED_LAB"));
                Integer idForn = chave(mapaForn, rs.getString("CodFor"));

                int[] cstCfop = simples
                    ? resolverSimples(rs.getString("CSOSimples"), mapaCst)
                    : resolverNormal(rs.getString("CST"), mapaCst);

                try {
                    pst.setString(1,  balanca ? "S" : "N");            // pode_balanca
                    pst.setString(2,  balanca ? "S" : "N");            // pode_fracionado
                    pst.setString(3,  fit(codigo, 50));
                    pst.setString(4,  fit(nome, 250));
                    pst.setString(5,  fit(codigoBarras, 15));
                    pst.setString(6,  fit(referencia, 50));
                    pst.setString(7,  fit(descricao, 250));
                    pst.setDouble(8,  numBR(rs, "PcoCus"));
                    pst.setDouble(9,  numBR(rs, "PcoCom"));
                    pst.setDouble(10, numBR(rs, "PcoVen"));
                    pst.setDouble(11, numBR(rs, "PcoAta"));            // preco_venda2 = atacado
                    pst.setString(12, SyslojaData.dataHora(rs, "DataCadastro"));
                    pst.setDouble(13, numBR(rs, "EstAtu"));
                    pst.setString(14, "1".equals(txt(rs.getString("LerPeso"))) ? "S" : "N");
                    pst.setString(15, fit(txt(rs.getString("Local")), 80));
                    pst.setString(16, inativo ? "0" : "1");
                    pst.setString(17, fit(genero, 3));
                    pst.setString(18, fit(txt(rs.getString("CProdANP")), 10));
                    pst.setDouble(19, numBR(rs, "PerPis"));
                    pst.setDouble(20, numBR(rs, "PerConfins"));
                    pst.setString(21, fit(txt(rs.getString("CSTPis")), 2));
                    pst.setString(22, fit(txt(rs.getString("CSTCofins")), 2));
                    setIntOrNull(pst, 23, idNcm);
                    setIntOrNull(pst, 24, idUnid);
                    setIntOrNull(pst, 25, idCat);
                    setIntOrNull(pst, 26, idFab);
                    setIntOrNull(pst, 27, idForn);
                    setIntOrNull(pst, 28, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(29, cstCfop[1]);
                    setIntOrNull(pst, 30, idCest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SyslojaProdutoStep] CodPro=" + codPro + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto CodPro=" + codPro + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SyslojaProdutoStep] inativos na origem: " + inativos
            + (somenteAtivos ? " (nenhum migrado — filtro 'só ativos')" : " (migrados como inativos)"));
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    // ── código de barras ─────────────────────────────────────────────────────

    /**
     * {@code CodPro → {melhor barra até 14, primeira barra maior que 14}}.
     * Descarta a linha em que a barra é o próprio código interno (o {@code delete} do script).
     */
    private Map<Integer, String[]> carregarBarras(MigracaoContext ctx, Connection origem) {
        Map<Integer, String[]> mapa = new HashMap<Integer, String[]>();
        if (!SyslojaEsquema.existe(ctx, origem, "codbarra")) {
            LOG.warning("[SyslojaProdutoStep] A origem não tem a tabela codbarra — produtos sem barras.");
            return mapa;
        }
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT CodPro, CodBar FROM "
                + SyslojaEsquema.tabela(ctx, origem, "codbarra"));
            while (rs.next()) {
                Integer codPro = toIntOrNull(rs.getString(1));
                String barra = txt(rs.getString(2));
                if (codPro == null || barra.isEmpty()) continue;
                if (barra.equals(String.valueOf(codPro))) continue;   // SCRIPT: barra = código interno

                String[] atual = mapa.get(codPro);
                if (atual == null) { atual = new String[]{ "", "" }; mapa.put(codPro, atual); }

                if (barra.length() > MAX_CODIGO_BARRAS) {
                    if (atual[1].isEmpty()) atual[1] = barra;
                } else if (pontuar(barra) > pontuar(atual[0])) {
                    atual[0] = barra;
                }
            }
        } catch (SQLException e) {
            LOG.warning("[SyslojaProdutoStep] Erro lendo codbarra: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** Quanto mais parecido com GTIN, maior a nota: EAN-13 &gt; DUN-14 &gt; UPC-12 &gt; EAN-8. */
    static int pontuar(String barra) {
        if (barra == null || barra.isEmpty()) return -1;
        if (!barra.matches("[0-9]+")) return 0;
        switch (barra.length()) {
            case 13: return 5;
            case 14: return 4;
            case 12: return 3;
            case 8:  return 2;
            default: return 1;
        }
    }

    // ── CST / CFOP ───────────────────────────────────────────────────────────

    /** {@code codigotributario → id} da tabela pedida ('A' = CST normal, 'B' = CSOSN simples). */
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
        LOG.info("[SyslojaProdutoStep] CST tabela '" + tabela + "': " + mapa.size() + " codigo(s)");
        return mapa;
    }

    /**
     * SIMPLES (tabela 'B') — tradução do SCRIPT:
     * {@code if(csosimples is null,'102', if(csosimples='','102', if(csosimples=0,'102',
     * if(csosimples=30,'300', if(csosimples=41,'400', if(csosimples=60,'500', csosimples))))))}.
     */
    static int[] resolverSimples(String raw, Map<String, Integer> mapaCstB) {
        String v = normalizar(raw);
        String alvo;
        if (v.isEmpty() || eq(v, 0))  alvo = "102";
        else if (eq(v, 30))           alvo = "300";
        else if (eq(v, 41))           alvo = "400";
        else if (eq(v, 60))           alvo = "500";
        else                          alvo = v;
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, "500".equals(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /** NORMAL (tabela 'A') — regra padrão do worker; o script só cobriu o SIMPLES. */
    static int[] resolverNormal(String raw, Map<String, Integer> mapaCstA) {
        String v = normalizar(raw);
        String alvo;
        if (v.isEmpty())    alvo = "00";
        else if (eq(v, 400)) alvo = "41";
        else if (eq(v, 500)) alvo = "60";
        else if (eq(v, 102)) alvo = "00";
        else                 alvo = v;
        if (!mapaCstA.containsKey(alvo) && alvo.length() == 3) {
            // CST de 3 dígitos costuma ser origem+CST ('041' = origem 0, CST 41).
            String semOrigem = alvo.substring(1);
            if (mapaCstA.containsKey(semOrigem)) alvo = semOrigem;
        }
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, "60".equals(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /** Só dígitos, sem a parte decimal e sem zeros à esquerda ('0.000' e '000' viram '00'). */
    static String normalizar(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        // Corta a parte decimal antes de tirar a pontuação: sem isso "41,00" viraria "4100".
        int decimal = v.length();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '.' || c == ',') { decimal = i; break; }
        }
        v = v.substring(0, decimal);
        v = v.replaceAll("[^0-9]", "");
        if (v.isEmpty()) return "";
        int i = 0;
        while (i < v.length() - 1 && v.charAt(i) == '0') i++;
        v = v.substring(i);
        if ("0".equals(v)) return "";                     // zero = "sem CST declarado"
        return v.length() == 1 ? "0" + v : v;
    }

    private static boolean eq(String v, int n) {
        return v.equals(String.valueOf(n)) || v.equals(n < 10 ? "0" + n : String.valueOf(n));
    }

    // ── auxiliares ───────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    private static Integer chave(Map<Integer, Integer> mapa, String valor) {
        Integer k = toIntOrNull(valor);
        return k == null ? null : mapa.get(k);
    }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    /** {@code lpad(valor, largura, '0')}. */
    static String zeros(String valor, int largura) {
        StringBuilder sb = new StringBuilder(valor);
        while (sb.length() < largura) sb.insert(0, '0');
        return sb.toString();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}
