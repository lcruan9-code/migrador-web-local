package br.com.lcsistemas.syspdv.datacaixa.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * DATACAIXA ({@code EMPRESAS} com {@code CLIENTE = 'S'}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: o {@code numero_cartao} guarda o {@code ID_EMPRESA} da origem — é por ele que o
 * {@link DcReceberStep} acha o dono do saldo. A inscrição estadual e o RG saem da mesma coluna
 * ({@code IE_RG}): IE quando o documento é CNPJ, RG quando é CPF.
 *
 * <p>Deixa {@code ctx["mapaClienteDc"]} (ID_EMPRESA &rarr; cliente.id).
 */
public class DcClienteStep extends DcEmpresaStep {

    /** Clientes que o LC já traz na instalação (inclui o consumidor padrão). */
    private static final int CLIENTE_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaClienteDc";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = cidades(my);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = novoMapa();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = abrir(st, "CLIENTE");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, tipo, "
                + "cpf_cnpj, ie, ie_indicador, rg, im, endereco, numero, referencia, bairro, "
                + "cep, telefone, tel_comercial, email_adi, estcivil_adi, conjuje, "
                + "data_cadastro, nascimento_adi, limite_credito, obs, ativo, id_cidade, "
                + "id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idOrigem = rs.getInt("ID_EMPRESA");
                String nome = DcUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }

                boolean pj = juridica(rs);
                String insc = DcUtil.txt(rs.getString("IE_RG"));
                String ie = pj ? insc : "";
                String rg = pj ? "" : insc;
                int[] ce = cidadeEstado(rs, mapaCidade, cidadeDef, estadoDef);
                String site = DcUtil.txt(rs.getString("SITE"));
                if (site.isEmpty()) site = DcUtil.txt(rs.getString("EMAIL"));

                try {
                    pst.setString(1,  fit(String.valueOf(idOrigem), 20));
                    pst.setString(2,  fit(DcUtil.nomeUsual(rs.getString("NOME_FANTASIA"), nome), 80));
                    pst.setString(3,  pj ? fit(nome, 80) : null);
                    pst.setString(4,  pj ? "J" : "F");
                    pst.setString(5,  fit(extrairNumeros(rs.getString("CNPJ_CPF")), 19));
                    pst.setString(6,  fit(ie, 20));
                    pst.setString(7,  indicadorIe(null, ie, pj ? "J" : "F"));
                    pst.setString(8,  fit(rg, 17));
                    pst.setString(9,  fit(DcUtil.txt(rs.getString("IM")), 20));
                    pst.setString(10, fit(DcUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(11, fit(DcUtil.txt(rs.getString("ENDERECO_NUMERO")), 10));
                    pst.setString(12, fit(DcUtil.txt(rs.getString("ENDERECO_COMPLEMENTO")), 80));
                    pst.setString(13, fit(DcUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(14, fit(extrairNumeros(rs.getString("CEP")), 15));
                    pst.setString(15, limparTelefone(rs.getString("TELEFONE"), 14));
                    pst.setString(16, limparTelefone(rs.getString("CELULAR"), 25));
                    pst.setString(17, fit(site, 100));
                    pst.setString(18, fit(DcUtil.txt(rs.getString("ESTADO_CIVIL")), 15));
                    pst.setString(19, fit(DcUtil.txt(rs.getString("CONJUGE")), 100));
                    pst.setString(20, DcUtil.data(rs, "DATA_CADASTRO"));
                    pst.setString(21, DcUtil.data(rs, "DATA_NASCIMENTO"));
                    pst.setDouble(22, numBR(rs, "LIMITE_CREDITO"));
                    pst.setString(23, fit(observacao(rs), 100));
                    pst.setString(24, DcUtil.ativo(rs.getString("ATIVO")));
                    pst.setInt(25, ce[0]);
                    pst.setInt(26, ce[0]);
                    pst.setInt(27, ce[1]);
                    pst.setInt(28, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(idOrigem), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[DcClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo EMPRESAS (cliente): "
                + e.getMessage(), e);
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
