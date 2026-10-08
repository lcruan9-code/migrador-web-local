package br.com.lcsistemas.syspdv.gestaoloja.step;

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
 * GESTÃO LOJA / GC ({@code cliente}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>O {@code numero_cartao} guarda o {@code id_cli} da origem — é por ele que o
 * {@link GcReceberStep} acha o dono do título.
 *
 * <p><b>Cidade pelo IBGE.</b> O script do setor casa a cidade pelo NOME mais a UF; a origem
 * tem o {@code ibge_cli} preenchido em 307 dos 308 clientes, e código não tem grafia
 * divergente nem acento. Quem não tiver IBGE cai na cidade escolhida na tela.
 *
 * <p><b>Telefones nos campos próprios.</b> O script monta a observação com
 * {@code concat('TELEFONE: ', '\nCELULAR: ', '\nFAX: ')} — só os rótulos, sem os valores: o
 * telefone do cliente não chegava ao LC de jeito nenhum. Aqui {@code tel1_cli} vai para
 * {@code telefone} e {@code tel2_cli} para {@code tel_comercial}.
 */
public class GcClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação (inclui o consumidor padrão). */
    private static final int CLIENTE_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaClienteGc";
    /** Tamanho do CNPJ só com dígitos — abaixo disso é CPF. */
    private static final int DIGITOS_CNPJ = 14;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_cli, nom_cli, apel_cli, cnpj_cpf_cli, ins_est_cli, rg_cli, nasc_cli, "
                + "cep_cli, logd_cli, num_cli, compl_cli, bair_cli, ibge_cli, email_cli, "
                + "tel1_cli, tel2_cli, obs_cli, limite_cli, sit_cli "
                + "FROM " + GcUtil.SCHEMA + ".cliente");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, apelido_adi, "
                + "tipo, cpf_cnpj, ie, ie_indicador, rg, endereco, numero, referencia, bairro, "
                + "cep, telefone, tel_comercial, email_adi, nascimento_adi, limite_credito, obs, "
                + "ativo, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idOrigem = rs.getInt("id_cli");
                String nome = GcUtil.txt(rs.getString("nom_cli"));
                if (nome.isEmpty()) { ign++; continue; }

                String doc = extrairNumeros(rs.getString("cnpj_cpf_cli"));
                boolean juridica = doc.length() == DIGITOS_CNPJ;
                String ie = GcUtil.txt(rs.getString("ins_est_cli"));

                int[] ce = mapaCidade.get(Integer.valueOf(
                    GcUtil.inteiro(rs.getString("ibge_cli"))));
                int idCidade = ce != null ? ce[0] : cidadeDef;
                int idEstado = ce != null ? ce[1] : estadoDef;

                try {
                    pst.setString(1,  fit(String.valueOf(idOrigem), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(nome, 80));
                    pst.setString(4,  fit(GcUtil.txt(rs.getString("apel_cli")), 20));
                    pst.setString(5,  juridica ? "J" : "F");
                    pst.setString(6,  fit(doc, 19));
                    pst.setString(7,  fit(ie, 20));
                    pst.setString(8,  indicadorIe(null, ie, juridica ? "J" : "F"));
                    pst.setString(9,  fit(GcUtil.txt(rs.getString("rg_cli")), 17));
                    pst.setString(10, fit(GcUtil.txt(rs.getString("logd_cli")), 80));
                    pst.setString(11, fit(GcUtil.txt(rs.getString("num_cli")), 10));
                    pst.setString(12, fit(GcUtil.txt(rs.getString("compl_cli")), 80));
                    pst.setString(13, fit(GcUtil.txt(rs.getString("bair_cli")), 45));
                    pst.setString(14, fit(extrairNumeros(rs.getString("cep_cli")), 15));
                    pst.setString(15, limparTelefone(rs.getString("tel1_cli"), 14));
                    pst.setString(16, limparTelefone(rs.getString("tel2_cli"), 25));
                    pst.setString(17, fit(GcUtil.txt(rs.getString("email_cli")), 100));
                    pst.setString(18, GcUtil.data(rs, "nasc_cli"));
                    pst.setDouble(19, numBR(rs, "limite_cli"));
                    pst.setString(20, fit(GcUtil.txt(rs.getString("obs_cli")), 100));
                    pst.setString(21, rs.getInt("sit_cli") == GcUtil.SITUACAO_ATIVO ? "1" : "0");
                    pst.setInt(22, idCidade);
                    pst.setInt(23, idCidade);
                    pst.setInt(24, idEstado);
                    pst.setInt(25, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(idOrigem), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GcClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
