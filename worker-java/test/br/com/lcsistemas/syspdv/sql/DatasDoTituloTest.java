package br.com.lcsistemas.syspdv.sql;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * As datas do título contra o <b>schema real</b> do destino.
 *
 * <p><b>O que isto trava.</b> Em {@code receber} e {@code pagar} o {@code lancamento} é
 * {@code DATE} e o {@code emissao} é {@code DATETIME} — não é simétrico, e é fácil inverter os
 * dois porque os nomes não dizem o tipo. Quando se inverte, o step não falha linha a linha com
 * um aviso: o H2 recusa <b>todas</b>, e a entidade inteira some.
 *
 * <p>Aconteceu duas vezes. No SUPORTEWERE custou 3.040 títulos numa execução de teste, e no
 * CONNECT PDV (04/11/2026, base CONNECT PDC) os 7 títulos da base — aí já com a guarda de
 * entidade perdida no ar, que reprovou a migração em vez de entregar a base furada.
 *
 * <p><b>A distinção que não é óbvia:</b> passar um {@code Timestamp} <i>tipado</i> numa coluna
 * DATE o H2 converte sozinho (é o que SGBR e os steps genéricos fazem há tempo, sem problema).
 * O que ele recusa é uma <b>String</b> com hora: tenta lê-la como constante DATE e estoura
 * {@code Cannot parse "DATE" constant}. Por isso o teste exercita o caminho por String, que é
 * o que os steps de origem Firebird usam.
 */
class DatasDoTituloTest {

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:datastitulo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("SET SCHEMA lc_sistemas");
        }
        // O schema de verdade, não um CREATE TABLE escrito à mão: se a coluna mudar de tipo
        // no banco_novo.sql, é aqui que a mudança aparece.
        SqlFileRunner.runFromResource(h2, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", m -> { });
        h2.commit();
    }

    @AfterAll
    static void fechar() throws Exception {
        if (h2 != null) h2.close();
    }

    /** Confirma no information_schema que a assimetria existe mesmo. */
    @Test
    void lancamento_e_DATE_e_emissao_e_DATETIME_nas_duas_tabelas() throws Exception {
        // O H2 devolve o nome em minúsculas sob DATABASE_TO_LOWER, e MySQL DATETIME chega
        // como TIMESTAMP — por isso a comparação é por nome normalizado.
        for (String tabela : new String[]{ "receber", "pagar" }) {
            assertEquals("date", tipoDe(tabela, "lancamento"),
                         tabela + ".lancamento tem que ser DATE");
            assertEquals("timestamp", tipoDe(tabela, "emissao"),
                         tabela + ".emissao tem que ser DATETIME");
            assertEquals("date", tipoDe(tabela, "vencimento"),
                         tabela + ".vencimento tem que ser DATE");
        }
    }

    @Test
    void data_pura_no_lancamento_e_data_com_hora_na_emissao_entra() throws Exception {
        inserirReceber("2022-11-29", "2022-11-29 13:39:47");
        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT lancamento, emissao FROM lc_sistemas.receber ORDER BY id DESC LIMIT 1")) {
            r.next();
            assertEquals("2022-11-29", r.getString(1).substring(0, 10));
            assertEquals("2022-11-29 13:39:47", r.getString(2).substring(0, 19));
        }
    }

    @Test
    void data_com_hora_no_lancamento_derruba_a_linha() {
        // Exatamente o erro que veio da base CONNECT PDC: a string com hora no campo DATE.
        SQLException e = assertThrows(SQLException.class,
            () -> inserirReceber("2022-11-29 13:39:47", "2022-11-29"));
        assertEquals(true, e.getMessage().contains("DATE"),
                     "a mensagem do H2 aponta a constante DATE: " + e.getMessage());
    }

    @Test
    void sem_hora_na_emissao_tambem_entra() throws Exception {
        // Origem que não guarda hora: a data pura nos dois é válida, só perde a hora.
        inserirReceber("2026-03-23", "2026-03-23");
    }

    private static String tipoDe(String tabela, String coluna) throws SQLException {
        try (PreparedStatement p = h2.prepareStatement(
                "SELECT data_type FROM information_schema.columns "
                + "WHERE table_schema = 'lc_sistemas' AND table_name = ? AND column_name = ?")) {
            p.setString(1, tabela);
            p.setString(2, coluna);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1).toLowerCase() : "(ausente)";
            }
        }
    }

    private static void inserirReceber(String lancamento, String emissao) throws SQLException {
        try (PreparedStatement p = h2.prepareStatement(
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original) "
                + "VALUES (1,1,1,1,1,1, 6,29,1,1, 'FD','CA','00','1', ?, ?, '2026-12-01','1/1', 10.0)")) {
            p.setString(1, lancamento);
            p.setString(2, emissao);
            p.executeUpdate();
        }
        h2.commit();
    }
}
