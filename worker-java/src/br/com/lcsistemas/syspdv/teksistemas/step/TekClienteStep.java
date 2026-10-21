package br.com.lcsistemas.syspdv.teksistemas.step;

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
 * TEK Sistemas ({@code CLIENTE}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>707 cadastros na base de referência, dos quais 706 entram: o {@code PRK} 1 é o
 * "CONSUMIDOR PADRÃO", o balcão, que o LC já tem — regra fixa da casa. A chave do mapa é o
 * {@code PRK}, que é por onde o contas a receber aponta ({@code CONTASRECEBER.FRK_CLIENTE}).
 *
 * <p><b>O telefone de verdade é o celular.</b> Na base de referência 138 cadastros têm
 * {@code CELULAR} e só 9 têm {@code TELEFONE}, então o celular ocupa a coluna principal do LC
 * e o fixo vai para a comercial. Os dois em colunas próprias, nunca só na observação.
 *
 * <p><b>A cidade é o código IBGE</b> ({@code FRK_CIDADE}), igual ao fornecedor — sem
 * casamento por nome. Os 707 têm o código.
 *
 * <p>O TEK guarda {@code RG} e {@code CPF} em colunas separadas e <b>não tem inscrição
 * estadual</b>; o tipo de pessoa sai do {@code PESSOA}, conferido contra o tamanho do
 * documento.
 */
public class TekClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;
    /** {@code cliente.obs} é varchar(100). */
    private static final int OBS_MAX = 100;
    private static final String MARCA = "MIGRADO DO SISTEMA TEK SISTEMAS";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, razao_social, nome, "
                + "nascimento_adi, endereco, numero, referencia, bairro, cep, telefone, "
                + "tel_comercial, obs, rg, ie, ie_indicador, cpf_cnpj, pai_adi, mae_adi, "
                + "limite_credito, email_adi, ativo, tipo, id_cidade, id_cidade2, id_estado, "
                + "id_estado2, id_clientecanal, id_pais, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,"
                + ID_PAIS + "," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT PRK, CODIGO, NOME, RAZAOSOCIAL, MATRICULA, CPF, RG, DATANASCIMENTO, "
              + "NOMEPAI, NOMEMAE, TELEFONE, CELULAR, ENDERECO, NUMERO, COMPLEMENTO, BAIRRO, "
              + "CEP, EMAIL, OBSERVACAO, BLOQUEIO, LIMITECREDITO, PESSOA, FRK_CIDADE "
              + "FROM CLIENTE ORDER BY NOME");

            while (rs.next()) {
                String chave = TekUtil.txt(rs, "PRK");
                String nome = TekUtil.upper(rs, "NOME");
                if (nome.isEmpty()) { ign++; continue; }
                // O balcao do TEK e' o PRK 1 ("CONSUMIDOR PADRAO"); o nome entra no desempate
                // porque uma base renomeada ainda assim nao deve trazer o balcao.
                if (String.valueOf(TekUtil.CLIENTE_BALCAO).equals(chave)
                        || TekUtil.ehBalcao(nome)) { ign++; continue; }

                String documento = TekUtil.txt(rs, "CPF").replaceAll("[^0-9]", "");
                boolean juridica = juridica(TekUtil.txt(rs, "PESSOA"), documento);
                String razao = TekUtil.upper(rs, "RAZAOSOCIAL");
                int[] cid = TekFornecedorStep.resolverCidade(cidades,
                        TekUtil.txt(rs, "FRK_CIDADE"), cidadeDefault, estadoDefault);

                try {
                    pst.setString(1, fit(TekUtil.txt(rs, "CODIGO"), 20));
                    pst.setString(2, fit(juridica ? (razao.isEmpty() ? nome : razao) : "", 80));
                    pst.setString(3, fit(nome, 80));
                    pst.setString(4, TekUtil.data(rs, "DATANASCIMENTO"));
                    pst.setString(5, fit(TekUtil.upper(rs, "ENDERECO"), 80));
                    pst.setString(6, fit(TekUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(7, fit(TekUtil.upper(rs, "COMPLEMENTO"), 80));
                    pst.setString(8, fit(TekUtil.upper(rs, "BAIRRO"), 45));
                    pst.setString(9, fit(TekUtil.txt(rs, "CEP"), 15));
                    pst.setString(10, limparTelefone(TekUtil.txt(rs, "CELULAR"), 14));
                    pst.setString(11, limparTelefone(TekUtil.txt(rs, "TELEFONE"), 25));
                    pst.setString(12, obs(rs));
                    pst.setString(13, fit(juridica ? "" : TekUtil.txt(rs, "RG"), 17));
                    pst.setString(14, "");
                    pst.setString(15, indicadorIe(null, "", "CLIENTE"));
                    pst.setString(16, fit(documento, 19));
                    pst.setString(17, fit(TekUtil.upper(rs, "NOMEPAI"), 80));
                    pst.setString(18, fit(TekUtil.upper(rs, "NOMEMAE"), 80));
                    pst.setDouble(19, TekUtil.num(rs, "LIMITECREDITO"));
                    pst.setString(20, fit(TekUtil.txt(rs, "EMAIL"), 100));
                    pst.setString(21, TekUtil.ativo(TekUtil.txt(rs, "BLOQUEIO")) ? "S" : "N");
                    pst.setString(22, juridica ? "J" : "F");
                    pst.setInt(23, cid[0]);
                    pst.setInt(24, cid[0]);
                    pst.setInt(25, cid[1]);
                    pst.setInt(26, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !chave.isEmpty()) {
                        mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TekClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(TekUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Pessoa jurídica: o que o {@code PESSOA} diz, com o tamanho do documento no desempate.
     *
     * <p>Na base de referência há 706 'F' e 1 'J', mas o campo é digitado à mão — um CNPJ de 14
     * dígitos vale mais que um 'F' deixado no padrão.
     */
    static boolean juridica(String pessoa, String documento) {
        if (documento != null && documento.length() > 11) return true;
        return "J".equalsIgnoreCase((pessoa == null ? "" : pessoa).trim());
    }

    /** A observação do cliente é curta: entra a marca e o que couber da origem. */
    private static String obs(ResultSet rs) {
        StringBuilder sb = new StringBuilder(MARCA);
        String matricula = TekUtil.txt(rs, "MATRICULA");
        if (!matricula.isEmpty()) sb.append(" | MATRICULA ").append(matricula);
        String livre = TekUtil.txt(rs, "OBSERVACAO").replaceAll("\\s+", " ").trim();
        if (!livre.isEmpty()) sb.append(" | ").append(livre);
        return fit(sb.toString(), OBS_MAX);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
