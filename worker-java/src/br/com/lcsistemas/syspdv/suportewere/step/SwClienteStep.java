package br.com.lcsistemas.syspdv.suportewere.step;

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
 * SUPORTEWERE (sg01cadastro.dbo.cadcli00) → lc_sistemas.cliente.
 *
 * <p>Balcão não migra: o código {@link SwUtil#CODIGO_BALCAO} (99999, "VENDA DIRETA AO
 * CONSUMIDOR") fica de fora, e o título a receber dele também (ver {@code SwReceberStep}).
 *
 * <p>Telefone nos campos próprios: {@code telefone} ← DDD + número, limpos. Sem DDD válido,
 * entra o padrão do estado. Cidade/estado por nome + UF ({@link SwCidadeResolver}).
 *
 * <p>Ativo: {@code cli00_active = 'A'} → 1, o resto → 0. Tipo: {@code cli00_pessoa} F/J.
 * {@code cli00_fantas} vai para {@code apelido_adi}, a coluna de apelido/fantasia do LC.
 *
 * <p>Publica {@link SwUtil#MAPA_CLIENTE}: {@code cli00_codigo} (texto) → {@code cliente.id}.
 */
public class SwClienteStep extends StepBase {

    /** Linhas fixas do LC nesta tabela. */
    private static final int ID_FIXO_ULTIMO = 2;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + ID_FIXO_ULTIMO);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (ID_FIXO_ULTIMO + 1),
                "reset AI cliente");

        SwCidadeResolver cidades = SwCidadeResolver.carregar(
                my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, err = 0, lidas = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(cli00_codigo AS VARCHAR(20)) AS codigo, cli00_rzsoci, cli00_fantas, cli00_ciccgc, " +
                "cli00_pessoa, cli00_endere, cli00_endnum, cli00_bairro, cli00_cep, " +
                "cli00_cidade, cli00_uf, cli00_ddd1, cli00_fone1, cli00_active " +
                "FROM " + SwUtil.DB_CADASTRO + "cadcli00 WHERE cli00_codigo <> " + SwUtil.CODIGO_BALCAO);
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, numero, bairro, cep, " +
                "cpf_cnpj, apelido_adi, ie_indicador, telefone, tipo, ativo, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidas++;
                String codigo = "";
                try {
                    codigo = SwUtil.s(rs.getString("codigo"));
                    String nome = fit(SwUtil.s(rs.getString("cli00_rzsoci")).toUpperCase(), 80);
                    if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                    String tipo = "J".equalsIgnoreCase(SwUtil.s(rs.getString("cli00_pessoa"))) ? "J" : "F";
                    String telefone = limparTelefone(SwUtil.telefone(rs.getString("cli00_ddd1"),
                            rs.getString("cli00_fone1"), SwCidadeResolver.DDD_PADRAO), 14);
                    int[] ce = cidades.resolve(rs.getString("cli00_cidade"), rs.getString("cli00_uf"));
                    pst.setString(1, fit(codigo, 20));
                    pst.setString(2, nome);
                    pst.setString(3, "J".equals(tipo) ? nome : "");
                    pst.setString(4, fit(SwUtil.s(rs.getString("cli00_endere")).toUpperCase(), 80));
                    pst.setString(5, fit(SwUtil.s(rs.getString("cli00_endnum")), 10));
                    pst.setString(6, fit(SwUtil.s(rs.getString("cli00_bairro")).toUpperCase(), 45));
                    pst.setString(7, fit(SwUtil.s(rs.getString("cli00_cep")), 15));
                    pst.setString(8, fit(SwUtil.soDigitos(rs.getString("cli00_ciccgc")), 19));
                    pst.setString(9, fit(SwUtil.s(rs.getString("cli00_fantas")), 20));
                    pst.setString(10, indicadorIe(null, "", tipo));
                    pst.setString(11, telefone);
                    pst.setString(12, tipo);
                    pst.setString(13, "A".equalsIgnoreCase(SwUtil.s(rs.getString("cli00_active"))) ? "1" : "0");
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[0]);
                    pst.setInt(16, ce[1]);
                    pst.setInt(17, ce[1]);
                    pst.setInt(18, ID_PAIS);
                    pst.setInt(19, ID_EMPRESA);
                    pst.executeUpdate();
                    try (ResultSet gk = pst.getGeneratedKeys()) {
                        if (!gk.next()) throw new SQLException("cliente sem id gerado para " + nome);
                        mapa.put(codigo, gk.getInt(1));
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SwClienteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadcli00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwClienteStep] lidas=" + lidas + " inseridos=" + ins + " erros=" + err
                + " cidade sem casamento=" + cidades.getSemCasamento());
        ctx.put(SwUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.cliente WHERE id > " + ID_FIXO_ULTIMO, "rollback SwClienteStep");
    }
}
