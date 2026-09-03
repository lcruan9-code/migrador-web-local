package br.com.lcsistemas.syspdv.unificador;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Conexão para os testes de integração do unificador.
 *
 * Aponta para um MySQL de teste, NUNCA para o MySQL que hospeda bases de cliente.
 * Sobrescreva com UNI_TEST_URL / UNI_TEST_USER / UNI_TEST_PASS. Todo schema criado
 * pelos testes tem prefixo `unitest_` e é destruído no fim.
 */
public final class TestBanco {

    private TestBanco() {}

    public static String url() {
        String v = System.getenv("UNI_TEST_URL");
        return v != null ? v
                : "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true";
    }

    public static String usuario() {
        String v = System.getenv("UNI_TEST_USER");
        return v != null ? v : "root";
    }

    public static String senha() {
        String v = System.getenv("UNI_TEST_PASS");
        return v != null ? v : "123456";
    }

    public static Connection abrir() throws Exception {
        return DriverManager.getConnection(url(), usuario(), senha());
    }

    /** Permite pular os testes de integração quando não há banco de teste. */
    public static boolean disponivel() {
        try (Connection c = abrir()) {
            return c != null;
        } catch (Exception e) {
            return false;
        }
    }
}
