package br.com.lcsistemas.syspdv.alterdata.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ALTERDATA SHOP ({@code pessoas} com {@code sttipopessoa = 'C'}) &rarr;
 * {@code lc_sistemas.cliente}.
 *
 * <p>Mesma tabela do fornecedor, outro {@code sttipopessoa} (ver {@link AdFornecedorStep}).
 * Na base de referência são 75 clientes, quase todos pessoa jurídica.
 *
 * <p><b>Telefone, comercial e fax vão para colunas próprias</b> — regra fixa da casa —, e o
 * complemento vai na {@code referencia}, que é onde o LC o mostra. A {@code obs} do cliente é
 * {@code varchar(100)}: só cabe a marca da migração e o que sobrar da observação da origem.
 *
 * <p><b>O indicador de IE vem da origem</b>: o {@code tpcontribuinte} do ALTERDATA já diz se o
 * cliente é contribuinte (1) ou não (3 &rarr; 9 do LC). Quando ele vem vazio — 25 dos 75 da base
 * de referência — vale a regra da casa, pela presença da inscrição.
 *
 * <p>Deixa {@code ctx[mapaClienteAd]} ({@code idpessoa} &rarr; {@code cliente.id}) para o contas
 * a receber ligar.
 */
public class AdClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;
    /** {@code cliente.obs} é varchar(100). */
    private static final int OBS_MAX = 100;
    private static final String MARCA = "MIGRADO DO SISTEMA ALTERDATA";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        AdCidades cidades = AdCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, "
                + "numero, referencia, bairro, cep, telefone, tel_comercial, fax, email_adi, obs, "
                + "cpf_cnpj, ie, ie_indicador, rg, limite_credito, ativo, tipo, id_cidade, "
                + "id_cidade2, id_estado, id_estado2, id_clientecanal, id_pais, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0," + ID_PAIS + ","
                + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT idpessoa, cdchamada, nmpessoa, nmfantasia, nmendereco, nrlogradouro, "
              + "dscomplemento, nmbairro, nmcep, nmcidade, iduf, email, nrtelefone, nrtelcomercial, "
              + "nrtelfax, nrtelcontato, nrcgc_cic, nrincrest_rg, stpessoa, stativo, nmobservacao, "
              + "vllimitecompra, tpcontribuinte "
              + "FROM " + AdUtil.SCHEMA + ".pessoas WHERE sttipopessoa = 'C' ORDER BY nmpessoa");

            while (rs.next()) {
                String razao = AdUtil.upper(rs, "nmpessoa");
                if (razao.isEmpty()) { ign++; continue; }
                if (AdUtil.ehBalcao(razao)) { ign++; continue; }

                String fantasia = AdUtil.upper(rs, "nmfantasia");
                boolean juridica = AdFornecedorStep.juridica(rs);
                String nome = fantasia.isEmpty() ? razao : fantasia;
                String documento = AdUtil.txt(rs, "nrcgc_cic");
                String inscricao = AdUtil.txt(rs, "nrincrest_rg");
                String ie = juridica ? inscricao : "";
                String rg = juridica ? "" : inscricao;
                String idpessoa = AdUtil.txt(rs, "idpessoa");
                int[] cid = cidades.resolver(AdUtil.txt(rs, "nmcidade"), AdUtil.txt(rs, "iduf"));

                try {
                    pst.setString(1, fit(AdUtil.txt(rs, "cdchamada"), 20));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(juridica ? razao : "", 80));
                    pst.setString(4, fit(AdUtil.upper(rs, "nmendereco"), 80));
                    pst.setString(5, fit(AdUtil.txt(rs, "nrlogradouro"), 10));
                    pst.setString(6, fit(AdUtil.upper(rs, "dscomplemento"), 80));
                    pst.setString(7, fit(AdUtil.upper(rs, "nmbairro"), 45));
                    pst.setString(8, fit(AdUtil.txt(rs, "nmcep"), 15));
                    pst.setString(9, limparTelefone(telefone(rs), 14));
                    pst.setString(10, limparTelefone(AdUtil.txt(rs, "nrtelcomercial"), 25));
                    pst.setString(11, limparTelefone(AdUtil.txt(rs, "nrtelfax"), 14));
                    pst.setString(12, fit(AdUtil.txt(rs, "email"), 100));
                    pst.setString(13, obs(rs));
                    pst.setString(14, fit(documento, 19));
                    pst.setString(15, fit(ie, 20));
                    pst.setString(16, indicador(rs, ie));
                    pst.setString(17, fit(rg, 17));
                    pst.setDouble(18, AdUtil.num(rs, "vllimitecompra"));
                    pst.setString(19, AdUtil.ativo(AdUtil.txt(rs, "stativo")) ? "S" : "N");
                    pst.setString(20, juridica ? "J" : "F");
                    pst.setInt(21, cid[0]);
                    pst.setInt(22, cid[0]);
                    pst.setInt(23, cid[1]);
                    pst.setInt(24, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !idpessoa.isEmpty()) {
                        mapa.put(idpessoa, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AdClienteStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(AdUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O telefone da coluna principal; sem ele, o do contato. */
    private static String telefone(ResultSet rs) {
        String tel = AdUtil.txt(rs, "nrtelefone");
        return tel.isEmpty() ? AdUtil.txt(rs, "nrtelcontato") : tel;
    }

    /**
     * O indicador de IE: o que a origem declara; sem declaração, a regra da casa.
     *
     * <p>{@code tpcontribuinte} do ALTERDATA segue a tabela da NF-e menos o 9: 1 é contribuinte,
     * 2 é isento e 3 é "não contribuinte", que no LC é 9.
     */
    static String indicador(ResultSet rs, String ie) {
        String tp = AdUtil.txt(rs, "tpcontribuinte");
        if ("3".equals(tp)) return "9";
        if ("1".equals(tp) || "2".equals(tp)) return tp;
        return indicadorIe(null, ie, "CLIENTE");
    }

    /** A {@code obs} do cliente é curta: entra a marca e o que couber da observação da origem. */
    private static String obs(ResultSet rs) {
        String livre = AdUtil.txt(rs, "nmobservacao").replaceAll("\\s+", " ").trim();
        if (livre.isEmpty()) return MARCA;
        String junto = MARCA + " | " + livre;
        return junto.length() <= OBS_MAX ? junto : fit(junto, OBS_MAX);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
