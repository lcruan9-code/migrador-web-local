package br.com.lcsistemas.syspdv.hos.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * HOS ({@code CLIENTES}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>1.677 clientes na base de referência (10/11/2026), todos ATIVO e nenhum com nome vazio.
 * 1.224 têm CPF; 1.661 são da BA.
 *
 * <p><b>Três cadastros de balcão ficam de fora</b> — BALCAO (824), CONSUMIDOR (1033) e
 * VENDA A PRAZO (458) —, porque o LC já traz o seu (contrato §5). Decisão do Ruan em
 * 10/11/2026 quanto ao terceiro, que é nome de operação e não de pessoa. Nenhum dos três tem
 * crediário, então nenhum título fica órfão por causa disso.
 *
 * <p><b>Telefone em campo próprio</b> (contrato §5): {@code TELEFONE} (com o DDD, que mora em
 * coluna separada) vai para {@code telefone} e {@code CELULAR} para {@code tel_comercial}. O
 * script do setor só os aceita quando têm exatamente 14 caracteres, o que descarta a maior
 * parte — os formatos da base variam ({@code (75)9981-4219} tem 13). Aqui quem limpa é o
 * {@code limparTelefone}, e o marcador {@code (00)00000-0000} vira vazio.
 *
 * <p><b>{@code DATA_NASC} com 01/01/1900 não é data de nascimento</b>, é o preenchimento
 * automático da origem. Vai como nulo, para não poluir aniversariante no LC.
 */
public class HosClienteStep extends StepBase {

    static final String CHAVE_MAPA = "mapaClienteHos";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3",
            "reset AI cliente");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0, balcao = 0, semCidade = 0, semNascimento = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, CPF, RG, ENDERECO, NUM_END, BAIRRO, CEP, CIDADE, UF, "
                + "DDD, TELEFONE, CELULAR, EMAIL, DATA_NASC, CONJUGE, ADMISSAO, LIMITE, "
                + "STATUS "
                + "FROM CLIENTES "
                + "WHERE NOME IS NOT NULL AND TRIM(NOME) <> '' "
                + "ORDER BY CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, "
                + "endereco, numero, bairro, cep, telefone, tel_comercial, obs, rg, "
                + "cpf_cnpj, nascimento_adi, conjuje, data_cadastro, limite_credito, "
                + "email_adi, ativo, id_cidade, id_cidade2, id_estado, id_estado2, "
                + "id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = HosUtil.numeroInteiro(rs, "CODIGO");
                String nome   = HosUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) continue;

                if (HosUtil.ehBalcao(nome)) {
                    balcao++;
                    continue;
                }

                String cpf = HosUtil.txt(rs.getString("CPF"));
                String ddd = HosUtil.somenteDigitos(rs.getString("DDD"));
                String tel = HosUtil.telefoneOuVazio(rs.getString("TELEFONE"));
                String cel = HosUtil.telefoneOuVazio(rs.getString("CELULAR"));
                // O DDD mora em coluna própria; o telefone da base às vezes já o traz.
                String telCompleto = (!tel.isEmpty() && !ddd.isEmpty()
                        && HosUtil.somenteDigitos(tel).length() <= 9) ? ddd + tel : tel;

                java.sql.Date nascimento = nascimentoReal(rs);
                if (nascimento == null) semNascimento++;

                int[] cid = HosUtil.resolverCidade(rs.getString("CIDADE"), rs.getString("UF"),
                                                   cidadeDef, estadoDef);
                if (cid[0] == cidadeDef) semCidade++;

                try {
                    pst.setString(1,  fit(codigo, 20));
                    pst.setString(2,  fit(nome, 80));
                    // CPF com máscara tem 14; CNPJ tem 18. Só quem é empresa tem razão social.
                    pst.setString(3,  fit(cpf.length() == 18 ? nome : "", 80));
                    pst.setString(4,  fit(HosUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(5,  fit(HosUtil.txt(rs.getString("NUM_END")), 10));
                    pst.setString(6,  fit(HosUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(7,  fit(HosUtil.txt(rs.getString("CEP")), 15));
                    pst.setString(8,  limparTelefone(telCompleto, 14));
                    pst.setString(9,  limparTelefone(cel, 25));
                    pst.setString(10, fit("FONE: " + telCompleto + " CEL: " + cel, 100));
                    pst.setString(11, fit(HosUtil.txt(rs.getString("RG")), 17));
                    pst.setString(12, fit(cpf, 19));
                    pst.setDate(13,   nascimento);
                    pst.setString(14, fit(HosUtil.txt(rs.getString("CONJUGE")), 100));
                    pst.setDate(15,   rs.getDate("ADMISSAO"));
                    pst.setDouble(16, HosUtil.num(rs, "LIMITE"));
                    pst.setString(17, fit(HosUtil.txt(rs.getString("EMAIL")), 100));
                    pst.setString(18,
                        "ATIVO".equalsIgnoreCase(HosUtil.txt(rs.getString("STATUS"))) ? "1" : "0");
                    pst.setInt(19, cid[0]);
                    pst.setInt(20, cid[0]);
                    pst.setInt(21, cid[1]);
                    pst.setInt(22, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) {
                        mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HosClienteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + codigo + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { /* segue */ }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HosClienteStep] " + ins + " cliente(s); " + balcao
            + " cadastro(s) de balcao fora (o LC ja tem o dele); " + semCidade
            + " na cidade padrao do portal; " + semNascimento + " sem data de nascimento.");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, balcao);
        contarErros(ctx, err);
    }

    /** 01/01/1900 é o preenchimento automático da origem, não uma data de nascimento. */
    private static java.sql.Date nascimentoReal(ResultSet rs) throws SQLException {
        java.sql.Date d = rs.getDate("DATA_NASC");
        if (d == null) return null;
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(d.getTime());
        return cal.get(java.util.Calendar.YEAR) <= 1900 ? null : d;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback cliente");
    }
}
