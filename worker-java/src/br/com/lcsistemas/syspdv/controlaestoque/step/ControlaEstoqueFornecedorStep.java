package br.com.lcsistemas.syspdv.controlaestoque.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CONTROLA ESTOQUE ({@code tbFornecedor}) → {@code lc_sistemas.fornecedor}
 *
 * <h3>A origem cadastra o mesmo fornecedor de novo a cada nota</h3>
 * MEDIDO em 04/12/2026 na base do cliente (Itarantim/BA): a {@code tbFornecedor} tem
 * <b>140 linhas para 26 CNPJ distintos</b>. A GAZIN aparece <b>54 vezes</b> com um único
 * CNPJ (77941490015349), a Maxi Vendas 13, a DJ-INDUSTRIA 12, a INDUSTRIA BAIANA 10.
 * Não são filiais: o CNPJ é o mesmo, dígito por dígito, e o endereço também.
 *
 * <p>Migrar as 140 encheria o LC de 114 fornecedores duplicados que o operador teria de
 * apagar à mão, e faria o relatório de compras por fornecedor mentir. <b>Deduplica por
 * CNPJ</b>: sobrevive a linha de menor {@code id} de cada CNPJ, e todas as outras apontam
 * para ela. Isso é correção de defeito da origem, não tradução — está registrado em
 * {@code docs/estado/controlaestoque.md} para o operador poder recusar.
 *
 * <p>O nome <b>não</b> serve de chave: dois CNPJ têm duas grafias cada
 * ("ITATIAIA ELETRO E MOVEIS SA" × "ITATIAIA ELETRO E MOVEIS S A", e o mesmo na GAZIN),
 * e a grafia "ITATIAIA ELETRO E MOVEIS S A" aparece sob dois CNPJ diferentes. O CNPJ é o
 * único identificador que fecha: <b>está preenchido nas 140 linhas</b>.
 *
 * <h3>Três mapas, porque cada consumidor liga de um jeito</h3>
 * <ul>
 *   <li>{@link #CHAVE_MAPA_CNPJ} — CNPJ só dígitos → id do LC. É por aqui que o
 *       {@link ControlaEstoquePagarStep} liga, e <b>só</b> por aqui (ver o javadoc dele:
 *       o {@code idFornecedor} da entrada aponta para a empresa errada em 112 de 157).</li>
 *   <li>{@link #CHAVE_MAPA_ID} — {@code tbFornecedor.id} da origem → id do LC, para
 *       qualquer ligação que use o id e tenha sido conferida.</li>
 *   <li>{@link #CHAVE_MAPA_NOME} — nome em maiúscula → id do LC, usado pelo
 *       {@link ControlaEstoqueProdutoStep}, porque {@code tbProduto.fornecedor} guarda o
 *       <b>nome</b> e não o id. Quando o nome existe sob dois CNPJ, vale o de menor id.</li>
 * </ul>
 */
public class ControlaEstoqueFornecedorStep extends StepBase {

    static final String CHAVE_MAPA_CNPJ = "mapaFornCnpjControlaEstoque";
    static final String CHAVE_MAPA_ID   = "mapaFornIdControlaEstoque";
    static final String CHAVE_MAPA_NOME = "mapaFornNomeControlaEstoque";

    @Override public String getNome() { return "FornecedorStep"; }

    /** Uma linha da origem, já lida — guardada para decidir quem é a canônica do CNPJ. */
    private static final class Linha {
        String id, nome, fantasia, doc, ie, endereco, numero, bairro, cep;
        String fone, fax, email, complemento, ibge, cidade, uf, obs;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        List<Linha> linhas = lerOrigem(origem);

        // chave de dedup → linha canônica (a de menor id, pela ordem do SELECT)
        Map<String, Linha> canonicas = new LinkedHashMap<String, Linha>();
        Map<String, String> idParaChave   = new LinkedHashMap<String, String>();
        Map<String, String> nomeParaChave = new LinkedHashMap<String, String>();
        for (Linha l : linhas) {
            String chave = chaveDedup(l);
            if (!canonicas.containsKey(chave)) canonicas.put(chave, l);
            idParaChave.put(l.id, chave);
            String kn = ControlaEstoqueUtil.chaveNome(l.nome);
            if (!kn.isEmpty() && !nomeParaChave.containsKey(kn)) nomeParaChave.put(kn, chave);
        }

        Map<String, Integer> porChave = new LinkedHashMap<String, Integer>();
        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, tipo, "
                + "tipo_fornecedor, endereco, numero, bairro, cep, fone, fax, email_site, obs, "
                + "ativo, id_cidade, id_estado, id_empresa, id_planocontas) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, '1', ?,?," + ID_EMPRESA + ", NULL)",
                Statement.RETURN_GENERATED_KEYS);

            for (Map.Entry<String, Linha> e : canonicas.entrySet()) {
                Linha l = e.getValue();
                String tipo = tipoPorDocumento(l.doc);
                try {
                    int i = 1;
                    pst.setString(i++, fit(l.fantasia.isEmpty() ? l.nome : l.fantasia, 80));
                    pst.setString(i++, fit(l.nome, 80));
                    pst.setString(i++, fit(l.doc, 19));
                    pst.setString(i++, fit(l.ie, 20));
                    pst.setString(i++, tipo);
                    pst.setString(i++, fit("FORNECEDOR", 30));
                    pst.setString(i++, fit(l.endereco, 80));
                    pst.setString(i++, fit(l.numero, 10));
                    pst.setString(i++, fit(l.bairro, 45));
                    pst.setString(i++, fit(extrairNumeros(l.cep), 20));
                    pst.setString(i++, limparTelefone(l.fone, 14));
                    pst.setString(i++, limparTelefone(l.fax, 14));
                    pst.setString(i++, fit(l.email, 80));
                    pst.setString(i++, montarObs(l));

                    int[] ce = resolverCidade(l.ibge, new HashMap<Integer, String[]>(),
                        mapaCidade, cidadeDef, estadoDef);
                    if (ce[0] == cidadeDef) ce = porNomeCidade(l, mapaCidade, cidadeDef, estadoDef);
                    pst.setInt(i++, ce[0]);
                    pst.setInt(i++, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next()) porChave.put(e.getKey(), gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException ex) {
                    LOG.warning("[ControlaEstoqueFornecedorStep] id=" + l.id + ": " + ex.getMessage());
                    guardarAmostraErro(ctx, "fornecedor id=" + l.id + " → " + ex.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> porCnpj = new HashMap<String, Integer>();
        Map<String, Integer> porId   = new HashMap<String, Integer>();
        Map<String, Integer> porNome = new HashMap<String, Integer>();
        for (Map.Entry<String, Linha> e : canonicas.entrySet()) {
            Integer lcId = porChave.get(e.getKey());
            if (lcId == null) continue;
            String doc = e.getValue().doc;
            if (!doc.isEmpty()) porCnpj.put(doc, lcId);
        }
        for (Map.Entry<String, String> e : idParaChave.entrySet()) {
            Integer lcId = porChave.get(e.getValue());
            if (lcId != null) porId.put(e.getKey(), lcId);
        }
        for (Map.Entry<String, String> e : nomeParaChave.entrySet()) {
            Integer lcId = porChave.get(e.getValue());
            if (lcId != null) porNome.put(e.getKey(), lcId);
        }

        ctx.put(CHAVE_MAPA_CNPJ, porCnpj);
        ctx.put(CHAVE_MAPA_ID,   porId);
        ctx.put(CHAVE_MAPA_NOME, porNome);

        LOG.info("[ControlaEstoqueFornecedorStep] linhas na origem=" + linhas.size()
            + " fornecedores distintos (por CNPJ)=" + canonicas.size()
            + " inseridos=" + ins + " erros=" + err
            + " | duplicatas colapsadas=" + (linhas.size() - canonicas.size()));
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, linhas.size() - canonicas.size());
        contarErros(ctx, err);
    }

    /**
     * Chave de deduplicação: o CNPJ/CPF só com dígitos. Cadastro sem documento não tem como
     * ser confrontado com outro, então vale por si — a chave vira o próprio id, e ele
     * sobrevive sozinho. (MEDIDO: nenhuma das 140 linhas está sem documento.)
     */
    private static String chaveDedup(Linha l) {
        return l.doc.isEmpty() ? ("ID:" + l.id) : ("DOC:" + l.doc);
    }

    /** 14 dígitos é CNPJ (J), 11 é CPF (F). Sem documento o cadastro é tratado como jurídico. */
    static String tipoPorDocumento(String documento) {
        String d = documento == null ? "" : documento.replaceAll("[^0-9]", "");
        if (d.length() == 11) return "F";
        return "J";
    }

    private List<Linha> lerOrigem(Connection origem) throws MigracaoException {
        List<Linha> linhas = new ArrayList<Linha>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, nome, nomeFantasia, cpfCnpj, inscricaoEstadual, endereco, numero, "
                + "complemento, bairro, cidade, codigoCidade, uf, cep, telefone, celular, "
                + "email, obs "
                + "FROM tbFornecedor WHERE LEN(LTRIM(RTRIM(ISNULL(nome, '')))) >= 1 "
                + "ORDER BY id");
            while (rs.next()) {
                Linha l = new Linha();
                l.id          = ControlaEstoqueUtil.txt(rs, "id");
                l.nome        = ControlaEstoqueUtil.txt(rs, "nome");
                l.fantasia    = ControlaEstoqueUtil.txt(rs, "nomeFantasia");
                l.doc         = extrairNumeros(rs.getString("cpfCnpj"));
                l.ie          = ControlaEstoqueUtil.txt(rs, "inscricaoEstadual");
                l.endereco    = ControlaEstoqueUtil.txt(rs, "endereco");
                l.numero      = ControlaEstoqueUtil.txt(rs, "numero");
                l.complemento = ControlaEstoqueUtil.txt(rs, "complemento");
                l.bairro      = ControlaEstoqueUtil.txt(rs, "bairro");
                l.cidade      = ControlaEstoqueUtil.txt(rs, "cidade");
                l.ibge        = ControlaEstoqueUtil.txt(rs, "codigoCidade");
                l.uf          = ControlaEstoqueUtil.txt(rs, "uf");
                l.cep         = ControlaEstoqueUtil.txt(rs, "cep");
                l.fone        = ControlaEstoqueUtil.txt(rs, "telefone");
                l.fax         = ControlaEstoqueUtil.txt(rs, "celular");
                l.email       = ControlaEstoqueUtil.txt(rs, "email");
                l.obs         = ControlaEstoqueUtil.txt(rs, "obs");
                linhas.add(l);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tbFornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return linhas;
    }

    /** Cidade pelo NOME quando o IBGE não resolveu. */
    private static int[] porNomeCidade(Linha l, Map<Integer, int[]> mapaCidade,
                                       int cidadeDef, int estadoDef) {
        if (l.cidade.isEmpty()) return new int[]{ cidadeDef, estadoDef };
        Map<Integer, String[]> umMunicipio = new HashMap<Integer, String[]>();
        umMunicipio.put(0, new String[]{ "0", l.cidade, l.uf });
        return resolverCidade("0", umMunicipio, mapaCidade, cidadeDef, estadoDef);
    }

    /**
     * Observação: só o que o LC não tem campo próprio para guardar. Telefone principal
     * nunca vem para cá — ele tem campo (CONTRATO §5).
     */
    private static String montarObs(Linha l) {
        StringBuilder sb = new StringBuilder();
        if (!l.complemento.isEmpty()) sb.append("COMPLEMENTO: ").append(l.complemento).append(" | ");
        if (!l.obs.isEmpty())         sb.append(l.obs);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
            "rollback ControlaEstoqueFornecedorStep");
    }
}
