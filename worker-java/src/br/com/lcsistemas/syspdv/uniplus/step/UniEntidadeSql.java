package br.com.lcsistemas.syspdv.uniplus.step;

/**
 * O SELECT da {@code entidade}, compartilhado pelo cliente e pelo fornecedor — a mesma tabela
 * serve os dois, separada pelas colunas {@code cliente} e {@code fornecedor}.
 *
 * <p>A cidade vem resolvida já no SQL: {@code entidade.idcidade} aponta para {@code cidade.id},
 * e o que o LC precisa é o {@code cidade.codigo}, que <b>é o código IBGE</b> (7 dígitos nas 5.565
 * linhas, igual ao {@code codigoibge} em todas — medido em 26/11/2026). O nome da cidade e a
 * sigla do estado vêm junto só como segunda tentativa, para a base que chegar com
 * {@code idcidade} zerado.
 */
final class UniEntidadeSql {

    private UniEntidadeSql() { }

    static final String SELECT =
          "SELECT e.id, e.codigo, e.nome, e.razaosocial, e.cnpjcpf, e.inscricaoestadual, e.rg,"
        + "       e.nascimento, e.endereco, e.numeroendereco, e.complemento, e.bairro, e.cep,"
        + "       e.telefone, e.celular, e.fax, e.email, e.nomecontato, e.telefonecontato,"
        + "       e.datacadastro, e.limitecredito, e.pai, e.mae, e.inativo,"
        + "       c.codigo AS ibge, c.nome AS cidade_nome, uf.codigo AS uf"
        + "  FROM entidade e"
        + "  LEFT JOIN cidade c ON c.id = e.idcidade"
        + "  LEFT JOIN estado uf ON uf.id = c.idestado";
}
