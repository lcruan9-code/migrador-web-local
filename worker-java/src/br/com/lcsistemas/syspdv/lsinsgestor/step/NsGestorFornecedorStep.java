package br.com.lcsistemas.syspdv.lsinsgestor.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * LSI NS GESTOR ({@code FORNECEDOR}, mais os clientes que têm conta a pagar) →
 * {@code lc_sistemas.fornecedor}.
 *
 * <p>Entram duas coisas:
 *
 * <ol>
 *   <li>os fornecedores de verdade (17 na base de referência), menos o "FORNECEDOR PADRAO"
 *       de id 1, que é registro do sistema e não tem título nenhum;</li>
 *   <li>os <b>clientes que têm título a pagar em aberto</b> — 4 na base de referência, com
 *       29 títulos e R$ 306.351,67. No LC o {@code pagar} exige fornecedor; sem a ficha,
 *       73% do contas a pagar seria descartado. Ver {@link NsGestorPessoas}.</li>
 * </ol>
 *
 * <p>Os telefones vão nos campos próprios ({@code fone}, {@code fax}), não na observação —
 * o script do setor joga todos na obs e deixa as colunas vazias, o que o contrato proíbe.
 */
public class NsGestorFornecedorStep extends StepBase {

    /** Linhas fixas do LC na tabela fornecedor (contrato, seção 2). */
    private static final int FIXAS = 2;

    /** Chave do mapa: {@code "F:5"} / {@code "C:2"} → fornecedor.id. */
    static final String MAPA = "mapaFornecedorNsGestor";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        Set<String> comPagarAberto;
        try {
            comPagarAberto = NsGestorPessoas.chavesComTituloAberto(
                fb, NsGestorPessoas.ponte(fb), NsGestorPessoas.TIPO_PAGAR);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo a ponte de pessoa: " + e.getMessage(), e);
        }

        int ins = 0, ign = 0, err = 0, deSistema = 0, cruzados = 0;

        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor("
              + "nome, razao_social, cnpj_cpf, ie, tipo, "
              + "endereco, numero, bairro, cep, fone, fax, email_site, obs, "
              + "id_cidade, id_estado, ativo, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'1'," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            // ── 1. Os fornecedores de verdade ───────────────────────────────────────
            Statement st = null; ResultSet rs = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(NsGestorPessoas.sqlFornecedor());
                while (rs.next()) {
                    Integer id = toIntOrNull(rs.getString("ID"));
                    if (id == null) { ign++; continue; }

                    String razao    = NsGestorUtil.txt(rs, "RAZAO_SOCIAL");
                    String fantasia = NsGestorUtil.txt(rs, "FANTASIA");
                    if (NsGestorUtil.ehRegistroDeSistema(razao, fantasia)) {
                        deSistema++; ign++; continue;
                    }
                    String nome = fantasia.isEmpty() ? razao : fantasia;
                    if (nome.isEmpty()) { ign++; continue; }

                    int[] local = resolver(cidades, NsGestorUtil.ibge(
                        NsGestorUtil.txt(rs, "CODIGO_IBGE")), cidadeDefault, estadoDefault);

                    String tipo = NsGestorUtil.txt(rs, "TIPO_PESSOA").toUpperCase().startsWith("J")
                                ? "J" : "F";
                    Integer novo = inserir(ctx, pst, nome, razao,
                        NsGestorUtil.documento(NsGestorUtil.txt(rs, "CNPJ_CPF")),
                        "J".equals(tipo) ? NsGestorUtil.txt(rs, "INSCRICAO_ESTADUAL") : "",
                        tipo,
                        NsGestorUtil.txt(rs, "LOGRADOURO"), NsGestorUtil.txt(rs, "NUMERO"),
                        NsGestorUtil.txt(rs, "BAIRRO"), NsGestorUtil.txt(rs, "CEP"),
                        NsGestorUtil.txt(rs, "FONE1"), NsGestorUtil.txt(rs, "FONE2"),
                        NsGestorUtil.txt(rs, "FAX"), NsGestorUtil.txt(rs, "CELULAR"),
                        NsGestorUtil.txt(rs, "EMAIL"),
                        NsGestorPessoas.observacao(NsGestorUtil.txt(rs, "CONTATO"),
                                                   NsGestorUtil.txt(rs, "COMPLEMENTO"), ""),
                        local, "fornecedor=" + id);
                    if (novo == null) { err++; continue; }
                    mapa.put(NsGestorUtil.chaveFornecedor(id.intValue()), novo);
                    ins++;
                }
            } finally { close(rs); close(st); }

