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
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Base dos cadastros que o SISCOM SQL Server <b>não tem em tabela própria</b>: unidade,
 * categoria, fabricante, NCM e CEST existem só como coluna de texto dentro do produto
 * ({@code ESTO01}).
 *
 * <p>Medido em 19/11/2026: a tabela {@code GRUPO} do banco está <b>vazia</b> (0 linhas) apesar
 * de todo produto ter um {@code GRUPO} numérico, e não há tabela de marca nem de unidade. Por
 * isso cada um destes steps tira os valores distintos do próprio produto, insere o que falta no
 * destino e devolve o mapa {@code valor da origem → id do LC} para o {@code ProdutoStep}.
 *
 * <p>Cada subclasse diz só: de que coluna, para que tabela, com que largura, e quantas linhas
 * fixas do LC preservar.
 */
abstract class SiscomSqlLookupStep extends StepBase {

    /** Coluna de {@code ESTO01} de onde sai o valor distinto. */
    abstract String coluna();
    /** Tabela do destino. */
    abstract String tabelaDestino();
    /** Linhas de seed do LC que não podem ser apagadas. */
    abstract int idsFixos();
    /** INSERT com um único parâmetro: o valor já normalizado. */
    abstract String sqlInsert();
    /** Coluna do destino pela qual se reconhece o que já existe. */
    abstract String colunaChave();
    /** Tamanho máximo da coluna no destino. */
    abstract int largura();
    /** Chave do mapa no contexto. */
    abstract String chaveMapa();

    /** Normaliza o valor da origem. Devolver vazio descarta a linha. */
    String normalizar(String bruto) {
        return bruto == null ? "" : bruto.trim().toUpperCase();
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        String tabela = tabelaDestino();

        exec(my, "DELETE FROM lc_sistemas." + tabela + " WHERE id > " + idsFixos());
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela + " AUTO_INCREMENT = "
            + (idsFixos() + 1), "reset AI " + tabela);

        // o que o LC já traz de fábrica: reaproveitar em vez de duplicar 'UN', 'KG' e afins
        Map<String, Integer> porChave = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, " + colunaChave() + " FROM lc_sistemas." + tabela);
            while (rs.next()) {
                String v = rs.getString(2);
                if (v != null) porChave.put(v.trim().toUpperCase(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] fixas de " + tabela + ": " + e.getMessage());
        } finally { close(rs); close(st); }

        // valores distintos da origem, na ordem em que aparecem
        Set<String> distintos = new LinkedHashSet<String>();
        for (Map<String, Object> r : SiscomSqlUtil.banco(ctx).ler(SiscomSqlUtil.T_PRODUTO)) {
            String v = normalizar(SiscomSqlUtil.txt(r, coluna()));
            if (!v.isEmpty()) distintos.add(v);
        }

        Map<String, Integer> mapa = new HashMap<String, Integer>(porChave);
        int ins = 0, ign = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my, sqlInsert(), Statement.RETURN_GENERATED_KEYS);
            for (String v : distintos) {
                if (mapa.containsKey(v)) { ign++; continue; }
                pst.setString(1, fit(v, largura()));
                pst.executeUpdate();
                ResultSet gk = pst.getGeneratedKeys();
                if (gk.next()) mapa.put(v, Integer.valueOf(gk.getInt(1)));
                close(gk);
                ins++;
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando " + tabela + ": " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabelaDestino() + " WHERE id > " + idsFixos(),
            "rollback " + getNome());
    }
}
