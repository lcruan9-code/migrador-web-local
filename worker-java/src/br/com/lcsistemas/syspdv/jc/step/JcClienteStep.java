package br.com.lcsistemas.syspdv.jc.step;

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
 * JC Sistemas ({@code CADCLI}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: entra todo mundo com nome ({@code C2}), sem olhar o {@code C18} — inclusive quem
 * também virou fornecedor. {@code razao_social} e {@code ie} só quando o documento tem 14
 * dígitos (jurídica); senão o {@code C12} é RG.
 *
 * <p><b>Telefone.</b> O script joga os três números só na observação. Aqui cada um fica no seu
 * campo: {@code C11} (o principal) em {@code telefone}, {@code C10} em {@code tel_comercial} e
 * o celular {@code C22} em {@code fax} — a tabela de cliente do LC não tem coluna de celular, e
 * ficar só na observação é o que a casa não aceita.
 *
 * <p>Deixa {@code ctx["mapaClienteNomeJc"]} (nome em maiúscula &rarr; id): é assim que o contas
 * a receber do JC encontra o cliente, porque a conta guarda o nome, não o código.
 */
public class JcClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    public static final String CHAVE_MAPA_NOME = "mapaClienteNomeJc";

    /** Documento com 14 dígitos = CNPJ = pessoa jurídica (regra do script). */
    private static final int TAMANHO_CNPJ = 14;

    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = JcUtil.hoje();

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT C1, C2, C4, C5, C8, C10, C11, C12, C13, C17, C21, C22, "
                + "C28, C31, C32 FROM dbo.CadCli");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, "
                + "bairro, cep, telefone, tel_comercial, fax, obs, rg, ie, cpf_cnpj, "
                + "limite_credito, numero, apelido_adi, referencia, id_cidade, id_cidade2, "
                + "id_estado, id_estado2, id_pais, id_clientecanal, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = JcUtil.txt(rs.getString("C2"));
                if (nome.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String doc   = extrairNumeros(rs.getString("C13"));
                String insc  = extrairNumeros(rs.getString("C12"));
                boolean juridica = doc.length() >= TAMANHO_CNPJ;
                String fone  = rs.getString("C11");
                String fone2 = rs.getString("C10");
                String cel   = rs.getString("C22");

                Integer ibge = toIntOrNull(rs.getString("C32"));
                int[] cid = ibge == null ? null : mapaCidade.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                String obs = "FONE: " + JcUtil.txt(fone) + " | FONE-2: " + JcUtil.txt(fone2)
                           + " | CELULAR: " + JcUtil.txt(cel) + " | MIGRACAO JC: " + hoje;

                String principal = JcUtil.txt(fone).isEmpty() ? cel : fone;

                try {
                    pst.setString(1,  fit(JcUtil.txt(rs.getString("C1")), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(juridica ? nome : "", 80));
                    pst.setString(4,  fit(JcUtil.txt(rs.getString("C4")), 80));
                    pst.setString(5,  fit(JcUtil.txt(rs.getString("C5")), 45));
                    pst.setString(6,  fit(extrairNumeros(rs.getString("C8")), 15));
                    pst.setString(7,  limparTelefone(principal, 14));
                    pst.setString(8,  limparTelefone(fone2, 25));
                    pst.setString(9,  limparTelefone(cel, 14));
                    pst.setString(10, fit(obs, 100));
                    pst.setString(11, fit(juridica ? "" : insc, 17));
                    pst.setString(12, fit(juridica ? insc : "", 20));
                    pst.setString(13, fit(doc, 19));
                    pst.setDouble(14, numBR(rs, "C17"));
                    pst.setString(15, fit(JcUtil.txt(rs.getString("C31")), 10));
                    pst.setString(16, fit(JcUtil.txt(rs.getString("C21")), 20));
                    pst.setString(17, fit(JcUtil.txt(rs.getString("C28")), 80));
                    pst.setInt(18, idCidade);
                    pst.setInt(19, idCidade);
                    pst.setInt(20, idEstado);
                    pst.setInt(21, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        String chave = nome.toUpperCase();
                        if (!porNome.containsKey(chave)) {
                            porNome.put(chave, Integer.valueOf(gk.getInt(1)));
                        }
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[JcClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CadCli: " + e.getMessage(), e);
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
