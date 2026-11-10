package br.com.lcsistemas.syspdv.hos.step;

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
 * HOS ({@code CLIENTES_CONVENIOS}) &rarr; {@code lc_sistemas.conveniocliente}.
 *
 * <p>É o vínculo entre o cliente e o convênio que paga por ele. <b>Vazio nesta base</b>
 * (0 linhas, medido em 10/11/2026), como a própria {@code CONVENIO}.
 *
 * <p>O vínculo só entra quando <b>as duas pontas existem</b> no destino. Cliente de balcão
 * não é migrado, e convênio que não veio na origem não tem id — um vínculo apontando para
 * id inexistente ficaria pendurado no LC sem dono.
 *
 * <p><b>{@code MATRICULA} é DOUBLE na origem</b> e a coluna do LC é texto: passa por
 * {@link HosUtil#numeroInteiro} para não virar notação científica.
 */
public class HosConvenioClienteStep extends StepBase {

    @Override public String getNome() { return "ConvenioClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.conveniocliente");
        execIgnore(my, "ALTER TABLE lc_sistemas.conveniocliente AUTO_INCREMENT = 1",
            "reset AI conveniocliente");

        Map<String, Integer> mapaCliente  = mapaDo(ctx, HosClienteStep.CHAVE_MAPA);
        Map<String, Integer> mapaConvenio = mapaDo(ctx, HosConvenioStep.CHAVE_MAPA);

        int ins = 0, err = 0, semCliente = 0, semConvenio = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_CLIENTE, COD_CONVENIO, MATRICULA, LIMITE, STATUS "
                + "FROM CLIENTES_CONVENIOS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.conveniocliente(id_convenio, id_cliente, matricula, "
                + "limite_credito, historico, ativo) VALUES (?,?,?,?,NULL,?)");

            while (rs.next()) {
                String codCliente  = HosUtil.numeroInteiro(rs, "COD_CLIENTE");
                String codConvenio = HosUtil.numeroInteiro(rs, "COD_CONVENIO");

                Integer idCliente  = mapaCliente.get(codCliente);
                Integer idConvenio = mapaConvenio.get(codConvenio);
                if (idCliente == null)  { semCliente++;  continue; }
                if (idConvenio == null) { semConvenio++; continue; }

                try {
                    pst.setInt(1, idConvenio.intValue());
                    pst.setInt(2, idCliente.intValue());
                    pst.setString(3, fit(HosUtil.numeroInteiro(rs, "MATRICULA"), 20));
                    pst.setDouble(4, HosUtil.num(rs, "LIMITE"));
                    pst.setString(5,
                        "INATIVO".equalsIgnoreCase(HosUtil.txt(rs.getString("STATUS"))) ? "0" : "1");
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "conveniocliente cliente=" + codCliente
                        + " convenio=" + codConvenio + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo CLIENTES_CONVENIOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HosConvenioClienteStep] " + ins + " vinculo(s); " + semCliente
            + " sem cliente no destino (balcao ou nao migrado); " + semConvenio
            + " sem convenio no destino.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, semCliente + semConvenio);
        contarErros(ctx, err);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaDo(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return (o instanceof Map) ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.conveniocliente",
            "rollback conveniocliente");
    }
}
