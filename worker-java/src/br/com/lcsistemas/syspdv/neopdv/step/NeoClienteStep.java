package br.com.lcsistemas.syspdv.neopdv.step;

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

/**
 * NEOPDV ({@code CLIENTE}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: o {@code numero_cartao} guarda o CODIGO da origem. O {@code DELETADO} do NEOPDV é
 * soft-delete e fica de fora.
 *
 * <p><b>Pula o AO CONSUMIDOR</b> e o cliente de homologação de NF-e — o primeiro é o balcão,
 * que o LC já tem como padrão, e o segundo é o cadastro técnico que o emissor usa em teste.
 * No banco de referência isso deixa só os clientes de verdade.
 *
 * <p><b>Telefone vai em campo próprio</b> (fone1 &rarr; telefone, fone2 &rarr; tel_comercial,
 * fax &rarr; fax), e não só na obs como o script faz.
 *
 * <p>Deixa {@code ctx["mapaClienteNeo"]} (CODIGO &rarr; cliente.id).
 */
public class NeoClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação (inclui o consumidor padrão). */
    private static final int CLIENTE_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaClienteNeo";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        NeoCidadeResolver cidades = NeoCidadeResolver.carregar(fb,
            carregarMapaCidade(my, getNome()),
            ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CODMUNI, LIMITECREDITO, ANIVERSARIO, DATAINICIO, "
                + "CAST(PESSOA AS VARCHAR(2) CHARACTER SET OCTETS) AS PESSOA, "
                + "CAST(CNPJCPF AS VARCHAR(20) CHARACTER SET OCTETS) AS CNPJCPF, "
                + "CAST(IERG AS VARCHAR(25) CHARACTER SET OCTETS) AS IERG, "
                + "CAST(RAZAO AS VARCHAR(100) CHARACTER SET OCTETS) AS RAZAO, "
                + "CAST(FANTASIA AS VARCHAR(100) CHARACTER SET OCTETS) AS FANTASIA, "
                + "CAST(ENDERECO AS VARCHAR(100) CHARACTER SET OCTETS) AS ENDERECO, "
                + "CAST(NUMERO AS VARCHAR(20) CHARACTER SET OCTETS) AS NUMERO, "
                + "CAST(COMPLEMENTO AS VARCHAR(60) CHARACTER SET OCTETS) AS COMPLEMENTO, "
                + "CAST(BAIRRO AS VARCHAR(60) CHARACTER SET OCTETS) AS BAIRRO, "
                + "CAST(CEP AS VARCHAR(15) CHARACTER SET OCTETS) AS CEP, "
                + "CAST(FONE1 AS VARCHAR(30) CHARACTER SET OCTETS) AS FONE1, "
                + "CAST(FONE2 AS VARCHAR(30) CHARACTER SET OCTETS) AS FONE2, "
                + "CAST(FAX AS VARCHAR(30) CHARACTER SET OCTETS) AS FAX, "
                + "CAST(CONTATO AS VARCHAR(60) CHARACTER SET OCTETS) AS CONTATO, "
                + "CAST(EMAIL AS VARCHAR(120) CHARACTER SET OCTETS) AS EMAIL, "
                + "CAST(SEXO AS VARCHAR(2) CHARACTER SET OCTETS) AS SEXO, "
                + "CAST(OBSERVACAO AS VARCHAR(250) CHARACTER SET OCTETS) AS OBSERVACAO "
                + "FROM CLIENTE WHERE COALESCE(DELETADO, 0) = 0 ORDER BY CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, tipo, cpf_cnpj, ie, "
                + "ie_indicador, rg, razao_social, nome, apelido_adi, endereco, numero, "
                + "referencia, bairro, cep, telefone, tel_comercial, fax, email_adi, sexo_adi, "
                + "nascimento_adi, data_cadastro, limite_credito, obs, ativo, id_cidade, "
                + "id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("CODIGO");
                String razao = octets(rs, "RAZAO").toUpperCase();
                if (razao.isEmpty() || ehCadastroDeSistema(razao)) { ign++; continue; }

                boolean pj = "J".equalsIgnoreCase(octets(rs, "PESSOA"));
                String insc = octets(rs, "IERG");
                String ie = pj ? insc : "";
                String rg = pj ? "" : insc;
                String fantasia = octets(rs, "FANTASIA").toUpperCase();
                int[] ce = cidades.resolve(NeoUtil.inteiro(rs, "CODMUNI"));

                try {
                    pst.setString(1,  fit(String.valueOf(cod), 20));
                    pst.setString(2,  pj ? "J" : "F");
                    pst.setString(3,  fit(extrairNumeros(octets(rs, "CNPJCPF")), 19));
                    pst.setString(4,  fit(ie, 20));
                    pst.setString(5,  indicadorIe(null, ie, pj ? "J" : "F"));
                    pst.setString(6,  fit(rg, 17));
                    pst.setString(7,  pj ? fit(razao, 80) : "");
                    pst.setString(8,  fit(razao, 80));
                    pst.setString(9,  fit(fantasia, 20));
                    pst.setString(10, fit(octets(rs, "ENDERECO").toUpperCase(), 80));
                    pst.setString(11, fit(numeroOuSn(octets(rs, "NUMERO")), 10));
                    pst.setString(12, fit(octets(rs, "COMPLEMENTO"), 80));
                    pst.setString(13, fit(octets(rs, "BAIRRO").toUpperCase(), 45));
                    pst.setString(14, fit(extrairNumeros(octets(rs, "CEP")), 15));
                    pst.setString(15, limparTelefone(octets(rs, "FONE1"), 14));
                    pst.setString(16, limparTelefone(octets(rs, "FONE2"), 25));
                    pst.setString(17, limparTelefone(octets(rs, "FAX"), 14));
                    pst.setString(18, fit(octets(rs, "EMAIL"), 100));
                    pst.setString(19, "F".equalsIgnoreCase(octets(rs, "SEXO")) ? "FEMININO" : "MASCULINO");
                    pst.setString(20, NeoUtil.data(rs, "ANIVERSARIO", null));
                    pst.setString(21, NeoUtil.data(rs, "DATAINICIO", null));
                    pst.setDouble(22, numBR(rs, "LIMITECREDITO"));
                    pst.setString(23, fit(observacao(rs), 100));
                    pst.setInt(24, ce[0]);
                    pst.setInt(25, ce[0]);
                    pst.setInt(26, ce[1]);
                    pst.setInt(27, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NeoClienteStep] CODIGO=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente CODIGO=" + cod + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O balcão e o cadastro de homologação de NF-e não são clientes: o LC já tem o consumidor
     * padrão, e o de homologação é exigência do emissor em ambiente de teste.
     */
    static boolean ehCadastroDeSistema(String razao) {
        String r = razao == null ? "" : razao.toUpperCase();
        return r.contains("CONSUMIDOR") || r.contains("HOMOLOGACAO") || r.contains("HOMOLOGAÇÃO");
    }

    private static String numeroOuSn(String numero) {
        return numero == null || numero.trim().isEmpty() ? "S/N" : numero.trim();
    }

    /** Só o que não tem coluna própria no LC: contato e a observação da origem. */
    private String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String contato = octets(rs, "CONTATO");
        String obs = octets(rs, "OBSERVACAO");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato).append("\n");
        if (!obs.isEmpty())     sb.append(obs).append("\n");
        return sb.append("MIGRACAO NEOPDV").toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
