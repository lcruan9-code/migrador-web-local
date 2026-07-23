package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ATHENAS C000007 (CLIENTE) → lc_sistemas.cliente. Espelha o bloco CLIENTE do script:
 * cpf limpo (só dígitos); razao_social/ie/rg conforme PF(11)/PJ(14); obs concatena fones
 * + "MIGRACAO DESTAK SISTEMAS: &lt;data&gt;"; cidade via cod_municipio_ibge.
 *
 * <p>obs no destino é varchar(100) (banco_novo.sql) — fit(obs,100). O schema NÃO foi alterado.
 * <p>Guarda {@code mapaClienteAthenas} (C000007.codigo → cliente.id) para o ReceberStep.
 */
public class AthenasClienteStep extends AthenasStepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 184;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 14;

        Map<Integer, Integer> mapaCli = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, cpf, apelido, rg, rg_orgao, endereco, bairro, cep, numero, complemento, " +
                "telefone1, telefone2, telefone3, celular, email, conjuge, limite, data_cadastro, cod_municipio_ibge " +
                "FROM C000007");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, apelido_adi, endereco, bairro, " +
                "cep, referencia, obs, email_adi, rg, ie, cpf_cnpj, conjuje, limite_credito, data_cadastro, numero, " +
                "orgao, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 34, 0, 1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = agora();
            while (rs.next()) {
                String codigoStr = sCol(rs, "codigo");   // numero_cartao é VARCHAR — preserva alfanumérico/zeros
                int codigo = numVal(codigoStr);           // chave do mapaClienteAthenas (ReceberStep lê codcliente via iCol)
                String nome = sCol(rs, "nome");
                if (nome.isEmpty()) { ign++; continue; }

                String cpfRaw = sCol(rs, "cpf");
                String cpfLimpo = digits(cpfRaw);
                boolean pj = cpfLimpo.length() == 14;
                String rg = sCol(rs, "rg");
                String razao = pj ? nome : "";
                String rgCol = !pj ? rg : "";   // rg = (len(cpf)<14 ? rg : '')
                String ieCol = pj ? rg : "";    // ie = (len(cpf)=14 ? rg : '')

                int ibge = iCol(rs, "cod_municipio_ibge");
                int[] ce = mapaCidade.get(ibge);
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String obs = "FONE-1: " + sCol(rs, "telefone1") + "\nFONE-2: " + sCol(rs, "telefone2")
                           + "\nFONE-3: " + sCol(rs, "telefone3") + "\nCEL: " + sCol(rs, "celular")
                           + "\nMIGRACAO DESTAK SISTEMAS: " + agora;

                Date dCad = safeGetDate(rs, "data_cadastro");

                try {
                    pst.setString(1, fit(codigoStr, 20));                 // numero_cartao (VARCHAR)
                    pst.setString(2, fit(nome, 80));                      // nome
                    pst.setString(3, fit(razao, 80));                     // razao_social
                    pst.setString(4, fit(sCol(rs, "apelido"), 20));       // apelido_adi
                    pst.setString(5, fit(sCol(rs, "endereco"), 80));      // endereco
                    pst.setString(6, fit(sCol(rs, "bairro"), 45));        // bairro
                    pst.setString(7, fit(sCol(rs, "cep"), 15));           // cep
                    pst.setString(8, fit(sCol(rs, "complemento"), 80));   // referencia
                    pst.setString(9, fit(obs, 100));                      // obs (varchar(100))
                    pst.setString(10, fit(sCol(rs, "email"), 100));       // email_adi
                    pst.setString(11, fit(rgCol, 17));                    // rg
                    pst.setString(12, fit(ieCol, 20));                    // ie
                    pst.setString(13, fit(cpfRaw, 19));                   // cpf_cnpj
                    pst.setString(14, fit(sCol(rs, "conjuge"), 100));     // conjuje
                    pst.setDouble(15, clampD(rs.getDouble("limite")));    // limite_credito
                    if (dCad != null) pst.setDate(16, dCad); else pst.setNull(16, Types.DATE);
                    pst.setString(17, fit(sCol(rs, "numero"), 10));       // numero
                    pst.setString(18, fit(sCol(rs, "rg_orgao"), 20));     // orgao
                    pst.setInt(19, idCid);                                // id_cidade
                    pst.setInt(20, idCid);                                // id_cidade2
                    pst.setInt(21, idEst);                                // id_estado
                    pst.setInt(22, idEst);                                // id_estado2
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0) mapaCli.put(codigo, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "cliente cod=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000007 (CLIENTE): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteAthenas", mapaCli);
        LOG.info("[AthenasClienteStep] mapaClienteAthenas: " + mapaCli.size() + " clientes");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ClienteStep");
    }
}
