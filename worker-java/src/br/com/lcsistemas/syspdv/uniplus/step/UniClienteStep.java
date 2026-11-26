package br.com.lcsistemas.syspdv.uniplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * UNIPLUS ({@code entidade} com {@code cliente = 1}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p><b>O script do setor não filtra nada</b>: o INSERT de cliente pega TODA entidade com nome,
 * inclusive a que é só fornecedor. Aqui entra só quem a própria origem marcou como cliente — é a
 * informação que o UNIPLUS já tem, e usá-la não custa nada.
 *
 * <p>{@code codigo → numero_cartao}. O balcão não migra (contrato §5); na base de referência não
 * existe nenhum com nome de balcão.
 *
 * <p><b>Pessoa jurídica pelos dígitos do documento.</b> O script decidia por
 * {@code length(cnpjcpf) = 18}, contando a máscara; aqui a conta é nos dígitos (14 = CNPJ), que
 * não depende de como a origem formatou.
 *
 * <p>Deixa {@code ctx["mapaClienteUniplus"]} ({@code entidade.id → cliente.id}).
 */
public class UniClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = UniUtil.MAPA_CLIENTE;

    private static final Set<String> BALCAO = new HashSet<String>(Arrays.asList(
        "CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL", "CLIENTE BALCAO", "BALCAO",
        "A VISTA", "AVISTA"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        UniCidades cidades = UniCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                 ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0, noPadrao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(UniEntidadeSql.SELECT + " WHERE e.cliente = 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, "
                + "ie, ie_indicador, rg, tipo, nascimento_adi, data_cadastro, endereco, numero, "
                + "referencia, bairro, cep, telefone, tel_comercial, fax, email_adi, obs, "
                + "limite_credito, pai_adi, mae_adi, ativo, id_cidade, id_cidade2, id_estado, "
                + "id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = UniUtil.txt(rs, "nome");
                if (nome.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String id = UniUtil.txt(rs, "id");
                String razao = UniUtil.txt(rs, "razaosocial");
                String doc = UniUtil.digitos(UniUtil.txt(rs, "cnpjcpf"));
                String tipo = doc.length() == DIGITOS_CNPJ ? "J" : "F";
                String ie = UniUtil.txt(rs, "inscricaoestadual");
                String telefone = UniUtil.txt(rs, "telefone");
                String celular = UniUtil.txt(rs, "celular");
                String fax = UniUtil.txt(rs, "fax");
                int[] cid = cidades.resolve(UniUtil.inteiro(rs, "ibge"),
                                            UniUtil.txt(rs, "cidade_nome"), UniUtil.txt(rs, "uf"));
                if (cidades.ehPadrao(cid)) noPadrao++;

                String obs = "UNIPLUS " + UniUtil.txt(rs, "codigo")
                    + " | FONE: " + telefone + " CEL: " + celular + " FAX: " + fax
                    + " | CONTATO: " + UniUtil.txt(rs, "nomecontato")
                    + " " + UniUtil.txt(rs, "telefonecontato");

                try {
                    pst.setString(1, fit(UniUtil.txt(rs, "codigo"), 20));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(razao.isEmpty() ? nome : razao, 80));
                    pst.setString(4, fit(doc, 19));
                    pst.setString(5, fit(ie, 20));
                    pst.setString(6, indicadorIe(null, ie, tipo));
                    pst.setString(7, fit(UniUtil.txt(rs, "rg"), 17));
                    pst.setString(8, tipo);
                    pst.setString(9, UniUtil.data(rs, "nascimento"));
                    pst.setString(10, UniUtil.data(rs, "datacadastro"));
                    pst.setString(11, fit(UniUtil.txt(rs, "endereco"), 80));
                    pst.setString(12, fit(UniUtil.txt(rs, "numeroendereco"), 10));
                    pst.setString(13, fit(UniUtil.txt(rs, "complemento"), 80));   // referencia
                    pst.setString(14, fit(UniUtil.txt(rs, "bairro"), 45));
                    pst.setString(15, fit(UniUtil.digitos(UniUtil.txt(rs, "cep")), 15));
                    pst.setString(16, limparTelefone(telefone.isEmpty() ? celular : telefone, 14));
                    pst.setString(17, limparTelefone(telefone.isEmpty() ? "" : celular, 25));
                    pst.setString(18, limparTelefone(fax, 14));
                    pst.setString(19, fit(UniUtil.txt(rs, "email"), 100));
                    pst.setString(20, obs);
                    pst.setDouble(21, UniUtil.clamp(rs.getDouble("limitecredito")));
                    pst.setString(22, fit(UniUtil.txt(rs, "pai"), 100));
                    pst.setString(23, fit(UniUtil.txt(rs, "mae"), 100));
                    pst.setString(24, UniUtil.inteiro(rs, "inativo") == 0 ? "1" : "0");
                    pst.setInt(25, cid[0]);
                    pst.setInt(26, cid[0]);
                    pst.setInt(27, cid[1]);
                    pst.setInt(28, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[UniClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo entidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[UniClienteStep] " + ins + " cliente(s); " + noPadrao
            + " na cidade padrao da tela.");

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}