            // ── 2. Os clientes que têm conta a pagar ────────────────────────────────
            try {
                st = fb.createStatement();
                rs = st.executeQuery(NsGestorPessoas.sqlCliente());
                while (rs.next()) {
                    Integer id = toIntOrNull(rs.getString("ID"));
                    if (id == null) continue;

                    String chave = NsGestorUtil.chaveCliente(id.intValue());
                    if (!comPagarAberto.contains(chave) || mapa.containsKey(chave)) continue;

                    String nome = NsGestorUtil.txt(rs, "NOME");
                    if (nome.isEmpty() || NsGestorUtil.ehRegistroDeSistema(nome, "")) continue;

                    int[] local = resolver(cidades, NsGestorUtil.ibge(
                        NsGestorUtil.txt(rs, "CODIGO_IBGE_CIDADE")), cidadeDefault, estadoDefault);

                    String tipo = NsGestorUtil.txt(rs, "TIPO_PESSOA").toUpperCase().startsWith("J")
                                ? "J" : "F";
                    Integer novo = inserir(ctx, pst, nome, nome,
                        NsGestorUtil.documento(NsGestorUtil.txt(rs, "CPF_CNPJ")),
                        "J".equals(tipo) ? NsGestorUtil.txt(rs, "INSCRICAO_ESTADUAL") : "",
                        tipo,
                        NsGestorUtil.txt(rs, "LOGRADOURO"), NsGestorUtil.txt(rs, "NUMERO"),
                        NsGestorUtil.txt(rs, "BAIRRO"), NsGestorUtil.txt(rs, "CEP"),
                        NsGestorUtil.txt(rs, "FONE1"), NsGestorUtil.txt(rs, "FONE2"),
                        NsGestorUtil.txt(rs, "FAX"), NsGestorUtil.txt(rs, "CELULAR"),
                        NsGestorUtil.txt(rs, "EMAIL"),
                        NsGestorPessoas.observacao(NsGestorUtil.txt(rs, "CONTATO"),
                            NsGestorUtil.txt(rs, "COMPLEMENTO"),
                            "CADASTRO DE CLIENTE " + id + " COM CONTA A PAGAR"),
                        local, "cliente-com-pagar=" + id);
                    if (novo == null) { err++; continue; }
                    mapa.put(chave, novo);
                    ins++; cruzados++;
                }
            } finally { close(rs); close(st); }

            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] fornecedores=" + (ins - cruzados)
               + " + clientes com conta a pagar=" + cruzados
               + " | registro de sistema fora=" + deSistema);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Devolve o id gerado, ou {@code null} quando a linha falhou (já contada como erro). */
    private Integer inserir(MigracaoContext ctx, PreparedStatement pst,
                            String nome, String razao, String documento, String ie, String tipo,
                            String endereco, String numero, String bairro, String cep,
                            String fone1, String fone2, String fax, String celular,
                            String email, String obs, int[] local, String rotulo) {
        try {
            int i = 1;
            pst.setString(i++, fit(nome, 80));
            pst.setString(i++, fit(razao.isEmpty() ? nome : razao, 80));
            pst.setString(i++, fit(documento, 19));
            pst.setString(i++, fit(NsGestorUtil.s(ie), 20));
            pst.setString(i++, tipo);
            pst.setString(i++, fit(endereco.toUpperCase(), 80));
            pst.setString(i++, fit(numero, 10));
            pst.setString(i++, fit(bairro.toUpperCase(), 45));
            pst.setString(i++, fit(NsGestorUtil.soDigitos(cep), 20));
            // fone principal: FONE1 quando há, senão o celular; FONE2 vai junto do fax.
            String principal = !fone1.isEmpty() ? fone1 : celular;
            String secundario = !fax.isEmpty() ? fax : fone2;
            pst.setString(i++, limparTelefone(principal, 14));
            pst.setString(i++, limparTelefone(secundario, 14));
            pst.setString(i++, fit(email, 80));
            pst.setString(i++, obs);
            pst.setInt(i++, local[0]);
            pst.setInt(i++, local[1]);
            pst.executeUpdate();

            ResultSet gk = pst.getGeneratedKeys();
            Integer novo = gk.next() ? Integer.valueOf(gk.getInt(1)) : null;
            close(gk);
            return novo;
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] " + rotulo + ": " + e.getMessage());
            guardarAmostraErro(ctx, "fornecedor " + rotulo + " -> " + e.getMessage());
            return null;
        }
    }

    static int[] resolver(Map<Integer, int[]> cidades, Integer ibge, int cidadeDef, int estadoDef) {
        int[] par = ibge == null ? null : cidades.get(ibge);
        return par != null ? par : new int[]{cidadeDef, estadoDef};
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXAS,
                   "rollback NsGestorFornecedorStep");
    }
}
