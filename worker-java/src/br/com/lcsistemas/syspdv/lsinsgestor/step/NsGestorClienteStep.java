package br.com.lcsistemas.syspdv.lsinsgestor.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * LSI NS GESTOR ({@code CLIENTE}, mais os fornecedores que têm conta a receber) →
 * {@code lc_sistemas.cliente}.
 *
 * <p>Entram duas coisas:
 *
 * <ol>
 *   <li>os clientes (340 na base de referência), menos o balcão "CLIENTE CONSUMIDOR" de id
 *       1, que vem com CPF de 14 zeros e não tem título nenhum;</li>
 *   <li>os <b>fornecedores que têm título a receber em aberto</b> — 8 na base de
 *       referência, com 9 títulos e R$ 33.650,00. No LC o {@code receber} exige cliente.
 *       Ver {@link NsGestorPessoas}.</li>
 * </ol>
 *
 * <p>Nesta origem os 340 clientes são pessoa física, e a {@code INSCRICAO_ESTADUAL} deles
 * guarda o <b>RG</b> — é assim que o sistema usa a coluna, e é o que o script do setor já
 * fazia. Para pessoa jurídica ela é a inscrição estadual de verdade.
 *
 * <p>Telefones vão em {@code telefone} / {@code tel_comercial} / {@code fax}, nunca só na
 * observação (contrato, seção 5).
 */
public class NsGestorClienteStep extends StepBase {

    /** Linhas fixas do LC na tabela cliente (contrato, seção 2). */
    private static final int FIXAS = 2;

    /** Situação do cadastro na origem que significa "ativo". */
    private static final int SITUACAO_ATIVO = 1;

    /** Chave do mapa: {@code "C:12"} / {@code "F:5"} → cliente.id. */
    static final String MAPA = "mapaClienteNsGestor";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        Set<String> comReceberAberto;
        try {
            comReceberAberto = NsGestorPessoas.chavesComTituloAberto(
                fb, NsGestorPessoas.ponte(fb), NsGestorPessoas.TIPO_RECEBER);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo a ponte de pessoa: " + e.getMessage(), e);
        }

