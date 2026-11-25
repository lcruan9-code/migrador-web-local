package br.com.lcsistemas.syspdv.erpretaguarda.step;

/**
 * Quais dos três telefones da {@code PESSOA} vão para quais campos do LC.
 *
 * <p><b>O script do setor errava aqui, e errava feio nesta base.</b> Ele fixava
 * {@code fone1 → tel_comercial}, {@code celular1 → telefone}, {@code whatsapp → fax}. Medido em
 * 24/11/2026 nas 361 pessoas da base de referência:
 *
 * <ul>
 *   <li>{@code FONE1} preenchido em <b>0</b> (2 vazios, 359 nulos);</li>
 *   <li>{@code CELULAR1} preenchido em <b>3</b>;</li>
 *   <li>{@code WHATSAPP} preenchido em <b>153</b>.</li>
 * </ul>
 *
 * <p>Com o mapeamento do script, <b>150 clientes teriam o único telefone que possuem guardado no
 * campo FAX</b> — invisível para quem vai cobrar. Aqui a coluna de destino não é escolhida pelo
 * nome da coluna de origem, e sim por <b>ordem de utilidade</b>: o primeiro número que existir vai
 * para {@code telefone}, o segundo para {@code tel_comercial}/{@code fax}, e o terceiro também. A
 * observação guarda os três com o nome original, para ninguém perder a rastreabilidade.
 */
final class ErpRetTelefones {

    private ErpRetTelefones() { }

    /**
     * Devolve sempre 3 posições, na ordem em que o LC deve preenchê-las, já sem os vazios no meio.
     *
     * @param celular  {@code PESSOA.CELULAR1}
     * @param whatsapp {@code PESSOA.WHATSAPP}
     * @param fone     {@code PESSOA.FONE1}
     * @return {@code [principal, secundario, terceiro]} — posições sem número vêm como "".
     */
    static String[] escolher(String celular, String whatsapp, String fone) {
        String[] candidatos = { trim(celular), trim(whatsapp), trim(fone) };
        String[] r = { "", "", "" };
        int i = 0;
        for (String c : candidatos) {
            if (c.isEmpty()) continue;
            // o mesmo numero em duas colunas nao ocupa dois campos do LC
            if (c.equals(r[0]) || c.equals(r[1])) continue;
            r[i++] = c;
            if (i == r.length) break;
        }
        return r;
    }

    private static String trim(String v) {
        return v == null ? "" : v.trim();
    }
}
