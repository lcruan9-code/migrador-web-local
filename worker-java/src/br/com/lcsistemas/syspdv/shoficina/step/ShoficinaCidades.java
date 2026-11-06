package br.com.lcsistemas.syspdv.shoficina.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve cidade e estado do SHOFICINA <b>por nome e UF</b>, sem acento e sem caixa.
 *
 * <p>A origem não tem código IBGE: {@code CLIENTES} e {@code FORNECEDORES} guardam
 * {@code CIDADE} e {@code UF} como texto livre, digitado pelo balcão ao longo de quase vinte
 * anos. Medido nos 4.873 clientes — um único município, Conceição do Jacuípe, aparece em
 * <b>mais de dez grafias</b>:
 *
 * <pre>
 *   CONCEICAO DO JACUIPE 171 | CONCEIÇÃO DO JACUIPE 66 | Conceição do Jacuipe 46
 *   Conceição do Jacuípe 15  | conceição do jacuipe 3  | CONCEIÇAO DO JACUIPE 2 …
 * </pre>
 *
 * <p>São <b>322 linhas</b> para esse único município, somando as quinze grafias. E vale
 * notar como se chega a esse número: um {@code LIKE '%JACUI%'} acha só <b>307</b>, porque as
 * 15 linhas escritas {@code JACUÍPE}, com o <b>í</b> acentuado, não casam. O próprio jeito
 * de contar o problema já precisa da normalização que esta classe faz.
 *
 * <p>A UF vem {@code BA} (332), {@code Ba} (51) e {@code ba} (4). Comparar o texto cru com a
 * tabela {@code cidades} do LC — que grava "Conceicao do Jacuipe", sem acento e em caixa
 * mista — acharia <b>uma</b> dessas formas e mandaria o resto para a cidade padrão.
 *
 * <p>O que a normalização <b>não</b> resolve, de propósito: abreviação
 * ({@code CONC. DO JACUIPE}, 8 linhas) e erro de digitação ({@code CONCEIÃO DO JACUIPE},
 * {@code CONCEIÇÃO DO JACUIUPE}). Adivinhar qual município alguém quis escrever é inventar
 * cadastro; esses caem no padrão escolhido no portal, que é o comportamento esperado.
 *
 * <p>Vale lembrar o tamanho do problema nesta base: <b>4.435 dos 4.873 clientes não têm
 * cidade nenhuma</b>, então a imensa maioria vai para o padrão de qualquer forma.
 */
final class ShoficinaCidades {

    /** Logger próprio: esta classe não é um step, então não herda o do {@code StepBase}. */
    private static final Logger LOG = Logger.getLogger(ShoficinaCidades.class.getName());

    private final Map<String, int[]> porNomeUf = new HashMap<String, int[]>();
    private final int cidadeDefault;
    private final int estadoDefault;
    private int resolvidas = 0;
    private int noPadrao = 0;

    ShoficinaCidades(Connection my, int cidadeDefault, int estadoDefault, String stepNome) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, c.nome, e.id AS id_estado, e.uf "
                + "FROM lc_sistemas.cidades c "
                + "JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String chave = chave(rs.getString("nome"), rs.getString("uf"));
                if (chave.isEmpty() || porNomeUf.containsKey(chave)) continue;
                porNomeUf.put(chave, new int[] {rs.getInt("id"), rs.getInt("id_estado")});
            }
        } catch (SQLException e) {
            LOG.warning("[" + stepNome + "] lendo cidades: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        LOG.info("[" + stepNome + "] mapa de cidades por nome+UF: "
            + porNomeUf.size() + " entradas.");
    }

    private static String chave(String nome, String uf) {
        String n = ShUtil.chaveCidade(nome);
        String u = ShUtil.chaveCidade(uf);
        return (n.isEmpty() || u.isEmpty()) ? "" : n + "|" + u;
    }

    /** {@code {id_cidade, id_estado}} — o padrão do portal quando o nome não casa. */
    int[] resolver(String cidade, String uf) {
        int[] achado = porNomeUf.get(chave(cidade, uf));
        if (achado != null) { resolvidas++; return achado; }
        noPadrao++;
        return new int[] {cidadeDefault, estadoDefault};
    }

    /** Para o log do step: quantos casaram por nome e quantos caíram no padrão. */
    String resumo() {
        return resolvidas + " cidade(s) resolvida(s) por nome+UF, " + noPadrao
             + " no padrao do portal";
    }
}
