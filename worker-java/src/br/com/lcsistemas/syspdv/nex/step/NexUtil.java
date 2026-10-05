package br.com.lcsistemas.syspdv.nex.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.nex.BancoNex;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Leitura dos valores do NEX e as limpezas de cadastro. */
final class NexUtil {

    private NexUtil() { }

    /** A chave onde o engine deixa a pasta do banco. */
    static final String CHAVE_BANCO = "bancoNex";

    static final String MAPA_CATEGORIA   = "mapaCategoriaNex";
    static final String MAPA_MARCA       = "mapaMarcaNex";
    static final String MAPA_UNIDADE     = "mapaUnidadeNex";
    static final String MAPA_FORNECEDOR  = "mapaFornecedorNex";
    static final String MAPA_CLIENTE     = "mapaClienteNex";

    /** Nomes que não viram cadastro de categoria, marca ou unidade. */
    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList(
        "PADRAO", "PADRÃO", "DIVERSOS", "GERAL", "NAO INFORMADO", "NÃO INFORMADO", "SEM MARCA"));

    static BancoNex banco(MigracaoContext ctx) {
        Object o = ctx.get(CHAVE_BANCO);
        if (o instanceof BancoNex) return (BancoNex) o;
        throw new IllegalStateException("A pasta do NEX nao foi aberta pelo engine.");
    }

    static String txt(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        return v == null ? "" : String.valueOf(v).trim();
    }

    static String upper(Map<String, Object> r, String campo) { return txt(r, campo).toUpperCase(); }

    static boolean generico(String v) {
        String u = v == null ? "" : v.trim().toUpperCase();
        return u.isEmpty() || GENERICOS.contains(u);
    }

    static double num(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        if (v instanceof Number) {
            double d = ((Number) v).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) return 0;
            if (d > 99999999.9999 || d < -99999999.9999) return 0;
            return d;
        }
        return 0;
    }

    /** Inteiro de um campo numérico; null quando vazio ou zero (que no NEX é "sem ligação"). */
    static Integer inteiro(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        if (v instanceof Number) {
            int i = ((Number) v).intValue();
            return i == 0 ? null : Integer.valueOf(i);
        }
        return null;
    }

    static boolean flag(Map<String, Object> r, String campo) {
        return Boolean.TRUE.equals(r.get(campo));
    }

    /** Só os dígitos — CPF/CNPJ, CEP e IBGE vêm formatados de um jeito em cada cadastro. */
    static String digitos(String v) {
        return v == null ? "" : v.replaceAll("[^0-9]", "");
    }
}
