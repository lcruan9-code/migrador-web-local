package br.com.lcsistemas.syspdv.digisat.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DIGISAT (MySQL pessoas) → lc_sistemas.cliente.
 *
 * <p>Split aprovado: CLIENTE = pessoas com {@code tipo='Consumidor'} OU campos
 * {@code cliente_*} preenchidos; EXCLUI {@code tipo='Matriz'}. Tipo destino:
 * {@code 'F'} se {@code pessoas.tipo='Fisica'}, senão {@code 'J'}.
 *
 * <p>Cidade/estado resolvidos por IBGE
 * ({@code carteira_endereco_principal_municipio_codigo_ibge}) via
 * {@link DigisatCidadeResolver}; fallback cidade/estado default (PA).
 *
 * <p>Salva {@code Map<id_origem(CHAR24) → id_cliente>} em
 * {@code ctx.put("mapaClienteDigisat", …)} (caso vire FK futura).
 */
public class DigisatClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection src = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        DigisatCidadeResolver cidades = DigisatCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapaCliente = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            // Schema do DIGISAT varia por dump (normalização dinâmica do MongoDB). SELECT + split
            // adaptativos: só referencia colunas que existem (ausentes viram NULL / condição omitida).
            java.util.Set<String> C = probeColumns(src, "pessoas");

            // Split de cliente: 'Consumidor' sempre; demais condições só se a coluna existir.
            java.util.List<String> conds = new java.util.ArrayList<>();
            conds.add("p.tipo = 'Consumidor'");
            if (C.contains("CLIENTE_LIMITE_CREDITO"))    conds.add("p.cliente_limite_credito IS NOT NULL");
            if (C.contains("CLIENTE_DATA_ULTIMA_VENDA"))  conds.add("p.cliente_data_ultima_venda IS NOT NULL");
            String splitCliente = String.join(" OR ", conds);

            st = src.createStatement();
            rs = st.executeQuery(
                "SELECT p.id, p.tipo, p.nome, " + colExpr(C,"p","nome_fantasia") + " AS nome_fantasia, " +
                "COALESCE(NULLIF(" + colExpr(C,"p","cnpj") + ",''), " + colExpr(C,"p","cpf") + ") AS cpf_cnpj, " +
                colExpr(C,"p","carteira_ie_numero") + " AS ie, " +
                colExpr(C,"p","carteira_endereco_principal_logradouro") + " AS logradouro, " +
                colExpr(C,"p","carteira_endereco_principal_numero") + " AS numero, " +
                colExpr(C,"p","carteira_endereco_principal_bairro") + " AS bairro, " +
                colExpr(C,"p","carteira_endereco_principal_cep") + " AS cep, " +
                colExpr(C,"p","carteira_telefone_principal_numero") + " AS fone, " +
                colExpr(C,"p","carteira_email_principal_endereco") + " AS email, " +
                colExpr(C,"p","carteira_endereco_principal_municipio_codigo_ibge") + " AS ibge, " +
                colExpr(C,"p","ativo") + " AS ativo " +
                "FROM pessoas p " +
                "WHERE p.tipo <> 'Matriz' " +
                "  AND ( " + splitCliente + " ) " +
                "  AND CHAR_LENGTH(TRIM(p.nome)) >= 1 " +
                "ORDER BY p.nome");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "nome, razao_social, cpf_cnpj, ie, endereco, numero, bairro, cep, " +
                "telefone, tel_comercial, email_adi, ativo, tipo, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_empresa, id_clientecanal) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String idOrigem  = rs.getString(1);
                String tipoJur   = s(rs.getString(2));
                String nome      = rs.getString(3);
                if (nome == null || nome.trim().isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fantasia  = s(rs.getString(4));
                String cpfCnpj   = s(rs.getString(5));
                String ie        = s(rs.getString(6));
                String endereco  = s(rs.getString(7));
                String numero    = s(rs.getString(8));
                String bairro    = s(rs.getString(9));
                String cep       = s(rs.getString(10));
                String telefone  = s(rs.getString(11));
                String email     = s(rs.getString(12));
                int    ibge      = rs.getInt(13);
                int    ativoRaw  = rs.getInt(14);

                int[] ce = cidades.resolve(ibge);
                String tipoDest = "Fisica".equalsIgnoreCase(tipoJur) ? "F" : "J";
                String ativo    = ativoRaw == 0 ? "N" : "S";
                String razao    = fantasia.isEmpty() ? nome.trim() : fantasia;

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(razao, 80));
                    pst.setString(3,  fit(extrairNumeros(cpfCnpj), 19));
                    pst.setString(4,  fit(ie, 20));
                    pst.setString(5,  fit(endereco, 80));
                    pst.setString(6,  fit(numero, 10));
                    pst.setString(7,  fit(bairro, 45));
                    pst.setString(8,  fit(extrairNumeros(cep), 15));
                    pst.setString(9,  limparTelefone(telefone, 14));
                    pst.setString(10, limparTelefone(telefone, 25));
                    pst.setString(11, fit(email, 100));
                    pst.setString(12, ativo);
                    pst.setString(13, tipoDest);
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[0]);
                    pst.setInt(16, ce[1]);
                    pst.setInt(17, ce[1]);
                    pst.setInt(18, ID_PAIS);
                    pst.setInt(19, ID_EMPRESA);
                    pst.setInt(20, 1);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && idOrigem != null) mapaCliente.put(idOrigem, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[DigisatClienteStep] id=" + idOrigem + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente id=" + idOrigem + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pessoas (cliente): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteDigisat", mapaCliente);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback DigisatClienteStep");
    }
}
