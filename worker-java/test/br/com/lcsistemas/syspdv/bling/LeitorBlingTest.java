package br.com.lcsistemas.syspdv.bling;

import br.com.lcsistemas.syspdv.excel.LeitorPlanilha;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BLING — leitura do export do site.
 *
 * <p>O smoke {@code BlingMigracaoRealSmoke} prova contra o ZIP do cliente; aqui ficam as
 * regras que precisam rodar sem base nenhuma, no portão e no runner do deploy.
 */
class LeitorBlingTest {

    // ── formatos do Bling ───────────────────────────────────────────────────────

    @Test
    @DisplayName("tira o TAB que o Bling usa para forçar texto no Código e no GTIN")
    void limparTiraTab() {
        // MEDIDO: os 1.677 Códigos e todos os GTIN do export terminam em TAB. Se sobrar,
        // o código entra no LC com lixo e não casa com o título nem com a grade.
        assertEquals("2836", LeitorBling.limpar("2836\t"));
        assertEquals("", LeitorBling.limpar("\t"));
        assertEquals("7908888791924", LeitorBling.limpar("  7908888791924\t "));
        // TAB no MEIO: o trim() do Java so limpa as pontas, entao o replace nao e enfeite.
        assertEquals("ABC123", LeitorBling.limpar("ABC\t123"));
    }

    @Test
    @DisplayName("NCM e CEST perdem o ponto: 4202.22.10 -> 42022210")
    void soDigitosLimpaNcm() {
        assertEquals("42022210", LeitorBling.soDigitos("4202.22.10"));
        assertEquals("2805900", LeitorBling.soDigitos("28.059.00"));
        assertEquals("", LeitorBling.soDigitos(""));
    }

    @Test
    @DisplayName("data dd/mm/aaaa vira aaaa-mm-dd, que é o que os steps do Excel esperam")
    void dataViraIso() {
        assertEquals("2026-03-09", LeitorBling.data("09/03/2026"));
        assertEquals("", LeitorBling.data(""));
        assertEquals("2026-03-09", LeitorBling.data("2026-03-09"));   // já ISO: não mexe
    }

    @Test
    @DisplayName("valor pt-BR com ponto de milhar: 2.264,30 -> 2264.30")
    void numeroBrasileiro() {
        assertEquals(2264.30, LeitorBling.numBR("2.264,30"), 0.001);
        assertEquals(323.90, LeitorBling.numBR("323,9000000000"), 0.001);
        assertEquals(0.0, LeitorBling.numBR(""), 0.001);
        assertEquals(0.0, LeitorBling.numBR("abc"), 0.001);
    }

    @Test
    @DisplayName("CSV do Bling: UTF-8 com BOM, separador ';' e ';' dentro de campo entre aspas")
    void csvComBomEAspas(@TempDir Path dir) throws IOException {
        File csv = dir.resolve("teste.csv").toFile();
        Files.write(csv.toPath(), ("﻿\"ID\";\"Nome\";\"Obs\"\n"
            + "\"1\";\"LOJA A; FILIAL\";\"diz \"\"oi\"\"\"\n"
            + "\"2\";\"LOJA B\";\"\"\n").getBytes(StandardCharsets.UTF_8));

        List<Map<String, String>> linhas = LeitorBling.lerCsv(csv);

        assertEquals(2, linhas.size());
        // O BOM tem de sair do PRIMEIRO cabeçalho, senão a coluna vira "﻿ID" e
        // nenhuma busca por "ID" acha nada — falha silenciosa.
        assertEquals("1", linhas.get(0).get("ID"));
        assertEquals("LOJA A; FILIAL", linhas.get(0).get("Nome"));
        assertEquals("diz \"oi\"", linhas.get(0).get("Obs"));
        assertEquals("LOJA B", linhas.get(1).get("Nome"));
    }

    // ── a regra de negócio: quem é fornecedor ───────────────────────────────────

