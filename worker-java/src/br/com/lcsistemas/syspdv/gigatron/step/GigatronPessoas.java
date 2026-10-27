package br.com.lcsistemas.syspdv.gigatron.step;

/**
 * GIGATRON — a consulta de pessoa, compartilhada pelo cliente e pelo fornecedor.
 *
 * <p>Os dois leem exatamente a mesma tabela ({@code PESSOAS} ⋈ {@code PESSOAS_ENDERECOS});
 * o que muda é só a flag do papel. Ficar num lugar só evita que um deles deixe de castar
 * uma coluna para OCTETS e quebre sozinho num cliente com byte estranho.
 *
 * <p><b>Por que tudo em OCTETS:</b> esta base tem texto que o Firebird se recusa a
 * transliterar para WIN-1252 no fetch (ISC 335544565). O {@code CAST} evita a conversão no
 * servidor e {@link br.com.lcsistemas.syspdv.step.StepBase#octets} decodifica os bytes com
 * um WIN-1252 leniente.
 *
 * <p>O {@code LEFT JOIN} com o endereço é externo de propósito: 14 das 1.006 pessoas não
 * têm linha em {@code PESSOAS_ENDERECOS}, e perder o cadastro por falta de endereço seria
 * pior que trazê-lo sem endereço.
 */
final class GigatronPessoas {

    private GigatronPessoas() { }

    /** Um {@code CAST(... CHARACTER SET OCTETS)} com apelido igual ao nome da coluna. */
    private static String oct(String alias, String coluna, int tamanho) {
        return "CAST(" + alias + "." + coluna + " AS VARCHAR(" + tamanho
             + ") CHARACTER SET OCTETS) AS " + coluna;
    }

    /**
     * O SELECT completo de pessoa.
     *
     * @param filtroPapel a condição que escolhe o papel, por exemplo
     *                    {@code "p.FLAG_CLIENTE = 1"}.
     */
    static String sql(String filtroPapel) {
        return "SELECT p.COD_PESSOA, p.DATA_CADASTRO, "
             + oct("p", "RAZAO_SOCIAL", 60)     + ", "
             + oct("p", "NOME_FANTASIA", 60)    + ", "
             + oct("p", "CNPJ_CPF", 14)         + ", "
             + oct("p", "RG", 14)               + ", "
             + oct("p", "INSCR_ESTADUAL", 30)   + ", "
             + oct("p", "INSCR_MUNICIPAL", 14)  + ", "
             + oct("p", "SUFRAMA", 9)           + ", "
             + oct("p", "EMAIL", 60)            + ", "
             + oct("p", "OBS_PESSOA", 80)       + ", "
             + oct("e", "ENDERECO", 40)         + ", "
             + oct("e", "NUMERO", 10)           + ", "
             + oct("e", "COMPLEMENTO", 50)      + ", "
             + oct("e", "BAIRRO", 60)           + ", "
             + oct("e", "CEP", 8)               + ", "
             + oct("e", "COD_MUNIC", 7)         + ", "
             + oct("e", "TELEFONE", 15)         + ", "
             + oct("e", "FAX", 15)              + ", "
             + oct("e", "CELULAR", 15)          + ", "
             + oct("e", "PONTO_REFERENCIA", 150)
             + " FROM " + GigatronClienteStep.TABELA + " p"
             + " LEFT JOIN " + GigatronClienteStep.TABELA_END + " e"
             + " ON e.COD_PESSOA = p.COD_PESSOA AND e.FLAG_PRINCIPAL = 1"
             + " WHERE " + filtroPapel
             + " ORDER BY p.COD_PESSOA";
    }

    /**
     * O destino não tem coluna de complemento no cliente nem no fornecedor; juntar com o
     * ponto de referência é o que não perde o dado.
     */
    static String referencia(String complemento, String pontoReferencia) {
        String c = GigatronUtil.s(complemento);
        String p = GigatronUtil.s(pontoReferencia);
        if (c.isEmpty()) return p;
        if (p.isEmpty()) return c;
        return c + " - " + p;
    }
}
