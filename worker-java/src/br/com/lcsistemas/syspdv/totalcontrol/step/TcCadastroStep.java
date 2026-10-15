package br.com.lcsistemas.syspdv.totalcontrol.step;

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
 * Os cadastros auxiliares do TOTAL CONTROL — unidade, categoria, fabricante, NCM e CEST.
 *
 * <p>Nenhum deles tem tabela própria que preste: a {@code UNIDADES} tem 2 linhas, a
 * {@code GRUPOPRODUTOS} tem 2 e a {@code FABRICANTES} tem 1, enquanto os valores que os
 * produtos realmente usam moram <b>dentro do próprio produto</b>, como texto
 * ({@code PRODUTOS.UNIDADE}, {@code .GRUPO}, {@code .FABRICANTE}). Por isso os cinco varrem a
 * {@code PRODUTOS} e juntam o que acham.
 *
 * <p>Cada um deixa no contexto um mapa valor→id para o {@link TcProdutoStep} ligar.
 */
abstract class TcCadastroStep extends StepBase {

    /** A tabela do LC que recebe, e quantas linhas ela já traz de fábrica. */
    abstract String tabelaDestino();
    abstract int registrosFixos();
    abstract String chaveMapa();
    abstract String colunas();
    abstract String valores();

    /** A coluna da {@code PRODUTOS} de onde sai o valor, e como normalizá-lo. */
    abstract String colunaOrigem();
    abstract String normalizar(String bruto);

    /** Quando o cadastro reaproveita o que o LC já traz (a unidade tem 36 de fábrica). */
    boolean reaproveitaExistentes() { return false; }
    /** A coluna do destino que guarda o nome, para o reaproveitamento. */
    String colunaNome() { return "nome"; }

    /** O que vai no INSERT, na ordem de {@link #colunas()}. */
    Object[] valoresDe(String valor) { return new Object[]{ fit(valor, 45) }; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        String tabela = tabelaDestino();
        int fixos = registrosFixos();

        exec(my, "DELETE FROM lc_sistemas." + tabela + " WHERE id > " + fixos);
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela + " AUTO_INCREMENT = " + (fixos + 1),
                   "reset AI " + tabela);

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        Map<String, Integer> jaExistem = reaproveitaExistentes()
                ? TcUtil.jaExistem(my, tabela, colunaNome())
                : new LinkedHashMap<String, Integer>();
        mapa.putAll(jaExistem);

        Map<String, Object[]> itens = coletar(ctx, jaExistem);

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

    /** Os valores distintos que os produtos usam, menos o que o destino já tem. */
    private Map<String, Object[]> coletar(MigracaoContext ctx, Map<String, Integer> jaExistem)
            throws MigracaoException {
        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery("SELECT " + colunaOrigem() + " FROM PRODUTOS");
            while (rs.next()) {
                String v = normalizar(rs.getString(1));
                if (v.isEmpty() || jaExistem.containsKey(v) || itens.containsKey(v)) continue;
                itens.put(v, valoresDe(v));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + colunaOrigem() + " de PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return itens;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabelaDestino() + " WHERE id > " + registrosFixos(),
            "rollback " + tabelaDestino());
    }
}
