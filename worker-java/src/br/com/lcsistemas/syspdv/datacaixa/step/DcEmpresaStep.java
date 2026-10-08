package br.com.lcsistemas.syspdv.datacaixa.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Base comum dos dois cadastros de pessoa do DATACAIXA.
 *
 * <p>No DATACAIXA cliente e fornecedor moram na mesma {@code EMPRESAS}, e quem separa são duas
 * colunas 'S'/'N': {@code CLIENTE} e {@code FORNECEDOR}. A mesma pessoa pode ser as duas, e
 * entra nos dois cadastros do LC.
 *
 * <p><b>Telefones vão nos campos próprios.</b> O script do setor concatena
 * {@code TELEFONE}, {@code TELEFONE2} e {@code CELULAR} dentro da observação; a origem tem as
 * três colunas separadas e o LC também.
 */
abstract class DcEmpresaStep extends StepBase {

    /** Colunas de {@code EMPRESAS} que os dois steps leem. */
    static final String COLUNAS =
        "ID_EMPRESA, NOME, NOME_FANTASIA, TIPO_DOCUMENTO, CNPJ_CPF, IE_RG, IM, ENDERECO, "
        + "ENDERECO_COMPLEMENTO, ENDERECO_NUMERO, BAIRRO, CEP, CODIGO_CIDADE, TELEFONE, "
        + "TELEFONE2, CELULAR, SITE, EMAIL, CONTATO, OBSERVACAO, ESTADO_CIVIL, CONJUGE, "
        + "DATA_CADASTRO, DATA_NASCIMENTO, LIMITE_CREDITO, ATIVO";

    /** SCRIPT: pessoa jurídica é a que tem {@code TIPO_DOCUMENTO = 'CNPJ'}. */
    static boolean juridica(ResultSet rs) {
        return "CNPJ".equalsIgnoreCase(DcUtil.txt(rs, "TIPO_DOCUMENTO"));
    }

    /** Cidade e estado pelo código do IBGE; sem código, o que o operador escolheu na tela. */
    static int[] cidadeEstado(ResultSet rs, Map<Integer, int[]> mapaCidade,
                              int cidadeDef, int estadoDef) {
        int[] ce = mapaCidade.get(Integer.valueOf(DcUtil.inteiro(DcUtil.txt(rs, "CODIGO_CIDADE"))));
        return ce != null ? ce : new int[]{ cidadeDef, estadoDef };
    }

    /** O que não tem campo próprio no LC: contato, observação e o terceiro telefone. */
    static String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String contato = DcUtil.txt(rs, "CONTATO");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato).append('\n');
        String tel2 = DcUtil.txt(rs, "TELEFONE2");
        if (!tel2.isEmpty()) sb.append("TEL 2: ").append(tel2).append('\n');
        String obs = DcUtil.txt(rs, "OBSERVACAO");
        if (!obs.isEmpty()) sb.append(obs).append('\n');
        sb.append("MIGRACAO DATACAIXA");
        return sb.toString();
    }

    /** Mapa IBGE &rarr; cidade/estado do LC, carregado uma vez por step. */
    Map<Integer, int[]> cidades(Connection my) {
        return carregarMapaCidade(my, getNome());
    }

    /** Lê as pessoas de um dos dois lados ({@code CLIENTE} ou {@code FORNECEDOR}). */
    ResultSet abrir(Statement st, String coluna) throws SQLException {
        return st.executeQuery("SELECT " + COLUNAS + " FROM EMPRESAS WHERE " + coluna + " = 'S'");
    }

    /** Mapa vazio do tipo certo, para quando o step anterior não rodou. */
    static Map<Integer, Integer> novoMapa() { return new HashMap<Integer, Integer>(); }
}
