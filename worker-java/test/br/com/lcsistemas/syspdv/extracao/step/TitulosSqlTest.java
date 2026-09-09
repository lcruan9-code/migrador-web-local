package br.com.lcsistemas.syspdv.extracao.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TitulosSqlTest {

    @Test
    void receber_salva_o_documento_original_antes_de_zera_lo() {
        String sql = ReceberStep.sqlAjuste("lc", "CARIMBO");
        int posNDoc = sql.indexOf("n_documento");
        int posZera = sql.indexOf("documento = '00'");
        assertTrue(posNDoc >= 0 && posZera >= 0, "SQL incompleto: " + sql);
        assertTrue(posNDoc < posZera,
                "n_documento tem que receber o documento ANTES de ele virar '00'");
    }

    @Test
    void receber_usa_o_plano_de_contas_de_vendas() {
        assertTrue(ReceberStep.sqlAjuste("lc", "C").contains("id_planocontas = 29"));

        // status normalizado no que fica: o LC casa por igualdade exata, e um 'ca' minusculo
        // ou com espaco a esquerda passaria pelo DELETE e sairia no arquivo como esta.
        assertTrue(ReceberStep.sqlAjuste("lc", "C").contains("status = 'CA'"),
                "receber tem de gravar status = 'CA'");
        assertTrue(PagarStep.sqlAjuste("lc", "C").contains("status = 'CA'"),
                "pagar tem de gravar status = 'CA'");
    }

    @Test
    void pagar_usa_o_plano_de_contas_de_compras_e_guarda_documento_na_obs() {
        String sql = PagarStep.sqlAjuste("lc", "C");
        assertTrue(sql.contains("id_planocontas = 109"));
        assertTrue(sql.indexOf("Documento: ") < sql.indexOf("documento = '00'"),
                "o documento tem que ir para a obs antes de ser zerado");
    }
}
