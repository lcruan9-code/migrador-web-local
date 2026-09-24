package br.com.lcsistemas.syspdv.navi.step;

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
 * NAVI ({@code cliente}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: {@code razao_social} só para pessoa jurídica, {@code cpf_cnpj} pega o CNPJ quando
 * existe e o CPF quando não, {@code rg} só para física e {@code ie} só para jurídica (a origem
 * guarda os dois no campo {@code rg}). {@code ativo = 0} para quem tem
 * {@code data_hora_deletado}.
 *
 * <p><b>Endereço.</b> O cadastro de cliente do NAVI não tem endereço — o que existe é a tabela
 * {@code cliente_endereco} (vazia na base de referência) e a cópia do endereço dentro da venda.
 * Por isso cidade e estado saem do padrão informado na tela.
 *
 * <p><b>Telefone.</b> O script joga o fone só na observação; aqui ele vai também para o campo
 * próprio, como manda a regra da casa. O DDD que o script completava
 * ({@code formatar_telefone(fone,93)}) não é inventado aqui: entra o que a origem tem.
 *
 * <p>Deixa {@code ctx["mapaClienteNavi"]} ({@code id_cliente → cliente.id}) para o receber.
 */
public class NaviClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaClienteNavi";

    /** O balcão não migra: o LC já tem o dele. */
    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = NaviUtil.hoje();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery(
                "SELECT id_cliente, data_hora_criado, data_hora_deletado, nome, email, cnpj, cpf, "
                + "rg, fone, inscricao_estadual FROM cliente");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(telefone, ativo, data_cadastro, nome, "
                + "razao_social, email_adi, cpf_cnpj, rg, ie, obs, id_cidade, id_cidade2, "
                + "id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = NaviUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }          // SCRIPT: length(trim(nome))>=1
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String id    = NaviUtil.txt(rs.getString("id_cliente"));
                String cnpj  = NaviUtil.txt(rs.getString("cnpj"));
                String cpf   = NaviUtil.txt(rs.getString("cpf"));
                String rgOri = NaviUtil.txt(rs.getString("rg"));
                String ieOri = NaviUtil.txt(rs.getString("inscricao_estadual"));
                String fone  = rs.getString("fone");
                boolean juridica = !cnpj.isEmpty();
                boolean ativo = !NaviUtil.deletado(rs, "data_hora_deletado");

                String ie = !ieOri.isEmpty() ? ieOri : (juridica ? rgOri : "");
                String obs = "FONE: " + NaviUtil.txt(fone) + " | MIGRACAO NAVI: " + hoje;

                try {
                    pst.setString(1, limparTelefone(fone, 14));
                    pst.setInt(2, ativo ? 1 : 0);
                    pst.setString(3, NaviUtil.data(rs, "data_hora_criado"));
                    pst.setString(4, fit(nome, 80));
                    pst.setString(5, fit(juridica ? nome : "", 80));
                    pst.setString(6, fit(NaviUtil.txt(rs.getString("email")), 100));
                    pst.setString(7, fit(extrairNumeros(juridica ? cnpj : cpf), 19));
                    pst.setString(8, fit(juridica ? "" : rgOri, 17));
                    pst.setString(9, fit(juridica ? ie : "", 20));
                    pst.setString(10, fit(obs, 100));
                    pst.setInt(11, cidadeDef);
                    pst.setInt(12, cidadeDef);
                    pst.setInt(13, estadoDef);
                    pst.setInt(14, estadoDef);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NaviClienteStep] cliente=" + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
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
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}
