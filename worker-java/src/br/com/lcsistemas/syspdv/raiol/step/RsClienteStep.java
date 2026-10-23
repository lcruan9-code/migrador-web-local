package br.com.lcsistemas.syspdv.raiol.step;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * RAIOL SISTEMAS ({@code PESSOA} com {@code CLI = 'S'}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>15 cadastros na base de referência. A chave do mapa é o {@code CODIGO}, que é por onde o
 * contas a receber aponta ({@code CRECEBER.FKCLIENTE}) — o script liga pelo
 * {@code numero_cartao}, que guarda esse mesmo código.
 */
public class RsClienteStep extends RsPessoaStep {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;

    @Override public String getNome() { return "ClienteStep"; }

    @Override String colunaPapel()   { return "CLI"; }
    @Override String tabelaDestino() { return "cliente"; }
    @Override int registrosFixos()   { return CLIENTE_FIXOS; }
    @Override String chaveMapa()     { return RsUtil.MAPA_CLIENTE; }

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
        String razao = RsUtil.upper(rs, "RAZAO");
        String fantasia = RsUtil.upper(rs, "FANTASIA");
        String documento = RsUtil.txt(rs, "CNPJ").replaceAll("[^0-9]", "");
        boolean juridica = juridica(RsUtil.txt(rs, "TIPO"), documento);
        String ie = RsUtil.txt(rs, "IE");

        pst.setString(1, fit(RsUtil.txt(rs, "CODIGO"), 20));
        pst.setString(2, fit(juridica ? razao : "", 80));
        pst.setString(3, fit(fantasia.isEmpty() ? razao : fantasia, 80));
        pst.setString(4, RsUtil.data(rs, "DT_NASC"));
        pst.setString(5, fit(RsUtil.upper(rs, "ENDERECO"), 80));
        pst.setString(6, fit(RsUtil.txt(rs, "NUMERO"), 10));
        pst.setString(7, fit(RsUtil.upper(rs, "BAIRRO"), 45));
        pst.setString(8, fit(RsUtil.txt(rs, "CEP"), 15));
        // O script manda fone1 no telefone e fone2 na comercial, cada um com o DDD 91 de
        // reserva. Sem fone1, o celular assume a coluna principal em vez de ela ficar vazia.
        String principal = limparTelefone(RsUtil.fone(RsUtil.txt(rs, "FONE1")), 14);
        if (principal.isEmpty()) {
            principal = limparTelefone(RsUtil.fone(RsUtil.txt(rs, "CELULAR1")), 14);
        }
        pst.setString(9, principal);
        pst.setString(10, limparTelefone(RsUtil.fone(RsUtil.txt(rs, "FONE2")), 25));
        pst.setString(11, limparTelefone(RsUtil.txt(rs, "FONE2"), 14));
        pst.setString(12, obs(rs, 100));
        pst.setString(13, fit(ie, 20));
        pst.setString(14, indicadorIe(null, ie, "CLIENTE"));
        pst.setString(15, fit(documento, 19));
        pst.setString(16, fit(RsUtil.upper(rs, "PAI"), 80));
        pst.setString(17, fit(RsUtil.upper(rs, "MAE"), 80));
        pst.setDouble(18, RsUtil.num(rs, "LIMITE"));
        pst.setString(19, fit(RsUtil.txt(rs, "EMAIL1"), 100));
        pst.setString(20, RsUtil.ativo(RsUtil.txt(rs, "ATIVO")) ? "S" : "N");
        pst.setString(21, juridica ? "J" : "F");
        pst.setInt(22, cid[0]);
        pst.setInt(23, cid[0]);
        pst.setInt(24, cid[1]);
        pst.setInt(25, cid[1]);
    }
}
