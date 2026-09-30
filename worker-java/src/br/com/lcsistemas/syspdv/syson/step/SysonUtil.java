package br.com.lcsistemas.syspdv.syson.step;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

/**
 * Texto, datas e as limpezas de cadastro do SYSON PDV.
 *
 * <p>O SYSON guarda <b>data como texto</b> em quase tudo ({@code varchar(15)}), e em dois
 * formatos: {@code dd/MM/yyyy} no cadastro ({@code cadcliente.datacadastro},
 * {@code aprazo.dataVenda}) e {@code yyyy-MM-dd} na venda ({@code venda.data_venda}). Ler isso
 * com {@code rs.getDate} devolve null ou explode, então a conversão é feita aqui.
 */
final class SysonUtil {

    private SysonUtil() { }

    /**
     * Nomes que não viram categoria, subcategoria nem fabricante.
     *
     * <p>Na base de referência é quase tudo: 4.721 produtos com grupo {@code PADRAO}, 2.665 com
     * marca {@code PADRAO} e o subgrupo inteiro entre {@code PADRAO} e nulo. São o valor que o
     * PDV grava quando o operador não escolheu nada — criar cadastro com esse nome só suja o LC.
     */
    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList(
        "PADRAO", "PADRÃO", "DIVERSOS", "GERAL", "NAO INFORMADO", "NÃO INFORMADO",
        "SEM MARCA", "NENHUM", "0", "-", ","));

    /** Acima disso não é unidade de medida — é lixo no campo (a base tem um EAN ali). */
    private static final int MAX_UNIDADE = 9;

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String upper(String v) { return txt(v).toUpperCase(); }

    static boolean generico(String v) {
        String u = upper(v);
        return u.isEmpty() || GENERICOS.contains(u);
    }

    static String hoje()      { return new SimpleDateFormat("yyyy-MM-dd").format(new Date()); }
    static String agora()     { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()); }
    static String horaAgora() { return new SimpleDateFormat("HH:mm:ss").format(new Date()); }

    /**
     * A data de texto da origem em {@code yyyy-MM-dd}, ou null quando não é data.
     *
     * <p>Aceita os dois formatos que a base usa e recusa o resto ({@code 00/00/0000}, vazio,
     * {@code "null"}). Um ano fora de 1900-2100 também é recusado: o campo é livre e aparece
     * digitação errada.
     */
    static String data(String raw) {
        String v = txt(raw);
        if (v.length() < 8) return null;
        String d, m, a;
        if (v.charAt(2) == '/' || v.charAt(2) == '-') {          // dd/MM/yyyy
            d = v.substring(0, 2); m = v.substring(3, 5); a = v.substring(6, 10);
        } else if (v.length() >= 10 && (v.charAt(4) == '-' || v.charAt(4) == '/')) {   // yyyy-MM-dd
            a = v.substring(0, 4); m = v.substring(5, 7); d = v.substring(8, 10);
        } else {
            return null;
        }
        int ano, mes, dia;
        try {
            ano = Integer.parseInt(a); mes = Integer.parseInt(m); dia = Integer.parseInt(d);
        } catch (NumberFormatException e) {
            return null;
        }
        if (ano < 1900 || ano > 2100 || mes < 1 || mes > 12 || dia < 1 || dia > 31) return null;
        return String.format("%04d-%02d-%02d", Integer.valueOf(ano),
                             Integer.valueOf(mes), Integer.valueOf(dia));
    }

    /** A data da origem com a hora de agora; sem data, agora. */
    static String dataHora(String raw) {
        String d = data(raw);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /** {@code data} mais os dias do prazo — é assim que sai o vencimento do fiado. */
    static String maisDias(String dataIso, int dias) {
        if (dataIso == null) return null;
        if (dias <= 0) return dataIso;
        try {
            Calendar c = Calendar.getInstance();
            c.setTime(new SimpleDateFormat("yyyy-MM-dd").parse(dataIso));
            c.add(Calendar.DAY_OF_MONTH, dias);
            return new SimpleDateFormat("yyyy-MM-dd").format(c.getTime());
        } catch (Exception e) {
            return dataIso;
        }
    }

    /**
     * A unidade do produto, ou vazio quando o campo tem outra coisa.
     *
     * <p>SCRIPT: {@code length(unidade)>=1 and length(unidade)<10}. O corte existe porque o
     * campo é digitável: na base de referência um produto tem o próprio código de barras
     * gravado na unidade.
     */
    static String unidade(String raw) {
        String u = upper(raw);
        return (u.isEmpty() || u.length() > MAX_UNIDADE) ? "" : u;
    }

    /** No SYSON o registro morto é marcado com {@code ForaDeUso = 'SIM'}. */
    static boolean ativo(String foraDeUso) { return !"SIM".equalsIgnoreCase(txt(foraDeUso)); }
}
