package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Estoque das FILIAIS do ARPA → {@code estoquesaldo} com o {@code id_empresa} de cada uma.
 *
 * <p><b>Só o saldo, e nada mais.</b> O cliente com várias lojas tem um banco ARPA por loja (o
 * sistema é mono-empresa por banco: não há tabela de empresas, nem coluna de filial no
 * estoque — {@code produtos.quantidade} é uma coluna só). O cadastro inteiro — produto,
 * cliente, fornecedor, contas — vem da <b>matriz</b>, que é o banco principal do pacote. Das
 * filiais aproveita-se apenas quanto cada uma tem de cada produto.
 *
 * <p><b>A empresa da filial NÃO é criada</b>, por decisão do operador em 01/12/2026: o
 * {@code estoquesaldo} aponta para {@code id_empresa = 2, 3…} e quem montar o LC depois é que
 * cadastra essas empresas. O {@code localestoque} de cada filial é criado, para o saldo não
 * cair no depósito da matriz.
 *
 * <p><b>O produto da filial casa com o da matriz pelo {@code produtos.codigo}</b> — é o mesmo
 * sistema e o mesmo catálogo nas duas bases. Quem não casar é contado e aparece no log: é
 * produto que existe na filial e não na matriz, e seu saldo <b>não</b> entra (criar o cadastro
 * aqui contrariaria o pedido, que é trazer só estoque).
 *
 * <p><b>Roda depois do {@code AjusteGeralStep}</b> e <b>não limpa</b> a {@code estoquesaldo}:
 * o ajuste geral já a reescreveu com o saldo da matriz (empresa 1), e este step apenas
 * acrescenta as filiais. Limpar aqui apagaria a matriz — foi o que aconteceu no iMendes
 * quando a ordem estava invertida.
 *
 * <p>Saldo negativo vira zero, como em toda a casa, e produto com saldo zero não gera linha.
 * Numa distribuidora de gás isso pesa: na base de referência (CEARA GAS, 01/12/2026) são 16
 * produtos, dos quais 5 positivos (369 unidades), 5 negativos (−69.293) e 6 zerados.
 */
public class ArpaEstoqueFilialStep extends StepBase {

    /** Natureza "ajuste por correção de divergência" — a mesma do step compartilhado. */
    private static final int NATUREZA_AJUSTE = 13;

    @Override public String getNome() { return "EstoqueFilialStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        if (!ctx.getConfig().isMigrarEstoqueFiliais()) {
            LOG.info("[ArpaEstoqueFilialStep] opcao desligada no portal — so' a matriz.");
            contarInseridos(ctx, 0);
            return;
        }

        List<String> filiais = ctx.getConfig().getArquivosExtras();
        if (filiais == null || filiais.isEmpty()) {
            // Não é erro: o operador marcou a opção e mandou um banco só. Mas ele precisa
            // saber, senão vai procurar o estoque da filial no LC e não vai achar.
            LOG.warning("[ArpaEstoqueFilialStep] ATENCAO: a opcao 'migrar estoques das filiais'"
                + " esta' marcada, mas o pacote tem UM banco so'. Cada filial do ARPA e' um"
                + " banco separado: mande um .zip/.rar com uma pasta por loja para o estoque"
                + " delas vir junto.");
            guardarAmostraErro(ctx, "opcao de estoque das filiais marcada, mas o pacote so' tem"
                + " o banco da matriz — nenhum estoque de filial foi migrado");
            contarInseridos(ctx, 0);
            return;
        }

        Connection my = ctx.getDestinoConn();
        Map<String, Integer> produtosDaMatriz = carregarProdutosDaMatriz(my);
        if (produtosDaMatriz.isEmpty()) {
            throw new MigracaoException(getNome(),
                "nenhum produto no destino: o estoque das filiais nao tem a que se ligar");
        }

        List<String> bancos = ctx.getConfig().getBancosFiliais();

