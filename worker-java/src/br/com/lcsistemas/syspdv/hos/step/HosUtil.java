package br.com.lcsistemas.syspdv.hos.step;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Peças comuns aos steps do HOS. Sem estado, só funções.
 *
 * <p>Existe por causa de um detalhe da origem que contamina tudo: <b>no HOS, código é
 * número</b>. {@code PRODUTOS.CODIGO}, {@code COD_BARRA}, {@code CODIGO_CEST}, {@code COD_NBM},
 * {@code CLIENTES.CODIGO} e {@code FORNECE.CODIGO} são DOUBLE no Firebird. Lidos com
 * {@code getString} viram notação científica — o EAN {@code 7896026170635} volta como
 * {@code "7.896026170635E12"} e o produto não bipa no caixa.
 */
final class HosUtil {

    private HosUtil() { }

    /**
     * Os três cadastros de balcão da base, medidos em 10/11/2026: BALCAO (824), CONSUMIDOR
     * (1033) e VENDA A PRAZO (458) — este último é nome de operação, não de pessoa.
     *
     * <p>Nenhum dos três tem crediário, então excluí-los não deixa título órfão. Os outros
     * nomes da lista não existem nesta base, mas o HOS tem 10 migrações no catálogo e são os
     * apelidos de balcão que aparecem nas outras origens.
     *
     * <p><b>É comparação exata, não "começa com".</b> Um {@code startsWith("BALCAO")}
     * excluiria um cliente de verdade chamado "BALCAO DA SORTE".
     */
    private static final String[] NOMES_DE_BALCAO = {
        "BALCAO", "CLIENTE BALCAO", "CONSUMIDOR", "CONSUMIDOR FINAL",
        "VENDA A PRAZO", "VENDA A VISTA", "A VISTA", "AVISTA",
    };

    /**
     * Lê uma coluna numérica da origem como a sequência de dígitos que ela representa.
     *
     * <p>Devolve {@code ""} para nulo e para zero: no HOS o zero é como a origem grava
     * "não tem" — são 2.409 produtos sem código de barras assim.
     *
     * <p>A conversão passa por {@link BigDecimal} de propósito. Um EAN-13 cabe inteiro num
     * {@code double} (13 dígitos &lt; 2^53), então não se perde dígito aqui; o que se perde,
     * e muito, é no {@code toString()} do double.
     */
    /** Mesma leitura, pelo nome da coluna. */
    static String numeroInteiro(ResultSet rs, String coluna) throws SQLException {
        return numeroDe(rs.getObject(coluna));
    }

    static String numeroInteiro(ResultSet rs, int idx) throws SQLException {
        return numeroDe(rs.getObject(idx));
    }

