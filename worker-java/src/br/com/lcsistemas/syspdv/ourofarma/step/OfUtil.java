package br.com.lcsistemas.syspdv.ourofarma.step;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Leituras do VSM (farmácia) que se repetem em mais de um step. Nada aqui monta SQL de
 * negócio — é só leitura defensiva e os dois ajustes que a origem exige.
 */
final class OfUtil {

    private OfUtil() { }

    /**
     * Schema restaurado no container.
     *
     * <p><b>Não é o nome do script do setor.</b> O script fala em {@code ouro_farma}, que é
     * como ele batiza o banco ao restaurar à mão; o dump traz
     * {@code CREATE DATABASE `myouro`} seguido de {@code USE `myouro`}, e o {@code USE} do
     * dump sobrepõe qualquer banco padrão passado na linha de comando. Apontar para
     * {@code ouro_farma} faria todo SELECT falhar — ou pior, num banco vazio de mesmo nome,
     * a migração sairia zerada sem erro nenhum.
     */
    static final String SCHEMA = "myouro";

    /**
     * Texto aparado, com o acerto de acento que <b>só</b> esta origem precisa.
     *
     * <p>Ver {@link #txtSql} para a medição: a coluna tem dois formatos misturados. A imensa
     * maioria está certa e passa direto; os poucos que estão em UTF-8 dentro de coluna
     * cp1252 chegam ao Java como {@code DERMAGLÃ“S} e são remontados aqui.
     *
     * <p><b>Três travas para não estragar o que está certo:</b> só mexe em texto que tenha
     * {@code Ã} ou {@code Â} (a assinatura do problema); só mexe se os caracteres couberem
     * todos de volta em cp1252, sem perda (senão a extração dos bytes já seria mentira); e só
     * aceita o resultado se os bytes forem UTF-8 <b>válido</b>. Essa última trava é o que
     * salva {@code ALCOOL GEL HIG. P/ MÃOS FIXED}, medido na base: lá o {@code Ã} é seguido
     * de {@code O} ({@code c3 4f}), que não é sequência UTF-8 possível — o nome fica como
     * está, em vez de virar lixo.
     */
    static String txt(String v) {
        String s = v == null ? "" : v.trim();
        if (s.isEmpty() || (s.indexOf('Ã') < 0 && s.indexOf('Â') < 0)) return s;
        try {
            byte[] cru = s.getBytes(CP1252);
            if (!new String(cru, CP1252).equals(s)) return s;   // perdeu caractere no caminho
            String utf8 = new String(cru, "UTF-8");
            return utf8.indexOf('�') >= 0 ? s : utf8;      // não era UTF-8: devolve igual
        } catch (java.io.UnsupportedEncodingException e) {
            return s;
        }
    }

    /** O "latin1" do MySQL é, na prática, cp1252 — é onde o byte {@code 0x93} vira {@code “}. */
    private static final String CP1252 = "windows-1252";

    static String txt(ResultSet rs, String coluna) {
        try { return txt(rs.getString(coluna)); } catch (SQLException e) { return ""; }
    }

    /**
     * Expressão SQL que lê uma coluna de data desta origem <b>como texto</b>, devolvendo
     * {@code NULL} na data zero.
     *
     * <p><b>Por que não {@code rs.getDate}.</b> O VSM usa {@code '0000-00-00'} como "sem
     * data" — é o {@code DEFAULT} declarado em {@code pendentes.DATAHORAVENDA},
     * {@code fornecedores.DATAULTPEDIDO} e {@code promocoes.PROMODTINI/PROMODTFIM}. O driver
     * MySQL moderno vem com {@code zeroDateTimeBehavior=EXCEPTION}, então um
     * {@code rs.getDate} nessas colunas <b>lança</b> em vez de devolver null. Resolver na
     * origem, com {@code NULLIF}, tira o problema do Java inteiro.
     */
    static String dataSql(String expr) {
        return "DATE_FORMAT(NULLIF(" + expr + ", '0000-00-00'), '%Y-%m-%d')";
    }

