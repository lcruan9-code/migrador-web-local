package br.com.lcsistemas.syspdv.facilsistemas.step;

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
 * Os cadastros auxiliares do FACIL SISTEMAS &mdash; unidade, categoria, subcategoria,
 * fabricante, NCM e CEST.
 *
 * <p>Aqui quase tudo tem <b>tabela própria</b> na origem, ao contrário dos sistemas em que a
 * unidade é texto dentro do produto: {@code UNIDADES} (32), {@code DEPARTAMENTOS} (3),
 * {@code SUBGRUPOS} (6) e, para fabricante, a própria {@code FORNECEDORES}. NCM e CEST moram
 * dentro do produto ({@code PRODUTOS.NCM_NCM}, {@code .PRODUTO_CEST}).
 *
 * <p>A chave do mapa é sempre <b>o que o produto guarda</b>: o id da tabela quando há tabela
 * própria ({@code PRODUTOS.UNIDADES_ID}, {@code .DEPARTAMENTOS_ID}, {@code .SUBGRUPOS_ID},
 * {@code .FABRICANTES_ID}) e o valor normalizado quando o dado vem de dentro do produto.
 */
abstract class FsCadastroStep extends StepBase {

    /** A tabela do LC que recebe, e quantas linhas ela já traz de fábrica. */
    abstract String tabelaDestino();
    abstract int registrosFixos();
    abstract String chaveMapa();
    abstract String colunas();
    abstract String valores();

    /**
     * A consulta na origem. Precisa devolver a <b>chave</b> do mapa na coluna 1 e o
     * <b>valor</b> a cadastrar na coluna 2. Uma coluna 3, quando {@link #temExtra()}, vira o
     * {@code extra} que chega em {@link #valoresDe(String, String)}.
     */
    abstract String consultaOrigem();

    /** Normaliza o valor lido; devolver "" descarta a linha. */
    abstract String normalizar(String bruto);

    /**
     * A chave sob a qual o id gravado entra no mapa.
     *
     * <p>Por padrão é o que a coluna 1 trouxe — o id da tabela de origem, que é o que o
     * produto guarda. Quando o cadastro vem de dentro do produto (NCM, CEST) a coluna 1 é o
     * próprio valor em bruto, e aí a chave tem que ser a forma <b>normalizada</b>: é ela que
     * o {@link FsProdutoStep} usa na busca, e um {@code '3306.10.00'} na origem não casaria
     * com o {@code '33061000'} do mapa.
     */
    String chaveDe(String chaveBruta, String valorNormalizado) { return chaveBruta.trim(); }

    /** Quando o cadastro reaproveita o que o LC já traz (a unidade tem 36 de fábrica). */
    boolean reaproveitaExistentes() { return false; }
    /** A coluna do destino que guarda o nome, para o reaproveitamento. */
    String colunaNome() { return "nome"; }
    /** Quando a consulta traz uma terceira coluna (a unidade traz o multiplicador). */
    boolean temExtra() { return false; }

    /** O que vai no INSERT, na ordem de {@link #colunas()}. */
    Object[] valoresDe(String valor, String extra) { return new Object[]{ fit(valor, 45) }; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        String tabela = tabelaDestino();
        int fixos = registrosFixos();

        exec(my, "DELETE FROM lc_sistemas." + tabela + " WHERE id > " + fixos);
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela + " AUTO_INCREMENT = " + (fixos + 1),
                   "reset AI " + tabela);

        Map<String, Integer> jaExistem = reaproveitaExistentes()
                ? FsUtil.jaExistem(my, tabela, colunaNome())
                : new LinkedHashMap<String, Integer>();

        // chave da origem -> { valor normalizado, extra }
        Map<String, String[]> itens = coletar(ctx);
        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        // valor normalizado -> id gravado, para não inserir o mesmo nome duas vezes
        Map<String, Integer> porValor = new LinkedHashMap<String, Integer>(jaExistem);

        int ins = 0, err = 0, reusados = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas." + tabela + "(" + colunas() + ") VALUES (" + valores() + ")",
                Statement.RETURN_GENERATED_KEYS);
            for (Map.Entry<String, String[]> e : itens.entrySet()) {
                String valor = e.getValue()[0];
                Integer id = porValor.get(valor);
                if (id != null) { mapa.put(e.getKey(), id); reusados++; continue; }
                try {
                    Object[] v = valoresDe(valor, e.getValue()[1]);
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

        // Cadastro que nasce vazio quase sempre e um WHERE que nao casou nada (contrato secao 4).
        LOG.info("[" + getNome() + "] " + itens.size() + " valor(es) distinto(s) na origem, "
               + ins + " inserido(s), " + reusados + " reaproveitado(s) do que o LC ja' tinha.");

        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Os valores distintos da origem, já normalizados, na ordem em que aparecem. */
    private Map<String, String[]> coletar(MigracaoContext ctx) throws MigracaoException {
        Map<String, String[]> itens = new LinkedHashMap<String, String[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(consultaOrigem());
            while (rs.next()) {
                String chave = rs.getString(1);
                if (chave == null || chave.trim().isEmpty()) continue;
                String valor = normalizar(rs.getString(2));
                if (valor.isEmpty()) continue;
                String chaveMapa = chaveDe(chave, valor);
                if (chaveMapa.isEmpty() || itens.containsKey(chaveMapa)) continue;
                String extra = "";
                if (temExtra()) {
                    String x = rs.getString(3);
                    extra = x == null ? "" : x.trim();
                }
                itens.put(chaveMapa, new String[]{ valor, extra });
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
