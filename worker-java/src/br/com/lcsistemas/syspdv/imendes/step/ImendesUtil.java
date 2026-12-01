package br.com.lcsistemas.syspdv.imendes.step;

import java.sql.ResultSet;

/**
 * Helpers do pacote <b>iMendes</b> — leitura da origem e regras que mais de um step usa.
 *
 * <p>Nada aqui é específico de uma loja: o mesmo schema atende as duas bases do cliente
 * (ALZEMIR VARIEDADES e PARAISO INFANTIL), e atenderá uma terceira se vier.
 */
final class ImendesUtil {

    private ImendesUtil() {}

    /** Chave de contexto com o número da empresa (1, 2, …) da base que está sendo lida. */
    static final String CHAVE_EMPRESA = "imendesEmpresaAtual";
    /** Chave de contexto com o id do localestoque daquela empresa. */
    static final String CHAVE_LOCAL   = "imendesLocalEstoqueAtual";
    /** Chave de contexto: mapa NCM(8 dígitos) → id do destino, acumulado entre as bases. */
    static final String CHAVE_NCM     = "imendesMapaNcm";
    /** Chave de contexto: mapa nome da unidade → id do destino, acumulado entre as bases. */
    static final String CHAVE_UNIDADE = "imendesMapaUnidade";

    /**
     * O item genérico de balcão do iMendes: {@code ESTOQUE.CODIGO = 1}.
     *
     * <p>É o "DIVERSOS" (ALZEMIR) / "PRODUTOS DIVERSOS" (PARAISO), a R$ 0,01, usado para venda
     * avulsa no PDV. <b>O cadastro migra, mas com estoque zero</b>, por decisão do operador em
     * 30/11/2026: na ALZEMIR ele sozinho carrega <b>999.736</b> das 1.008.810 unidades da loja
     * — os outros 2.659 produtos somam 9.074. Levar esse número faria o estoque do LC nascer
     * dominado por um item que não tem saldo de verdade.
     */
    static final int CODIGO_GENERICO = 1;

    /** Texto da origem, sem nulo e sem espaço nas pontas. */
    static String txt(ResultSet rs, String coluna) {
        try {
            String v = rs.getString(coluna);
            return v == null ? "" : v.trim();
        } catch (Exception e) { return ""; }
    }

    /** Só os dígitos (CNPJ, CPF, CEP, IE, código IBGE). */
    static String digitos(String s) {
        return s == null ? "" : s.replaceAll("[^0-9]", "");
    }

    /**
     * NCM utilizável: 8 dígitos e diferente de zero.
     *
     * <p>Na base do cliente o {@code '00000000'} aparece como preenchimento (1 valor na
     * ALZEMIR, 4 na PARAISO) — é ausência de NCM, não um NCM.
     */
    static String ncm(String bruto) {
        String so = digitos(bruto);
        if (so.length() != 8) return "";
        return so.matches("0+") ? "" : so;
    }

    /**
     * Saldo que vai para o LC: <b>negativo vira zero</b>.
     *
     * <p>Padrão da casa, reafirmado pelo operador para esta migração. Zeramos já na leitura,
     * e não só no {@code AjusteGeralStep} do fim, porque o saldo é gravado em DOIS lugares
     * ({@code produto.estoque} e {@code estoquesaldo}) e o ajuste geral só alcança o primeiro
     * — sem isso, a loja ficaria com saldo negativo em {@code estoquesaldo}. Na ALZEMIR são
     * 220 produtos negativos, somando −698 unidades; na PARAISO, nenhum.
     */
    static double saldo(double qtd) {
        if (Double.isNaN(qtd) || Double.isInfinite(qtd)) return 0;
        if (qtd <= 0) return 0;
        return qtd > 99999999.9999 ? 99999999.9999 : qtd;
    }

    /** Valor monetário: guarda NaN/Inf e o teto de double(12,4); negativo vira zero. */
    static double real(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v < 0 || v > 99999999.9999) return v < 0 ? 0 : 99999999.9999;
        return v;
    }

    /**
     * O cliente de balcão do iMendes: {@code CLIENTES.CODIGO = 0}, nome "CONSUMIDOR".
     *
     * <p>Não migra — o LC já traz o consumidor final como cadastro fixo. Existe nas duas bases
     * do cliente, e é 1 das 2 únicas linhas de cada uma.
     */
    static boolean ehConsumidorFinal(int codigo, String nome) {
        if (codigo == 0) return true;
        String n = nome == null ? "" : nome.trim().toUpperCase();
        return n.startsWith("CONSUMIDOR") || n.startsWith("BALC") || n.equals("CLIENTE FINAL");
    }
}
