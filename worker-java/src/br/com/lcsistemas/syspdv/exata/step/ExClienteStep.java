package br.com.lcsistemas.syspdv.exata.step;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * EXATA ({@code PESSOA} com {@code CLI = 'S'}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>1.002 cadastros na base de referência. A chave do mapa é o {@code CODIGO}, que é por onde
 * o contas a receber aponta ({@code CRECEBER.FKCLIENTE}) — o script liga pelo
 * {@code numero_cartao}, que guarda esse mesmo código.
 */
public class ExClienteStep extends ExPessoaStep {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;

    @Override public String getNome() { return "ClienteStep"; }

    @Override String colunaPapel()   { return "CLI"; }
    @Override String tabelaDestino() { return "cliente"; }
    @Override int registrosFixos()   { return CLIENTE_FIXOS; }
    @Override String chaveMapa()     { return ExUtil.MAPA_CLIENTE; }

    @Override
    String insertSql() {
        return "INSERT INTO lc_sistemas.cliente(numero_cartao, razao_social, nome, "
             + "nascimento_adi, endereco, numero, bairro, cep, telefone, tel_comercial, fax, "
             + "obs, ie, ie_indicador, cpf_cnpj, pai_adi, mae_adi, limite_credito, email_adi, "
             + "ativo, tipo, id_cidade, id_cidade2, id_estado, id_estado2, id_clientecanal, "
             + "id_pais, id_empresa) "
             + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,"
             + ID_PAIS + "," + ID_EMPRESA + ")";
    }

    @Override
    void preencher(PreparedStatement pst, ResultSet rs, int[] cid) throws SQLException {
        String razao = ExUtil.upper(rs, "RAZAO");
        String fantasia = ExUtil.upper(rs, "FANTASIA");
        String documento = ExUtil.txt(rs, "CNPJ").replaceAll("[^0-9]", "");
        boolean juridica = juridica(ExUtil.txt(rs, "TIPO"), documento);
        String ie = ExUtil.txt(rs, "IE");

        pst.setString(1, fit(ExUtil.txt(rs, "CODIGO"), 20));
        pst.setString(2, fit(juridica ? razao : "", 80));
        pst.setString(3, fit(fantasia.isEmpty() ? razao : fantasia, 80));
        pst.setString(4, ExUtil.data(rs, "DT_NASC"));
        pst.setString(5, fit(ExUtil.upper(rs, "ENDERECO"), 80));
        pst.setString(6, fit(ExUtil.txt(rs, "NUMERO"), 10));
        pst.setString(7, fit(ExUtil.upper(rs, "BAIRRO"), 45));
        pst.setString(8, fit(ExUtil.txt(rs, "CEP"), 15));
        // O script faz ifnull(fone1, celular1) no telefone: nesta base quase ninguem tem fixo.
        // O celular fica nas duas colunas quando e' o unico numero — melhor repetir que sumir.
        String fixo = limparTelefone(ExUtil.txt(rs, "FONE1"), 14);
        String celular = limparTelefone(ExUtil.txt(rs, "CELULAR1"), 25);
        pst.setString(9, fixo.isEmpty() ? fit(celular, 14) : fixo);
        pst.setString(10, celular);
        pst.setString(11, limparTelefone(ExUtil.txt(rs, "FONE2"), 14));
        pst.setString(12, obs(rs, 100));
        pst.setString(13, fit(ie, 20));
        pst.setString(14, indicadorIe(null, ie, "CLIENTE"));
        pst.setString(15, fit(documento, 19));
        pst.setString(16, fit(ExUtil.upper(rs, "PAI"), 80));
        pst.setString(17, fit(ExUtil.upper(rs, "MAE"), 80));
        pst.setDouble(18, ExUtil.num(rs, "LIMITE"));
        pst.setString(19, fit(ExUtil.txt(rs, "EMAIL1"), 100));
        pst.setString(20, ExUtil.ativo(ExUtil.txt(rs, "ATIVO")) ? "S" : "N");
        pst.setString(21, juridica ? "J" : "F");
        pst.setInt(22, cid[0]);
        pst.setInt(23, cid[0]);
        pst.setInt(24, cid[1]);
        pst.setInt(25, cid[1]);
    }
}
