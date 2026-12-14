package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Vínculo beneficiário ↔ empresa conveniada → {@code lc_sistemas.conveniocliente}.
 *
 * <p>Não relê a origem: usa os vínculos que o {@link HardclubClienteStep} guardou (o par
 * {@code COD_EMPCONV, COD_FUNC} já resolvido para {@code cliente.id}). A matrícula é o
 * {@code COD_FUNC} e o limite é o {@code CREDITO_FUNC} (3.224 com limite, máx. R$ 500).
 * Cliente de empresa que não está em {@code empconv} (493 linhas, 5 empresas) fica sem
 * vínculo — não se cria convênio sem cadastro.
 */
public class HardclubConvenioClienteStep extends StepBase {

    @Override public String getNome() { return "ConvenioClienteStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.conveniocliente");
        execIgnore(my, "ALTER TABLE lc_sistemas.conveniocliente AUTO_INCREMENT = 1",
            "reset AI conveniocliente");

        Map<String, Integer> mapaConvenio =
            (Map<String, Integer>) ctx.get(HardclubConvenioStep.CHAVE_MAPA);
        if (mapaConvenio == null) mapaConvenio = new HashMap<String, Integer>();
        List<Object[]> vinculos = (List<Object[]>) ctx.get(HardclubClienteStep.CHAVE_VINCULOS);
        if (vinculos == null) vinculos = new ArrayList<Object[]>();

        int ins = 0, semConvenio = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.conveniocliente(id_convenio, id_cliente, matricula, "
                + "limite_credito, historico, ativo) VALUES (?,?,?,?,NULL,?)");
            for (Object[] v : vinculos) {
                Integer idConvenio = mapaConvenio.get((String) v[1]);
                if (idConvenio == null) { semConvenio++; continue; }
                try {
                    pst.setInt(1, idConvenio.intValue());
                    pst.setInt(2, ((Integer) v[0]).intValue());
                    pst.setString(3, fit((String) v[2], 20));
                    pst.setDouble(4, ((Double) v[3]).doubleValue());
                    pst.setString(5, ((Boolean) v[4]).booleanValue() ? "1" : "0");
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "conveniocliente cliente=" + v[0] + " convenio="
                        + v[1] + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando conveniocliente: "
                + e.getMessage(), e);
        } finally { close(pst); }

        LOG.info("[HardclubConvenioClienteStep] " + ins + " vinculo(s); " + semConvenio
            + " cliente(s) de empresa fora do empconv.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, semConvenio);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.conveniocliente",
            "rollback conveniocliente");
    }
}
