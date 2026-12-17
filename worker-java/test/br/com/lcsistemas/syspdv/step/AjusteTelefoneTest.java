package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Telefone vai no CAMPO PROPRIO, nunca so' na observacao.
 *
 * <p>Defeito que originou a regra (relatado em 17/12/2026, migracao do SYSPDV): o step de
 * origem gravava {@code "TELEFONE: " + fortel} na obs e o INSERT nem tinha a coluna
 * {@code fone} — o fornecedor chegava no LC sem telefone nenhum no lugar certo. MEDIDO no
 * mesmo dia: 17 steps de fornecedor e 5 de cliente faziam isso.
 *
 * <p>Por isso o resgate mora no {@code StepBase} e nao em cada step: vale para os 103
 * adaptadores de hoje e para os que ainda nao existem.
 */
class AjusteTelefoneTest {

    private final AjusteGeralStep step = new AjusteGeralStep();

    private static Map<String, Object> forn(String obs) {
        Map<String, Object> r = new HashMap<>();
        r.put("fone", "");
        r.put("fax", "");
        r.put("obs", obs);
        return r;
    }

    // ── extracao ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("acha o telefone em todos os rotulos que os steps usam")
    void achaOsRotulosUsados() {
        // MEDIDO nos 103 adaptadores: FONE (33x), CONTATO (23), TELEFONE (14), FONE-1 (9),
        // TEL (7), TEL-1, CELULAR, CEL, FAX, TEL3, FONE1, FONE-2.
        for (String rotulo : new String[] { "TELEFONE", "FONE", "TEL", "FONE-1", "TEL-1",
                                            "TEL3", "FONE1 ", "CONTATO", "Telefone" }) {
            String[] t = StepBase.telefonesDaObs(rotulo + ": 5133334444");
            assertEquals("5133334444", t[0], "rotulo " + rotulo);
        }
    }

    @Test
    @DisplayName("celular e fax vao para os campos certos, o fixo fica no principal")
    void separaFixoCelularFax() {
        String[] t = StepBase.telefonesDaObs("FONE: 5133334444\nCELULAR: 51999887766\nFAX: 5133335555");
        assertEquals("5133334444", t[0]);
        assertEquals("51999887766", t[1]);
        assertEquals("5133335555", t[2]);
    }

    @Test
    @DisplayName("dois rotulos na mesma linha nao se engolem")
    void doisRotulosNaMesmaLinha() {
        // Obs assim existem; sem o corte no proximo rotulo, o primeiro grupo engolia
        // "5133334444 CEL: 51999887766" e os 21 digitos reprovavam o filtro inteiro.
        String[] t = StepBase.telefonesDaObs("FONE: 5133334444 CEL: 51999887766");
        assertEquals("5133334444",  t[0]);
        assertEquals("51999887766", t[1]);
    }

    @Test
    @DisplayName("sem fixo, o celular sobe para o campo principal")
    void celularSobeQuandoNaoHaFixo() {
        // Deixar "Fone" em branco com o celular na coluna de tras repete o defeito que a
        // regra corrige: na tela do LC o operador olha o Fone.
        String[] t = StepBase.telefonesDaObs("CELULAR: 51999887766");
        assertEquals("51999887766", t[0]);
        assertEquals("", t[1]);
    }

    @Test
    @DisplayName("nome nao vira telefone, nem CNPJ, nem campo vazio")
    void soOqueParaceTelefone() {
        assertEquals("", StepBase.telefonesDaObs("CONTATO: Joao da Silva")[0], "nome");
        assertEquals("", StepBase.telefonesDaObs("FONE: 12345678000199")[0], "14 digitos = CNPJ");
        assertEquals("", StepBase.telefonesDaObs("TELEFONE: \nFAX: ")[0], "vazio");
        assertEquals("", StepBase.telefonesDaObs("FONE: 123")[0], "curto demais");
        assertEquals("", StepBase.telefonesDaObs(null)[0]);
        // nome E numero na mesma linha: o numero e' aproveitado
        assertEquals("51999887766", StepBase.telefonesDaObs("CONTATO: Joao - 51999887766")[0]);
    }

    // ── aplicacao ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("o defeito do SYSPDV: TELEFONE/FAX na obs sobem para fone/fax")
    void defeitoDoSyspdv() {
        // Formato literal do FornecedorStep do SYSPDV.
        Map<String, Object> r = forn("TELEFONE: 7536112233\nFAX: 7536114455");
        step.resgatarTelefoneMem(r, "fone", "fax");
        assertEquals("7536112233", r.get("fone"));
        assertEquals("7536114455", r.get("fax"));
    }

    @Test
    @DisplayName("nao sobrescreve campo que o step ja preencheu certo")
    void naoSobrescreve() {
        Map<String, Object> r = forn("FONE: 5133334444");
        r.put("fone", "5199990000");
        step.resgatarTelefoneMem(r, "fone", "fax");
        assertEquals("5199990000", r.get("fone"), "o que o step pos continua valendo");
    }

    @Test
    @DisplayName("a obs NAO e apagada: ela e complementar, nao substituta")
    void obsFicaIntacta() {
        String obs = "TELEFONE: 7536112233\nFAX: 7536114455";
        Map<String, Object> r = forn(obs);
        step.resgatarTelefoneMem(r, "fone", "fax");
        assertEquals(obs, r.get("obs"));
    }

    @Test
    @DisplayName("idempotente: rodar duas vezes da o mesmo resultado")
    void idempotente() {
        Map<String, Object> r = forn("FONE: 5133334444\nCELULAR: 51999887766");
        step.resgatarTelefoneMem(r, "fone", "fax");
        String fone = (String) r.get("fone"), fax = (String) r.get("fax");
        step.resgatarTelefoneMem(r, "fone", "fax");
        assertEquals(fone, r.get("fone"));
        assertEquals(fax, r.get("fax"));
    }

    @Test
    @DisplayName("cliente usa telefone/tel_comercial")
    void clienteTambem() {
        Map<String, Object> c = new HashMap<>();
        c.put("telefone", "");
        c.put("tel_comercial", "");
        c.put("obs", "FONE: 5133334444\nCEL: 51999887766");
        step.resgatarTelefoneMem(c, "telefone", "tel_comercial");
        assertEquals("5133334444", c.get("telefone"));
        assertEquals("51999887766", c.get("tel_comercial"));
    }

    @Test
    @DisplayName("sem obs e sem telefone nenhum, nada acontece")
    void semTelefoneNadaMuda() {
        Map<String, Object> r = forn("CONTATO: Maria\nOBS: cliente antigo");
        step.resgatarTelefoneMem(r, "fone", "fax");
        assertEquals("", r.get("fone"));
        assertEquals("", r.get("fax"));
    }
}
