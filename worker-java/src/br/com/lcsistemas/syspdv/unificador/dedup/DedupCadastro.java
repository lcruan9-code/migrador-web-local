package br.com.lcsistemas.syspdv.unificador.dedup;

import br.com.lcsistemas.syspdv.unificador.Documentos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * De-para de cliente e fornecedor.
 *
 * <b>Cliente:</b> chave é o {@code cpf_cnpj} válido, desempate por {@code MIN(id)}.
 * Sem fallback por nome — homônimo é comum e juntar duas pessoas diferentes não
 * tem desfazer.
 *
 * <b>Fornecedor:</b> documento válido → nome, desempate por {@code MIN(id)}.
 * O fallback por nome existe porque {@code PADRAO} e {@code AJUSTE DE ESTOQUE}
 * existem nos dois lados com {@code 00.000.000/0000-00} e só se resolvem por nome.
 *
 * Documento zerado ou curto NUNCA é chave — ver {@link Documentos#ehChaveValida}.
 */
public final class DedupCadastro {

    /**
     * Clientes de balcão da filial, que não são migrados: o LC já tem o seu.
     * Comparados em caixa alta e sem espaços nas pontas.
     */
    public static final Set<String> BALCAO =
            new HashSet<String>(Arrays.asList("CLIENTE FINAL", "SAIDAS"));

    private DedupCadastro() {}

    /** Cliente: só documento, e o balcão fica de fora. */
    public static List<DestinoCadastro> resolverCliente(List<LinhaCadastro> filial,
                                                        List<LinhaCadastro> matriz) {
        return resolver(filial, matriz, false, true);
    }

    /** Fornecedor: documento e, quem não casar, nome. */
    public static List<DestinoCadastro> resolverFornecedor(List<LinhaCadastro> filial,
                                                           List<LinhaCadastro> matriz) {
        return resolver(filial, matriz, true, false);
    }

    private static List<DestinoCadastro> resolver(List<LinhaCadastro> filial,
                                                  List<LinhaCadastro> matriz,
                                                  boolean fallbackPorNome,
                                                  boolean excluirBalcao) {
        Map<String, Integer> porDocumento = new HashMap<String, Integer>();
        Map<String, Integer> porNome      = new HashMap<String, Integer>();

        for (LinhaCadastro c : matriz) {
            if (Documentos.ehChaveValida(c.getDocumento())) {
                menor(porDocumento, Documentos.normalizar(c.getDocumento()), c.getId());
            }
            if (fallbackPorNome) {
                String n = Chaves.nome(c.getNome());
                if (!n.isEmpty()) menor(porNome, n, c.getId());
            }
        }

        // Líder interno da filial: o mesmo documento pode aparecer em mais de um
        // cadastro da PRÓPRIA loja. Sem agrupar aqui, todos entram como novos e a
        // Conferência recusa a carga por "CPF/CNPJ duplicado" — sem saída para o
        // operador. O líder é o de menor id, o mesmo desempate do resto da cascata.
        Map<String, Integer> liderPorDocumento = new HashMap<String, Integer>();
        for (LinhaCadastro c : filial) {
            if (excluirBalcao && BALCAO.contains(Chaves.nome(c.getNome()))) continue;
            if (!Documentos.ehChaveValida(c.getDocumento())) continue;
            menor(liderPorDocumento, Documentos.normalizar(c.getDocumento()), c.getId());
        }

        List<DestinoCadastro> resultado = new ArrayList<DestinoCadastro>();
        for (LinhaCadastro c : filial) {
            if (excluirBalcao && BALCAO.contains(Chaves.nome(c.getNome()))) {
                resultado.add(new DestinoCadastro(c.getId(), null, DestinoCadastro.IGNORADO));
                continue;
            }

            Integer alvo = null;
            String  como = null;

            if (Documentos.ehChaveValida(c.getDocumento())) {
                alvo = porDocumento.get(Documentos.normalizar(c.getDocumento()));
                if (alvo != null) como = DestinoCadastro.POR_DOCUMENTO;
            }

            if (alvo == null && fallbackPorNome) {
                String n = Chaves.nome(c.getNome());
                if (!n.isEmpty()) {
                    alvo = porNome.get(n);
                    if (alvo != null) como = DestinoCadastro.POR_NOME;
                }
            }

            if (alvo != null) {
                resultado.add(new DestinoCadastro(c.getId(), alvo, como));
                continue;
            }

            // Não casou com a matriz: ou é o líder do seu documento dentro da filial,
            // ou é um irmão que entra atrás dele.
            Integer lider = Documentos.ehChaveValida(c.getDocumento())
                    ? liderPorDocumento.get(Documentos.normalizar(c.getDocumento()))
                    : null;
            int idLider = (lider == null) ? c.getId() : lider.intValue();
            resultado.add(new DestinoCadastro(c.getId(), null,
                    idLider == c.getId() ? DestinoCadastro.NOVO : DestinoCadastro.SEGUIDOR,
                    idLider));
        }
        return resultado;
    }

    private static void menor(Map<String, Integer> mapa, String chave, int id) {
        Integer atual = mapa.get(chave);
        if (atual == null || id < atual.intValue()) mapa.put(chave, Integer.valueOf(id));
    }
}
