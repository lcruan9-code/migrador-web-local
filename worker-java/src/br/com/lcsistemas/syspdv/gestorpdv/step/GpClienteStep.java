package br.com.lcsistemas.syspdv.gestorpdv.step;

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
 * GESTOR PDV ({@code clientes}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>O cadastro tem quatro campos: nome, telefone, CPF e data. Não há endereço — cidade e
 * estado saem do padrão informado na tela. O telefone vai para o campo próprio.
 *
 * <p>Deixa {@code ctx["mapaClienteGp"]} ({@code clientes.id da origem → cliente.id do LC})
 * para o ReceberStep: o fiado aponta para o cliente pelo id, não pelo nome — e o nome se
 * repete (3 pares na base de referência).
 */
public class GpClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaClienteGp";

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
        String hoje = GpUtil.hoje();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery("SELECT id, nome, telefone, cpf, created_at FROM clientes");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(nome, telefone, cpf_cnpj, obs, data_cadastro, "
                + "ativo, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, "
                + "id_empresa) VALUES (?,?,?,?,?, '1', ?,?,?,?, " + ID_PAIS + ", 0, "
                + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = GpUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String id   = GpUtil.txt(rs.getString("id"));
                String fone = rs.getString("telefone");

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, limparTelefone(fone, 14));
                    pst.setString(3, fit(extrairNumeros(rs.getString("cpf")), 19));
                    pst.setString(4, fit("FONE: " + GpUtil.txt(fone)
                                         + " | MIGRACAO GESTOR PDV: " + hoje, 100));
                    pst.setString(5, GpUtil.data(rs, "created_at"));
                    pst.setInt(6, cidadeDef);
                    pst.setInt(7, cidadeDef);
                    pst.setInt(8, estadoDef);
                    pst.setInt(9, estadoDef);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GpClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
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
