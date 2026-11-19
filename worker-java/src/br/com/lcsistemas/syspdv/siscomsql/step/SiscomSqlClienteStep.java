package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SISCOM SQL Server ({@code INT008}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>São <b>15</b> cadastros na base medida em 19/11/2026, e o primeiro é o balcão
 * ("CONSUMIDOR") — que <b>não é migrado</b>, porque o LC já tem o dele. Vão 14.
 *
 * <p>Diferente do fornecedor, este cadastro <b>tem o código IBGE</b> ({@code COD_MUNICIPIO},
 * preenchido em 13 dos 15), então a cidade resolve pelo mapa normal do {@code StepBase}; só
 * cai no nome quando o IBGE falta. O telefone vai no campo próprio, nunca só na observação.
 */
public class SiscomSqlClienteStep extends StepBase {

    /** O balcão desta origem. Ver {@code feedback_consumidor_final}. */
    static boolean ehConsumidorFinal(String nome) {
        String n = nome == null ? "" : nome.trim().toUpperCase();
        return n.equals("CONSUMIDOR") || n.startsWith("CONSUMIDOR FINAL") || n.equals("BALCAO");
    }

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        Map<Integer, int[]> porIbge = carregarMapaCidade(my, getNome());
        Map<String, int[]> porNome  = SiscomSqlUtil.mapaCidadePorNome(my, getNome());
        int cidadePadrao = ctx.getConfig().getCidadeDefaultId();
        int estadoPadrao = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;

        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, data_cadastro, nome, razao_social, "
                + "tipo, email_adi, id_cidade, id_cidade2, id_estado, id_estado2, endereco, "
                + "bairro, cep, telefone, obs, cpf_cnpj, ie_indicador, id_pais, id_clientecanal, "
                + "id_empresa, ativo) "
                + "VALUES (?,CURRENT_DATE,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1,'1')",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, Object> r : SiscomSqlUtil.banco(ctx).ler(SiscomSqlUtil.T_CLIENTE)) {
                int    codigo = SiscomSqlUtil.inteiro(r, "CODIGO");
                String nome   = SiscomSqlUtil.txt(r, "CLIENTE");
                if (nome.isEmpty() || codigo <= 0) { ign++; continue; }
                if (ehConsumidorFinal(nome)) { ign++; continue; }

                String doc = SiscomSqlUtil.digitos(SiscomSqlUtil.txt(r, "CPF_CGC"));
                boolean pj = doc.length() > 11;

                int[] cid = null;
                int ibge = SiscomSqlUtil.inteiro(r, "COD_MUNICIPIO");
                if (ibge > 0) cid = porIbge.get(Integer.valueOf(ibge));
                if (cid == null) {
                    cid = porNome.get(SiscomSqlUtil.chaveCidade(
                        SiscomSqlUtil.txt(r, "CIDADE_RES"), SiscomSqlUtil.upper(r, "ESTADO_RES")));
                }
                int idCidade = cid != null ? cid[0] : cidadePadrao;
                int idEstado = cid != null ? cid[1] : estadoPadrao;

                try {
                    pst.setString(1, fit(String.valueOf(codigo), 20));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, pj ? fit(nome, 80) : "");
                    pst.setString(4, pj ? "J" : "F");
                    pst.setString(5, fit(SiscomSqlUtil.txt(r, "E_MAIL_RES"), 100));
                    pst.setInt(6, idCidade);
                    pst.setInt(7, idCidade);
                    pst.setInt(8, idEstado);
                    pst.setInt(9, idEstado);
                    pst.setString(10, fit(SiscomSqlUtil.txt(r, "ENDERECO_RES"), 80));
                    pst.setString(11, fit(SiscomSqlUtil.txt(r, "BAIRRO_RES"), 45));
                    pst.setString(12, fit(SiscomSqlUtil.digitos(SiscomSqlUtil.txt(r, "CEP_RES")), 15));
                    pst.setString(13, limparTelefone(SiscomSqlUtil.txt(r, "CELULAR"), 14));
                    pst.setString(14, fit("MIGRACAO SISCOM SQL · codigo de origem " + codigo, 100));
                    pst.setString(15, fit(doc, 19));
                    pst.setString(16, indicadorIe(null, "", pj ? "J" : "F"));
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(codigo), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] cliente=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(SiscomSqlUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback SiscomSqlClienteStep");
    }
}
