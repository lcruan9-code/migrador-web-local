package br.com.lcsistemas.syspdv.exata.step;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * EXATA ({@code PESSOA} com {@code FORN = 'S'}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>647 cadastros na base de referência. A chave do mapa é o {@code CODIGO}, que é por onde o
 * contas a pagar aponta ({@code CPAGAR.FKFORNECE}).
 *
 * <p>O fornecedor do LC não tem coluna de complemento de endereço nem de celular; os dois vão
 * para a observação, e o telefone principal fica em {@code fone}.
 */
public class ExFornecedorStep extends ExPessoaStep {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override String colunaPapel()   { return "FORN"; }
    @Override String tabelaDestino() { return "fornecedor"; }
    @Override int registrosFixos()   { return FORNECEDOR_FIXOS; }
    @Override String chaveMapa()     { return ExUtil.MAPA_FORNECEDOR; }

    @Override
    String insertSql() {
        return "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, endereco, numero, "
             + "bairro, cep, fone, fax, email_site, obs, cnpj_cpf, ie, tipo, ativo, "
             + "id_cidade, id_estado, id_empresa) "
             + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")";
    }

    @Override
    void preencher(PreparedStatement pst, ResultSet rs, int[] cid) throws SQLException {
        String razao = ExUtil.upper(rs, "RAZAO");
        String fantasia = ExUtil.upper(rs, "FANTASIA");
        String documento = ExUtil.txt(rs, "CNPJ").replaceAll("[^0-9]", "");

        pst.setString(1, fit(razao, 80));
        pst.setString(2, fit(fantasia.isEmpty() ? razao : fantasia, 80));
        pst.setString(3, fit(ExUtil.upper(rs, "ENDERECO"), 80));
        pst.setString(4, fit(ExUtil.txt(rs, "NUMERO"), 10));
        pst.setString(5, fit(ExUtil.upper(rs, "BAIRRO"), 45));
        pst.setString(6, fit(ExUtil.txt(rs, "CEP"), 20));
        String fixo = limparTelefone(ExUtil.txt(rs, "FONE1"), 14);
        if (fixo.isEmpty()) fixo = limparTelefone(ExUtil.txt(rs, "CELULAR1"), 14);
        pst.setString(7, fixo);
        pst.setString(8, limparTelefone(ExUtil.txt(rs, "FONE2"), 14));
        pst.setString(9, fit(ExUtil.txt(rs, "EMAIL1"), 80));
        pst.setString(10, obsFornecedor(rs));
        pst.setString(11, fit(documento, 19));
        pst.setString(12, fit(ExUtil.txt(rs, "IE"), 20));
        pst.setString(13, juridica(ExUtil.txt(rs, "TIPO"), documento) ? "J" : "F");
        pst.setString(14, ExUtil.ativo(ExUtil.txt(rs, "ATIVO")) ? "S" : "N");
        pst.setInt(15, cid[0]);
        pst.setInt(16, cid[1]);
    }

    /** O celular e o complemento, que não têm coluna no fornecedor do LC. */
    private static String obsFornecedor(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String cel = limparTelefone(ExUtil.txt(rs, "CELULAR1"), 25);
        if (!cel.isEmpty()) sb.append("CELULAR: ").append(cel).append("\n");
        String comp = ExUtil.upper(rs, "COMPLEMENTO");
        if (!comp.isEmpty()) sb.append("COMPLEMENTO: ").append(comp).append("\n");
        return sb.append(MARCA).toString();
    }
}