    @Test
    @DisplayName("fornecedor é quem está marcado OU é usado como fornecedor; cliente são todos")
    void fornecedorPeloUsoClienteTodos(@TempDir Path dir) throws IOException {
        // MEDIDO no export real (16/12/2026): a coluna "Tipo contato" está vazia em 183
        // dos 295 contatos, e dos 34 nomes que REALMENTE aparecem como fornecedor, 1 está
        // marcado 'Cliente' e 3 não têm marca. Por isso o uso também conta.
        // Decisão do Ruan: TODO contato vira cliente (quem é os dois entra nas duas).
        escrever(dir, "contatos.csv",
            "ID;Código;Nome;Fone;Celular;Tipo contato;Situação;CNPJ / CPF\n"
          + "1;C1;MARCADO FORNECEDOR;;;Fornecedor;Ativo;\n"
          + "2;C2;MARCADO CLIENTE MAS FORNECE;;;Cliente;Ativo;\n"
          + "3;C3;SEM MARCA MAS FORNECE;;;;Ativo;\n"
          + "4;C4;SEM MARCA E SEM USO;;;;Ativo;\n");
        escrever(dir, "contas_pagar.csv",
            "ID;Fornecedor;Data emissão;Data vencimento;Valor documento;Valor pago;Situação\n"
          + "9;MARCADO CLIENTE MAS FORNECE;01/02/2026;10/02/2026;100,00;0,00;aberto\n"
          + "10;SEM MARCA MAS FORNECE;01/02/2026;10/02/2026;50,00;0,00;aberto\n");

        LeitorPlanilha.Planilha pl = LeitorBling.ler(dir.toString());

        assertEquals(4, pl.clientes.size(), "todo contato vira cliente");
        assertEquals(3, pl.fornecedores.size(), "marcado + os dois usados no pagar");
        assertTrue(nomes(pl.fornecedores).contains("MARCADO FORNECEDOR"));
        assertTrue(nomes(pl.fornecedores).contains("MARCADO CLIENTE MAS FORNECE"),
                   "a etiqueta erra: quem paga conta é fornecedor");
        assertTrue(nomes(pl.fornecedores).contains("SEM MARCA MAS FORNECE"));
        assertFalse(nomes(pl.fornecedores).contains("SEM MARCA E SEM USO"));
    }

    @Test
    @DisplayName("título só entra em aberto, e pelo SALDO (contrato §5)")
    void financeiroSoEmAberto(@TempDir Path dir) throws IOException {
        escrever(dir, "contas_receber.csv",
            "ID;Cliente;Data emissão;Data vencimento;Valor documento;Valor recebido;Situação;Número documento\n"
          + "1;FULANO;01/02/2026;10/03/2026;100,00;0,00;aberto;NF1\n"
          + "2;FULANO;01/02/2026;10/03/2026;100,00;100,00;aberto;NF2\n"   // quitado: fora
          + "3;FULANO;01/02/2026;10/03/2026;100,00;40,00;aberto;NF3\n"    // parcial: saldo 60
          + "4;FULANO;01/02/2026;10/03/2026;100,00;0,00;cancelado;NF4\n");

        LeitorPlanilha.Planilha pl = LeitorBling.ler(dir.toString());

        assertEquals(2, pl.receber.size());
        assertEquals("100.0", pl.receber.get(0).get("valor"));
        assertEquals("60.0", pl.receber.get(1).get("valor"), "entra o saldo, não o documento");
        assertEquals("2026-03-10", pl.receber.get(0).get("vencimento"));
        assertEquals("FULANO", pl.receber.get(0).get("cliente_nome"));
    }

    @Test
    @DisplayName("celular vai em campo próprio, não some")
    void celularEmCampoProprio(@TempDir Path dir) throws IOException {
        // MEDIDO: só 44 dos 295 contatos têm "Fone", mas 165 têm "Celular".
        escrever(dir, "contatos.csv",
            "ID;Código;Nome;Fone;Celular;Tipo contato;Situação;CNPJ / CPF\n"
          + "1;C1;SO CELULAR;;51999887766;;Ativo;\n");

        LeitorPlanilha.Planilha pl = LeitorBling.ler(dir.toString());

        assertEquals("51999887766", pl.clientes.get(0).get("celular"));
        assertEquals("", pl.clientes.get(0).get("telefone"));
    }

    private static void escrever(Path dir, String nome, String conteudo) throws IOException {
        Files.write(dir.resolve(nome), ("﻿" + conteudo).getBytes(StandardCharsets.UTF_8));
    }

    private static String nomes(List<Map<String, String>> regs) {
        StringBuilder sb = new StringBuilder();
        for (Map<String, String> r : regs) sb.append('[').append(r.get("nome")).append(']');
        return sb.toString();
    }
}