    /**
     * Expressão SQL para ler uma coluna de texto desta origem: <b>a coluna crua</b>.
     *
     * <h3>Por que não tem CONVERT aqui — medido na base real, 05/11/2026</h3>
     *
     * <p>A coluna {@code produtos.NOMEPROD} tem <b>dois formatos misturados</b>. Dos 373 nomes
     * com byte fora do ASCII:
     * <ul>
     *   <li>a grande maioria está em cp1252 de <b>um byte</b> ({@code ADOÇANTE} = {@code ...41
     *       44 4f c7 41...}) e o JDBC já devolve <b>certo</b>;</li>
     *   <li>cerca de 10 estão em <b>UTF-8 guardado dentro da coluna cp1252</b>
     *       ({@code DERMAGLÓS} = {@code ...47 4c c3 93 53}) e chegam tortos:
     *       {@code DERMAGLÃ“S}.</li>
     * </ul>
     *
     * <p>A correção óbvia — {@code CONVERT(CAST(col AS BINARY) USING utf8mb4)} — conserta o
     * {@code DERMAGLÓS} e <b>destrói os outros</b>: medido pelo JDBC, ela devolve
     * {@code NULL} em <b>361 dos 373</b> nomes (e, pelo cliente {@code mysql}, trunca —
     * {@code ADOCYL ADOÇANTE} vira {@code ADOCYL ADO}). Trocar 10 nomes tortos por 361
     * destruídos é um péssimo negócio.
     *
     * <p>Por isso o SQL lê a coluna como ela é e o conserto acontece no Java, caso a caso, em
     * {@link #txt(String)} — onde dá para exigir que os bytes sejam UTF-8 válido antes de
     * aceitar a troca. Mesma família de problema do SISCOMERCIO (668 nomes tortos), com a
     * diferença de que lá a base inteira estava num formato só.
     *
     * <p>Esta função fica como o <b>ponto único</b> de mudança, se um próximo cliente do VSM
     * vier com dump coerente.
     */
    static String txtSql(String expr) {
        return expr;
    }

    /** Só os dígitos, como inteiro. Zero quando não dá para ler. */
    static int inteiro(String v) {
        String so = txt(v).replaceAll("[^0-9]", "");
        if (so.isEmpty() || so.length() > 9) return 0;
        try { return Integer.parseInt(so); } catch (NumberFormatException e) { return 0; }
    }

    /**
     * A lista de controlados que o VSM guarda em duas letras e o LC mostra por extenso.
     *
     * <p>Distribuição medida (54.415 produtos): vazio 51.552, C1 1.873, B1 440, <b>AN 200</b>,
     * A2 104, A1 77, B2 63, C2 28, A3 21, C5 20, C4 15, D1 9, e um {@code [} solto.
     *
     * <p><b>A tradução é por lista fechada, não pela primeira letra.</b> Parece tentador
     * mandar todo {@code A*} para "R. AMARELA" — e seria errado: {@code AN} são os 200
     * <b>antibióticos</b> (a origem tem até coluna {@code ANTIBIOTICO}), que vendem com
     * receita retida de controle especial, e não são psicotrópicos da lista A. Marcar
     * antibiótico como lista A é erro sanitário, não cosmético. {@code AN}, {@code D1} e o
     * {@code [} passam como vieram — melhor a sigla crua que a tarja errada.
     */
    static String portaria(String sigla) {
        String s = txt(sigla).toUpperCase();
        if (s.length() != 2) return s;
        char lista = s.charAt(0);
        char numero = s.charAt(1);
        if (numero < '1' || numero > '5') return s;      // só as listas numeradas
        if (lista == 'A' && numero <= '3') return "R. AMARELA: " + s;
        if (lista == 'B' && numero <= '2') return "R. AZUL: " + s;
        if (lista == 'C') return "R. BRANCA: " + s;
        return s;
    }

    /**
     * {@code produto.ativo} a partir de {@code produtos.SITUACAO}.
     *
     * <p>Medido: {@code 'A'} em 54.414 produtos e {@code 'X'} em <b>1</b>. O script do setor
     * não olha essa coluna e migra tudo como ativo. Aqui o produto excluído também é
     * migrado — o cliente não perde cadastro —, mas entra <b>inativo</b>, que é o que a
     * origem diz. Nenhum registro se perde por causa de um palpite.
     */
    static String ativo(String situacao) {
        return "X".equalsIgnoreCase(txt(situacao)) ? "0" : "1";
    }
}
