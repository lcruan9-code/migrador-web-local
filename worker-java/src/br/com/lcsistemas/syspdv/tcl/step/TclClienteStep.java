package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * TCL ERP ({@code tclerp.cliente} + {@code pessoa} + endereço/documento) →
 * {@code lc_sistemas.cliente}.
 *
 * <p><b>A chave é o {@code cliente.ID}</b>, igual ao fornecedor: medido na base real,
 * {@code fin_lancamento_receber.ID_CLIENTE} aponta para {@code cliente.ID}, e só o cliente 1
 * tem {@code ID = ID_PESSOA}. Ler como {@code pessoa.ID} casaria por número e erraria de
 * pessoa.
 *
 * <p><b>CONSUMIDOR FINAL não é migrado</b> — é o balcão, e o LC já tem o seu. Na base medida
 * em 18/11/2026 são 13 clientes, então vão <b>12</b>. Some junto o que ele devia: dos 13
 * títulos a receber em aberto, <b>12 são do CONSUMIDOR FINAL</b>.
 *
 * <p>O filtro é {@code CLIENTE = 'S'}: a coluna vem <b>vazia</b> (não 'N') em 41 das 60
 * pessoas, então {@code &lt;&gt; 'N'} traria o cadastro inteiro.
 */
public class TclClienteStep extends StepBase {

    /** O balcão do TCL. Ver {@code feedback_consumidor_final}. */
    static boolean ehConsumidorFinal(String nome) {
        if (nome == null) return false;
        String n = nome.trim().toUpperCase();
        return n.equals("CONSUMIDOR FINAL") || n.equals("CONSUMIDOR") || n.startsWith("CONSUMIDOR FINAL");
    }

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        int cidadePadrao = ctx.getConfig().getCidadeDefaultId();
        int estadoPadrao = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT c.ID AS cod, p.NOME, p.TIPO, p.EMAIL, p.SITE, "
                + "       j.CNPJ, j.INSCRICAO_ESTADUAL, fi.CPF, fi.RG, fi.DATA_NASCIMENTO, "
                + "       e.LOGRADOURO, e.NUMERO, e.COMPLEMENTO, e.BAIRRO, e.CEP, e.FONE, "
                + "       e.MUNICIPIO_IBGE "
                + "FROM tclerp.cliente c "
                + "INNER JOIN tclerp.pessoa p ON p.ID = c.ID_PESSOA "
                + "LEFT JOIN tclerp.pessoa_juridica j ON j.ID_PESSOA = p.ID "
                + "LEFT JOIN tclerp.pessoa_fisica  fi ON fi.ID_PESSOA = p.ID "
                + "LEFT JOIN tclerp.pessoa_endereco e ON e.ID = ("
                + "    SELECT ee.ID FROM tclerp.pessoa_endereco ee WHERE ee.ID_PESSOA = p.ID "
                + "    ORDER BY ee.PRINCIPAL DESC, ee.ID LIMIT 1) "
                + "WHERE p.CLIENTE = 'S' ORDER BY c.ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, data_cadastro, nome, razao_social, "
                + "tipo, email_adi, id_cidade, id_cidade2, id_estado, id_estado2, endereco, numero, "
                + "referencia, bairro, cep, telefone, obs, cpf_cnpj, rg, ie, ie_indicador, "
                + "nascimento_adi, id_pais, id_clientecanal, id_empresa, ativo) "
                + "VALUES (?,CURRENT_DATE,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1,'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    cod  = rs.getInt("cod");
                String nome = fit(octets(rs, "NOME"), 80).trim();
                if (nome.isEmpty()) { ign++; continue; }
                if (ehConsumidorFinal(nome)) { ign++; continue; }

                boolean pj  = "J".equalsIgnoreCase(s(rs.getString("TIPO")));
                String cnpj = s(rs.getString("CNPJ"));
                String cpf  = s(rs.getString("CPF"));
                String doc  = !cnpj.isEmpty() ? cnpj : cpf;
                String ie   = s(rs.getString("INSCRICAO_ESTADUAL"));
                String rg   = s(rs.getString("RG"));
                String email = s(rs.getString("EMAIL"));
                if (email.isEmpty()) email = s(rs.getString("SITE"));

                int ibge = rs.getInt("MUNICIPIO_IBGE");
                int[] cid = cidades.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadePadrao;
                int idEstado = cid != null ? cid[1] : estadoPadrao;

                Date nasc = safeGetDate(rs, "DATA_NASCIMENTO");

                try {
                    pst.setString(1, fit(String.valueOf(cod), 20));
                    pst.setString(2, nome);
                    pst.setString(3, pj ? nome : "");
                    pst.setString(4, pj ? "J" : "F");
                    pst.setString(5, fit(email, 100));
                    pst.setInt(6, idCidade);
                    pst.setInt(7, idCidade);
                    pst.setInt(8, idEstado);
                    pst.setInt(9, idEstado);
                    pst.setString(10, fit(octets(rs, "LOGRADOURO"), 80));
                    pst.setString(11, fit(s(rs.getString("NUMERO")), 10));
                    pst.setString(12, fit(octets(rs, "COMPLEMENTO"), 80));
                    pst.setString(13, fit(octets(rs, "BAIRRO"), 45));
                    pst.setString(14, fit(extrairNumeros(s(rs.getString("CEP"))), 15));
                    pst.setString(15, limparTelefone(s(rs.getString("FONE")), 14));
                    pst.setString(16, fit("MIGRACAO TCL · codigo de origem " + cod, 100));
                    pst.setString(17, fit(extrairNumeros(doc), 19));
                    pst.setString(18, fit(rg, 17));
                    pst.setString(19, fit(ie, 20));
                    pst.setString(20, indicadorIe(null, ie, pj ? "J" : "F"));
                    if (nasc != null) pst.setDate(21, nasc); else pst.setNull(21, Types.DATE);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TclClienteStep] cliente=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + cod + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente/pessoa: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteTcl", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback TclClienteStep");
    }
}
