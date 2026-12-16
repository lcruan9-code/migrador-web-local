package br.com.lcsistemas.syspdv.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SYSPDV (Firebird) -> lc_sistemas.produto
 *
 * Le PRODUTO + TRIBUTACAO + ESTOQUE + PRODUTOAUX do Firebird.
 * Resolve todas as FKs usando mapas carregados pelos steps anteriores.
 * Per-row try-catch. Commit a cada 200 linhas.
 *
 * Colunas Firebird: PROCOD, PRODESRDZ, PRODES, PROPRCVDAVAR, PROPRCCST,
 *   PROPRCVDA2, PROQTDMINPRC2, PROPRCVDA3, PROQTDMINPRC3, GENCODIGO,
 *   PROPESVAR, PRODATCADINC, PRONCM, PROCEST, SECCOD, GRPCOD, PROUNID,
 *   TRBID, FORCOD, PROESTMIN, PROESTMAX
 */
@SuppressWarnings("unchecked")
public class ProdutoStep extends StepBase {

    @Override
    public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer>   mapaNcm     = ctx.getMapaNcm();
        Map<String, Integer>   mapaCest    = ctx.getMapaCest();
        Map<String, Integer>   mapaCateg   = ctx.getMapaCategoria();
        Map<String, Integer>   mapaUnidade = ctx.getMapaUnidade();
        Map<?, ?>              rawMapaForn = ctx.getMapaFornecedor();
        Map<String, Integer>   mapaSub     = (Map<String, Integer>)   ctx.get("mapaSubcategoria");
        Map<String, Integer>   mapaCstA    = (Map<String, Integer>)   ctx.get("mapaCstA");
        Map<String, Integer>   mapaCstB    = (Map<String, Integer>)   ctx.get("mapaCstB");
        Map<String, String[]>  mapaTrib    = (Map<String, String[]>)  ctx.get("mapaTributacao");

        if (mapaSub  == null) mapaSub  = new HashMap<String, Integer>();
        if (mapaCstA == null) mapaCstA = new HashMap<String, Integer>();
        if (mapaCstB == null) mapaCstB = new HashMap<String, Integer>();
        if (mapaTrib == null) mapaTrib = new HashMap<String, String[]>();

        // Mapa PROCOD -> estoque
        Map<String, Double> mapaEstoque = new HashMap<String, Double>();
        Statement stEst = null; ResultSet rsEst = null;
        try {
            stEst = fb.createStatement();
            rsEst = stEst.executeQuery("SELECT PROCOD, ESTATU FROM ESTOQUE");
            while (rsEst.next()) {
                String procod = rsEst.getString(1);
                if (procod != null) {
                    procod = procod.trim().replaceFirst("^0+", "");
                }
                mapaEstoque.put(procod, rsEst.getDouble(2));
            }
        } catch (SQLException e) {
            LOG.warning("[ProdutoStep] Erro lendo ESTOQUE: " + e.getMessage());
        } finally { close(rsEst); close(stEst); }

