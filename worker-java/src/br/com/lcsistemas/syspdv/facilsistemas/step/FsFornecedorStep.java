package br.com.lcsistemas.syspdv.facilsistemas.step;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * FACIL SISTEMAS ({@code FORNECEDORES}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>203 cadastros na base de referência. A chave do mapa é o {@code FORNECEDORES_ID}, que é
 * por onde o contas a pagar aponta ({@code APAGAR.FORNECEDORES_ID}) — o script faz o mesmo
 * criando uma coluna {@code codigo} temporária no destino e apagando-a no fim; aqui ela não
 * precisa existir, o mapa fica em memória.
 *
 * <p><b>O {@code bairro} do LC é varchar(45) e o script alarga a coluna para 60.</b> Mexer no
 * schema do destino não é opção (contrato seção 1); o valor é ajustado e o registro
 * mantido, como manda a seção 5.
 *
 * <p>O fornecedor do LC não tem coluna de contato; ele vai para a observação, junto da marca
 * da migração. O telefone fica em {@code fone}, não na observação.
 */
public class FsFornecedorStep extends FsPessoaStep {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override String tabelaDestino() { return "fornecedor"; }
    @Override int registrosFixos()   { return FORNECEDOR_FIXOS; }
    @Override String chaveMapa()     { return FsUtil.MAPA_FORNECEDOR; }
    @Override String colunaChave()   { return "FORNECEDORES_ID"; }
    @Override String colunaNome()    { return "FORNECEDOR_NOME"; }
    @Override String colunaFonePrincipal() { return "FORNECEDOR_TELEFONE"; }

    @Override
    String consultaOrigem() {
        return "SELECT FORNECEDORES_ID, FORNECEDOR_NOME, FORNECEDOR_CPF_CNPJ, "
             + "FORNECEDOR_RG_IE, FORNECEDOR_ENDERECO, FORNECEDOR_NUMERO, FORNECEDOR_BAIRRO, "
             + "LOCALIDADE_CEP, FORNECEDOR_TELEFONE, FORNECEDOR_EMAIL, FORNECEDOR_CONTATO "
             + "FROM FORNECEDORES ORDER BY FORNECEDORES_ID";
    }

    @Override
    String insertSql() {
        return "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, "
             + "endereco, numero, bairro, cep, fone, email_site, obs, tipo, ativo, "
             + "id_cidade, id_estado, id_empresa) "
             + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")";
    }

    @Override
    void preencher(PreparedStatement pst, ResultSet rs, int[] cid) throws SQLException {
        String nome = FsUtil.upper(rs, "FORNECEDOR_NOME");
        String documento = FsUtil.txt(rs, "FORNECEDOR_CPF_CNPJ").replaceAll("[^0-9]", "");
        boolean juridica = juridica(documento);

        pst.setString(1, fit(nome, 80));
        // O script so' preenche a razao social de quem tem CNPJ, repetindo o nome.
        pst.setString(2, fit(juridica ? nome : "", 80));
        pst.setString(3, fit(documento, 19));
        pst.setString(4, fit(FsUtil.txt(rs, "FORNECEDOR_RG_IE"), 20));
        pst.setString(5, fit(FsUtil.upper(rs, "FORNECEDOR_ENDERECO"), 80));
        pst.setString(6, fit(FsUtil.txt(rs, "FORNECEDOR_NUMERO"), 10));
        pst.setString(7, fit(FsUtil.upper(rs, "FORNECEDOR_BAIRRO"), 45));
        pst.setString(8, fit(FsUtil.txt(rs, "LOCALIDADE_CEP"), 20));
        pst.setString(9, limparTelefone(FsUtil.fone(FsUtil.txt(rs, "FORNECEDOR_TELEFONE")), 14));
        pst.setString(10, fit(FsUtil.txt(rs, "FORNECEDOR_EMAIL"), 80));
        pst.setString(11, obs(rs));
        pst.setString(12, juridica ? "J" : "F");
        pst.setString(13, "1");
        pst.setInt(14, cid[0]);
        pst.setInt(15, cid[1]);
    }

    /** O contato, que não tem coluna no fornecedor do LC, mais a marca da migração. */
    private static String obs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String contato = FsUtil.upper(rs, "FORNECEDOR_CONTATO");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato).append("\n");
        return sb.append(FsUtil.MARCA).toString();
    }
}
