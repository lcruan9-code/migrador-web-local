package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIC ({@code TabEst1.Unidade}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Não há cadastro de unidade no SIC: é texto digitado dentro do produto, e vem do jeito que
 * o operador digitou — {@code un,}, {@code UNID,}, {@code 4n}, {@code ?}, {@code [}, e até
 * código de barras inteiro no lugar da unidade. <b>Só entra o que é palavra</b> (letras, de 1
 * a 6); o resto cai na unidade padrão do produto.
 *
 * <p><b>O LC já nasce com 36 unidades</b> (UN, KG, CX...). Inserir "UN" outra vez criaria uma
 * cópia e o produto apontaria para ela, deixando o cadastro do cliente com duas unidades
 * iguais. Por isso o que já existe é <b>reaproveitado</b>, não recriado — é o mesmo
 * {@code unidade not in (select descricao from unidade)} do script manual, só que levando o
 * id da linha existente para o mapa do produto.
 */
public class SicUnidadeStep extends SicCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    /** {@code descricao} da unidade no LC. */
    private static final int DESCRICAO_MAX = 6;

    /** Onde o {@link #coletar} deixa o que já existia, para o {@link #execute} juntar. */
    private static final String REAPROVEITADAS = "unidadesReaproveitadasSic";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return SicUtil.MAPA_UNIDADE; }
    @Override String colunas()       { return "descricao, nome, fator_conversao, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, '', 1, NOW(), 1"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        super.execute(ctx);

        // O mapa do produto precisa das duas origens: as unidades criadas agora (que o
        // super acabou de pôr no contexto) e as que já vinham de fábrica no LC.
        Object novoO = ctx.get(chaveMapa());
        Object velhoO = ctx.get(REAPROVEITADAS);
        if (!(novoO instanceof Map) || !(velhoO instanceof Map)) return;

        Map<String, Integer> mapa = (Map<String, Integer>) novoO;
        Map<String, Integer> jaExistiam = (Map<String, Integer>) velhoO;
        int reusadas = 0;
        for (Map.Entry<String, Integer> e : jaExistiam.entrySet()) {
            if (mapa.put(e.getKey(), e.getValue()) == null) reusadas++;
        }
        LOG.info("[SicUnidadeStep] " + reusadas + " unidade(s) reaproveitada(s) do cadastro "
               + "de fabrica do LC; " + (mapa.size() - reusadas) + " criada(s) a partir do SIC.");
    }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        // Roda depois do DELETE do super: aqui só restam as 36 de fábrica.
        Map<String, Integer> jaExistem =
            SicUtil.jaExistem(ctx.getDestinoConn(), "unidade", "descricao");
        ctx.put(REAPROVEITADAS, jaExistem);

        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : produtos(ctx)) {
            String u = normalizar(SicUtil.txt(r, "Unidade"));
            if (u.isEmpty() || jaExistem.containsKey(u) || itens.containsKey(u)) continue;
            itens.put(u, new Object[]{ u });
        }
        return itens;
    }

    /**
     * A unidade só vale se for palavra.
     *
     * <p>Na base de referência o campo guarda coisas como {@code 7898091300931},
     * {@code T!Ue%Z*}, {@code 000001} e {@code [}. Nada disso é unidade de medida, e deixar
     * entrar encheria o cadastro do cliente de lixo que ele teria de apagar à mão.
     */
    static String normalizar(String bruto) {
        String s = (bruto == null ? "" : bruto).trim().toUpperCase();
        s = s.replace(".", "").replace(",", "").trim();
        if (s.isEmpty() || s.length() > DESCRICAO_MAX) return "";
        return s.matches("[A-Z]+") ? s : "";
    }
}
