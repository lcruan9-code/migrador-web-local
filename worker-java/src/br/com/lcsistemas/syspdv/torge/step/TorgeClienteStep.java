package br.com.lcsistemas.syspdv.torge.step;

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
 * TORGE ({@code CLIENTE} do SQLite) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>Cadastro completo: CPF/CNPJ em todos os 25 do banco de referência, endereço, código IBGE
 * do município, telefone, celular e e-mail. O {@code TIPO} é 1 para jurídica e 2 para física.
 *
 * <p><b>Pula o balcão</b> (o cadastro "CONSUMIDOR", que vem com documento '0'), como manda o
 * padrão do LC.
 *
 * <p>Deixa dois mapas: {@code mapaClienteTorge} por <b>nome normalizado</b>, porque é só pelo
 * nome que o {@link TorgeReceberStep} consegue achar o dono do título — o relatório de contas
 * a receber não traz código nem documento.
 */
public class TorgeClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação (inclui o consumidor padrão). */
    private static final int CLIENTE_FIXOS = 2;
    /** No TORGE, {@code TIPO} 1 é pessoa jurídica. */
    private static final int TIPO_JURIDICA = 1;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT TIPO, CPFCNPJ, NOME, FANTASIA, IE, RG, IM, CONTATO, CEP, LOGRADOURO, "
                + "NUMERO, BAIRRO, COMPLEMENTO, NOMEUF, MUNICIPIO, NOMEMUNICIPIO, TELEFONE, "
                + "CELULAR, EMAIL, ATIVO FROM CLIENTE");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(cpf_cnpj, tipo, ie, ie_indicador, rg, im, "
                + "razao_social, nome, apelido_adi, endereco, numero, referencia, bairro, cep, "
                + "telefone, tel_comercial, email_adi, obs, ativo, id_cidade, id_cidade2, "
                + "id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = TorgeProdutoStep.txt(rs, "NOME").toUpperCase();
                String doc = extrairNumeros(TorgeProdutoStep.txt(rs, "CPFCNPJ"));
                if (nome.isEmpty() || ehBalcao(nome, doc)) { ign++; continue; }

                boolean pj = rs.getInt("TIPO") == TIPO_JURIDICA;
                String ie = pj ? TorgeProdutoStep.txt(rs, "IE") : "";
                int[] ce = cidade(cidades, rs.getInt("MUNICIPIO"), cidadeDef, estadoDef);

                try {
                    pst.setString(1,  fit(doc, 19));
                    pst.setString(2,  pj ? "J" : "F");
                    pst.setString(3,  fit(ie, 20));
                    pst.setString(4,  indicadorIe(null, ie, pj ? "J" : "F"));
                    pst.setString(5,  fit(TorgeProdutoStep.txt(rs, "RG"), 17));
                    pst.setString(6,  fit(TorgeProdutoStep.txt(rs, "IM"), 20));
                    pst.setString(7,  pj ? fit(nome, 80) : "");
                    pst.setString(8,  fit(nome, 80));
                    pst.setString(9,  fit(TorgeProdutoStep.txt(rs, "FANTASIA").toUpperCase(), 20));
                    pst.setString(10, fit(TorgeProdutoStep.txt(rs, "LOGRADOURO").toUpperCase(), 80));
                    pst.setString(11, fit(numeroOuSn(TorgeProdutoStep.txt(rs, "NUMERO")), 10));
                    pst.setString(12, fit(TorgeProdutoStep.txt(rs, "COMPLEMENTO"), 80));
                    pst.setString(13, fit(TorgeProdutoStep.txt(rs, "BAIRRO").toUpperCase(), 45));
                    pst.setString(14, fit(extrairNumeros(TorgeProdutoStep.txt(rs, "CEP")), 15));
                    pst.setString(15, limparTelefone(TorgeProdutoStep.txt(rs, "TELEFONE"), 14));
                    pst.setString(16, limparTelefone(TorgeProdutoStep.txt(rs, "CELULAR"), 25));
                    pst.setString(17, fit(TorgeProdutoStep.txt(rs, "EMAIL"), 100));
                    pst.setString(18, observacao(rs));
                    pst.setString(19, rs.getInt("ATIVO") == 1 ? "1" : "0");
                    pst.setInt(20, ce[0]);
                    pst.setInt(21, ce[0]);
                    pst.setInt(22, ce[1]);
                    pst.setInt(23, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) porNome.put(TorgeUtil.chaveNome(nome), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TorgeClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(TorgeUtil.MAPA_CLIENTE, porNome);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O balcão, que o LC já tem como padrão: o TORGE grava o documento como '0'. */
    static boolean ehBalcao(String nome, String documento) {
        String n = nome == null ? "" : nome.toUpperCase();
        if (n.contains("CONSUMIDOR")) return true;
        String d = documento == null ? "" : documento.replaceAll("0", "");
        return d.isEmpty() && n.isEmpty();
    }

    /** O {@code MUNICIPIO} do TORGE já é o código IBGE. */
    private static int[] cidade(Map<Integer, int[]> mapa, int ibge, int cidadeDef, int estadoDef) {
        if (ibge > 0) {
            int[] ce = mapa.get(Integer.valueOf(ibge));
            if (ce != null && ce.length == 2 && ce[0] > 0) return ce;
        }
        return new int[]{ cidadeDef, estadoDef };
    }

    private static String numeroOuSn(String numero) {
        return numero == null || numero.trim().isEmpty() ? "S/N" : numero.trim();
    }

    private String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String contato = TorgeProdutoStep.txt(rs, "CONTATO");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato).append("\n");
        return sb.append("MIGRACAO TORGE").toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
