package br.com.lcsistemas.syspdv.syson.step;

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
 * SYSON ({@code cadcliente}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: {@code where length(nome)>=1}; {@code numero_cartao} recebe o {@code id} da origem
 * — é por ele que o contas a receber reencontra o cliente, porque {@code venda.idcliente} aponta
 * para essa chave.
 *
 * <p><b>Pessoa jurídica pelo documento, não pelo tamanho do texto.</b> O script decidia por
 * {@code length(cpf)}, contando a máscara: 14 caracteres seria CPF formatado
 * ({@code 000.000.000-00}) e 18 seria CNPJ — e mesmo assim gravava a razão social no caso de 14.
 * Aqui a conta é feita nos dígitos: 14 dígitos é CNPJ (vai razão social e inscrição estadual),
 * o resto é pessoa física (vai RG). Na base de referência 211 clientes têm CPF com máscara, 21
 * sem máscara e 1 tem CNPJ.
 *
 * <p><b>Telefone e celular nos campos próprios</b> ({@code telefone} e {@code tel_comercial}),
 * além da observação: o script jogava os dois só no texto da obs.
 *
 * <p>O cliente de balcão ({@code CONSUMIDOR FINAL}) não é migrado — o LC já tem o dele.
 */
public class SysonClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    /** Quantidade de dígitos do CNPJ. */
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = "mapaClienteSyson";

    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL", "CLIENTE BALCAO",
                      "CLIENTE BALCÃO", "VENDA BALCAO"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        SysonCidadeResolver cidades = SysonCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, nome, sexo, cpf, rg, dataNacimento, endereco, bairro, cidade, cep, "
                + "telefone, celular, email, datacadastro, observacao, UF, ForaDeUso, "
                + "limiteCredito FROM cadcliente");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, sexo_adi, "
                + "cpf_cnpj, rg, ie, nascimento_adi, endereco, bairro, cep, telefone, "
                + "tel_comercial, obs, email_adi, data_cadastro, ativo, limite_credito, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SysonUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(SysonUtil.upper(nome))) { ign++; continue; }

                String doc = extrairNumeros(rs.getString("cpf"));
                boolean juridica = doc.length() == DIGITOS_CNPJ;
                String rg = SysonUtil.txt(rs.getString("rg"));
                String tel = rs.getString("telefone");
                String cel = rs.getString("celular");
                int[] cid = cidades.resolve(rs.getString("cidade"), rs.getString("UF"));

                String obs = "FONE: " + SysonUtil.txt(tel) + "\nCEL: " + SysonUtil.txt(cel)
                    + "\nOBS: " + SysonUtil.txt(rs.getString("observacao"))
                    + "\nMIGRACAO SYSON PDV: " + SysonUtil.hoje();

                try {
                    pst.setString(1,  fit(SysonUtil.txt(rs.getString("id")), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  juridica ? fit(nome, 80) : null);
                    pst.setString(4,  sexo(rs.getString("sexo")));
                    pst.setString(5,  fit(doc, 19));
                    pst.setString(6,  juridica ? "" : fit(rg, 17));
                    pst.setString(7,  juridica ? fit(rg, 20) : "");
                    pst.setString(8,  SysonUtil.data(rs.getString("dataNacimento")));
                    pst.setString(9,  fit(SysonUtil.txt(rs.getString("endereco")), 80));
                    pst.setString(10, fit(SysonUtil.txt(rs.getString("bairro")), 45));
                    pst.setString(11, fit(extrairNumeros(rs.getString("cep")), 15));
                    pst.setString(12, limparTelefone(tel, 14));
                    pst.setString(13, limparTelefone(cel, 25));
                    pst.setString(14, obs);
                    pst.setString(15, fit(SysonUtil.txt(rs.getString("email")), 100));
                    pst.setString(16, SysonUtil.data(rs.getString("datacadastro")));
                    pst.setString(17, SysonUtil.ativo(rs.getString("ForaDeUso")) ? "1" : "0");
                    pst.setDouble(18, numBR(rs, "limiteCredito"));
                    pst.setInt(19, cid[0]);
                    pst.setInt(20, cid[0]);
                    pst.setInt(21, cid[1]);
                    pst.setInt(22, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer origemId = toIntOrNull(SysonUtil.txt(rs.getString("id")));
                        if (origemId != null) mapa.put(origemId, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SysonClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadcliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A origem grava por extenso; o LC guarda capitalizado, e o resto fica em branco. */
    static String sexo(String raw) {
        String v = SysonUtil.upper(raw);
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
