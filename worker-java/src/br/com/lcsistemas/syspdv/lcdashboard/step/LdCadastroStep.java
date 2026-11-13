package br.com.lcsistemas.syspdv.lcdashboard.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base dos três cadastros de apoio do LC DASHBOARD: categoria, subcategoria e fabricante.
 *
 * <p>Os três têm exatamente a mesma forma na origem — {@code (id, id_sincronizacao, nome,
 * ativo, ...)} — e o mesmo destino: uma tabela do LC com {@code nome} e as linhas de fábrica
 * preservadas. Por isso vivem numa classe só: três cópias de trinta linhas garantiriam que uma
 * correção fosse aplicada duas vezes e esquecida na terceira.
 *
 * <p><b>O 'PADRAO' não migra.</b> O script do setor filtra {@code nome not in ('PADRAO')}, e
 * com razão: é o nome do registro de fábrica que o LC já tem. Medido na base de referência
 * {@code db_23012} em 13/11/2026, as três tabelas têm <b>uma linha só, e ela é a 'PADRAO'</b> —
 * ou seja, nesta base os três steps inserem ZERO, e os 645 produtos caem nos padrões do LC.
 * Isso é o resultado certo, não step quebrado. O código existe completo para o cliente que
 * tiver cadastro de verdade.
 *
 * <p>Cada step publica no contexto o mapa {@code id da origem → id do LC}, com chave própria
 * do sistema, para o {@link LdProdutoStep} resolver as FKs sem reconsultar.
 */
abstract class LdCadastroStep extends StepBase {

    /** Nome do registro de fábrica do LC; nunca vem da origem. */
    private static final String PADRAO = "PADRAO";

    /** Tabela na origem (schema restaurado do dump). */
    abstract String tabelaOrigem();

    /** Tabela no destino, dentro de lc_sistemas. */
    abstract String tabelaDestino();

    /** Quantas linhas o LC já traz de fábrica — o DELETE nunca passa disso. */
    abstract int linhasDeFabrica();

    /** Chave do mapa id-origem → id-LC no contexto. */
    abstract String chaveMapa();

    /** O INSERT no destino; o parâmetro 1 é sempre o nome. */
    abstract String sqlInsert();

    /** Tamanho da coluna `nome` no destino, conferido no banco_novo.sql. */
    abstract int tamanhoNome();

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem  = ctx.getOrigemConn();
        Connection destino = ctx.getDestinoConn();

        exec(destino, "DELETE FROM lc_sistemas." + tabelaDestino()
            + " WHERE id > " + linhasDeFabrica());

        // nome(UPPER) → id do LC. Começa com o que já existe (as linhas de fábrica) para o
        // cadastro da origem que repete um nome do LC reaproveitar a linha em vez de duplicar.
        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = destino.createStatement();
            rs = st.executeQuery("SELECT id, nome FROM lc_sistemas." + tabelaDestino());
            while (rs.next()) {
                String n = rs.getString(2);
                if (n != null && !n.trim().isEmpty()) porNome.put(n.trim().toUpperCase(), rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo lc_sistemas." + tabelaDestino() + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        Map<Integer, Integer> mapa = new LinkedHashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement stO = null; ResultSet rsO = null;
        try {
            pst = destino.prepareStatement(sqlInsert(), Statement.RETURN_GENERATED_KEYS);
            stO = origem.createStatement();
            rsO = stO.executeQuery("SELECT id, nome FROM " + tabelaOrigem());
            while (rsO.next()) {
                int codigo = rsO.getInt("id");
                String nome = rsO.getString("nome");
                String chave = nome == null ? "" : nome.trim().toUpperCase();

                if (chave.isEmpty() || PADRAO.equals(chave)) { ign++; continue; }

                Integer jaExiste = porNome.get(chave);
                if (jaExiste != null) { mapa.put(codigo, jaExiste); ign++; continue; }

                try {
                    pst.setString(1, fit(nome.trim(), tamanhoNome()));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        int novo = gk.getInt(1);
                        mapa.put(codigo, novo);
                        porNome.put(chave, novo);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, tabelaDestino() + " id=" + codigo + " → " + e.getMessage());
                }
            }
            destino.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + tabelaOrigem() + ": " + e.getMessage(), e);
        } finally { close(rsO); close(stO); close(pst); }

        LOG.info("[LcDashboard] " + tabelaDestino() + ": " + ins + " inserido(s), "
            + ign + " ignorado(s) (vazio, 'PADRAO' ou já existente no LC).");
        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabelaDestino() + " WHERE id > " + linhasDeFabrica(),
            "rollback " + getNome());
    }
}
