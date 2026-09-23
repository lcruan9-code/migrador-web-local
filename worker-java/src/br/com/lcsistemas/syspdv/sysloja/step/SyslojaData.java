package br.com.lcsistemas.syspdv.sysloja.step;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;

/**
 * Datas do SYS LOJA / TK2000 no formato que o MySQL de destino aceita como texto.
 *
 * <p>O script monta {@code concat(datacadastro,' ',time(now()))} e {@code date(now())} dentro
 * do SQL; aqui os dois saem prontos do Java, porque origem e destino são conexões separadas.
 */
final class SyslojaData {

    private SyslojaData() { }

    static String hoje() {
        return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
    }

    static String agora() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    /** Hora corrente — o script usa {@code time(now())} para completar a data de cadastro. */
    static String horaAgora() {
        return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
    }

    /** {@code yyyy-MM-dd} da coluna, ou null quando a origem não tem data. */
    static String data(ResultSet rs, String coluna) {
        try {
            Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /**
     * SCRIPT: {@code if(datacadastro is null, now(), concat(datacadastro,' ',time(now())))} —
     * a data da origem com a hora de agora; sem data na origem, agora inteiro.
     */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }
}
