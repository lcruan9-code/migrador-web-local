package br.com.lcsistemas.syspdv.sysala.step;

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
 * SYS ALA ({@code sys_un_medida} + o que o produto usa) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>As 36 unidades que o LC já traz são <b>reaproveitadas</b>: só entra a sigla que não existe
 * lá. O mapa que sai daqui é por <b>sigla em maiúsculas</b>, porque é assim que o
 * {@code sys_produto.prod_unidade} ({@code varchar(3)}) aponta para cá — não por id.
 *
 * <p><b>Lê as duas pontas, de propósito.</b> O cadastro {@code sys_un_medida} tem 80 siglas, mas
 * nada garante que o produto só use o que está lá: {@code prod_unidade} é texto livre, sem FK
 * para {@code un_codigo}. Ler só o cadastro deixaria produto órfão de unidade; ler só o produto
 * perderia o nome da unidade. Por isso o step junta os dois com {@code UNION}.
 *
 * <p>Deixa {@code ctx["mapaUnidadeSysAla"]} (sigla em maiúsculas &rarr; {@code unidade.id}).
 */
public class SysAlaUnidadeStep extends StepBase {

    private static final int UNIDADES_FIXAS = 36;

    public static final String CHAVE_MAPA = SysAlaUtil.MAPA_UNIDADE;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADES_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> mapa = carregarExistentes(my);
        int jaNoLc = mapa.size();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT sigla, MAX(nome) AS nome FROM ("
                + "  SELECT UPPER(TRIM(un_codigo)) AS sigla, TRIM(un_nome) AS nome"
                + "    FROM sys_un_medida WHERE un_codigo IS NOT NULL"
                + "  UNION ALL"
                + "  SELECT UPPER(TRIM(prod_unidade)) AS sigla, '' AS nome"
                + "    FROM sys_produto WHERE prod_unidade IS NOT NULL"
                + ") u WHERE sigla <> '' GROUP BY sigla ORDER BY sigla");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 1.000, NOW(), '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String sigla = SysAlaUtil.txt(rs, "sigla").toUpperCase();
                if (sigla.isEmpty() || mapa.containsKey(sigla)) { ign++; continue; }
                try {
                    pst.setString(1, fit(sigla, 10));
                    pst.setString(2, fit(SysAlaUtil.txt(rs, "nome"), 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(sigla, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "unidade " + sigla + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo sys_un_medida/sys_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SysAlaUnidadeStep] " + ins + " unidade(s) nova(s); " + ign
            + " reaproveitada(s) das " + jaNoLc + " que o LC ja tinha.");

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarExistentes(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2) == null ? "" : rs.getString(2).trim().toUpperCase();
                if (!d.isEmpty() && !mapa.containsKey(d)) mapa.put(d, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo lc_sistemas.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS, "rollback unidade");
    }
}
