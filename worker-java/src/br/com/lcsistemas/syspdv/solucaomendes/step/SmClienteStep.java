package br.com.lcsistemas.syspdv.solucaomendes.step;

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
 * SOLUÇÃO MENDES ({@code CLIENTES} com {@code CLI_TIPO = '1'}) &rarr;
 * {@code lc_sistemas.cliente}.
 *
 * <p>Mesma tabela do fornecedor, outro {@code CLI_TIPO} (ver {@link SmFornecedorStep}). Na base
 * de referência são 7 cadastros, e um deles é o <b>BALCÃO</b> de código 0 — esse não entra, o
 * LC já tem o consumidor padrão. É farmácia de balcão: das 1.038 vendas, só 13 têm cliente
 * identificado.
 *
 * <p>Telefone, celular e fax vão para colunas próprias — regra fixa da casa —, e o complemento
 * vai na {@code referencia}, que é onde o LC o mostra. A {@code obs} do cliente é
 * {@code varchar(100)}: cabe a marca da migração e o contato.
 *
 * <p>Deixa {@code ctx[mapaClienteSm]} ({@code CLI_CODIGO} &rarr; {@code cliente.id}) para o
 * contas a receber ligar.
 */
public class SmClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;
    /** {@code cliente.obs} é varchar(100). */
    private static final int OBS_MAX = 100;
    private static final String MARCA = "MIGRADO DO SISTEMA SOLUCAO MENDES";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        SmCidades cidades = SmCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, "
                + "numero, referencia, bairro, cep, telefone, tel_comercial, fax, email_adi, obs, "
                + "cpf_cnpj, ie, ie_indicador, rg, nascimento_adi, limite_credito, ativo, tipo, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_clientecanal, id_pais, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0," + ID_PAIS + ","
                + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CLI_CODIGO, CLI_NOME, APELIDO, CONTATO, ENDERECO, NUMERO, COMPLEMENTO, "
              + "BAIRRO, CEP, CIDADE, UF, MUNI_CODIGO, CNPJ, CPF, INSCRICAO_ESTADUAL, "
              + "TIPO_PESSOA, TELEFONE_1, TELEFONE_2, CELULAR_1, FAX_1, CLI_EMAIL, "
              + "CLI_BLOQUEADO, CLI_CREDITO, NASCIMENTO, DOCUMENTO "
              + "FROM CLIENTES WHERE CLI_TIPO = '" + SmUtil.TIPO_CLIENTE + "' ORDER BY CLI_NOME");

            while (rs.next()) {
                String razao = SmUtil.upper(rs, "CLI_NOME");
                if (razao.isEmpty()) { ign++; continue; }
                if (SmUtil.ehBalcao(razao)) { ign++; continue; }

                String fantasia = SmUtil.upper(rs, "APELIDO");
                String nome = fantasia.isEmpty() ? razao : fantasia;
                String codigo = SmUtil.txt(rs, "CLI_CODIGO");
                String documento = SmFornecedorStep.documento(rs);
                boolean juridica = SmFornecedorStep.juridica(rs, documento);
                String inscricao = SmUtil.txt(rs, "INSCRICAO_ESTADUAL");
                String ie = juridica ? inscricao : "";
                String rg = juridica ? "" : SmUtil.txt(rs, "DOCUMENTO");
                int[] cid = cidades.resolver(SmUtil.inteiro(rs, "MUNI_CODIGO"),
                                             SmUtil.txt(rs, "CIDADE"), SmUtil.txt(rs, "UF"));

                try {
                    pst.setString(1, fit(codigo, 20));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(juridica ? razao : "", 80));
                    pst.setString(4, fit(SmUtil.upper(rs, "ENDERECO"), 80));
                    pst.setString(5, fit(SmUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(6, fit(SmUtil.upper(rs, "COMPLEMENTO"), 80));
                    pst.setString(7, fit(SmUtil.upper(rs, "BAIRRO"), 45));
                    pst.setString(8, fit(SmUtil.txt(rs, "CEP"), 15));
                    pst.setString(9, limparTelefone(SmUtil.txt(rs, "TELEFONE_1"), 14));
                    pst.setString(10, limparTelefone(SmUtil.txt(rs, "TELEFONE_2"), 25));
                    pst.setString(11, limparTelefone(SmUtil.txt(rs, "FAX_1"), 14));
                    pst.setString(12, fit(SmUtil.txt(rs, "CLI_EMAIL"), 100));
                    pst.setString(13, obs(rs));
                    pst.setString(14, fit(documento, 19));
                    pst.setString(15, fit(ie, 20));
                    pst.setString(16, indicadorIe(null, ie, "CLIENTE"));
                    pst.setString(17, fit(rg, 17));
                    pst.setString(18, SmUtil.data(rs, "NASCIMENTO"));
                    pst.setDouble(19, SmUtil.num(rs, "CLI_CREDITO"));
                    pst.setString(20, SmUtil.ativo(SmUtil.txt(rs, "CLI_BLOQUEADO")) ? "S" : "N");
                    pst.setString(21, juridica ? "J" : "F");
                    pst.setInt(22, cid[0]);
                    pst.setInt(23, cid[0]);
                    pst.setInt(24, cid[1]);
                    pst.setInt(25, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) {
                        mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmClienteStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(SmUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A {@code obs} do cliente é curta: entra a marca e, se couber, o contato. */
    private static String obs(ResultSet rs) {
        String contato = SmUtil.txt(rs, "CONTATO").replaceAll("\\s+", " ").trim();
        if (contato.isEmpty()) return MARCA;
        String junto = MARCA + " | CONTATO: " + contato;
        return fit(junto, OBS_MAX);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
