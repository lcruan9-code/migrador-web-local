package br.com.lcsistemas.syspdv.erpretaguarda.step;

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
 * ERP RETAGUARDA ({@code PESSOA} com {@code CLI = 'S'}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>{@code CODIGO → numero_cartao}, que é por onde o contas a receber reencontra o cliente.
 *
 * <p><b>O balcão não migra.</b> Na base de referência é o {@code CODIGO} = 1, "CONSUMIDOR FINAL" —
 * e ele tem 55 títulos no {@code CRECEBER}, <b>todos quitados</b> (saldo em aberto 0), então
 * deixá-lo de fora não leva dinheiro junto. Regra do contrato §5.
 *
 * <p><b>Nome = fantasia quando existe, senão a razão.</b> O script do setor gravava
 * {@code nome ← fantasia} direto; em base de pessoa física a fantasia vem vazia e o cliente
 * chegaria <b>sem nome</b> na tela do LC.
 *
 * <p><b>Cidade pelo código IBGE.</b> A origem tem {@code CODMUN} (IBGE), que casa com
 * {@code CIDADE.CODIGO} em 357 das 361 pessoas — bem melhor que o {@code c.nome = f.municipio} do
 * script, que erra em qualquer grafia diferente. O nome continua como segunda tentativa, para os 4
 * sem código. Ver {@link ErpRetCidades}.
 *
 * <p><b>Telefone por ordem de utilidade</b>, não por nome de coluna — ver {@link ErpRetTelefones},
 * onde está medido por que o mapeamento do script perdia o telefone de 150 clientes.
 *
 * <p>Deixa {@code ctx["mapaClienteErpRet"]} ({@code PESSOA.CODIGO → cliente.id}).
 */
public class ErpRetClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = ErpRetUtil.MAPA_CLIENTE;

    private static final Set<String> BALCAO = new HashSet<String>(Arrays.asList(
        "CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL", "CLIENTE BALCAO", "BALCAO",
        "A VISTA", "AVISTA"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        ErpRetCidades cidades = ErpRetCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                       ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0, noPadrao = 0, comFone = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, RAZAO, FANTASIA, CNPJ, IE, ENDERECO, NUMERO, COMPLEMENTO, "
                + "BAIRRO, CEP, CODMUN, MUNICIPIO, UF, FONE1, CELULAR1, WHATSAPP, ATIVO "
                + "FROM PESSOA WHERE UPPER(CLI) = 'S'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, "
                + "ie, ie_indicador, tipo, endereco, numero, referencia, bairro, cep, telefone, "
                + "tel_comercial, fax, obs, ativo, id_cidade, id_cidade2, id_estado, id_estado2, "
                + "id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String razao = ErpRetUtil.txt(rs, "RAZAO");
                if (razao.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(razao.toUpperCase())) { ign++; continue; }

                String codigo = ErpRetUtil.txt(rs, "CODIGO");
                String fantasia = ErpRetUtil.txt(rs, "FANTASIA");
                String doc = ErpRetUtil.digitos(ErpRetUtil.txt(rs, "CNPJ"));
                String tipo = doc.length() == DIGITOS_CNPJ ? "J" : "F";
                String ie = ErpRetUtil.txt(rs, "IE");
                String[] fones = ErpRetTelefones.escolher(
                    ErpRetUtil.txt(rs, "CELULAR1"), ErpRetUtil.txt(rs, "WHATSAPP"),
                    ErpRetUtil.txt(rs, "FONE1"));
                if (!fones[0].isEmpty()) comFone++;
                int[] cid = cidades.resolve(ErpRetUtil.inteiro(rs, "CODMUN"),
                                            ErpRetUtil.txt(rs, "MUNICIPIO"),
                                            ErpRetUtil.txt(rs, "UF"));
                if (cidades.ehPadrao(cid)) noPadrao++;

                String obs = "ERP RETAGUARDA " + codigo
                    + " | FONE: " + ErpRetUtil.txt(rs, "FONE1")
                    + " CEL: " + ErpRetUtil.txt(rs, "CELULAR1")
                    + " ZAP: " + ErpRetUtil.txt(rs, "WHATSAPP");

                try {
                    pst.setString(1, fit(codigo, 20));
                    pst.setString(2, fit(fantasia.isEmpty() ? razao : fantasia, 80));
                    pst.setString(3, fit(razao, 80));
                    pst.setString(4, fit(doc, 19));
                    pst.setString(5, fit(ie, 20));
                    pst.setString(6, indicadorIe(null, ie, tipo));
                    pst.setString(7, tipo);
                    pst.setString(8, fit(ErpRetUtil.txt(rs, "ENDERECO"), 80));
                    pst.setString(9, fit(ErpRetUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(10, fit(ErpRetUtil.txt(rs, "COMPLEMENTO"), 80));  // referencia
                    pst.setString(11, fit(ErpRetUtil.txt(rs, "BAIRRO"), 45));
                    pst.setString(12, fit(ErpRetUtil.digitos(ErpRetUtil.txt(rs, "CEP")), 15));
                    pst.setString(13, limparTelefone(fones[0], 14));
                    pst.setString(14, limparTelefone(fones[1], 25));
                    pst.setString(15, limparTelefone(fones[2], 14));
                    pst.setString(16, obs);
                    pst.setString(17, "S".equalsIgnoreCase(ErpRetUtil.txt(rs, "ATIVO")) ? "1" : "0");
                    pst.setInt(18, cid[0]);
                    pst.setInt(19, cid[0]);
                    pst.setInt(20, cid[1]);
                    pst.setInt(21, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ErpRetClienteStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + razao + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PESSOA: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // Na base de referencia: 360 clientes (361 menos o CONSUMIDOR FINAL), 155 com telefone
        // (3 celular + 153 whatsapp, menos o balcao), 357 com cidade resolvida pelo IBGE.
        LOG.info("[ErpRetClienteStep] " + ins + " cliente(s); " + comFone + " com telefone; "
            + noPadrao + " na cidade padrao da tela.");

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
