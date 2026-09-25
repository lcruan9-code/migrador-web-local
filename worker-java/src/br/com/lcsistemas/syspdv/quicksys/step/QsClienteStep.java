package br.com.lcsistemas.syspdv.quicksys.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * QUICKSYS ({@code safcli}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: {@code where length(trim(razcli))>=1}; o nome é o fantasia quando existe, senão a
 * razão social. Cidade pelo IBGE de {@code CODCID}; sem cidade casada vale o padrão da tela.
 *
 * <p><b>Telefone</b> nos campos próprios ({@code TELCLI}, {@code TL2CLI}, {@code FAXCLI}) e não
 * só na observação, que é onde o script os deixava. O celular ({@code CELCLI}) continua na obs
 * porque o cliente do LC não tem coluna para ele.
 */
public class QsClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLI, RGCLI, NUM, RAZCLI, FANCLI, CGCCLI, INSCLI, ENDCLI, CPLCLI, "
                + "BAICLI, CEPCLI, TELCLI, TL2CLI, FAXCLI, CELCLI, OBSCLI, LIMCRE, DATCAD, "
                + "EMAIL, ATIVO, NME_PAI, NME_MAE, CONJUGE, DATNASC, IM, CODCID FROM safcli");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, rg, numero, razao_social, nome, "
                + "cpf_cnpj, ie, endereco, referencia, bairro, cep, telefone, tel_comercial, fax, "
                + "obs, limite_credito, data_cadastro, email_adi, ativo, pai_adi, mae_adi, "
                + "conjuje, nascimento_adi, im, id_cidade, id_cidade2, id_estado, id_estado2, "
                + "id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String razao = QsUtil.txt(rs.getString("RAZCLI"));
                if (razao.isEmpty()) { ign++; continue; }

                String fantasia = QsUtil.txt(rs.getString("FANCLI"));
                String nome = fantasia.isEmpty() ? razao : fantasia;
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String tel  = rs.getString("TELCLI");
                String tel2 = rs.getString("TL2CLI");
                String fax  = rs.getString("FAXCLI");
                String cel  = rs.getString("CELCLI");

                Integer ibge = toIntOrNull(rs.getString("CODCID"));
                int[] cid = ibge == null ? null : mapaCidade.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                String obs = "Tel-1: " + QsUtil.txt(tel) + " | Tel-2: " + QsUtil.txt(tel2)
                           + " | Fax: " + QsUtil.txt(fax) + " | Cel: " + QsUtil.txt(cel)
                           + " | Obs: " + QsUtil.txt(rs.getString("OBSCLI")) + " | SISTEMA QUICKSYS";

                try {
                    pst.setString(1,  fit(QsUtil.txt(rs.getString("CODCLI")), 20));
                    pst.setString(2,  fit(QsUtil.txt(rs.getString("RGCLI")), 17));
                    pst.setString(3,  fit(QsUtil.txt(rs.getString("NUM")), 10));
                    pst.setString(4,  fit(razao, 80));
                    pst.setString(5,  fit(nome, 80));
                    pst.setString(6,  fit(extrairNumeros(rs.getString("CGCCLI")), 19));
                    pst.setString(7,  fit(QsUtil.txt(rs.getString("INSCLI")), 20));
                    pst.setString(8,  fit(QsUtil.txt(rs.getString("ENDCLI")), 80));
                    pst.setString(9,  fit(QsUtil.txt(rs.getString("CPLCLI")), 80));
                    pst.setString(10, fit(QsUtil.txt(rs.getString("BAICLI")), 45));
                    pst.setString(11, fit(extrairNumeros(rs.getString("CEPCLI")), 15));
                    pst.setString(12, limparTelefone(tel, 14));
                    pst.setString(13, limparTelefone(tel2, 25));
                    pst.setString(14, limparTelefone(fax, 14));
                    pst.setString(15, fit(obs, 100));
                    pst.setDouble(16, numBR(rs, "LIMCRE"));
                    pst.setString(17, QsUtil.data(rs, "DATCAD"));
                    pst.setString(18, fit(QsUtil.txt(rs.getString("EMAIL")), 100));
                    pst.setString(19, QsUtil.ativo(rs.getString("ATIVO")) ? "1" : "0");
                    pst.setString(20, fit(QsUtil.txt(rs.getString("NME_PAI")), 80));
                    pst.setString(21, fit(QsUtil.txt(rs.getString("NME_MAE")), 80));
                    pst.setString(22, fit(QsUtil.txt(rs.getString("CONJUGE")), 80));
                    pst.setString(23, QsUtil.data(rs, "DATNASC"));
                    pst.setString(24, fit(QsUtil.txt(rs.getString("IM")), 20));
                    pst.setInt(25, idCidade);
                    pst.setInt(26, idCidade);
                    pst.setInt(27, idEstado);
                    pst.setInt(28, idEstado);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[QsClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo safcli: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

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
