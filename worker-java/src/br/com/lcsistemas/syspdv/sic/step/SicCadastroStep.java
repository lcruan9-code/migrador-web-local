package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Os cadastros simples do SIC — unidade, fabricante, NCM, CEST e categoria.
 *
 * <p>Todos têm a mesma forma: varrem uma tabela {@code .DB}, juntam os valores distintos e
 * deixam um mapa no contexto para o {@link SicProdutoStep} ligar. O que muda é de onde vem o
 * valor e para qual tabela do LC ele vai, e isso fica nas subclasses.
 *
 * <p>Quatro deles (unidade, fabricante, NCM e CEST) não têm tabela própria no SIC: o valor
 * mora dentro do produto, como texto solto. É por isso que a varredura é da {@code TabEst1} e
 * não de um cadastro — só a categoria tem tabela sua ({@code TabEst8}).
 */
abstract class SicCadastroStep extends StepBase {

    /** A tabela do LC que recebe, e quantas linhas ela já traz de fábrica. */
    abstract String tabelaDestino();
    abstract int registrosFixos();
    /** A chave do mapa que o produto vai consultar. */
    abstract String chaveMapa();
    /** As colunas do INSERT, menos a chave gerada. */
    abstract String colunas();
    abstract String valores();

    /**
     * Os valores distintos da origem, já normalizados.
     *
     * @return chave do mapa &rarr; o que vai no INSERT, na ordem de {@link #colunas()}
     */
    abstract Map<String, Object[]> coletar(MigracaoContext ctx);

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        String tabela = tabelaDestino();
        int fixos = registrosFixos();

        exec(my, "DELETE FROM lc_sistemas." + tabela + " WHERE id > " + fixos);
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela + " AUTO_INCREMENT = " + (fixos + 1),
                   "reset AI " + tabela);

        Map<String, Object[]> itens = coletar(ctx);
        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas." + tabela + "(" + colunas() + ") VALUES (" + valores() + ")",
                Statement.RETURN_GENERATED_KEYS);
            for (Map.Entry<String, Object[]> e : itens.entrySet()) {
                try {
                    Object[] v = e.getValue();
                    for (int i = 0; i < v.length; i++) {
                        if (v[i] instanceof Double) pst.setDouble(i + 1, ((Double) v[i]).doubleValue());
                        else pst.setString(i + 1, v[i] == null ? "" : String.valueOf(v[i]));
                    }
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(e.getKey(), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException ex) {
                    LOG.warning("[" + getNome() + "] " + e.getKey() + ": " + ex.getMessage());
                    guardarAmostraErro(ctx, tabela + " " + e.getKey() + " -> " + ex.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando " + tabela + ": " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Os produtos do SIC — a origem dos cadastros que não têm tabela própria. */
    List<Map<String, Object>> produtos(MigracaoContext ctx) {
        return SicUtil.produtos(ctx);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabelaDestino() + " WHERE id > " + registrosFixos(),
            "rollback " + tabelaDestino());
    }
}
