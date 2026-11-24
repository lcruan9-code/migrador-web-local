package br.com.lcsistemas.syspdv.megasys.step;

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
 * MEGASYS ({@code CLIENTES}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>{@code CLI_CODIGO → numero_cartao}, que é por onde o contas a receber reencontra o cliente.
 *
 * <p><b>O balcão não migra.</b> Na base de referência ele é o {@code CLI_CODIGO} = 1, nome
 * "CONSUMIDOR", sem documento, sem telefone, sem cidade e <b>sem nenhum título a receber</b>. O
 * LC já tem o consumidor dele (regra do contrato).
 *
 * <p><b>Pessoa jurídica pelos dígitos do documento</b>, não pelo {@code CLI_TIPO_PESSOA} — esse
 * campo é VARCHAR(15) e o banco não traz legenda nenhuma do que cada valor significa. O
 * documento vem formatado ("476.226.524-15"), então a conta é nos dígitos: 14 = CNPJ.
 *
 * <p><b>A origem não tem inscrição estadual</b> — não existe campo de IE em {@code CLIENTES}, só
 * {@code CLI_RG}. A IE sai vazia e o {@code ie_indicador} vai por
 * {@link StepBase#indicadorIe(Object, String, String)} (9 = não contribuinte), que é o certo para
 * cliente de varejo e evita a venda recusada no LC Web por campo em branco.
 *
 * <p><b>Todo cliente entra ativo.</b> {@code CLI_STATUS} ('N'/'S') e {@code CLI_SITUACAO}
 * ('B'/'L'/...) não têm legenda no banco; chutar qual valor é "inativo" esconderia cliente que o
 * cobrador precisa achar. Quem tem título em aberto precisa aparecer.
 *
 * <p><b>Telefone nos campos próprios</b> ({@code telefone} e {@code tel_comercial}); os quatro
 * telefones de referência vão para a observação, que é varchar(100) e trunca pelo fim.
 *
 * <p>Deixa {@code ctx["mapaClienteMegasys"]} ({@code CLI_CODIGO → cliente.id}).
 */
public class MegasysClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = MegasysUtil.MAPA_CLIENTE;

    /** O balcão do MEGASYS é "CONSUMIDOR"; os outros nomes entram por precaução. */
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

        MegasysCidades cidades = MegasysCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                         ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0, semCidade = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CLI_CODIGO, CLI_NOME, CLI_CPF_CNPJ, CLI_RG, CLI_ENDERECO, "
                + "CLI_ENDERECO_NUM, CLI_COMPLEMENTO, CLI_BAIRRO, CLI_CEP, CLI_CIDADE_COD, "
                + "CLI_CIDADE, CLI_UF, CLI_FONE, CLI_CELULAR, CLI_REF_P_FONE_I, "
                + "CLI_REF_P_FONE_II, CLI_REF_C_FONE_I, CLI_REF_C_FONE_II, CLI_EMAIL, "
                + "CLI_NASCIDO, CLI_CADASTRO, CLI_LIMITE FROM CLIENTES");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, "
                + "ie, ie_indicador, rg, tipo, nascimento_adi, data_cadastro, endereco, numero, "
                + "referencia, bairro, cep, telefone, tel_comercial, obs, email_adi, "
                + "limite_credito, ativo, id_cidade, id_cidade2, id_estado, id_estado2, "
                + "id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, '1',?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = MegasysUtil.txt(rs, "CLI_NOME");
                if (nome.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String codigo = MegasysUtil.txt(rs, "CLI_CODIGO");
                String doc = MegasysUtil.digitos(MegasysUtil.txt(rs, "CLI_CPF_CNPJ"));
                String tipo = doc.length() == DIGITOS_CNPJ ? "J" : "F";
                String fone = MegasysUtil.txt(rs, "CLI_FONE");
                String celular = MegasysUtil.txt(rs, "CLI_CELULAR");
                int ibge = MegasysUtil.inteiro(rs, "CLI_CIDADE_COD");
                int[] cid = cidades.resolve(ibge, MegasysUtil.txt(rs, "CLI_CIDADE"),
                                            MegasysUtil.txt(rs, "CLI_UF"));
                if (ibge <= 0) semCidade++;

                String obs = "MEGASYS " + codigo
                    + " | REF: " + MegasysUtil.txt(rs, "CLI_REF_P_FONE_I")
                    + " " + MegasysUtil.txt(rs, "CLI_REF_P_FONE_II")
                    + " " + MegasysUtil.txt(rs, "CLI_REF_C_FONE_I")
                    + " " + MegasysUtil.txt(rs, "CLI_REF_C_FONE_II");

                try {
                    pst.setString(1, fit(codigo, 20));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(nome, 80));
                    pst.setString(4, fit(doc, 19));
                    pst.setString(5, "");                                   // origem nao tem IE
                    pst.setString(6, indicadorIe(null, "", tipo));
                    pst.setString(7, fit(MegasysUtil.txt(rs, "CLI_RG"), 17));
                    pst.setString(8, tipo);
                    pst.setString(9, MegasysUtil.data(rs, "CLI_NASCIDO"));
                    pst.setString(10, MegasysUtil.data(rs, "CLI_CADASTRO"));
                    pst.setString(11, fit(MegasysUtil.txt(rs, "CLI_ENDERECO"), 80));
                    pst.setString(12, fit(MegasysUtil.txt(rs, "CLI_ENDERECO_NUM"), 10));
                    pst.setString(13, fit(MegasysUtil.txt(rs, "CLI_COMPLEMENTO"), 80));
                    pst.setString(14, fit(MegasysUtil.txt(rs, "CLI_BAIRRO"), 45));
                    pst.setString(15, fit(MegasysUtil.digitos(MegasysUtil.txt(rs, "CLI_CEP")), 15));
                    pst.setString(16, limparTelefone(fone.isEmpty() ? celular : fone, 14));
                    pst.setString(17, limparTelefone(fone.isEmpty() ? "" : celular, 25));
                    pst.setString(18, obs);
                    pst.setString(19, fit(MegasysUtil.txt(rs, "CLI_EMAIL"), 100));
                    pst.setDouble(20, MegasysUtil.clamp(rs.getDouble("CLI_LIMITE")));
                    pst.setInt(21, cid[0]);
                    pst.setInt(22, cid[0]);
                    pst.setInt(23, cid[1]);
                    pst.setInt(24, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[MegasysClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // 479 dos 577 da base de referencia nao tem codigo IBGE: se este numero vier alto e a
        // cidade sair toda no padrao da tela, e' o caminho por nome do MegasysCidades que falhou.
        LOG.info("[MegasysClienteStep] " + ins + " cliente(s); " + semCidade
            + " sem codigo IBGE (resolvidos por nome ou pelo padrao da tela).");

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
