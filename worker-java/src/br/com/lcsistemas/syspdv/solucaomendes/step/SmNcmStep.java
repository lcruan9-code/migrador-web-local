package br.com.lcsistemas.syspdv.solucaomendes.step;

/**
 * SOLUÇÃO MENDES ({@code PRODUTO.NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O NCM mora dentro do produto e é o cadastro mais bem preenchido desta base: <b>os 4.420
 * produtos têm NCM de 8 dígitos</b> e nenhum vem zerado — são 242 distintos.
 *
 * <p><b>O CEST não vem.</b> Não existe coluna de CEST no produto; a tabela {@code CEST} da
 * origem é uma lista de referência por NCM (1.063 linhas) e é ambígua — 158 NCMs dela apontam
 * para mais de um CEST. Preencher por aí gravaria CEST errado na nota do cliente, então o
 * campo fica vazio e o cliente o completa pelo LC Tributação.
 */
public class SmNcmStep extends SmCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return SmUtil.MAPA_NCM; }
    @Override String colunas() {
        return "codigo, ex, descricao, aliquota_nacional, aliquota_internacional, "
             + "aliquota_municipal, aliquota_estadual, vigenciainicio, vigenciafim, "
             + "chave, versao, ativo";
    }
    @Override String valores() {
        return "?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1";
    }

    @Override
    String consultaOrigem() { return "SELECT NCM, NCM FROM PRODUTO WHERE NCM IS NOT NULL"; }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return SmUtil.normNcm(bruto); }
}
