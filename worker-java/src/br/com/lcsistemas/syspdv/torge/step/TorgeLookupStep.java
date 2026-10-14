package br.com.lcsistemas.syspdv.torge.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Os cadastros que o TORGE guarda dentro do produto — unidade, NCM e CEST.
 *
 * <p>Não há tabela para nenhum dos três no SQLite: os valores são colunas do {@code PRODUTO}.
 * Os três steps varrem a mesma tabela, juntam os distintos e deixam um mapa no contexto para
 * o {@link TorgeProdutoStep} ligar. O que muda entre eles é a coluna de origem e a tabela de
 * destino, e isso fica nas subclasses.
 */
abstract class TorgeLookupStep extends StepBase {

    abstract String tabelaDestino();
    abstract int registrosFixos();
    abstract String chaveMapa();
    abstract String colunas();
    abstract String valores();

    /** A coluna do {@code PRODUTO} de onde sai o valor. */
    abstract String colunaOrigem();

    /** O valor já normalizado, ou "" quando não vale cadastrar. */
    abstract String normalizar(String bruto);

    /** Os parâmetros do INSERT para este valor. */
    abstract Object[] parametros(String valor);

    /** Valores que o LC já traz de fábrica, para o produto achar ligação sem duplicar. */
    Map<String, Integer> daFabrica(Connection my) {
        return new LinkedHashMap<String, Integer>();
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        String tabela = tabelaDestino();
        int fixos = registrosFixos();

        exec(my, "DELETE FROM lc_sistemas." + tabela + " WHERE id > " + fixos);
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela + " AUTO_INCREMENT = " + (fixos + 1),
                   "reset AI " + tabela);

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>(daFabrica(my));
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT DISTINCT " + colunaOrigem() + " FROM PRODUTO");
            java.util.List<String> valores = new java.util.ArrayList<String>();
            while (rs.next()) {
                String v = normalizar(rs.getString(1));
                if (!v.isEmpty() && !mapa.containsKey(v) && !valores.contains(v)) valores.add(v);
            }
            close(rs); close(st); rs = null; st = null;

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas." + tabela + "(" + colunas() + ") VALUES (" + valores() + ")",
                Statement.RETURN_GENERATED_KEYS);
            for (String v : valores) {
                try {
                    Object[] p = parametros(v);
                    for (int i = 0; i < p.length; i++) {
                        if (p[i] instanceof Double) pst.setDouble(i + 1, ((Double) p[i]).doubleValue());
                        else pst.setString(i + 1, p[i] == null ? "" : String.valueOf(p[i]));
                    }
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(v, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] " + v + ": " + e.getMessage());
                    guardarAmostraErro(ctx, tabela + " " + v + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando " + tabela + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabelaDestino() + " WHERE id > " + registrosFixos(),
            "rollback " + tabelaDestino());
    }
}