        int ins = 0, ign = 0, err = 0, balcao = 0, cruzados = 0;
        int comTelefone = 0, comDocumento = 0, naCidadePadrao = 0;

        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente("
              + "nome, razao_social, cpf_cnpj, ie, ie_indicador, im, rg, tipo, "
              + "endereco, numero, referencia, bairro, cep, "
              + "telefone, tel_comercial, fax, email_adi, obs, numero_cartao, "
              + "data_cadastro, nascimento_adi, pai_adi, mae_adi, limite_credito, "
              + "ativo, datahora_alteracao, id_clientecanal, "
              + "id_cidade, id_estado, id_cidade2, id_estado2, id_pais, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,"
              + "?,?,?,?,?,"
              + "?,?,?,?,?,?,"
              + "?,?,?,?,?,"
              + "?,CURRENT_TIMESTAMP,0,"
              + "?,?,?,?," + ID_PAIS + "," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            Statement st = null; ResultSet rs = null;

            // ── 1. Os clientes ──────────────────────────────────────────────────────
            try {
                st = fb.createStatement();
                rs = st.executeQuery(NsGestorPessoas.sqlCliente());
                while (rs.next()) {
                    Integer id = toIntOrNull(rs.getString("ID"));
                    if (id == null) { ign++; continue; }

                    String nome = NsGestorUtil.txt(rs, "NOME");
                    if (NsGestorUtil.ehRegistroDeSistema(nome, "")) { balcao++; ign++; continue; }
                    if (nome.isEmpty()) { ign++; continue; }

                    boolean juridica = NsGestorUtil.txt(rs, "TIPO_PESSOA")
                                                   .toUpperCase().startsWith("J");
                    String documento = NsGestorUtil.documento(NsGestorUtil.txt(rs, "CPF_CNPJ"));
                    String inscricao = NsGestorUtil.txt(rs, "INSCRICAO_ESTADUAL");
                    String telefone  = limparTelefone(NsGestorUtil.txt(rs, "FONE1"), 14);
                    Integer ibge     = NsGestorUtil.ibge(NsGestorUtil.txt(rs, "CODIGO_IBGE_CIDADE"));
                    int[] local = NsGestorFornecedorStep.resolver(cidades, ibge,
                                                                  cidadeDefault, estadoDefault);
                    if (ibge == null || cidades.get(ibge) == null) naCidadePadrao++;
                    if (!telefone.isEmpty())  comTelefone++;
                    if (!documento.isEmpty()) comDocumento++;

                    Integer situacao = toIntOrNull(rs.getString("ID_SITUACAO_CLIENTE"));
                    boolean ativo = situacao == null || situacao.intValue() == SITUACAO_ATIVO;

                    Integer novo = inserir(ctx, pst,
                        nome, juridica ? nome : "",
                        documento,
                        juridica ? inscricao : "",
                        juridica ? "" : inscricao,
                        NsGestorUtil.txt(rs, "INSCRICAO_MUNICIPAL"),
                        juridica ? "J" : "F",
                        NsGestorUtil.txt(rs, "LOGRADOURO"), NsGestorUtil.txt(rs, "NUMERO"),
                        NsGestorUtil.txt(rs, "COMPLEMENTO"), NsGestorUtil.txt(rs, "BAIRRO"),
                        NsGestorUtil.txt(rs, "CEP"),
                        telefone,
                        limparTelefone(NsGestorUtil.txt(rs, "CELULAR"), 25),
                        limparTelefone(NsGestorUtil.txt(rs, "FAX"), 14),
                        primeiro(NsGestorUtil.txt(rs, "EMAIL"), NsGestorUtil.txt(rs, "SITE")),
                        NsGestorPessoas.observacao(NsGestorUtil.txt(rs, "CONTATO"), "", ""),
                        String.valueOf(id),
                        rs.getDate("DATA_CADASTRO"), rs.getDate("DATA_NASCIMENTO"),
                        NsGestorUtil.txt(rs, "NOMEDOPAI"), NsGestorUtil.txt(rs, "NOMEDAMAE"),
                        numBR(rs, "LIMITE"), ativo, local, "cliente=" + id);

                    if (novo == null) { err++; continue; }
                    mapa.put(NsGestorUtil.chaveCliente(id.intValue()), novo);
                    ins++;
                    if (ins % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
                }
            } finally { close(rs); close(st); }

            // ── 2. Os fornecedores que têm conta a receber ──────────────────────────
            try {
                st = fb.createStatement();
                rs = st.executeQuery(NsGestorPessoas.sqlFornecedor());
                while (rs.next()) {
                    Integer id = toIntOrNull(rs.getString("ID"));
                    if (id == null) continue;

                    String chave = NsGestorUtil.chaveFornecedor(id.intValue());
                    if (!comReceberAberto.contains(chave) || mapa.containsKey(chave)) continue;

                    String razao    = NsGestorUtil.txt(rs, "RAZAO_SOCIAL");
                    String fantasia = NsGestorUtil.txt(rs, "FANTASIA");
                    String nome = fantasia.isEmpty() ? razao : fantasia;
                    if (nome.isEmpty() || NsGestorUtil.ehRegistroDeSistema(razao, fantasia)) continue;

                    boolean juridica = NsGestorUtil.txt(rs, "TIPO_PESSOA")
                                                   .toUpperCase().startsWith("J");
                    int[] local = NsGestorFornecedorStep.resolver(cidades,
                        NsGestorUtil.ibge(NsGestorUtil.txt(rs, "CODIGO_IBGE")),
                        cidadeDefault, estadoDefault);

                    Integer novo = inserir(ctx, pst,
                        nome, razao,
                        NsGestorUtil.documento(NsGestorUtil.txt(rs, "CNPJ_CPF")),
                        juridica ? NsGestorUtil.txt(rs, "INSCRICAO_ESTADUAL") : "",
                        "", "",
                        juridica ? "J" : "F",
                        NsGestorUtil.txt(rs, "LOGRADOURO"), NsGestorUtil.txt(rs, "NUMERO"),
                        NsGestorUtil.txt(rs, "COMPLEMENTO"), NsGestorUtil.txt(rs, "BAIRRO"),
                        NsGestorUtil.txt(rs, "CEP"),
                        limparTelefone(NsGestorUtil.txt(rs, "FONE1"), 14),
                        limparTelefone(NsGestorUtil.txt(rs, "CELULAR"), 25),
                        limparTelefone(NsGestorUtil.txt(rs, "FAX"), 14),
                        NsGestorUtil.txt(rs, "EMAIL"),
                        NsGestorPessoas.observacao(NsGestorUtil.txt(rs, "CONTATO"), "",
                            "CADASTRO DE FORNECEDOR " + id + " COM CONTA A RECEBER"),
                        "F" + id,
                        null, null, "", "", 0.0, true, local, "fornecedor-com-receber=" + id);

                    if (novo == null) { err++; continue; }
                    mapa.put(chave, novo);
                    ins++; cruzados++;
                }
            } finally { close(rs); close(st); }

            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] clientes=" + (ins - cruzados)
               + " + fornecedores com conta a receber=" + cruzados
               + " | balcao fora=" + balcao
               + " | com telefone=" + comTelefone + " com documento=" + comDocumento
               + " na cidade padrao=" + naCidadePadrao);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String primeiro(String a, String b) {
        return NsGestorUtil.s(a).isEmpty() ? NsGestorUtil.s(b) : NsGestorUtil.s(a);
    }

