package br.com.lcsistemas.syspdv.extracao;

import br.com.lcsistemas.syspdv.extracao.modelo.EmpresaAlvo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Decide, para cada empresa do banco, qual local de estoque e qual coluna usar.
 *
 * O banco de saída é NORMALIZADO: empresa N passa a usar o local N. Isto difere do
 * unificador de propósito — lá o destino é um banco vivo cuja numeração precisa ser
 * respeitada (na MDV a empresa 2 usava o local 3), enquanto aqui o destino é um banco
 * novo, onde normalizar é o resultado desejado.
 *
 * Lógica pura: sem banco, para poder ser testada sozinha.
 */
public final class PlanoEmpresas {

    private PlanoEmpresas() {}

    public static List<EmpresaAlvo> montar(List<Integer> idsEmpresa) {
        List<EmpresaAlvo> plano = new ArrayList<EmpresaAlvo>();
        if (idsEmpresa == null || idsEmpresa.isEmpty()) return plano;

        List<Integer> ordenados = new ArrayList<Integer>(idsEmpresa);
        Collections.sort(ordenados);

        for (Integer id : ordenados) {
            int n = id.intValue();
            plano.add(new EmpresaAlvo(n, n, n == 1 ? "estoque" : "estoque" + n));
        }
        return plano;
    }
}
