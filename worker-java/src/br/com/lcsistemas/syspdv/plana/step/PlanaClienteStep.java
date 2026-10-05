package br.com.lcsistemas.syspdv.plana.step;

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
 * PLANA ({@code CLIENTE}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: {@code where length(trim(nome))>=1}; {@code CODIGO → numero_cartao}, que é por onde
 * o contas a receber reencontra o cliente.
 *
 * <p>Pessoa jurídica pelo documento (14 dígitos): aí o {@code IERG} é inscrição estadual; na
 * física é RG. O script decidia por {@code length(cpfcnpj)=18}, contando a máscara — aqui a
 * conta é nos dígitos, que não depende de como a origem formatou.
 *
 * <p><b>Telefone e celular nos campos próprios</b>, além da observação.
 *
 * <p>Deixa {@code ctx["mapaClientePlana"]} ({@code CLIENTE.CODIGO → cliente.id}).
 */
public class PlanaClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = PlanaUtil.MAPA_CLIENTE;

    private static final Set<String> BALCAO = new HashSet<String>(Arrays.asList(
        "CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL", "CLIENTE BALCAO"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        PlanaCidades cidades = PlanaCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                     ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, NOME2, ENDERECO, BAIRRO, CIDADE, UF, CEP, CPFCNPJ, DTNASC, "
                + "DTCAD, IERG, FONE1, FONE2, CLI_CELULAR, PAI, MAE, CONJUGE, EMPRESA, LIMITE, "
                + "OBS, OBS2, CLI_EMAIL, CLI_ATIVO, CLI_NUM, CLI_SEXO FROM CLIENTE");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, "
                + "ie, rg, tipo, sexo_adi, nascimento_adi, data_cadastro, endereco, numero, "
                + "bairro, cep, telefone, tel_comercial, obs, email_adi, pai_adi, mae_adi, "
                + "conjuje, empresa, limite_credito, ativo, id_cidade, id_cidade2, id_estado, "
                + "id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = PlanaUtil.txt(rs, "NOME");
                if (nome.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String codigo = PlanaUtil.txt(rs, "CODIGO");
                String doc = PlanaUtil.digitos(PlanaUtil.txt(rs, "CPFCNPJ"));
                boolean juridica = doc.length() == DIGITOS_CNPJ;
                String ierg = PlanaUtil.txt(rs, "IERG");
                String nome2 = PlanaUtil.txt(rs, "NOME2");
                String fone1 = PlanaUtil.txt(rs, "FONE1");
                String fone2 = PlanaUtil.txt(rs, "FONE2");
                String celular = PlanaUtil.txt(rs, "CLI_CELULAR");
                int[] cid = cidades.resolve(PlanaUtil.txt(rs, "CIDADE"), PlanaUtil.txt(rs, "UF"));

                String obs = "FONE: " + fone1 + " / " + fone2 + "\nCEL: " + celular
                    + "\nOBS: " + PlanaUtil.txt(rs, "OBS") + " " + PlanaUtil.txt(rs, "OBS2")
                    + "\nMIGRACAO PLANA";

                try {
                    pst.setString(1, fit(codigo, 20));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(nome2.isEmpty() ? nome : nome2, 80));
                    pst.setString(4, fit(doc, 19));
                    pst.setString(5, juridica ? fit(ierg, 20) : "");
                    pst.setString(6, juridica ? "" : fit(ierg, 17));
                    pst.setString(7, juridica ? "J" : "F");
                    pst.setString(8, sexo(PlanaUtil.txt(rs, "CLI_SEXO")));
                    pst.setString(9, PlanaUtil.data(rs, "DTNASC"));
                    pst.setString(10, PlanaUtil.data(rs, "DTCAD"));
                    pst.setString(11, fit(PlanaUtil.txt(rs, "ENDERECO"), 80));
                    pst.setString(12, fit(PlanaUtil.txt(rs, "CLI_NUM"), 10));
                    pst.setString(13, fit(PlanaUtil.txt(rs, "BAIRRO"), 45));
                    pst.setString(14, fit(PlanaUtil.digitos(PlanaUtil.txt(rs, "CEP")), 15));
                    pst.setString(15, limparTelefone(fone1.isEmpty() ? celular : fone1, 14));
                    pst.setString(16, limparTelefone(fone1.isEmpty() ? "" : celular, 25));
                    pst.setString(17, obs);
                    pst.setString(18, fit(PlanaUtil.txt(rs, "CLI_EMAIL"), 100));
                    pst.setString(19, fit(PlanaUtil.txt(rs, "PAI"), 80));
                    pst.setString(20, fit(PlanaUtil.txt(rs, "MAE"), 80));
                    pst.setString(21, fit(PlanaUtil.txt(rs, "CONJUGE"), 80));
                    pst.setString(22, fit(PlanaUtil.txt(rs, "EMPRESA"), 80));
                    pst.setDouble(23, PlanaUtil.clamp(rs.getDouble("LIMITE")));
                    pst.setString(24, "I".equalsIgnoreCase(PlanaUtil.txt(rs, "CLI_ATIVO")) ? "0" : "1");
                    pst.setInt(25, cid[0]);
                    pst.setInt(26, cid[0]);
                    pst.setInt(27, cid[1]);
                    pst.setInt(28, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PlanaClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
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

    /** O Morpheus guarda um caractere no {@code CLI_SEXO}. */
    static String sexo(String raw) {
        String v = raw == null ? "" : raw.trim().toUpperCase();
        if (v.startsWith("F")) return "Feminino";
        if (v.startsWith("M")) return "Masculino";
        return null;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}