    /** Devolve o id gerado, ou {@code null} quando a linha falhou. */
    private Integer inserir(MigracaoContext ctx, PreparedStatement pst,
                            String nome, String razao, String documento, String ie, String rg,
                            String im, String tipo,
                            String endereco, String numero, String complemento, String bairro,
                            String cep, String telefone, String telComercial, String fax,
                            String email, String obs, String cartao,
                            Date cadastro, Date nascimento, String pai, String mae,
                            double limite, boolean ativo, int[] local, String rotulo) {
        try {
            int i = 1;
            pst.setString(i++, fit(nome.toUpperCase(), 80));
            pst.setString(i++, fit(razao.toUpperCase(), 80));
            pst.setString(i++, fit(documento, 19));
            pst.setString(i++, fit(ie, 20));
            pst.setString(i++, fit(indicadorIe(null, ie, tipo), 2));
            pst.setString(i++, fit(NsGestorUtil.soDigitos(im), 20));
            pst.setString(i++, fit(NsGestorUtil.soDigitos(rg), 17));
            pst.setString(i++, tipo);
            pst.setString(i++, fit(endereco.toUpperCase(), 80));
            pst.setString(i++, fit(numero, 10));
            pst.setString(i++, fit(complemento.toUpperCase(), 80));
            pst.setString(i++, fit(bairro.toUpperCase(), 45));
            pst.setString(i++, fit(NsGestorUtil.soDigitos(cep), 15));
            pst.setString(i++, telefone);
            pst.setString(i++, telComercial);
            pst.setString(i++, fax);
            pst.setString(i++, fit(email, 100));
            pst.setString(i++, fit(obs, 100));
            pst.setString(i++, fit(cartao, 20));
            setData(pst, i++, cadastro);
            setData(pst, i++, nascimento);
            pst.setString(i++, fit(pai.toUpperCase(), 100));
            pst.setString(i++, fit(mae.toUpperCase(), 100));
            pst.setDouble(i++, NsGestorUtil.clamp(limite));
            pst.setString(i++, ativo ? "1" : "0");
            pst.setInt(i++, local[0]);
            pst.setInt(i++, local[1]);
            pst.setInt(i++, local[0]);
            pst.setInt(i++, local[1]);
            pst.executeUpdate();

            ResultSet gk = pst.getGeneratedKeys();
            Integer novo = gk.next() ? Integer.valueOf(gk.getInt(1)) : null;
            close(gk);
            return novo;
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] " + rotulo + ": " + e.getMessage());
            guardarAmostraErro(ctx, "cliente " + rotulo + " -> " + e.getMessage());
            return null;
        }
    }

    private static void setData(PreparedStatement pst, int i, Date d) throws SQLException {
        if (d == null) pst.setNull(i, Types.DATE); else pst.setDate(i, d);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXAS,
                   "rollback NsGestorClienteStep");
    }
}
