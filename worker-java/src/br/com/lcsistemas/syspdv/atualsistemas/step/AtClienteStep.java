package br.com.lcsistemas.syspdv.atualsistemas.step;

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
 * ATUAL SISTEMAS ({@code cadcli}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>76 cadastros na base de referência. A chave do mapa é o {@code cliente}, que é por onde o
 * contas a receber aponta ({@code clidoc.cliente}).
 *
 * <p>Telefone, comercial e fax vão para colunas próprias — regra fixa da casa —, cada um com o
 * DDD da coluna ao lado (ver {@link AtFornecedorStep#comDdd}). O endereço de entrega da origem
 * vai para o segundo endereço do LC.
 *
 * <p><b>A inscrição e o RG dividem a mesma coluna</b> ({@code identidade}): o que decide é o
 * documento — com CNPJ ela é inscrição estadual, com CPF é RG. É a regra do script do setor,
 * que também trata o {@code 00000000000000000000} como "sem identidade".
 */
public class AtClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;
    /** {@code cliente.obs} é varchar(100). */
    private static final int OBS_MAX = 100;
    private static final String MARCA = "MIGRADO DO SISTEMA ATUAL SISTEMAS";
    /** O "sem identidade" que o sistema grava. */
    private static final String IDENTIDADE_VAZIA = "00000000000000000000";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        AtCidades cidades = AtCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, razao_social, nome, "
                + "nascimento_adi, endereco, numero, bairro, referencia, cep, telefone, "
                + "tel_comercial, fax, obs, rg, ie, ie_indicador, cpf_cnpj, pai_adi, mae_adi, "
                + "conjuje, cpf_conj, limite_credito, email_adi, endereco2, numero2, bairro2, "
                + "referencia2, cep2, ativo, tipo, id_cidade, id_cidade2, id_estado, id_estado2, "
                + "id_clientecanal, id_pais, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,"
                + ID_PAIS + "," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT cliente, nome, fantasia, nascimento, endereco, numero, bairro, "
              + "referencia, cep, cidade, estado, ddd, fone, fax, ddd_celular, celular, "
              + "identidade, cpf, pai, mae, conjuge, ccpf, limite_credito, e_mail, texto, "
              + "status, endereco_entrega, numero_entrega, bairro_entrega, referencia_entrega, "
              + "cep_entrega, cidade_entrega, uf_entrega "
              + "FROM " + AtUtil.SCHEMA + ".cadcli ORDER BY nome");

            while (rs.next()) {
                String razao = AtUtil.upper(rs, "nome");
                if (razao.isEmpty()) { ign++; continue; }
                if (AtUtil.ehBalcao(razao)) { ign++; continue; }

                String fantasia = AtUtil.upper(rs, "fantasia");
                String codigo = AtUtil.txt(rs, "cliente");
                String documento = AtUtil.txt(rs, "cpf").replaceAll("[^0-9]", "");
                boolean juridica = documento.length() > 11;
                String identidade = AtUtil.txt(rs, "identidade");
                if (IDENTIDADE_VAZIA.equals(identidade)) identidade = "";
                String ie = juridica ? identidade : "";
                String rg = juridica ? "" : identidade;
                int[] cid = cidades.resolver(AtUtil.txt(rs, "cidade"), AtUtil.txt(rs, "estado"));
                int[] cid2 = cidades.resolver(AtUtil.txt(rs, "cidade_entrega"),
                                              AtUtil.txt(rs, "uf_entrega"));

                try {
                    pst.setString(1, fit(codigo, 20));
                    pst.setString(2, fit(juridica ? razao : "", 80));
                    pst.setString(3, fit(fantasia.isEmpty() ? razao : fantasia, 80));
                    pst.setString(4, AtUtil.data(rs, "nascimento"));
                    pst.setString(5, fit(AtUtil.upper(rs, "endereco"), 80));
                    pst.setString(6, fit(AtUtil.txt(rs, "numero"), 10));
                    pst.setString(7, fit(AtUtil.upper(rs, "bairro"), 45));
                    pst.setString(8, fit(AtUtil.upper(rs, "referencia"), 80));
                    pst.setString(9, fit(AtUtil.txt(rs, "cep"), 15));
                    pst.setString(10, limparTelefone(
                        AtFornecedorStep.comDdd(rs, "ddd_celular", "celular"), 14));
                    pst.setString(11, limparTelefone(
                        AtFornecedorStep.comDdd(rs, "ddd", "fone"), 25));
                    pst.setString(12, limparTelefone(AtFornecedorStep.comDdd(rs, "ddd", "fax"), 14));
                    pst.setString(13, obs(rs));
                    pst.setString(14, fit(rg, 17));
                    pst.setString(15, fit(ie, 20));
                    pst.setString(16, indicadorIe(null, ie, "CLIENTE"));
                    pst.setString(17, fit(documento, 19));
                    pst.setString(18, fit(AtUtil.upper(rs, "pai"), 80));
                    pst.setString(19, fit(AtUtil.upper(rs, "mae"), 80));
                    pst.setString(20, fit(AtUtil.upper(rs, "conjuge"), 80));
                    pst.setString(21, fit(AtUtil.txt(rs, "ccpf").replaceAll("[^0-9]", ""), 19));
                    pst.setDouble(22, AtUtil.num(rs, "limite_credito"));
                    pst.setString(23, fit(AtUtil.txt(rs, "e_mail"), 100));
                    pst.setString(24, fit(AtUtil.upper(rs, "endereco_entrega"), 80));
                    pst.setString(25, fit(AtUtil.txt(rs, "numero_entrega"), 10));
                    pst.setString(26, fit(AtUtil.upper(rs, "bairro_entrega"), 45));
                    pst.setString(27, fit(AtUtil.upper(rs, "referencia_entrega"), 80));
                    pst.setString(28, fit(AtUtil.txt(rs, "cep_entrega"), 15));
                    pst.setString(29, AtUtil.ativo(AtUtil.txt(rs, "status")) ? "S" : "N");
                    pst.setString(30, juridica ? "J" : "F");
                    pst.setInt(31, cid[0]);
                    pst.setInt(32, cid2[0]);
                    pst.setInt(33, cid[1]);
                    pst.setInt(34, cid2[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AtClienteStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(AtUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A observação do cliente é curta: entra a marca e o que couber do texto da origem. */
    private static String obs(ResultSet rs) {
        String livre = AtUtil.txt(rs, "texto").replaceAll("\\s+", " ").trim();
        if (livre.isEmpty()) return MARCA;
        return fit(MARCA + " | " + livre, OBS_MAX);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
