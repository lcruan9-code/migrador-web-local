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
 * HOS ({@code CLASSIFICACAO_NBM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p><b>A ponte é numérica, não textual.</b> {@code PRODUTOS.COD_NBM} aponta para
 * {@code CLASSIFICACAO_NBM.CODIGO} (um id interno), e é a coluna
 * {@code CLASSIFICACAO_NBM.CLASSIFICACAO} que guarda o NCM de 8 dígitos. Medido em
 * 10/11/2026: por esse caminho casam <b>65.816 dos 65.817</b> produtos; tentar casar o NCM
 * por {@code PRODUTOS.CLASSIFICACAO} casa <b>zero</b>, porque lá mora o nome da categoria.
 *
 * <p>Dos 653 cadastros de NBM, <b>637</b> têm classificação de 8 dígitos; os outros 16 são
 * "NÃO IDENTIFICADO" e ficam de fora — produto nesses aponta para o NCM 1, que o LC já traz.
 *
 * <p>O mapa que sobra para o {@link HosProdutoStep} é {@code COD_NBM → id_ncm}, já resolvido,
 * para o produto não ter de fazer a ponte duas vezes.
 */
public class HosNcmStep extends StepBase {

    static final String CHAVE_MAPA = "mapaNcmHos";

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        Map<String, Integer> porCodNbm      = new HashMap<String, Integer>();
        Map<String, Integer> idPorClassific = new HashMap<String, Integer>();

        int ins = 0, err = 0, lidos = 0, semOitoDigitos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // Só os NBM que algum produto usa, como no script do setor.
            rs = st.executeQuery(
                "SELECT n.CODIGO, TRIM(n.CLASSIFICACAO) AS CLAS "
                + "FROM CLASSIFICACAO_NBM n "
                + "WHERE EXISTS (SELECT 1 FROM PRODUTOS p WHERE p.COD_NBM = n.CODIGO) "
                + "ORDER BY 2");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidos++;
                String codNbm = HosUtil.numeroInteiro(rs, 1);
                String clas   = HosUtil.somenteDigitos(rs.getString("CLAS"));
                if (codNbm.isEmpty()) continue;

                if (clas.length() != 8 || clas.replace("0", "").isEmpty()) {
                    semOitoDigitos++;
                    continue;
                }

                Integer id = idPorClassific.get(clas);
                if (id == null) {
                    try {
                        pst.setString(1, fit(clas, 10));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) idPorClassific.put(clas, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "ncm " + clas + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (id != null) porCodNbm.put(codNbm, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo CLASSIFICACAO_NBM: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[NcmStep] " + lidos + " NBM usado(s) por produto; " + ins + " NCM criado(s); "
            + semOitoDigitos + " sem classificacao de 8 digitos (ficam no NCM 1).");
        ctx.put(CHAVE_MAPA, porCodNbm);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, semOitoDigitos);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
            "rollback ncm");
    }
}
