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
import java.util.List;
import java.util.Map;

/**
 * CONTROLA ESTOQUE ({@code tbCliente}) → {@code lc_sistemas.cliente}
 *
 * <p>MEDIDO em 04/12/2026: 30 cadastros (28 nomes distintos), 29 pessoa física e 1 jurídica.
 * Nenhum "CONSUMIDOR FINAL"/"BALCÃO" — o filtro do CONTRATO §5 fica mesmo assim, porque
 * outra loja do mesmo sistema vai ter.
 *
 * <h3>O crediário tem devedor que não está no cadastro</h3>
 * A {@code tbVendaAprazo} guarda {@code idCliente} <b>e</b> o nome do cliente. MEDIDO: 3 dos
 * 44 aprazos têm {@code idCliente = '0'} — DERALDA LOPES e ZELITA ALVES SOUSA DA SILVA, que
 * existem na {@code tbCliente} e se acham pelo nome, e <b>CELIA DA CRUZ, que não existe em
 * cadastro nenhum</b> e tem 4 parcelas em aberto.
 *
 * <p>Por isso este step tem uma <b>segunda passada</b>: todo nome de devedor do crediário
 * que não casa com cadastro vira um cliente novo, só com o nome. Sem isso a parcela ficaria
 * órfã e o {@link ControlaEstoqueReceberStep} teria de descartá-la — apagando dívida de
 * verdade, que é o pior defeito possível num a receber.
 *
 * <h3>Dois mapas</h3>
 * {@link #CHAVE_MAPA_ID} ({@code tbCliente.id} → id do LC) e {@link #CHAVE_MAPA_NOME}
 * (nome em maiúscula → id do LC). O a receber tenta o id primeiro e cai no nome, que é
 * exatamente a ordem em que a origem é confiável.
 *
 * <p>{@code icmsCodigo} é o indicador de IE da origem — 9 em 29 cadastros (não contribuinte)
 * e 1 em um (contribuinte); vai direto para {@code ie_indicador}.
 */
public class ControlaEstoqueClienteStep extends StepBase {

    static final String CHAVE_MAPA_ID   = "mapaClienteIdControlaEstoque";
    static final String CHAVE_MAPA_NOME = "mapaClienteNomeControlaEstoque";

