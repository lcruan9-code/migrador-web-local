package br.com.lcsistemas.syspdv.sigecomplus.step;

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
 * SIGECOM PLUS ({@code cliente}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: entra quem tem {@code razaosocial}; o bairro vem de {@code cadbairro} e a cidade
 * de {@code cadmun.codmun} (o código IBGE). {@code rg} e {@code ie} saem do mesmo campo
 * {@code rg_ie}, separados pelo tamanho do documento — 14 é CPF (física), 18 é CNPJ.
 *
 * <p><b>Telefone</b> nos campos próprios: o script deixava os três só na observação.
 *
 * <p>Deixa {@code ctx["mapaClienteSg"]} ({@code cliente.codigo → cliente.id}) para o receber.
 */
public class SgClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaClienteSg";

    /** SCRIPT: 14 = CPF formatado (pessoa física); 18 = CNPJ formatado (jurídica). */
    private static final int TAM_CPF  = 14;
    private static final int TAM_CNPJ = 18;

    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        if (!SgEsquema.tem(ctx, pg, "cliente")) {
            LOG.info("[SgClienteStep] banco sem a tabela cliente (PDV) — nada a migrar.");
            ctx.put(CHAVE_MAPA, new HashMap<String, Integer>());
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        Map<String, String>  ibgePorCodigo = carregarMunicipios(ctx, pg);
        Map<String, String>  bairros = carregarBairros(ctx, pg);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = SgUtil.hoje();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, razaosocial, endereco, complemento, numero, lkbairro, "
                + "lkcidade, cep, fone1, fone2, fone3, datcadastro, cpf_cnpj, rg_ie, "
                + "limitecredito, nomemae, nomepai, conjugue, datanascimento, email, ativo "
                + "FROM cliente WHERE razaosocial IS NOT NULL AND razaosocial <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, apelido_adi, nome, razao_social, "
                + "endereco, referencia, bairro, cep, telefone, tel_comercial, fax, obs, "
                + "data_cadastro, cpf_cnpj, rg, ie, limite_credito, mae_adi, pai_adi, conjuje, "
                + "nascimento_adi, email_adi, ativo, numero, id_cidade, id_cidade2, id_estado, "
                + "id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String razao = SgUtil.txt(rs.getString("razaosocial"));
                if (razao.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(razao.toUpperCase())) { ign++; continue; }

                String codigo = SgUtil.txt(rs.getString("codigo"));
                String doc    = SgUtil.txt(rs.getString("cpf_cnpj"));
                String rgIe   = SgUtil.txt(rs.getString("rg_ie"));
                boolean fisica   = doc.length() == TAM_CPF;
                boolean juridica = doc.length() == TAM_CNPJ;
                String fone1 = rs.getString("fone1");
                String fone2 = rs.getString("fone2");
                String fone3 = rs.getString("fone3");

                Integer ibge = toIntOrNull(ibgePorCodigo.get(SgUtil.txt(rs.getString("lkcidade"))));
                int[] cid = ibge == null ? null : mapaCidade.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                String obs = "FONE-1: " + SgUtil.txt(fone1) + " | FONE-2: " + SgUtil.txt(fone2)
                           + " | FONE-3: " + SgUtil.txt(fone3) + " | MIGRACAO SIGECOMPLUS: " + hoje;

                try {
                    pst.setString(1,  fit(codigo, 20));
                    pst.setString(2,  fit(fisica ? SgUtil.txt(rs.getString("nome")) : "", 20));
                    pst.setString(3,  fit(razao, 80));
                    pst.setString(4,  fit(juridica ? razao : "", 80));
                    pst.setString(5,  fit(SgUtil.txt(rs.getString("endereco")), 80));
                    pst.setString(6,  fit(SgUtil.txt(rs.getString("complemento")), 80));
                    pst.setString(7,  fit(SgUtil.txt(bairros.get(SgUtil.txt(rs.getString("lkbairro")))), 45));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("cep")), 15));
                    pst.setString(9,  limparTelefone(fone1, 14));
                    pst.setString(10, limparTelefone(fone2, 25));
                    pst.setString(11, limparTelefone(fone3, 14));
                    pst.setString(12, fit(obs, 100));
                    pst.setString(13, SgUtil.data(rs, "datcadastro"));
                    pst.setString(14, fit(extrairNumeros(doc), 19));
                    pst.setString(15, fit(fisica ? rgIe : "", 17));
                    pst.setString(16, fit(juridica ? rgIe : "", 20));
                    pst.setDouble(17, numBR(rs, "limitecredito"));
                    pst.setString(18, fit(SgUtil.txt(rs.getString("nomemae")), 80));
                    pst.setString(19, fit(SgUtil.txt(rs.getString("nomepai")), 80));
                    pst.setString(20, fit(SgUtil.txt(rs.getString("conjugue")), 80));
                    pst.setString(21, SgUtil.data(rs, "datanascimento"));
                    pst.setString(22, fit(SgUtil.txt(rs.getString("email")), 100));
                    pst.setString(23, SgUtil.ativoSN(rs.getString("ativo")) ? "1" : "0");
                    pst.setString(24, fit(SgUtil.txt(rs.getString("numero")), 10));
                    pst.setInt(25, idCidade);
                    pst.setInt(26, idCidade);
                    pst.setInt(27, idEstado);
                    pst.setInt(28, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgClienteStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + razao + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code cadmun.codigo → codmun} (o IBGE). */
    private Map<String, String> carregarMunicipios(MigracaoContext ctx, Connection pg) {
        Map<String, String> mapa = new HashMap<String, String>();
        if (!SgEsquema.tem(ctx, pg, "cadmun")) return mapa;
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT codigo, codmun FROM cadmun");
            while (rs.next()) mapa.put(SgUtil.txt(rs.getString(1)), SgUtil.txt(rs.getString(2)));
        } catch (SQLException e) {
            LOG.warning("[SgClienteStep] cadmun: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** {@code cadbairro.codigo → descricao}. */
    private Map<String, String> carregarBairros(MigracaoContext ctx, Connection pg) {
        Map<String, String> mapa = new HashMap<String, String>();
        if (!SgEsquema.tem(ctx, pg, "cadbairro")) return mapa;
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT codigo, descricao FROM cadbairro");
            while (rs.next()) mapa.put(SgUtil.txt(rs.getString(1)), SgUtil.txt(rs.getString(2)));
        } catch (SQLException e) {
            LOG.warning("[SgClienteStep] cadbairro: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}