        // Mapa PROCOD -> TODOS os PROCODAUX (sem zeros à esquerda, sem repetido)
        //
        // Guardar só o primeiro perdia código de barras: no banco medido em 10/09/2026,
        // 8.797 produtos têm mais de um código (um deles tem 25), e ficar com o primeiro
        // descartaria 14.269 códigos que o cliente bipava no caixa.
        //
        // O .txt resolve isso com LEFT JOIN PRODUTOAUX no INSERT, o que gera uma linha de
        // produto por código — no banco medido, 99.322 produtos em vez de 85.053. É feio no
        // catálogo (nome repetido em 8.797 itens) e é de propósito: o destino tem UMA coluna
        // codigo_barras por linha e nenhuma tabela de barras, então cada código só bipa se
        // tiver a sua linha. Decisão confirmada pelo Ruan em 10/09/2026.
        //
        // A limpeza é a mesma do .txt (TRIM + tirar zeros à esquerda), e a deduplicação existe
        // porque dois códigos diferentes na origem podem virar o mesmo depois de tirar zeros.
        Map<String, java.util.List<String>> mapaBarras =
            new HashMap<String, java.util.List<String>>();
        Statement stAux = null; ResultSet rsAux = null;
        try {
            stAux = fb.createStatement();
            rsAux = stAux.executeQuery("SELECT PROCOD, PROCODAUX FROM PRODUTOAUX");
            while (rsAux.next()) {
                String procod = rsAux.getString(1);
                if (procod != null) {
                    procod = procod.trim().replaceFirst("^0+", "");
                }
                String aux = rsAux.getString(2);
                if (aux == null) continue;
                aux = aux.trim().replaceAll("^0+", "");
                if (aux.isEmpty()) continue;
                java.util.List<String> lista = mapaBarras.get(procod);
                if (lista == null) {
                    lista = new java.util.ArrayList<String>();
                    mapaBarras.put(procod, lista);
                }
                if (!lista.contains(aux)) lista.add(aux);
            }
        } catch (SQLException e) {
            LOG.warning("[ProdutoStep] Erro lendo PRODUTOAUX: " + e.getMessage());
        } finally { close(rsAux); close(stAux); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT PROCOD, PRODESRDZ, PRODES, PROPRCVDAVAR, PROPRCCST," +
                "  PROPRCVDA2, PROQTDMINPRC2, PROPRCVDA3, PROQTDMINPRC3," +
                "  GENCODIGO, PROPESVAR, PRODATCADINC," +
                "  PRONCM, PROCEST, SECCOD, GRPCOD, PROUNID, TRBID, FORCOD," +
                "  PROESTMIN, PROESTMAX FROM PRODUTO WHERE " + tamTexto(ctx, trimSql(ctx, "PRODES")) + " >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(" +
                "pode_fracionado,pode_balanca,datahora_cadastro,estoque_minimo,estoque_max," +
                "codigo,nome,descricao,preco_venda,preco_custo," +
                "preco_venda2,qtd_minimapv2,preco_venda3,qtd_minimapv3," +
                "trib_genero,codigo_barras,referencia," +
                "id_ncm,id_cest,id_categoria,id_subcategoria,id_unidade," +
                "estoque,id_cfop,id_cst,trib_icmsaliqsaida,id_fornecedor,id_empresa)" +
                " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String    procod    = rs.getString(1);
                if (procod != null) {
                    procod = procod.trim().replaceFirst("^0+", "");
                }
                String    prodesrdz = rs.getString(2);
                String    prodes    = rs.getString(3);
                double    proprcvda = rs.getDouble(4);
                double    proprccst = rs.getDouble(5);
                double    prcvda2   = rs.getDouble(6);
                double    qtdmin2   = rs.getDouble(7);
                double    prcvda3   = rs.getDouble(8);
                double    qtdmin3   = rs.getDouble(9);
                String    gencodigo = rs.getString(10);
                String    propesvar = rs.getString(11);
                Timestamp prodatcad = rs.getTimestamp(12);
                String    proncm    = rs.getString(13);
                String    procest   = rs.getString(14);
                String    seccod    = rs.getString(15);
                String    grpcod    = rs.getString(16);
                String    prounid   = rs.getString(17);
                String    trbid     = rs.getString(18);
                Object    forcodObj = rs.getObject(19);
                double    proestmin = rs.getDouble(20);
                double    proestmax = rs.getDouble(21);

                // Resolve FKs via mapas com segurança de tipo
                Integer idNcm   = mapaNcm.get(proncm  != null ? proncm.trim()  : "");
                Integer idCest  = mapaCest.get(procest != null ? procest.trim() : "");
                Integer idCateg = mapaCateg.get(seccod != null ? seccod.trim() : "");
                String  secT    = seccod != null ? seccod.trim() : "";
                String  grpT    = grpcod != null ? grpcod.trim() : "";
                Integer idSub   = mapaSub.get(secT + "|" + grpT);
                Integer idUnid  = mapaUnidade.get(prounid != null ? prounid.trim() : "");
                
                Integer idForn = null;
                if (forcodObj != null && rawMapaForn != null) {
                    Object val = rawMapaForn.get(forcodObj);
                    if (val == null && forcodObj instanceof String) {
                        try {
                            val = rawMapaForn.get(Integer.parseInt(((String) forcodObj).trim()));
                        } catch (NumberFormatException ignored) {}
                    } else if (val == null && forcodObj instanceof Number) {
                        val = rawMapaForn.get(((Number) forcodObj).intValue());
                    }
                    if (val instanceof Integer) {
                        idForn = (Integer) val;
                    } else if (val != null) {
                        try {
                            idForn = Integer.parseInt(val.toString());
                        } catch (NumberFormatException ignored) {}
                    }
                }

                double  estoque = mapaEstoque.getOrDefault(procod, 0.0);

                // Resolve CST/CFOP conforme o REGIME selecionado no portal (.txt: bloco NORMAL vs SIMPLES).
                boolean simples  = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
                Integer idCst    = null;
                int     idCfop   = 289;
                // Aliquota e' coluna DOUBLE no destino. Era String "" aqui, e
                // quando o produto nao casava na tabela de tributacao o ""
                // ia cru para setString -> "Data conversion error" e o INSERT
                // inteiro caia. Todos os outros sistemas usam setDouble nesta
                // coluna; so' o syspdv base destoava.
                double  aliqIcms = 0.0;
                String[] trib = mapaTrib.get(trbid != null ? trbid.trim() : "");
                if (trib != null) {
                    aliqIcms = numBR(trib[2]);
                    String trbtabb  = trib[0];
                    String trbcsosn = trib[1];
                    if (simples) {
                        String codB = (trbcsosn == null || trbcsosn.isEmpty() || "0".equals(trbcsosn)) ? "102" : trbcsosn;
                        idCst  = mapaCstB.get(codB);
                        idCfop = ("60".equals(trbcsosn) || "500".equals(trbcsosn)) ? 355 : 289;
                    } else {
                        idCst  = mapaCstA.get(trbtabb);
                        idCfop = (idCst != null && (idCst == 9 || idCst == 22)) ? 355 : 289;
                    }
                }

                String codigoOriginal = String.valueOf(procod).replaceAll("^0+", "");
                boolean deBalanca = ehDeBalanca(propesvar);
                // Item de balança leva o código no formato que a balança lê (ver
                // codigoDeBalanca); o original segue valendo para achar a linha principal.
                String codigo = deBalanca ? codigoDeBalanca(codigoOriginal) : codigoOriginal;

                // Uma linha por código auxiliar, como o LEFT JOIN do .txt.
                java.util.List<String> codigos =
                    barrasDoProduto(mapaBarras.get(procod), codigoOriginal, deBalanca);

                if (proestmax > 1000000.0) proestmax = 0.0;
                if (proprccst > 1000000.0) proprccst = 0.0;
                // PRODES = descricao completa -> vai para `nome`
                // PRODESRDZ = descricao reduzida -> vai para `descricao`
                // Estava invertido: o `nome` recebia a reduzida e a `descricao` a
                // completa, ao contrario da convencao dos demais sistemas (ex.:
                // AcmilProdutoStep, onde `descricao` recebe DESCRICAORESUMIDA).
                // A queda para a completa continua, para a reduzida nunca ir vazia.
                String descricaoReduzida = (prodesrdz != null && !prodesrdz.trim().isEmpty())
                                           ? prodesrdz.trim() : prodes.trim();

                // ── Estoque: só na linha principal ────────────────────────────────
                //
                // Cada código auxiliar vira uma linha (decisão de 10/09/2026, para todo código
                // bipar no caixa), mas o saldo é UM só. Repetindo o estoque em cada linha, o
                // LC mostra mais mercadoria do que existe: medido no SYSPDV em 09/10/2026,
                // 3.785 produtos com 2+ códigos punham 619.578 unidades fantasma (1.796.269
                // reais viravam 2.415.848 no destino). Decisão do Ruan em 09/10/2026: o saldo
                // fica na linha principal e as demais entram zeradas.
                //
                // Principal é a linha cujo código de barras é o próprio código do produto;
                // não havendo, é a primeira da lista.
                int linhaComEstoque = codigos.indexOf(codigoOriginal);
                if (linhaComEstoque < 0) linhaComEstoque = 0;

                int posicaoLinha = -1;
                for (String barras : codigos) {
                    posicaoLinha++;
                    // O .txt separa por tamanho: até 14 é código de barras, acima disso é
                    // referência (a coluna codigo_barras do destino é varchar(15)).
                    String codigoBarras = barras.length() <= 14 ? barras : "";
                    String referencia   = barras.length() >  14 ? barras : "";
                    // "update produto set codigo = '' where codigo_barras = codigo" do .txt:
                    // repetir o mesmo valor nas duas colunas não ajuda ninguém a achar o item.
                    // Item de balança é exceção: sem o código, a balança não acha o produto.
                    String codigoLinha  = (!deBalanca && codigo.equals(codigoBarras)) ? "" : codigo;

                    try {
                        String flagBalanca = deBalanca ? "S" : "N";
                        pst.setString(1, flagBalanca);  pst.setString(2, flagBalanca);
                        pst.setTimestamp(3, prodatcad != null ? prodatcad : new Timestamp(System.currentTimeMillis()));
                        pst.setDouble(4, proestmin);  pst.setDouble(5, proestmax);
                        pst.setString(6, codigoLinha); pst.setString(7, prodes.trim());
                        pst.setString(8, descricaoReduzida); pst.setDouble(9, proprcvda);
                        pst.setDouble(10, proprccst); pst.setDouble(11, prcvda2);
                        pst.setDouble(12, qtdmin2);   pst.setDouble(13, prcvda3);
                        pst.setDouble(14, qtdmin3);
                        pst.setString(15, gencodigo != null ? gencodigo.trim() : "");
                        pst.setString(16, codigoBarras); pst.setString(17, referencia);
                        if (idNcm   != null) pst.setInt(18, idNcm);   else pst.setNull(18, Types.INTEGER);
                        if (idCest  != null) pst.setInt(19, idCest);  else pst.setNull(19, Types.INTEGER);
                        if (idCateg != null) pst.setInt(20, idCateg); else pst.setNull(20, Types.INTEGER);
                        if (idSub   != null) pst.setInt(21, idSub);   else pst.setNull(21, Types.INTEGER);
                        if (idUnid  != null) pst.setInt(22, idUnid);  else pst.setNull(22, Types.INTEGER);
                        pst.setDouble(23, posicaoLinha == linhaComEstoque ? estoque : 0.0);
                        pst.setInt(24, idCfop);
                        if (idCst   != null) pst.setInt(25, idCst);   else pst.setNull(25, Types.INTEGER);
                        pst.setDouble(26, aliqIcms);
                        if (idForn  != null) pst.setInt(27, idForn);  else pst.setNull(27, Types.INTEGER);
                        pst.executeUpdate();
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[ProdutoStep] Erro procod=" + procod
                            + (barras.isEmpty() ? "" : " barras=" + barras) + ": " + e.getMessage());
                        err++;
                    }
                    if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO do Firebird: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Quantos dígitos a balança espera no código do produto. */
    static final int BALANCA_DIGITOS = 6;

    /**
     * Item de balança: só o {@code PROPESVAR = 'S'}.
     *
     * <p>A coluna não é um sim/não — no banco do cliente (out/2026) ela traz <b>cinco</b>
     * valores: S (771 itens), N (84.640), P (11), D (3) e U (1). Os 15 de D/P/U são produtos
     * de unidade comuns (prato raso, pente, shampoo), não vão para balança. Esse valor ia
     * <b>cru</b> para {@code pode_balanca} e {@code pode_fracionado}, duas colunas varchar(1)
     * que o LC lê como 'S'/'N' — então o LC recebia 'D', 'P' e 'U' e não sabia o que fazer.
     */
    static boolean ehDeBalanca(String propesvar) {
        return propesvar != null && "S".equalsIgnoreCase(propesvar.trim());
    }

    /**
     * O código que a balança consegue ler: <b>seis dígitos, completados com zero à esquerda</b>.
     *
     * <p>A balança do cliente não lê o código como ele sai da migração, e o setor vinha
     * corrigindo item por item depois de migrar. {@code 17} (BATATA DOCE KG) vira
     * {@code 000017} e {@code 12345} vira {@code 012345}. No banco de referência são 771 itens
     * de balança: 23 de dois dígitos, 83 de três, 107 de quatro e 543 de cinco.
     *
     * <p>A primeira versão desta regra (13/10/2026) também acrescentava um zero à direita,
     * como o setor fazia à mão; o cliente desistiu dessa parte no mesmo dia e ficou só o
     * preenchimento à esquerda.
     *
     * <p><b>Código que já tem 6 dígitos ou mais fica como está.</b> São 15 itens no banco de
     * referência (como {@code 9994242} = PEPINO KG): não há zero a completar, e cortar dígito
     * de código alheio não é trabalho de migração.
     */
    static String codigoDeBalanca(String codigo) {
        String c = codigo == null ? "" : codigo.trim();
        if (c.isEmpty() || !c.matches("[0-9]+")) return c;
        if (c.length() >= BALANCA_DIGITOS) return c;
        StringBuilder sb = new StringBuilder();
        for (int i = c.length(); i < BALANCA_DIGITOS; i++) sb.append('0');
        return sb.append(c).toString();
    }

    /**
     * Os códigos de barras que o produto vai render — um por linha no destino.
     *
     * <p>Normalmente são os auxiliares de {@code PRODUTOAUX}. Produto sem auxiliar continua
     * rendendo UMA linha (é o LEFT, não o INNER do {@code .txt}), e é aí que entra a regra
     * nova.
     *
     * <h3>Quando o próprio código do produto É o código de barras</h3>
     *
     * <p><b>Medido na base de um cliente em 10/11/2026:</b> {@code PRODUTOAUX} com
     * <b>zero linhas</b> — a tabela inteira vazia, em 70.770 produtos — e
     * <b>64.668 produtos (91%)</b> com um {@code PROCOD} que é GTIN escaneável. Esse
     * cliente cadastra o EAN no código do produto e nunca usou a tabela auxiliar.
     *
     * <p>Que é intencional, e não número parecido com código de barras por acaso, os dados
     * provam: dos 63.890 produtos com 13 dígitos, <b>63.457 (99,3%)</b> têm o dígito
     * verificador correto. Em números aleatórios seriam ~10%.
     *
     * <p>Sem esta regra, o EAN ficava em {@code produto.codigo} e o {@code codigo_barras}
     * saía <b>vazio nos 70.754</b> — nada bipava no caixa. Era a reclamação do cliente. A
     * regra do chamador que esvazia o {@code codigo} quando ele é igual ao código de barras
     * nunca disparava, porque não havia barras com que comparar.
     *
     * <h3>Item de balança fica de fora</h3>
     *
     * <p>São 2.332 na base medida, 973 deles com {@code PROCOD} escaneável. O código do
     * item de balança é reescrito em formato próprio ({@code codigoDeBalanca}) <b>porque é
     * assim que a balança acha o produto</b>; mexer nele quebraria a balança do cliente.
     * Decisão do Ruan em 10/11/2026: aplicar a correção <b>sem tocar na balança</b>.
     *
     * <p>Cliente que usa a {@code PRODUTOAUX} normalmente não é afetado: a condição exige
     * que <b>não haja</b> auxiliar nenhum.
     *
     * @param auxiliares     os {@code PROCODAUX} do produto, ou {@code null} se não houver
     * @param codigoOriginal o {@code PROCOD} aparado e sem zeros à esquerda
     * @param deBalanca      item de balança — nunca entra na regra nova
     */
    static java.util.List<String> barrasDoProduto(java.util.List<String> auxiliares,
                                                  String codigoOriginal,
                                                  boolean deBalanca) {
        if (auxiliares != null && !auxiliares.isEmpty()) return auxiliares;
        // valido (e nao escaneavel): o codigo so' vira codigo de barras se o LC
        // ACEITAR ao salvar — prefixo incluido. Ver AjusteGeralStep.corrigirGtinMem.
        if (!deBalanca && GtinValidator.valido(codigoOriginal)) {
            return java.util.Collections.singletonList(codigoOriginal);
        }
        return java.util.Collections.singletonList("");
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}