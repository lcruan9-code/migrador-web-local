package br.com.lcsistemas.syspdv.rcafarma.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * RCA FARMA {@code dbo.PessoaCliente} + {@code dbo.Pessoa} + {@code dbo.PessoaEndereco}
 * -> {@code lc_sistemas.cliente} (162 clientes).
 *
 * <p><b>Regra contraintuitiva, e e' a que o financeiro depende:</b> o cliente tem DOIS ids
 * na origem. {@code Pessoa.idPessoa} e' a pessoa; {@code PessoaCliente.idCliente} e' o
 * papel de cliente dela, e os dois valores sao <b>sempre diferentes</b> nas 162 linhas.
 * MEDIDO: {@code VendasCrediario.idCliente} aponta para {@code idCliente}, nao para
 * {@code idPessoa} — os 20.762 titulos acham cliente por esse campo e nenhum por
 * {@code idPessoa}. Por isso o mapa publicado e' chaveado por {@code idCliente}.
 *
 * <p>Endereco: {@code Principal = 1} cobre as 174 pessoas (2 tem dois enderecos, cada uma
 * com um principal). Cidade e estado saem do {@code CodigoMunicipio}, que e' o IBGE e esta'
 * preenchido com 7 digitos nas 176 linhas.
 *
 * <p>CPF/CNPJ: MEDIDO — 144 das 174 pessoas tem apenas a mascara {@code ".   .   -"}, sem
 * numero. {@link StepBase#extrairNumeros} deixa isso vazio, que e' o certo: campo em branco
 * e' melhor que uma pontuacao sem documento.
 */
public class RcaFarmaClienteStep extends StepBase {

    static final String CHAVE_MAPA = "mapaClienteRcaFarma";

    /** Balcao: o LC ja' tem o seu, migrar o da origem duplicaria. */
    private static final String CONSUMIDOR_FINAL = "CONSUMIDOR FINAL";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 1", "reset AI cliente");

        Map<Integer, int[]>  mapaCidade = carregarMapaCidade(my, getNome());
        Map<String, String[]> enderecos = carregarEnderecos(or, ctx);
        Map<String, Integer>  mapa      = new HashMap<String, Integer>();

        int ins = 0, err = 0, semCidade = 0, balcao = 0, inativos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT c.idCliente, c.idPessoa, c.LimiteCompra, "
                + "c.DataNascimento, c.Observacao, p.RazaoSocial, p.NomeFantasia, "
                + "p.CNPJ_CPF, p.InscricaoEstadual, p.Email, p.Telefone, p.Inativo "
                + "FROM " + RcaUtil.SCHEMA + ".PessoaCliente c INNER JOIN " + RcaUtil.SCHEMA
                + ".Pessoa p ON p.idPessoa = c.idPessoa ORDER BY c.idCliente");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(cpf_cnpj, ie_indicador, ie, nome, "
                + "razao_social, endereco, numero, cep, bairro, telefone, limite_credito, "
                + "obs, ativo, tipo, id_pais, id_estado, id_cidade, id_estado2, id_cidade2, "
                + "id_empresa, id_clientecanal, email_adi, nascimento_adi) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_PAIS + ",?,?,?,?,"
                + ID_EMPRESA + ", 1, ?, ?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String idCliente = RcaUtil.txt(rs.getString("idCliente"));
                String nome      = RcaUtil.txt(rs.getString("RazaoSocial"));
                if (nome.isEmpty()) nome = RcaUtil.txt(rs.getString("NomeFantasia"));
                if (idCliente.isEmpty() || nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                if (CONSUMIDOR_FINAL.equalsIgnoreCase(nome)) { balcao++; contarIgnorados(ctx, 1); continue; }

                boolean inativo = rs.getBoolean("Inativo");
                if (inativo) inativos++;

                String doc  = extrairNumeros(RcaUtil.txt(rs.getString("CNPJ_CPF")));
                String tipo = doc.length() == 14 ? "J" : "F";
                String ie   = RcaUtil.txt(rs.getString("InscricaoEstadual"));

                String[] end = enderecos.get(RcaUtil.txt(rs.getString("idPessoa")));
                int idCidade = 0, idEstado = 0;
                if (end != null) {
                    Integer ibge = toIntOrNull(end[3]);
                    int[] res = ibge != null ? mapaCidade.get(ibge) : null;
                    if (res != null) { idCidade = res[0]; idEstado = res[1]; }
                    else semCidade++;
                } else {
                    semCidade++;
                }

                Date nasc = rs.getDate("DataNascimento");

                try {
                    pst.setString(1, fit(doc, 19));
                    pst.setString(2, indicadorIe(null, ie, tipo));
                    pst.setString(3, fit(ie, 20));
                    pst.setString(4, fit(nome, 80));
                    pst.setString(5, fit(nome, 80));
                    pst.setString(6, fit(end != null ? end[0] : "", 80));
                    pst.setString(7, fit(end != null ? end[1] : "", 10));
                    pst.setString(8, fit(end != null ? extrairNumeros(end[5]) : "", 15));
                    pst.setString(9, fit(end != null ? end[2] : "", 45));
                    pst.setString(10, limparTelefone(rs.getString("Telefone"), 14));
                    pst.setDouble(11, rs.getDouble("LimiteCompra"));
                    pst.setString(12, fit(RcaUtil.txt(rs.getString("Observacao")), 100));
                    pst.setString(13, inativo ? "0" : "1");
                    pst.setString(14, tipo);
                    pst.setInt(15, idEstado);
                    pst.setInt(16, idCidade);
                    pst.setInt(17, idEstado);
                    pst.setInt(18, idCidade);
                    pst.setString(19, fit(RcaUtil.txt(rs.getString("Email")), 100));
                    if (nasc != null) pst.setDate(20, nasc); else pst.setNull(20, java.sql.Types.DATE);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(idCliente, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cliente " + idCliente + " (" + nome + ") -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.PessoaCliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[RcaFarmaClienteStep] " + ins + " clientes, " + inativos + " inativos, "
            + semCidade + " sem cidade resolvida, " + balcao + " consumidor final ignorado(s).");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** {@code idPessoa -> [logradouro, numero, bairro, ibge, uf, cep]} do endereco principal. */
    private Map<String, String[]> carregarEnderecos(Connection or, MigracaoContext ctx) {
        Map<String, String[]> mapa = new HashMap<String, String[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idPessoa, Logradouro, Numero, Bairro, "
                + "CodigoMunicipio, UF, CEP FROM " + RcaUtil.SCHEMA
                + ".PessoaEndereco WHERE Principal = 1 ORDER BY idEndereco");
            while (rs.next()) {
                String id = RcaUtil.txt(rs.getString(1));
                if (id.isEmpty() || mapa.containsKey(id)) continue;
                mapa.put(id, new String[] {
                    RcaUtil.txt(rs.getString(2)), RcaUtil.txt(rs.getString(3)),
                    RcaUtil.txt(rs.getString(4)), RcaUtil.txt(rs.getString(5)),
                    RcaUtil.txt(rs.getString(6)), RcaUtil.txt(rs.getString(7)) });
            }
        } catch (SQLException e) {
            guardarAmostraErro(ctx, "lendo PessoaEndereco: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente", "rollback RcaFarmaClienteStep");
    }
}
