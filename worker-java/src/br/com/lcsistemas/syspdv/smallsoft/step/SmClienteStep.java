package br.com.lcsistemas.syspdv.smallsoft.step;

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
 * SMALLSOFT ({@code CLIFOR}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>Cliente e fornecedor moram na MESMA tabela. SCRIPT: o cliente leva <b>todo mundo com
 * nome</b> — inclusive quem também vira fornecedor —, e só o {@code FornecedorStep} filtra por
 * CNPJ. {@code razao_social} e {@code ie} só para jurídica (CGC com 18); física fica com
 * {@code rg}.
 *
 * <p><b>Telefone</b> nos campos próprios ({@code FONE}, {@code CELULAR}, {@code FAX}): o script
 * jogava os três só na observação.
 *
 * <p>Cidade por <b>nome + UF</b> ({@link SmCidades}) — a origem não tem código de município.
 *
 * <p>Deixa {@code ctx["mapaClienteNomeSm"]} (nome em maiúscula &rarr; id) para o receber.
 */
public class SmClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    public static final String CHAVE_MAPA_NOME = "mapaClienteNomeSm";

    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        Map<String, int[]> cidades = SmCidades.carregar(my);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = SmUtil.hoje();

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT REGISTRO, NOME, CONTATO, IE, CGC, ENDERE, COMPLE, CIDADE, ESTADO, CEP, "
                + "FONE, FAX, CELULAR, EMAIL, DATANAS, CADASTRO FROM CLIFOR");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, apelido_adi, "
                + "ie, rg, cpf_cnpj, endereco, referencia, cep, telefone, tel_comercial, fax, "
                + "obs, email_adi, nascimento_adi, data_cadastro, ativo, id_cidade, id_cidade2, "
                + "id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?, '1', ?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SmUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String cgc = SmUtil.txt(rs.getString("CGC"));
                String ie  = SmUtil.txt(rs.getString("IE"));
                boolean juridica = SmUtil.ehJuridica(cgc);
                String fone = rs.getString("FONE");
                String cel  = rs.getString("CELULAR");
                String fax  = rs.getString("FAX");
                String contato = SmUtil.txt(rs.getString("CONTATO"));

                int[] cid = SmCidades.resolver(cidades, rs.getString("CIDADE"),
                                               rs.getString("ESTADO"), cidadeDef, estadoDef);

                String obs = "FONE: " + SmUtil.txt(fone) + " | FAX: " + SmUtil.txt(fax)
                           + " | CELULAR: " + SmUtil.txt(cel) + " | CONTATO: " + contato
                           + " | MIGRACAO SMALLSOFT: " + hoje;

                try {
                    pst.setString(1,  fit(SmUtil.txt(rs.getString("REGISTRO")), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(juridica ? nome : "", 80));
                    pst.setString(4,  fit(contato, 20));
                    pst.setString(5,  fit(juridica ? ie : "", 20));
                    pst.setString(6,  fit(juridica ? "" : ie, 17));
                    pst.setString(7,  fit(extrairNumeros(cgc), 19));
                    pst.setString(8,  fit(SmUtil.txt(rs.getString("ENDERE")).toUpperCase(), 80));
                    pst.setString(9,  fit(SmUtil.txt(rs.getString("COMPLE")).toUpperCase(), 80));
                    pst.setString(10, fit(extrairNumeros(rs.getString("CEP")), 15));
                    pst.setString(11, limparTelefone(fone, 14));
                    pst.setString(12, limparTelefone(cel, 25));
                    pst.setString(13, limparTelefone(fax, 14));
                    pst.setString(14, fit(obs, 100));
                    pst.setString(15, fit(SmUtil.txt(rs.getString("EMAIL")), 100));
                    pst.setString(16, SmUtil.data(rs, "DATANAS"));
                    pst.setString(17, SmUtil.data(rs, "CADASTRO"));
                    pst.setInt(18, cid[0]);
                    pst.setInt(19, cid[0]);
                    pst.setInt(20, cid[1]);
                    pst.setInt(21, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        String chave = nome.toUpperCase();
                        if (!porNome.containsKey(chave)) porNome.put(chave, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIFOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA_NOME, porNome);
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
