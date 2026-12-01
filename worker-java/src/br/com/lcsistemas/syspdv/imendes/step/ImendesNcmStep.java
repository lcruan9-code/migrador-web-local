package br.com.lcsistemas.syspdv.imendes.step;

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
 * iMendes ({@code ESTOQUE.NCM}) → {@code lc_sistemas.ncm}.
 *
 * <p>Não há tabela de NCM no iMendes: o código vem repetido na linha do produto. O step junta
 * os distintos e cria um por vez.
 *
 * <p><b>Acumula entre as lojas.</b> Numa migração multi-empresa este step roda uma vez por
 * banco, e o NCM é cadastro global (não tem {@code id_empresa}). Só a primeira passagem limpa
 * a tabela; as seguintes acrescentam o que faltar, consultando o mapa que fica no contexto.
 * Sem isso, a segunda loja apagaria os NCMs da primeira e deixaria os produtos dela órfãos.
 *
 * <p>Na base do cliente: 320 NCMs distintos na ALZEMIR e 30 na PARAISO.
 */
public class ImendesNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int empresa = ImendesEmpresaStep.empresaAtual(ctx);

        Map<String, Integer> mapa = mapaNcm(ctx);
        if (empresa == 1) {
            exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
            execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");
            mapa.clear();
        }

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT NCM FROM ESTOQUE WHERE NCM IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional,"
                + " aliquota_internacional, aliquota_estadual, aliquota_municipal,"
                + " vigenciainicio, vigenciafim, chave, versao, ativo)"
                + " VALUES (?, '', ?, 0, 0, 0, 0, NULL, NULL, '', '', 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String ncm = ImendesUtil.ncm(ImendesUtil.txt(rs, "NCM"));
                if (ncm.isEmpty() || mapa.containsKey(ncm)) continue;
                try {
                    pst.setString(1, ncm);
                    pst.setString(2, "NCM " + ncm);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(ncm, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + ncm + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NCM do ESTOQUE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(ImendesUtil.CHAVE_NCM, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @SuppressWarnings("unchecked")
    static Map<String, Integer> mapaNcm(MigracaoContext ctx) {
        Object v = ctx.get(ImendesUtil.CHAVE_NCM);
        if (v instanceof Map) return (Map<String, Integer>) v;
        Map<String, Integer> m = new HashMap<String, Integer>();
        ctx.put(ImendesUtil.CHAVE_NCM, m);
        return m;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
            "rollback ImendesNcmStep");
    }
}