        int ins = 0, err = 0;
        for (int i = 0; i < filiais.size(); i++) {
            int empresa = i + 2;            // a matriz e' a 1
            String caminho = filiais.get(i);
            String banco = (bancos != null && i < bancos.size()) ? bancos.get(i) : null;
            if (banco == null) {
                LOG.warning("[ArpaEstoqueFilialStep] a base da filial " + empresa + " ("
                    + new java.io.File(caminho).getName() + ") NAO foi restaurada — o estoque"
                    + " dela nao vem. Confira o arquivo dentro do pacote.");
                guardarAmostraErro(ctx, "filial " + empresa + " nao restaurada: "
                    + new java.io.File(caminho).getName());
                err++;
                continue;
            }
            int[] r = migrarFilial(ctx, my, produtosDaMatriz, empresa, caminho, banco);
            ins += r[0];
            err += r[1];
        }
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** {@code produto.codigo} → {@code produto.id} da matriz (empresa 1). */
    private Map<String, Integer> carregarProdutosDaMatriz(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigo FROM lc_sistemas.produto");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod == null) continue;
                mapa.put(cod.trim(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[ArpaEstoqueFilialStep] produtos da matriz: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** Lê uma base de filial e grava o saldo dela. Devolve {@code [inseridos, erros]}. */
    private int[] migrarFilial(MigracaoContext ctx, Connection my, Map<String, Integer> matriz,
                               int empresa, String caminho, String banco) throws MigracaoException {
        int local = garantirLocalEstoque(my, empresa, caminho);

        int ins = 0, err = 0, semPar = 0, semSaldo = 0;
        double soma = 0;
        Connection filial = null;
        Statement st = null; ResultSet rs = null;
        PreparedStatement pAjuste = null, pMov = null, pSaldo = null;
        try {
            filial = abrirFilial(ctx, banco);
            st = filial.createStatement();
            st.setFetchSize(500);
            rs = st.executeQuery("SELECT codigo, quantidade FROM produtos");

            pAjuste = prepararInsert(my,
                "INSERT INTO lc_sistemas.ajusteestoque(id_empresa, id_localestoque,"
                + " id_naturezaoperacao, id_usuario, id_produto, id_lote, estoque_desejado,"
                + " estoque_antigo, diferenca, data_hora, obs, status)"
                + " VALUES (?,?," + NATUREZA_AJUSTE + ",1,?,0,?,0,?,CURRENT_TIMESTAMP,"
                + " 'MIGRACAO FILIAL', 'AEC')",
                Statement.RETURN_GENERATED_KEYS);

            pMov = prepararInsert(my,
                "INSERT INTO lc_sistemas.estoque(id_empresa, id_localestoque,"
                + " id_naturezaoperacao, id_controle, id_produto, id_lote, quantidade,"
                + " data_hora, operacao, tipo, descricao_tipo, descricao)"
                + " VALUES (?,?," + NATUREZA_AJUSTE + ",?,?,0,?,CURRENT_TIMESTAMP,'E','AEC',"
                + " 'AJUSTE DE ESTOQUE RAPIDO', 'AJUSTE DE ESTOQUE RAPIDO')");

            pSaldo = prepararInsert(my,
                "INSERT INTO lc_sistemas.estoquesaldo(id_empresa, id_produto, id_localestoque,"
                + " quantidade, datahora_alteracao) VALUES (?,?,?,?,CURRENT_TIMESTAMP)");

            while (rs.next()) {
                String codigo = rs.getString("codigo");
                if (codigo == null) continue;
                Integer idProduto = matriz.get(codigo.trim());
                if (idProduto == null) { semPar++; continue; }

                double qtd = saldo(rs.getDouble("quantidade"));
                if (qtd <= 0) { semSaldo++; continue; }

                try {
                    pAjuste.setInt(1, empresa);
                    pAjuste.setInt(2, local);
                    pAjuste.setInt(3, idProduto.intValue());
                    pAjuste.setDouble(4, qtd);
                    pAjuste.setDouble(5, qtd);
                    pAjuste.executeUpdate();
                    int idAjuste = 0;
                    ResultSet gk = pAjuste.getGeneratedKeys();
                    if (gk.next()) idAjuste = gk.getInt(1);
                    close(gk);

                    pMov.setInt(1, empresa);
                    pMov.setInt(2, local);
                    pMov.setInt(3, idAjuste);
                    pMov.setInt(4, idProduto.intValue());
                    pMov.setDouble(5, qtd);
                    pMov.executeUpdate();

                    pSaldo.setInt(1, empresa);
                    pSaldo.setInt(2, idProduto.intValue());
                    pSaldo.setInt(3, local);
                    pSaldo.setDouble(4, qtd);
                    pSaldo.executeUpdate();

                    soma += qtd;
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ArpaEstoqueFilialStep] empresa=" + empresa + " codigo="
                        + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "estoque filial empresa=" + empresa + " codigo="
                        + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo a base da filial " + empresa + " (" + caminho + "): "
                + e.getMessage(), e);
        } catch (Exception e) {
            throw new MigracaoException(getNome(),
                "Nao consegui abrir a base da filial " + empresa + " (" + caminho + "): "
                + e.getMessage(), e);
        } finally {
            close(rs); close(st); close(pAjuste); close(pMov); close(pSaldo);
            if (filial != null) try { filial.close(); } catch (Exception ignored) { }
        }

        LOG.info("[ArpaEstoqueFilialStep] filial " + empresa + " (local " + local + "): "
            + ins + " produto(s) com saldo, somando " + Math.round(soma * 1000) / 1000.0
            + " unidade(s); " + semSaldo + " sem saldo positivo; " + semPar
            + " sem produto correspondente na matriz (nao migrados).");
        return new int[]{ ins, err };
    }

    /**
     * Cria o {@code localestoque} da filial e devolve o id.
     *
     * <p>O local recebe o mesmo número da empresa. Isso é escolha, não regra do LC — nada
     * obriga {@code id_localestoque == id_empresa} —, mas numa base que nasce da migração é o
     * que deixa o resultado legível para quem for conferir. O nome sai da pasta de onde veio o
     * banco, que é como o operador reconhece a loja.
     */
    private int garantirLocalEstoque(Connection my, int empresa, String caminho) {
        String nome = nomeDaLoja(caminho);
        PreparedStatement pst = null;
        try {
            execIgnore(my, "DELETE FROM lc_sistemas.localestoque WHERE id = " + empresa,
                "limpa localestoque " + empresa);
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.localestoque(id, id_empresa, nome, ativo)"
                + " VALUES (" + empresa + ", " + empresa + ", ?, '1')");
            pst.setString(1, fit(nome, 45));
            pst.executeUpdate();
            my.commit();
        } catch (SQLException e) {
            LOG.warning("[ArpaEstoqueFilialStep] localestoque " + empresa + ": " + e.getMessage());
        } finally { close(pst); }
        return empresa;
    }

    /** Nome da loja = nome da pasta que continha o banco; sem pasta, "FILIAL". */
    static String nomeDaLoja(String caminho) {
        if (caminho == null || caminho.isEmpty()) return "FILIAL";
        java.io.File f = new java.io.File(caminho);
        java.io.File pai = f.getParentFile();
        String nome = pai != null ? pai.getName() : "";
        if (nome.isEmpty() || "extraido".equalsIgnoreCase(nome)) return "FILIAL";
        return nome.toUpperCase();
    }

    /** Saldo que vai para o LC: negativo e NaN viram zero; o teto é o da coluna. */
    static double saldo(double qtd) {
        if (Double.isNaN(qtd) || Double.isInfinite(qtd) || qtd <= 0) return 0;
        return qtd > 99999999.9999 ? 99999999.9999 : qtd;
    }

    /**
     * Abre a base de uma filial.
     *
     * <p>O banco já foi restaurado pelo engine <b>no mesmo container</b> do principal, com um
     * nome por loja: muda só o nome do banco na URL. Host, porta e credenciais são os mesmos
     * que a matriz está usando.
     */
    private Connection abrirFilial(MigracaoContext ctx, String banco) throws Exception {
        Class.forName("org.postgresql.Driver");
        String url = "jdbc:postgresql://" + ctx.getConfig().getPgHost() + ":"
            + ctx.getConfig().getPgPorta() + "/" + banco;
        Connection c = DriverManager.getConnection(url,
            ctx.getConfig().getPgUsuario(), ctx.getConfig().getPgSenha());
        c.setAutoCommit(true);
        return c;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        // Só o que este step acrescentou: a matriz (empresa 1) fica.
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.estoquesaldo WHERE id_empresa > 1",
            "rollback ArpaEstoqueFilialStep");
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.estoque WHERE id_empresa > 1",
            "rollback ArpaEstoqueFilialStep");
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.ajusteestoque WHERE id_empresa > 1",
            "rollback ArpaEstoqueFilialStep");
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.localestoque WHERE id > 1",
            "rollback ArpaEstoqueFilialStep local");
    }
}
