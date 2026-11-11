package br.com.lcsistemas.syspdv.sql;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Os valores do título em aberto, contra o <b>schema real</b> do destino.
 *
 * <p><b>Por que existe.</b> O SQL do step é uma String: um nome de coluna errado
 * ({@code valor_arrec}) ou um valor a mais na lista compila sem reclamar e só estoura quando
 * a migração roda na casa do cliente — e aí derruba a entidade inteira, não uma linha. Este
 * teste executa, contra o {@code banco_novo.sql} de verdade, o mesmo formato de INSERT que os
 * steps de receber usam, e confere o que ficou gravado.
 *
 * <p><b>O que 0,000 significa aqui.</b> No título migrado nada foi recebido ainda: o bloco da
 * baixa ({@code valor_rec}, {@code juros_rec}, {@code multa_rec}, {@code retencao_rec}),
 * o {@code valor_arec} e o {@code valor_desconto} vão zerados, e só o {@code data_rec} fica
 * NULL — data não tem zero. O saldo devido é o {@code valor_original}.
 *
 * <p><b>Medição que explica o 0,000 (11/11/2026).</b> Numa base LC em uso diário
 * (gabarito {@code lcsistemas}, 216.124 títulos) o {@code valor_arec} aparece preenchido em
 * <b>203 linhas (0%)</b> — ou seja, o LC não guarda o saldo em aberto nesse campo; quem guarda
 * é o {@code valor_original} com o {@code valor_rec} vazio (96% dos títulos de lá têm baixa).
 * Por isso <b>não</b> se copia o saldo para o {@code valor_arec}.
 */
class ValoresDoTituloAbertoTest {

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:valorestitulo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("SET SCHEMA lc_sistemas");
        }
        SqlFileRunner.runFromResource(h2, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", m -> { });
        h2.commit();
    }

    @AfterAll
    static void fechar() throws Exception {
        if (h2 != null) h2.close();
    }

    /**
     * O formato de 28 colunas que CMM, CPLUS, GFIL, MODERNIZA, PRODO, RM, SGA e SUPORTEWERE
     * passaram a usar. Se qualquer um desses nomes de coluna não existir no destino, o
     * {@code execute} estoura aqui — que é o lugar barato de descobrir.
     */
    @Test
    void o_insert_do_titulo_aberto_cabe_no_schema_e_grava_zero() throws Exception {
        try (Statement s = h2.createStatement()) {
            s.execute(
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_operador, id_empresa, id_usuario, id_cobrador, id_vendedor, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, "
                + "valor_arec, valor_desconto, historico, obs) "
                + "VALUES (1,1,1,1,1,1, 6,29,1,1, 'FD','CA','00','7', "
                + "'2026-03-23','2026-03-23 09:12:00','2026-04-23','3/10', 137.64, "
                + "0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, 'MIGRACAO', '')");
        }

        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT valor_original, valor_rec, data_rec, juros_rec, multa_rec, "
                 + "retencao_rec, valor_arec, valor_desconto "
                 + "FROM lc_sistemas.receber ORDER BY id DESC LIMIT 1")) {
            r.next();
            assertEquals(137.64, r.getDouble("valor_original"), 0.0001,
                         "o saldo devido continua no valor_original");
            assertEquals(0.0, r.getDouble("valor_rec"), 0.0001);
            assertEquals(null, r.getDate("data_rec"), "data não tem zero: fica NULL");
            assertEquals(0.0, r.getDouble("juros_rec"), 0.0001);
            assertEquals(0.0, r.getDouble("multa_rec"), 0.0001);
            assertEquals(0.0, r.getDouble("retencao_rec"), 0.0001);
            assertEquals(0.0, r.getDouble("valor_arec"), 0.0001);
            assertEquals(0.0, r.getDouble("valor_desconto"), 0.0001);
        }
    }

    /**
     * E a diferença que motivou a mudança: sem as colunas na lista, o destino guarda NULL —
     * não zero. Quem somar ou subtrair esses campos num relatório recebe NULL de volta.
     */
    @Test
    void sem_as_colunas_na_lista_o_destino_guarda_null() throws Exception {
        try (Statement s = h2.createStatement()) {
            s.execute(
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_operador, id_empresa, id_usuario, id_cobrador, id_vendedor, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, historico, obs) "
                + "VALUES (1,1,1,1,1,1, 6,29,1,1, 'FD','CA','00','8', "
                + "'2026-03-23','2026-03-23 09:12:00','2026-04-23','1/1', 50.0, 'MIGRACAO', '')");
        }

        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT valor_arec FROM lc_sistemas.receber ORDER BY id DESC LIMIT 1")) {
            r.next();
            r.getDouble("valor_arec");
            assertEquals(true, r.wasNull(), "coluna fora da lista entra como NULL");
        }
    }
}
