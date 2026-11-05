package br.com.lcsistemas.syspdv.supernet.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * SUPERNET ({@code supernet_produtos.und}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p><b>A unidade não vem da tabela de unidades.</b> {@code supernet_unidades} existe mas tem
 * <b>1 linha</b> nesta base, e o produto não aponta para ela por id: {@code supernet_produtos.und}
 * é a própria sigla, {@code varchar(3)}. Então a lista sai do produto, como no script do setor
 * ({@code select und ... from supernet_produtos ... group by und}), e a tabela de unidades só
 * serve para pegar o nome por extenso quando existe.
 *
 * <p>O destino já vem com <b>36</b> unidades de fábrica (contrato §2): este step só acrescenta as
 * que faltam e reaproveita as existentes, casando por {@code descricao}.
 *
 * <h3>As siglas tortas não são corrigidas</h3>
 *
 * <p>Medido nesta base: 24 siglas distintas, e a maioria das raras parece erro de digitação de
 * UND — UND 6.115, UMD 75, UM 38, UN 23, UNT 18, KG 17, vazio 5, UUN 3, " UN" 3, ND 2, UNA 2, e
 * MUD/AUN/MU/UBD/UNN/UNR/UNE/UNG/UNF com 1 cada. O script do setor tem uma lista enorme de
 * {@code if(und='...','UN',...)} para o cliente dele, com os lixos daquela base.
 *
 * <p>Aqui <b>não se adivinha</b>: "UMD" pode ser erro de UND em 75 produtos, mas também pode ser
 * uma unidade que o lojista usa. Trocar seria inventar dado que a origem não tem, e o contrato
 * manda migrar como está quando o defeito é da origem. Só o vazio vira {@code UN}, porque produto
 * sem unidade não entra no PDV — isso o script também faz. A lista fica no log para o operador
 * decidir depois, no cadastro do LC, que é onde dá para conferir produto a produto.
 */
public class SupernetUnidadeStep extends StepBase {

    static final String CHAVE_MAPA = "mapaUnidadeSupernet";

    /** {@code unidade.descricao} é varchar(10) no destino; a origem entrega no máximo 3. */
    private static final int MAX_DESC = 10;

    /** Produto sem unidade não entra no PDV; o script do setor usa a mesma. */
    private static final String UNIDADE_PADRAO = "UN";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, String> nomePorSigla = carregarNomes(pg);

        Set<String> existentes = new HashSet<String>();
        Statement se = null; ResultSet re = null;
        try {
            se = my.createStatement();
            re = se.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (re.next()) {
                String d = re.getString(1);
                if (d != null) existentes.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[SupernetUnidadeStep] existentes: " + e.getMessage());
        } finally { close(re); close(se); }

        // LinkedHashMap só para o log sair na ordem em que a origem entregou.
        Map<String, Integer> usoPorSigla = new LinkedHashMap<String, Integer>();
        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT COALESCE(und, '') AS und, COUNT(*) AS qtd FROM supernet_produtos "
                + "WHERE " + SnUtil.VIVO + " GROUP BY 1 ORDER BY 2 DESC");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 1, CURRENT_TIMESTAMP, '1')");

            while (rs.next()) {
                String sigla = normalizar(rs.getString("und"));
                Integer antes = usoPorSigla.get(sigla);
                usoPorSigla.put(sigla, Integer.valueOf(
                    (antes == null ? 0 : antes.intValue()) + rs.getInt("qtd")));
                if (existentes.contains(sigla)) continue;
                existentes.add(sigla);

                String nome = SnUtil.s(nomePorSigla.get(sigla));
                pst.setString(1, fit(sigla, MAX_DESC));
                pst.setString(2, fit(nome.isEmpty() ? sigla : nome, 30));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_produtos.und: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[SupernetUnidadeStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[SupernetUnidadeStep] inseridas=" + ins + " siglas da origem="
            + usoPorSigla.size() + " " + usoPorSigla);
        contarInseridos(ctx, ins);
    }

    /** A sigla como ela vai para o LC: sem espaço, maiúscula, e vazio vira UN. */
    static String normalizar(String und) {
        String t = SnUtil.s(und).toUpperCase();
        return t.isEmpty() ? UNIDADE_PADRAO : t;
    }

    /** Nome por extenso de {@code supernet_unidades}, quando a tabela tiver algo. */
    private Map<String, String> carregarNomes(Connection pg) {
        Map<String, String> nomes = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT und, nome FROM supernet_unidades WHERE " + SnUtil.VIVO);
            while (rs.next()) {
                String sigla = normalizar(rs.getString(1));
                String nome  = SnUtil.s(rs.getString(2));
                if (!nome.isEmpty()) nomes.put(sigla, nome);
            }
        } catch (SQLException e) {
            LOG.warning("[SupernetUnidadeStep] supernet_unidades indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return nomes;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
            "rollback SupernetUnidadeStep");
    }
}
