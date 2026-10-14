package br.com.lcsistemas.syspdv.torge.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.torge.PastaTorge;
import br.com.lcsistemas.syspdv.torge.RelatorioCsv;

import java.io.File;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Helpers do pacote TORGE. */
final class TorgeUtil {

    private TorgeUtil() { }

    static final String CHAVE_PASTA      = "pastaTorge";
    static final String MAPA_UNIDADE     = "mapaUnidadeTorge";
    static final String MAPA_NCM         = "mapaNcmTorge";
    static final String MAPA_CEST        = "mapaCestTorge";
    static final String MAPA_CLIENTE     = "mapaClienteTorge";
    static final String MAPA_CUSTO       = "mapaCustoTorge";

    /**
     * A pasta do ZIP, aberta uma vez e guardada no contexto.
     *
     * <p>Sai do próprio caminho do banco que o engine já conhece — o descompactador deixou os
     * relatórios ao lado do {@code .db}. Assim nenhum ramo novo precisa entrar no engine.
     */
    static PastaTorge pasta(MigracaoContext ctx) {
        Object o = ctx.get(CHAVE_PASTA);
        if (o instanceof PastaTorge) return (PastaTorge) o;
        PastaTorge p = PastaTorge.abrir(ctx.getConfig().getFbArquivo());
        ctx.put(CHAVE_PASTA, p);
        return p;
    }

    /**
     * O nome do cliente reduzido ao que dá para comparar.
     *
     * <p>O relatório de contas a receber traz <b>só o nome</b> do cliente — sem código e sem
     * CPF — então é por ele que o título acha o dono no cadastro do SQLite. Acento, caixa e
     * espaço repetido saem fora. No banco de referência os 795 títulos casaram com os 18 nomes
     * do cadastro, sem sobra.
     */
    static String chaveNome(String nome) {
        String s = nome == null ? "" : nome.trim();
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s.replaceAll("\\s+", " ").toUpperCase();
    }

    /**
     * O preço de custo por código de produto, lido do relatório de produtos.
     *
     * <p>O SQLite do TORGE <b>não tem</b> custo — só preço de venda e de atacado. O custo só
     * existe no relatório, e lá ele vem numa <b>segunda linha</b> abaixo da do produto
     * ({@code Preço Custo : R$4,49 ... Custo Médio : R$0,00 ... Preço : R$6,25}), por isso a
     * leitura guarda o código da linha anterior.
     *
     * @return código do produto &rarr; {@code {preco_custo, custo_medio}}
     */
    static Map<String, double[]> custos(File relatorio) {
        Map<String, double[]> saida = new HashMap<String, double[]>();
        if (relatorio == null) return saida;
        String ultimoCodigo = null;
        for (String[] c : RelatorioCsv.linhas(relatorio)) {
            String rotulos = junta(c);
            if (rotulos.contains("Custo") && ultimoCodigo != null) {
                saida.put(ultimoCodigo, new double[]{
                    valorDoRotulo(c, "Preço Custo"), valorDoRotulo(c, "Custo Médio") });
                ultimoCodigo = null;
                continue;
            }
            String codigo = c.length > 2 ? c[2] : "";
            if (codigo.matches("[0-9]+") && c.length > 4 && !c[4].isEmpty()) ultimoCodigo = codigo;
        }
        return saida;
    }

    /** O valor de um campo "Rótulo : R$9,99" dentro da linha de preços. */
    static double valorDoRotulo(String[] colunas, String rotulo) {
        for (String col : colunas) {
            if (col == null) continue;
            int i = col.indexOf(':');
            if (i < 0) continue;
            if (!col.substring(0, i).trim().equalsIgnoreCase(rotulo)) continue;
            return RelatorioCsv.dinheiro(col.substring(i + 1));
        }
        return 0;
    }

    private static String junta(String[] c) {
        StringBuilder sb = new StringBuilder();
        for (String x : c) if (x != null && !x.isEmpty()) sb.append(x).append(' ');
        return sb.toString();
    }

    /** Texto de uma coluna do relatório, sem estourar quando a linha vem curta. */
    static String col(String[] linha, int i) {
        return linha != null && i < linha.length && linha[i] != null ? linha[i].trim() : "";
    }

    /** As linhas de título do relatório de contas a receber. */
    static List<String[]> linhasDeTitulo(List<String[]> linhas) {
        List<String[]> saida = new java.util.ArrayList<String[]>();
        for (String[] c : linhas) {
            // A linha de dado é a que tem data de emissão na coluna 5; o cabeçalho do
            // relatório (empresa, CNPJ, IE, período) não tem.
            if (RelatorioCsv.ehData(col(c, 5))) saida.add(c);
        }
        return saida;
    }
}
