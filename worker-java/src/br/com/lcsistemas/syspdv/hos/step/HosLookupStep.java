package br.com.lcsistemas.syspdv.hos.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Base dos quatro cadastros de apoio do HOS — categoria, subcategoria, fabricante e unidade.
 *
 * <p>Os quatro têm a mesma forma: o valor é <b>texto solto dentro de {@code PRODUTOS}</b>
 * ({@code GRUPO}, {@code CLASSIFICACAO}, {@code FABRICANTE} e {@code UNIDADE}). A origem até
 * tem tabelas {@code GRUPO} (21 linhas), {@code CATEGORIA} (76) e {@code FABRICANTE} (1.230),
 * mas o produto não aponta para elas por id — guarda o nome. Quem manda é o texto do produto,
 * como no script do setor.
 *
 * <p>Cada subclasse lê os valores distintos de uma coluna, cria o cadastro no LC e deixa um
 * mapa {@code texto normalizado → id} para o {@link HosProdutoStep} resolver a FK.
 *
 * <p><b>A chave do mapa é normalizada</b> (sem acento, maiúscula, espaço colapsado). A base
 * medida tem "ÁGUA E BEBIDAS" com acento e mistura de caixa; sem normalizar, o mesmo grupo
 * entraria duas vezes no cadastro do cliente.
 */
abstract class HosLookupStep extends StepBase {

    /** A tabela de destino no LC (ex.: {@code categoria}). */
    protected abstract String tabela();
    /** Quantas linhas o LC já traz de fábrica nessa tabela (contrato §2). */
    protected abstract int fixos();
    /** A coluna de {@code PRODUTOS} que alimenta o cadastro. */
    protected abstract String coluna();
    /** A chave do mapa no contexto. */
    protected abstract String chaveMapa();
    /** O INSERT, com um único {@code ?} para o nome. */
    protected abstract String insert();
    /** O tamanho da coluna de nome no destino. */
    protected abstract int tamanhoNome();

    /** Se o nome vai para o destino em maiúsculas (o script do setor faz isso em 3 dos 4). */
    protected boolean gravaEmMaiusculas() { return true; }

    /**
     * Valores que a origem usa como "não informado" e que não viram cadastro.
     * Comparados já normalizados — acento e caixa não contam.
     */
    protected Set<String> excluidos() { return Collections.emptySet(); }

    /** Cadastros que o LC já tem e que devem ser reaproveitados em vez de duplicados. */
    protected Map<String, Integer> jaExistentes(Connection my) {
        return new HashMap<String, Integer>();
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas." + tabela() + " WHERE id > " + fixos());
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela() + " AUTO_INCREMENT = "
            + (fixos() + 1), "reset AI " + tabela());

        Map<String, Integer> mapa = jaExistentes(my);
        int reaproveitados = mapa.size();
        Set<String> fora = new HashSet<String>(excluidos());

        int ins = 0, err = 0, distintos = 0, ignorados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT TRIM(" + coluna() + ") AS VALOR "
                + "FROM PRODUTOS "
                + "WHERE " + coluna() + " IS NOT NULL AND TRIM(" + coluna() + ") <> '' "
                + "ORDER BY 1");

            pst = prepararInsert(my, insert(), Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String valor = HosUtil.txt(rs.getString("VALOR"));
                if (valor.isEmpty()) continue;
                distintos++;

                String chave = HosUtil.normalizar(valor);
                if (fora.contains(chave)) { ignorados++; continue; }
                if (mapa.containsKey(chave)) continue;

                try {
                    pst.setString(1, fit(gravaEmMaiusculas() ? valor.toUpperCase() : valor,
                                         tamanhoNome()));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, tabela() + " " + valor + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo PRODUTOS." + coluna() + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] " + distintos + " valor(es) distinto(s) em PRODUTOS."
            + coluna() + "; " + ins + " criado(s), " + reaproveitados
            + " ja existia(m) no LC, " + ignorados + " descartado(s) por serem marcador de "
            + "'nao informado'.");
        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ignorados);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabela() + " WHERE id > " + fixos(),
            "rollback " + tabela());
    }
}
