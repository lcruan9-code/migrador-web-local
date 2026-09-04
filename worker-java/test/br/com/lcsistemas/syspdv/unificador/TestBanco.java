package br.com.lcsistemas.syspdv.unificador;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Conexão para os testes de integração do unificador.
 *
 * NÃO existe valor padrão de propósito. Sem UNI_TEST_URL definida, os testes de banco
 * são pulados. Um padrão apontando para localhost:3306 faria a suíte criar e apagar
 * bancos no MySQL de produção da máquina, que hospeda bases de clientes.
 *
 * Para rodar os testes de banco, suba um MySQL descartável e exporte:
 *   UNI_TEST_URL   jdbc:mysql://localhost:3399/?useSSL=false&allowPublicKeyRetrieval=true
 *   UNI_TEST_USER  root
 *   UNI_TEST_PASS  testpwd
 *
 * Todo schema criado pelos testes tem prefixo `unitest_` e é destruído no fim.
 */
public final class TestBanco {

    private TestBanco() {}

    public static String url()     { return System.getenv("UNI_TEST_URL"); }
    public static String usuario() { return System.getenv("UNI_TEST_USER"); }
    public static String senha()   { return System.getenv("UNI_TEST_PASS"); }

    public static Connection abrir() throws Exception {
        String u = url();
        if (u == null || u.trim().isEmpty()) {
            throw new IllegalStateException(
                    "UNI_TEST_URL nao definida. Os testes de banco exigem um MySQL "
                  + "descartavel; nunca use o MySQL de producao da maquina.");
        }
        return DriverManager.getConnection(u, usuario(), senha());
    }

    /** Permite pular os testes de integração quando não há banco de teste configurado. */
    public static boolean disponivel() {
        String u = url();
        if (u == null || u.trim().isEmpty()) return false;
        try (Connection c = abrir()) {
            return c != null;
        } catch (Exception e) {
            return false;
        }
    }
}