    /** A conversão em si, separada do JDBC para poder ser testada com o valor na mão. */
    static String numeroDe(Object v) {
        if (v == null) return "";

        BigInteger bi;
        if (v instanceof BigDecimal)      bi = ((BigDecimal) v).toBigInteger();
        else if (v instanceof BigInteger) bi = (BigInteger) v;
        else if (v instanceof Long || v instanceof Integer || v instanceof Short) {
            bi = BigInteger.valueOf(((Number) v).longValue());
        } else if (v instanceof Number) {
            bi = BigDecimal.valueOf(((Number) v).doubleValue()).toBigInteger();
        } else {
            // Coluna de texto: tira máscara e sobra o número. Serve para as origens do HOS
            // em que o mesmo campo foi declarado VARCHAR.
            String s = v.toString().trim();
            StringBuilder dig = new StringBuilder();
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c >= '0' && c <= '9') dig.append(c);
            }
            if (dig.length() == 0) return "";
            bi = new BigInteger(dig.toString());
        }
        return bi.signum() == 0 ? "" : bi.toString();
    }

    /**
     * CEST com os 7 dígitos de volta.
     *
     * <p>Como {@code PRODUTOS.CODIGO_CEST} é DOUBLE, o zero à esquerda se perde na origem:
     * {@code 0300504} está gravado como {@code 300504}. Na base medida são 11 produtos
     * nesse caso, contra 1.507 já com 7 dígitos. Sem o zero de volta eles não casam com a
     * tabela CEST (que é VARCHAR(10) e guarda {@code 0300504}).
     *
     * <p>Devolve {@code ""} quando não há CEST — inclusive para os marcadores da origem
     * {@code 0} (NENHUM) e {@code 0000000} (NÃO INFORMADA).
     *
     * <p><b>Só 6 ou 7 dígitos viram CEST</b>, que é a regra do script do setor. Completar um
     * valor de 5 dígitos até 7 seria inventar código fiscal: a base tem casos assim
     * ({@code 17097}), e eles ficam sem CEST em vez de ganhar um que ninguém cadastrou.
     */
    static String cest7(String bruto) {
        if (bruto == null) return "";
        String d = somenteDigitos(bruto);
        if (d.isEmpty()) return "";
        // Tira zeros à esquerda para medir o número de verdade; "0000000" vira "".
        d = d.replaceFirst("^0+", "");
        if (d.length() != 6 && d.length() != 7) return "";
        return d.length() == 7 ? d : "0" + d;
    }

    /** O balcão da origem, que não se migra — o LC já tem o dele. */
    static boolean ehBalcao(String nome) {
        String n = normalizar(nome);
        if (n.isEmpty()) return false;
        for (String alvo : NOMES_DE_BALCAO) {
            if (alvo.equals(n)) return true;
        }
        return false;
    }

    /**
     * Texto da origem pronto para comparação: sem acento, sem espaço sobrando, maiúsculo.
     *
     * <p>O {@code trim} não é detalhe: várias colunas do HOS são CHAR e voltam com espaço à
     * direita ({@code 'VENCIDA  '}), o que faz igualdade simples falhar.
     */
    static String normalizar(String s) {
        if (s == null) return "";
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                       .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return n.trim().replaceAll("\\s+", " ").toUpperCase();
    }

    /** Texto da origem pronto para gravar: nunca nulo, sem espaço nas pontas. */
    static String txt(String s) {
        return s == null ? "" : s.trim();
    }

    /**
     * Resolve cidade e estado pelo <b>nome + UF</b>, que é como o HOS guarda — não há IBGE
     * nas tabelas de cliente e fornecedor.
     *
     * <p><b>A comparação ignora acento de propósito.</b> As cidades da base vêm acentuadas
     * (JUNDIAÍ, BIGUAÇU, ÁGUA FRIA, ÁLVARES MACHADO) e a tabela do LC nem sempre escreve do
     * mesmo jeito. Foi exatamente essa diferença que, no SHOFICINA, escondeu 15 clientes de
     * uma cidade só porque a busca era literal.
     *
     * <p>Devolve {@code {id_cidade, id_estado}}, caindo no padrão que o portal informou
     * quando não encontra.
     */
    static int[] resolverCidade(String cidade, String uf, int cidadeDef, int estadoDef) {
        String nome = normalizar(cidade);
        String sigla = normalizar(uf);
        if (nome.isEmpty() || sigla.isEmpty()) return new int[]{cidadeDef, estadoDef};

        int estadoId = br.com.lcsistemas.syspdv.sql.ReferenceData.getEstadoId(sigla);
        if (estadoId <= 0) return new int[]{cidadeDef, estadoDef};

        String iduf = null;
        for (String[] e : br.com.lcsistemas.syspdv.sql.ReferenceData.getEstados()) {
            if (e[0].equals(String.valueOf(estadoId))) { iduf = e[3]; break; }
        }
        if (iduf == null) return new int[]{cidadeDef, estadoDef};

        int id = br.com.lcsistemas.syspdv.sql.ReferenceData.getCidadeId(iduf, nome);
        if (id > 0) return new int[]{id, estadoId};

        // Sem acento, que é onde a busca literal falha.
        for (String[] c : cidadesDoEstado(iduf)) {
            if (normalizar(c[1]).equals(nome)) {
                return new int[]{Integer.parseInt(c[0]), estadoId};
            }
        }
        return new int[]{cidadeDef, estadoDef};
    }

    /** Cache por UF: varrer as 5.566 cidades do LC por linha de cliente seria lento. */
    private static final java.util.Map<String, java.util.List<String[]>> CIDADES_POR_UF =
        new java.util.HashMap<String, java.util.List<String[]>>();

    private static synchronized java.util.List<String[]> cidadesDoEstado(String iduf) {
        java.util.List<String[]> lista = CIDADES_POR_UF.get(iduf);
        if (lista == null) {
            lista = br.com.lcsistemas.syspdv.sql.ReferenceData.getCidadesPorIduf(iduf);
            CIDADES_POR_UF.put(iduf, lista);
        }
        return lista;
    }

    /**
     * Número da origem.
     *
     * <p><b>Aqui se usa {@code getDouble}, e não o {@code numBR} do StepBase</b> — de
     * propósito. A regra do contrato existe para origem que guarda número como texto; no HOS
     * as colunas são DOUBLE PRECISION de verdade. Passar por texto introduziria um defeito:
     * o Jaybird converte double grande em notação científica ({@code 1.0E7}), e o
     * {@code numBR} limpa o "E" e devolve {@code 1.07}. O script do setor tem até uma trava
     * para preço acima de 10 milhões, que é justamente essa faixa.
     */
    static double num(ResultSet rs, String col) {
        try {
            double v = rs.getDouble(col);
            return rs.wasNull() ? 0.0 : v;
        } catch (SQLException e) {
            return 0.0;
        }
    }

    /**
     * O estoque da linha: o saldo inteiro no produto principal, <b>zero no clone</b>.
     *
     * <p>Um produto com vários códigos de barras vira várias linhas no LC, e cada linha conta
     * como item no inventário. Se o clone levar o saldo junto, o estoque do cliente incha.
     * Foi medido na prova contra a base real em 10/11/2026: 15 linhas de clone carregavam
     * <b>1.017 unidades a mais</b> do que a origem tem.
     *
     * <p>É a mesma regra do OURO FARMA e do VELO: quem precisa do saldo é uma linha só.
     */
    static double estoqueDaLinha(double estoque, boolean principal) {
        return principal ? estoque : 0.0;
    }

    /**
     * Telefone da origem, ou vazio quando é só marcador.
     *
     * <p>O HOS grava {@code (00)00000-0000} e {@code 0} em quem não tem telefone — 23 dos 69
     * fornecedores da base estão assim. Gravar isso no LC enche o cadastro de telefone falso.
     */
    static String telefoneOuVazio(String bruto) {
        String d = somenteDigitos(bruto);
        if (d.isEmpty()) return "";
        if (d.replace("0", "").isEmpty()) return "";   // só zeros: é marcador
        return txt(bruto);
    }


    /**
     * Origem do produto para o LC ({@code produto.origem_produto}, varchar(1)): 0 nacional,
     * 1 importação direta, 2 mercado interno importado, até 8.
     *
     * <p>No HOS mora em {@code PRODUTOS.ORIGEM_CST}, INTEGER. Na BENDITA FARMA é 0 nos 65.817
     * produtos — mas é lido, não fixado: numa farmácia com importado o valor existe, e gravar
     * "nacional" por causa de uma medição feita noutro cliente seria inventar dado fiscal.
     *
     * <p>Valor fora da faixa cai em 0, que é o que o script do setor faz ao descartar qualquer
     * coisa com mais de um dígito (lá a coluna às vezes vem com um CST inteiro dentro).
     */
    static String origemProduto(int bruto) {
        return (bruto >= 0 && bruto <= 8) ? String.valueOf(bruto) : "0";
    }
    static String somenteDigitos(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }
}