    private static final String FILTRO_BALCAO =
        "AND UPPER(LTRIM(RTRIM(nome))) NOT IN "
        + "('CONSUMIDOR', 'CONSUMIDOR FINAL', 'BALCAO', 'A VISTA', 'AVISTA', 'CLIENTE BALCAO')";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> porId   = new HashMap<String, Integer>();
        Map<String, Integer> porNome = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, nome, nomeFantasia, cpfCnpj, rg, orgao, inscricaoEstadual, "
                + "inscricaoMunicipal, icmsCodigo, tipoPessoa, endereco, numero, complemento, "
                + "bairro, cidade, codigoCidade, uf, cep, telefone, celular, email, "
                + "dataNascimento, dataCadastro, profissao, obs "
                + "FROM tbCliente WHERE LEN(LTRIM(RTRIM(ISNULL(nome, '')))) >= 1 "
                + FILTRO_BALCAO + " ORDER BY id");

            pst = prepararInsert(my, sqlInsert(), Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod  = ControlaEstoqueUtil.txt(rs, "id");
                String nome = ControlaEstoqueUtil.txt(rs, "nome");
                if (nome.isEmpty()) { ign++; continue; }

                String doc  = extrairNumeros(rs.getString("cpfCnpj"));
                String tipo = tipoDe(doc, ControlaEstoqueUtil.txt(rs, "tipoPessoa"));
                String ie   = ControlaEstoqueUtil.txt(rs, "inscricaoEstadual");

                int[] ce = resolverCidade(ControlaEstoqueUtil.txt(rs, "codigoCidade"),
                    new HashMap<Integer, String[]>(), mapaCidade, cidadeDef, estadoDef);
                if (ce[0] == cidadeDef) ce = porNomeCidade(rs, mapaCidade, cidadeDef, estadoDef);

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "nomeFantasia"), 80));
                    pst.setString(i++, fit(doc, 19));
                    pst.setString(i++, fit(ie, 20));
                    pst.setString(i++, indicadorIe(ControlaEstoqueUtil.txt(rs, "icmsCodigo"), ie, tipo));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "rg"), 17));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "orgao"), 20));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "inscricaoMunicipal"), 20));
                    pst.setString(i++, tipo);
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "endereco"), 80));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "numero"), 10));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "complemento"), 80));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "bairro"), 45));
                    pst.setString(i++, fit(extrairNumeros(rs.getString("cep")), 15));
                    // telefones vão nos campos próprios, nunca só na obs (CONTRATO §5)
                    pst.setString(i++, limparTelefone(rs.getString("telefone"), 14));
                    pst.setString(i++, fit(limparTelefone(rs.getString("celular"), 14), 25));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "email"), 100));
                    pst.setString(i++, fit(montarObs(rs), 100));
                    ControlaEstoqueUtil.setData(pst, i++, ControlaEstoqueUtil.data(rs, "dataNascimento"));
                    ControlaEstoqueUtil.setData(pst, i++, ControlaEstoqueUtil.data(rs, "dataCadastro"));
                    pst.setInt(i++, ce[0]);
                    pst.setInt(i++, ce[1]);
                    pst.setInt(i++, ce[0]);
                    pst.setInt(i++, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    int novoId = 0;
                    if (gk != null && gk.next()) novoId = gk.getInt(1);
                    close(gk);
                    if (novoId > 0) {
                        porId.put(cod, novoId);
                        String kn = ControlaEstoqueUtil.chaveNome(nome);
                        if (!porNome.containsKey(kn)) porNome.put(kn, novoId);
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ControlaEstoqueClienteStep] id=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente id=" + cod + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tbCliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        int criadosDoCrediario = criarDevedoresSemCadastro(ctx, origem, my, porNome,
                                                           cidadeDef, estadoDef);
        ins += criadosDoCrediario;

        ctx.put(CHAVE_MAPA_ID,   porId);
        ctx.put(CHAVE_MAPA_NOME, porNome);
        LOG.info("[ControlaEstoqueClienteStep] inseridos=" + ins + " ignorados=" + ign
            + " erros=" + err + " (criados so' a partir do crediario=" + criadosDoCrediario + ")");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Segunda passada: devedor do crediário sem cadastro vira cliente só com o nome.
     * Ver o javadoc da classe — é o que impede a parcela de CELIA DA CRUZ de sumir.
     */
    private int criarDevedoresSemCadastro(MigracaoContext ctx, Connection origem, Connection my,
                                          Map<String, Integer> porNome,
                                          int cidadeDef, int estadoDef) throws MigracaoException {
        List<String> faltando = new ArrayList<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT a.cliente FROM tbVendaAprazo a "
                + "JOIN tbVendaAprazoParcela p ON p.idNumeroPedido = a.idNumeroPedido "
                + "WHERE LEN(LTRIM(RTRIM(ISNULL(a.cliente, '')))) >= 1");
            while (rs.next()) {
                String nome = ControlaEstoqueUtil.txt(rs, "cliente");
                String kn   = ControlaEstoqueUtil.chaveNome(nome);
                if (kn.isEmpty() || porNome.containsKey(kn)) continue;
                faltando.add(nome);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro procurando devedor do crediario sem cadastro: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        if (faltando.isEmpty()) return 0;

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my, sqlInsert(), Statement.RETURN_GENERATED_KEYS);
            for (String nome : faltando) {
                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "9");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "F");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, "");
                    pst.setString(i++, fit("Criado na migracao: devedor do crediario sem cadastro", 100));
                    ControlaEstoqueUtil.setData(pst, i++, null);
                    ControlaEstoqueUtil.setData(pst, i++, null);
                    pst.setInt(i++, cidadeDef);
                    pst.setInt(i++, estadoDef);
                    pst.setInt(i++, cidadeDef);
                    pst.setInt(i++, estadoDef);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next())
                        porNome.put(ControlaEstoqueUtil.chaveNome(nome), gk.getInt(1));
                    close(gk);
                    ins++;
                    LOG.info("[ControlaEstoqueClienteStep] devedor do crediario sem cadastro, "
                        + "criado so' com o nome: " + nome);
                } catch (SQLException e) {
                    LOG.warning("[ControlaEstoqueClienteStep] devedor '" + nome + "': " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente do crediario '" + nome + "' → " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro inserindo devedor do crediario: " + e.getMessage(), e);
        } finally { close(pst); }
        return ins;
    }

    private static String sqlInsert() {
        return "INSERT INTO lc_sistemas.cliente(nome, razao_social, cpf_cnpj, ie, ie_indicador, "
             + "rg, orgao, im, tipo, endereco, numero, referencia, bairro, cep, "
             + "telefone, tel_comercial, email_adi, obs, nascimento_adi, data_cadastro, "
             + "ativo, id_cidade, id_estado, id_cidade2, id_estado2, id_pais, id_empresa, "
             + "id_clientecanal) "
             + "VALUES (?,?,?,?,?, ?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?, '1', ?,?,?,?, "
             + ID_PAIS + "," + ID_EMPRESA + ",0)";
    }

    /** O documento manda; sem documento vale o {@code tipoPessoa} que a origem declara. */
    static String tipoDe(String documento, String tipoPessoa) {
        String d = documento == null ? "" : documento.replaceAll("[^0-9]", "");
        if (d.length() == 14) return "J";
        if (d.length() == 11) return "F";
        String t = ControlaEstoqueUtil.chaveNome(tipoPessoa);
        return t.startsWith("JUR") ? "J" : "F";
    }

    /** Cidade pelo NOME quando o IBGE não veio (MEDIDO: só 3 dos 30 clientes têm IBGE). */
    private static int[] porNomeCidade(ResultSet rs, Map<Integer, int[]> mapaCidade,
                                       int cidadeDef, int estadoDef) {
        String nome = ControlaEstoqueUtil.txt(rs, "cidade");
        String uf   = ControlaEstoqueUtil.txt(rs, "uf");
        if (nome.isEmpty()) return new int[]{ cidadeDef, estadoDef };
        Map<Integer, String[]> umMunicipio = new HashMap<Integer, String[]>();
        umMunicipio.put(0, new String[]{ "0", nome, uf });
        return resolverCidade("0", umMunicipio, mapaCidade, cidadeDef, estadoDef);
    }

    /** Só o que não tem campo próprio no LC. O telefone principal nunca vem para cá. */
    private static String montarObs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String prof = ControlaEstoqueUtil.txt(rs, "profissao");
        String obs  = ControlaEstoqueUtil.txt(rs, "obs");
        if (!prof.isEmpty()) sb.append("PROFISSAO: ").append(prof).append(" | ");
        if (!obs.isEmpty())  sb.append(obs);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback ControlaEstoqueClienteStep");
    }
}
