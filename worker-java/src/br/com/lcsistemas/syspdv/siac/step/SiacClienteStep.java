package br.com.lcsistemas.syspdv.siac.step;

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
 * SIAC ({@code SACCLI}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>O {@code numero_cartao} guarda o {@code COD_CLI} da origem — é por ele que o
 * {@link SiacReceberStep} acha o dono do título.
 *
 * <p><b>Pula o balcão.</b> O SIAC marca o consumidor final com {@code CONSFIM = 'S'}, e o LC já
 * tem o seu. No banco de referência a {@code SACCLI} tem <b>um único registro</b>, que é
 * justamente esse — então o cadastro sai vazio, e isso não é falha.
 *
 * <p>Endereço por IBGE ({@code COD_MUN}), caindo para nome+UF — ver {@link SiacCidades}.
 *
 * <p><b>Telefone vai em campo próprio</b>: {@code TEL1} &rarr; telefone, {@code TEL2} &rarr;
 * tel_comercial, {@code FAX} &rarr; fax.
 *
 * <p>Deixa {@code ctx["mapaClienteSiac"]} (COD_CLI &rarr; cliente.id).
 */
public class SiacClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação (inclui o consumidor padrão). */
    private static final int CLIENTE_FIXOS = 2;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        SiacCidades cidades = SiacCidades.carregar(SiacUtil.banco(ctx),
            carregarMapaCidade(my, getNome()),
            ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, tipo, cpf_cnpj, ie, "
                + "ie_indicador, rg, razao_social, nome, apelido_adi, endereco, numero, "
                + "referencia, bairro, cep, telefone, tel_comercial, fax, email_adi, "
                + "nascimento_adi, data_cadastro, limite_credito, obs, ativo, id_cidade, "
                + "id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, Object> r : SiacUtil.banco(ctx).ler("SACCLI")) {
                String cod = SiacUtil.txt(r, "COD_CLI");
                String razao = SiacUtil.upper(r, "RAZAO");
                if (razao.isEmpty() || ehBalcao(r, razao)) { ign++; continue; }

                String cnpj = extrairNumeros(SiacUtil.txt(r, "CGC"));
                String cpf = extrairNumeros(SiacUtil.txt(r, "CPF"));
                boolean pj = !cnpj.isEmpty();
                String ie = pj ? SiacUtil.txt(r, "INSC") : "";
                int[] ce = cidades.resolve(SiacUtil.txt(r, "COD_MUN"),
                                           SiacUtil.txt(r, "CIDADE"), SiacUtil.txt(r, "UF"));

                try {
                    pst.setString(1,  fit(cod, 20));
                    pst.setString(2,  pj ? "J" : "F");
                    pst.setString(3,  fit(pj ? cnpj : cpf, 19));
                    pst.setString(4,  fit(ie, 20));
                    pst.setString(5,  indicadorIe(null, ie, pj ? "J" : "F"));
                    pst.setString(6,  fit(SiacUtil.txt(r, "RG"), 17));
                    pst.setString(7,  pj ? fit(razao, 80) : "");
                    pst.setString(8,  fit(nomeUsual(r, razao), 80));
                    pst.setString(9,  fit(SiacUtil.upper(r, "NOME"), 20));
                    pst.setString(10, fit(SiacUtil.upper(r, "ENDERECO"), 80));
                    pst.setString(11, fit(numeroOuSn(SiacUtil.txt(r, "NUMERO")), 10));
                    pst.setString(12, fit(SiacUtil.txt(r, "COMPEND"), 80));
                    pst.setString(13, fit(SiacUtil.upper(r, "BAIRRO"), 45));
                    pst.setString(14, fit(extrairNumeros(SiacUtil.txt(r, "CEP")), 15));
                    pst.setString(15, limparTelefone(SiacUtil.txt(r, "TEL1"), 14));
                    pst.setString(16, limparTelefone(SiacUtil.txt(r, "TEL2"), 25));
                    pst.setString(17, limparTelefone(SiacUtil.txt(r, "FAX"), 14));
                    pst.setString(18, fit(SiacUtil.txt(r, "EMAIL"), 100));
                    pst.setString(19, SiacUtil.data(r, "NASCIMENTO"));
                    pst.setString(20, SiacUtil.data(r, "DATA_CAD"));
                    pst.setDouble(21, SiacUtil.num(r, "LIMITE"));
                    pst.setString(22, fit(observacao(r), 100));
                    pst.setInt(23, ce[0]);
                    pst.setInt(24, ce[0]);
                    pst.setInt(25, ce[1]);
                    pst.setInt(26, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !cod.isEmpty()) mapa.put(cod, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SiacClienteStep] COD_CLI=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente COD_CLI=" + cod + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(SiacUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O balcão, que o LC já tem como padrão.
     *
     * <p>O SIAC marca com {@code CONSFIM = 'S'}; o nome também é conferido porque base antiga
     * nem sempre preenche a marca.
     */
    static boolean ehBalcao(Map<String, Object> r, String razao) {
        if (SiacUtil.sim(SiacUtil.txt(r, "CONSFIM"))) return true;
        String n = razao == null ? "" : razao.toUpperCase();
        return n.contains("CONSUMIDOR");
    }

    /** O SIAC tem RAZAO e NOME; quem vale como nome é a razão, com o NOME como apelido. */
    private static String nomeUsual(Map<String, Object> r, String razao) {
        return razao;
    }

    private static String numeroOuSn(String numero) {
        return numero == null || numero.trim().isEmpty() ? "S/N" : numero.trim();
    }

    /** Só o que não tem coluna própria no LC. */
    private String observacao(Map<String, Object> r) {
        StringBuilder sb = new StringBuilder();
        String contato = SiacUtil.txt(r, "CONTATO");
        String obs = SiacUtil.txt(r, "OBS");
        String memo = SiacUtil.txt(r, "OBSERVACAO");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato).append("\n");
        if (!obs.isEmpty())     sb.append(obs).append("\n");
        if (!memo.isEmpty())    sb.append(memo).append("\n");
        return sb.append("MIGRACAO SIAC").toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
