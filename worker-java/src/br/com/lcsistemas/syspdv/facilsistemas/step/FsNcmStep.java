package br.com.lcsistemas.syspdv.facilsistemas.step;

/**
 * FACIL SISTEMAS ({@code PRODUTOS.NCM_NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>Entram os NCMs que os produtos usam, não a tabela oficial inteira — é o que o script faz
 * ({@code where length(ncm_ncm)=8 group by ncm_ncm}). Na base de referência 5.971 dos 5.973
 * produtos têm NCM de 8 dígitos; só 2 estão vazios.
 *
 * <p>As alíquotas, a descrição e a vigência ficam zeradas de propósito: o LC preenche sozinho
 * depois, pelo {@code produto.pode_atualizarncm = 'S'}. Os 10.464 NCMs com dado IBPT que
 * aparecem no gabarito da migração entregue <b>não vieram da migração</b> — são a tabela do
 * próprio destino.
 */
public class FsNcmStep extends FsCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return FsUtil.MAPA_NCM; }
    @Override String colunas() {
        return "codigo, ex, descricao, aliquota_nacional, aliquota_internacional, "
             + "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, "
             + "chave, versao, ativo";
    }
    @Override String valores() {
        return "?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1";
    }

    @Override
    String consultaOrigem() {
        return "SELECT NCM_NCM, NCM_NCM FROM PRODUTOS WHERE NCM_NCM IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor, String extra) { return new Object[]{ valor }; }

    @Override String chaveDe(String chaveBruta, String valorNormalizado) { return valorNormalizado; }

    @Override String normalizar(String bruto) { return FsUtil.normNcm(bruto); }
}
