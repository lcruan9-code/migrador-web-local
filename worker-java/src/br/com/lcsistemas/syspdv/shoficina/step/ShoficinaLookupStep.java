package br.com.lcsistemas.syspdv.shoficina.step;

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
 * Base dos cadastros de apoio do SHOFICINA — categoria, subcategoria, fabricante e unidade.
 *
 * <p>Os quatro têm a mesma forma: o valor é <b>texto solto dentro de {@code ITENS}</b>, não
 * existe tabela própria na origem. Cada um lê os valores distintos de uma coluna, cria o
 * cadastro no LC e deixa um mapa {@code texto (maiúsculo) → id} para o
 * {@link ShoficinaProdutoStep} resolver a FK.
 *
 * <p><b>Nesta base de referência os quatro vêm quase vazios</b> — {@code GRUPO},
 * {@code SUBGRUPO} e {@code FABRICANTE} são <b>nulos nos 193 itens</b>, e só {@code UNIDADE}
 * tem conteúdo (11 siglas). Um step que insere zero linhas <b>não é erro</b>: é o que a
 * origem tem. O log diz quantos valores distintos foram encontrados justamente para que
 * isso não pareça defeito na hora de conferir.
 */
abstract class ShoficinaLookupStep extends StepBase {

    /** A tabela de destino no LC (ex.: {@code categoria}). */
    protected abstract String tabela();
    /** Quantas linhas o LC já traz de fábrica nessa tabela (contrato §2). */
    protected abstract int fixos();
    /** A coluna de {@code ITENS} que alimenta o cadastro. */
    protected abstract String coluna();
    /** A chave do mapa no contexto. */
    protected abstract String chaveMapa();
    /** O INSERT, com um único {@code ?} para o nome. */
    protected abstract String insert();
    /** O tamanho da coluna de nome no destino. */
    protected abstract int tamanhoNome();

    /** Cadastros que o LC já tem e que devem ser reaproveitados em vez de duplicados. */
    protected Map<String, Integer> jaExistentes(Connection my) {
        return new HashMap<String, Integer>();
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas." + tabela() + " WHERE id > " + fixos());
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela() + " AUTO_INCREMENT = "
            + (fixos() + 1), "reset AI " + tabela());

        Map<String, Integer> mapa = jaExistentes(my);
        int reaproveitados = mapa.size();
        int ins = 0, err = 0, distintos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT TRIM(" + coluna() + ") AS VALOR "
                + "FROM " + ShUtil.ORIGEM + ".itens "
                + "WHERE " + coluna() + " IS NOT NULL AND TRIM(" + coluna() + ") <> '' "
                + "ORDER BY 1");

            pst = prepararInsert(my, insert(), Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String valor = ShUtil.txt(rs.getString("VALOR"));
                if (valor.isEmpty()) continue;
                distintos++;
                // A chave é maiúscula porque a origem mistura caixa: na unidade há "UN" e
                // "un" no mesmo cadastro, e seriam duas unidades diferentes no LC.
                String chave = valor.toUpperCase();
                if (mapa.containsKey(chave)) continue;
                try {
                    pst.setString(1, fit(valor, tamanhoNome()));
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
                "Erro lendo " + coluna() + " de itens: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] " + distintos + " valor(es) distinto(s) em ITENS."
            + coluna() + "; " + ins + " criado(s), " + reaproveitados + " ja existia(m) no LC.");
        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabela() + " WHERE id > " + fixos(),
            "rollback " + tabela());
    }
}
