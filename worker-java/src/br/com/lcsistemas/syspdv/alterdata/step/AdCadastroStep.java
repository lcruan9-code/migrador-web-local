package br.com.lcsistemas.syspdv.alterdata.step;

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
 * Os cadastros auxiliares do ALTERDATA SHOP — unidade, categoria, NCM e CEST.
 *
 * <p>Diferente de outros sistemas, aqui <b>unidade e grupo têm tabela própria</b>
 * ({@code wshop.unidade}, {@code wshop.grupo}, {@code wshop.familia}); já NCM e CEST moram
 * dentro do produto ({@code produto.cdipi} e {@code produto.cest}). Por isso cada step diz de
 * qual consulta sai o seu valor, em vez de todos varrerem a mesma tabela.
 *
 * <p>Cada um deixa no contexto um mapa chave&rarr;id para o {@link AdProdutoStep} ligar. A
 * chave é o <b>id da origem</b> quando existe tabela própria (o produto aponta por
 * {@code idunidade}/{@code idgrupo}) e o <b>valor normalizado</b> quando o dado vem de dentro
 * do produto (NCM e CEST).
 */
abstract class AdCadastroStep extends StepBase {

    /** A tabela do LC que recebe, e quantas linhas ela já traz de fábrica. */
    abstract String tabelaDestino();
    abstract int registrosFixos();
    abstract String chaveMapa();
    abstract String colunas();
    abstract String valores();

    /**
     * A consulta na origem. Precisa devolver duas colunas: a <b>chave</b> do mapa e o
     * <b>valor</b> a cadastrar — nessa ordem.
     */
    abstract String consultaOrigem();

    /** Normaliza o valor lido; devolver "" descarta a linha. */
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

        Map<String, Integer> jaExistem = reaproveitaExistentes()
                ? AdUtil.jaExistem(my, tabela, colunaNome())
                : new LinkedHashMap<String, Integer>();

        // chave da origem -> valor normalizado
        Map<String, String> itens = coletar(ctx);
        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        // valor normalizado -> id gravado, para não inserir o mesmo nome duas vezes
        Map<String, Integer> porValor = new LinkedHashMap<String, Integer>(jaExistem);

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas." + tabela + "(" + colunas() + ") VALUES (" + valores() + ")",
                Statement.RETURN_GENERATED_KEYS);
            for (Map.Entry<String, String> e : itens.entrySet()) {
                String valor = e.getValue();
                Integer id = porValor.get(valor);
                if (id != null) { mapa.put(e.getKey(), id); continue; }
                try {
                    Object[] v = valoresDe(valor);
                    for (int i = 0; i < v.length; i++) {
                        if (v[i] instanceof Double) pst.setDouble(i + 1, ((Double) v[i]).doubleValue());
                        else pst.setString(i + 1, v[i] == null ? "" : String.valueOf(v[i]));
                    }
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        id = Integer.valueOf(gk.getInt(1));
                        porValor.put(valor, id);
                        mapa.put(e.getKey(), id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException ex) {
                    LOG.warning("[" + getNome() + "] " + valor + ": " + ex.getMessage());
                    guardarAmostraErro(ctx, tabela + " " + valor + " -> " + ex.getMessage());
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

    /** Os valores distintos da origem, já normalizados, na ordem em que aparecem. */
    private Map<String, String> coletar(MigracaoContext ctx) throws MigracaoException {
        Map<String, String> itens = new LinkedHashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(consultaOrigem());
            while (rs.next()) {
                String chave = rs.getString(1);
                if (chave == null || chave.trim().isEmpty()) continue;
                String valor = normalizar(rs.getString(2));
                if (valor.isEmpty() || itens.containsKey(chave.trim())) continue;
                itens.put(chave.trim(), valor);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo a origem: " + e.getMessage(), e);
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
