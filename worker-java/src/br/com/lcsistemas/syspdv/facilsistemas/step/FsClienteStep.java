package br.com.lcsistemas.syspdv.facilsistemas.step;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * FACIL SISTEMAS ({@code CLIENTES}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>186 cadastros na base de referência. A chave do mapa é o {@code CLIENTES_ID}, que é por
 * onde o contas a receber aponta ({@code ARECEBER.CLIENTES_ID}) — o script liga pelo
 * {@code numero_cartao}, que guarda esse mesmo código, e é o que este step faz.
 *
 * <p><b>Os três telefones vão para colunas próprias</b> (contrato seção 5):
 * {@code CLIENTE_TELEFONE} em {@code telefone}, {@code CLIENTE_TELEFONE1} em
 * {@code tel_comercial} e {@code CLIENTE_TELEFONE2} em {@code fax}. O script do setor joga os
 * três na observação e deixa as colunas vazias — é o que se vê no gabarito da migração
 * entregue, com {@code telefone}, {@code tel_comercial} e {@code fax} "sempre vazias".
 *
 * <p><b>O balcão fica de fora.</b> Nesta base são o {@code CLIENTES_ID 1}
 * ("CONSUMIDOR FINAL", 185.532 títulos, <b>nenhum</b> em aberto) e o {@code 57}
 * ("SAIDA DE ESTOQUE", 2 títulos, nenhum em aberto): nada de financeiro se perde ao
 * deixá-los fora, e o LC já traz o seu consumidor de fábrica.
 */
public class FsClienteStep extends FsPessoaStep {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;

    @Override public String getNome() { return "ClienteStep"; }

    @Override String tabelaDestino() { return "cliente"; }
    @Override int registrosFixos()   { return CLIENTE_FIXOS; }
    @Override String chaveMapa()     { return FsUtil.MAPA_CLIENTE; }
    @Override String colunaChave()   { return "CLIENTES_ID"; }
    @Override String colunaNome()    { return "CLIENTE_NOME"; }
    @Override String colunaFonePrincipal() { return "CLIENTE_TELEFONE"; }

    @Override
    String consultaOrigem() {
        return "SELECT CLIENTES_ID, CLIENTE_NOME, CLIENTE_CPF_CNPJ, CLIENTE_RG_IE, "
             + "CLIENTE_ENDERECO, CLIENTE_NUMERO, CLIENTE_COMPLEMENTO, CLIENTE_BAIRRO, "
             + "LOCALIDADE_CEP, CLIENTE_TELEFONE, CLIENTE_TELEFONE1, CLIENTE_TELEFONE2, "
             + "CLIENTE_EMAIL, CLIENTE_CONTATO, CLIENTE_LIMITE_CREDITO, CLIENTE_CADASTRO, "
             + "CLIENTE_PAI, CLIENTE_MAE FROM CLIENTES ORDER BY CLIENTES_ID";
    }

    @Override
    String insertSql() {
        return "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, "
             + "rg, ie, ie_indicador, endereco, numero, referencia, bairro, cep, telefone, "
             + "tel_comercial, fax, email_adi, obs, limite_credito, data_cadastro, pai_adi, "
             + "mae_adi, ativo, tipo, id_cidade, id_cidade2, id_estado, id_estado2, "
             + "id_clientecanal, id_pais, id_empresa) "
             + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,"
             + ID_PAIS + "," + ID_EMPRESA + ")";
    }

    @Override
    void preencher(PreparedStatement pst, ResultSet rs, int[] cid) throws SQLException {
        String nome = FsUtil.upper(rs, "CLIENTE_NOME");
        String documento = FsUtil.txt(rs, "CLIENTE_CPF_CNPJ").replaceAll("[^0-9]", "");
        boolean juridica = juridica(documento);
        // O script divide o mesmo campo: quem tem CNPJ guarda IE, quem tem CPF guarda RG.
        String rgIe = FsUtil.txt(rs, "CLIENTE_RG_IE");
        String ie = juridica ? rgIe : "";

        pst.setString(1, fit(FsUtil.txt(rs, "CLIENTES_ID"), 20));
        pst.setString(2, fit(nome, 80));
        pst.setString(3, fit(juridica ? nome : "", 80));
        pst.setString(4, fit(documento, 19));
        pst.setString(5, fit(juridica ? "" : rgIe, 17));
        pst.setString(6, fit(ie, 20));
        pst.setString(7, indicadorIe(null, ie, "CLIENTE"));
        pst.setString(8, fit(FsUtil.upper(rs, "CLIENTE_ENDERECO"), 80));
        pst.setString(9, fit(FsUtil.txt(rs, "CLIENTE_NUMERO"), 10));
        pst.setString(10, fit(FsUtil.upper(rs, "CLIENTE_COMPLEMENTO"), 80));
        pst.setString(11, fit(FsUtil.upper(rs, "CLIENTE_BAIRRO"), 45));
        pst.setString(12, fit(FsUtil.txt(rs, "LOCALIDADE_CEP"), 15));
        pst.setString(13, limparTelefone(FsUtil.fone(FsUtil.txt(rs, "CLIENTE_TELEFONE")), 14));
        pst.setString(14, limparTelefone(FsUtil.fone(FsUtil.txt(rs, "CLIENTE_TELEFONE1")), 25));
        pst.setString(15, limparTelefone(FsUtil.fone(FsUtil.txt(rs, "CLIENTE_TELEFONE2")), 14));
        pst.setString(16, fit(FsUtil.txt(rs, "CLIENTE_EMAIL"), 100));
        pst.setString(17, obs(rs));
        pst.setDouble(18, FsUtil.num(rs, "CLIENTE_LIMITE_CREDITO"));
        pst.setString(19, FsUtil.data(rs, "CLIENTE_CADASTRO"));
        pst.setString(20, fit(FsUtil.upper(rs, "CLIENTE_PAI"), 100));
        pst.setString(21, fit(FsUtil.upper(rs, "CLIENTE_MAE"), 100));
        pst.setString(22, "1");
        pst.setString(23, juridica ? "J" : "F");
        pst.setInt(24, cid[0]);
        pst.setInt(25, cid[0]);
        pst.setInt(26, cid[1]);
        pst.setInt(27, cid[1]);
    }

    /** O contato, que não tem coluna no cliente do LC, mais a marca da migração. */
    private static String obs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String contato = FsUtil.upper(rs, "CLIENTE_CONTATO");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato).append("\n");
        return fit(sb.append(FsUtil.MARCA).toString(), 100);
    }
}
