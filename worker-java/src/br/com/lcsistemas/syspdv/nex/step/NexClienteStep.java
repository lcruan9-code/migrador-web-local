package br.com.lcsistemas.syspdv.nex.step;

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
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NEX ({@code Cliente.nx1} sem a marca de fornecedor) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>O {@code Codigo} do NEX vai para {@code numero_cartao}, como manda o padrão do LC para
 * código de outro sistema.
 *
 * <p><b>Telefone e celular nos campos próprios</b>: no banco de referência o celular está em 459
 * dos 582 cadastros e o telefone fixo em 58 — jogar os dois na observação, como alguns scripts
 * fazem, deixaria quase todo mundo sem contato na tela do LC.
 *
 * <p>Pessoa jurídica pelo documento (14 dígitos) ou pela marca {@code PJuridica} do cadastro.
 * O balcão ({@code Consumidor}) não é migrado — o LC já tem o dele.
 */
public class NexClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = NexUtil.MAPA_CLIENTE;

    private static final Set<String> BALCAO = new HashSet<String>(Arrays.asList(
        "CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL", "CLIENTE BALCAO"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, Object>> linhas = NexUtil.banco(ctx).ler("Cliente");

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        NexCidades cidades = NexCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                 ctx.getConfig().getEstadoDefaultId());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, "
                + "rg, tipo, sexo_adi, nascimento_adi, endereco, numero, bairro, cep, telefone, "
                + "tel_comercial, obs, email_adi, ativo, limite_credito, id_cidade, id_cidade2, "
                + "id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, Object> r : linhas) {
                if (NexUtil.flag(r, "Fornecedor")) continue;          // esse vai no FornecedorStep
                String nome = NexUtil.txt(r, "Nome");
                if (nome.isEmpty()) { ign++; continue; }
                if (NexUtil.flag(r, "Consumidor") || BALCAO.contains(nome.toUpperCase())) {
                    ign++; continue;
                }

                String doc = NexUtil.digitos(NexUtil.txt(r, "Cpf"));
                boolean juridica = doc.length() == DIGITOS_CNPJ || NexUtil.flag(r, "PJuridica");
                String fone = NexUtil.txt(r, "Telefone");
                String cel  = NexUtil.txt(r, "Celular");
                int[] cid = cidades.resolve(NexUtil.txt(r, "End_CodMun"),
                                            NexUtil.txt(r, "Cidade"), NexUtil.txt(r, "UF"));
                String obs = "CEL: " + cel
                    + "\nOBS: " + NexUtil.txt(r, "Obs")
                    + "\nMIGRACAO NEX";

                try {
                    pst.setString(1,  fit(NexUtil.txt(r, "Codigo"), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  juridica ? fit(nome.toUpperCase(), 80) : null);
                    pst.setString(4,  fit(doc, 19));
                    pst.setString(5,  fit(NexUtil.txt(r, "Rg"), 17));
                    pst.setString(6,  juridica ? "J" : "F");
                    pst.setString(7,  sexo(NexUtil.txt(r, "Sexo")));
                    pst.setString(8,  NexUtil.txt(r, "DataNasc").isEmpty()
                                        ? null : NexUtil.txt(r, "DataNasc"));
                    pst.setString(9,  fit(NexFornecedorStep.endereco(r), 80));
                    pst.setString(10, fit(NexUtil.txt(r, "End_Numero"), 10));
                    pst.setString(11, fit(NexUtil.txt(r, "Bairro"), 45));
                    pst.setString(12, fit(NexUtil.digitos(NexUtil.txt(r, "CEP")), 15));
                    pst.setString(13, limparTelefone(fone.isEmpty() ? cel : fone, 14));
                    pst.setString(14, limparTelefone(fone.isEmpty() ? "" : cel, 25));
                    pst.setString(15, obs);
                    pst.setString(16, fit(NexUtil.txt(r, "Email"), 100));
                    pst.setString(17, NexUtil.flag(r, "Inativo") ? "0" : "1");
                    pst.setDouble(18, NexUtil.num(r, "LimiteDebito"));
                    pst.setInt(19, cid[0]);
                    pst.setInt(20, cid[0]);
                    pst.setInt(21, cid[1]);
                    pst.setInt(22, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    Integer idOrigem = NexUtil.inteiro(r, "ID");
                    if (gk.next() && idOrigem != null) mapa.put(idOrigem, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NexClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo cliente: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O NEX guarda um caractere: M ou F. */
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
