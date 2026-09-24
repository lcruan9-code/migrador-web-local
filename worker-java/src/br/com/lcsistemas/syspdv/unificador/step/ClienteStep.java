package br.com.lcsistemas.syspdv.unificador.step;

import br.com.lcsistemas.syspdv.unificador.dedup.DestinoCadastro;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Step 8 — cria na matriz apenas os clientes que o de-para marcou como novos.
 *
 * Os clientes de balcão da filial ({@code CLIENTE FINAL}, {@code SAIDAS}) ficaram
 * marcados como ignorados no de-para e não chegam aqui: o LC já tem o seu.
 */
public class ClienteStep extends StepUnificacaoBase {

    @Override public String nome() { return "Cliente"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        if (!ctx.quer("CLIENTE")) {
            ctx.contagem(nome()).detalhe("fora do escopo escolhido");
            return;
        }

        String mapa = tabela(ctx.getSchemaMatriz(), Mapas.MAP_CLIENTE);
        String novos = "EXISTS (SELECT 1 FROM " + mapa + " x WHERE x.schema_origem = '"
                     + ctx.getSchemaFilial() + "' AND x.id_origem = e.id "
                     + "AND x.id_destino IS NULL AND x.criterio = '" + DestinoCadastro.NOVO + "')";

        Map<String, String> ov = new LinkedHashMap<String, String>();
        ov.put("id_empresa", String.valueOf(UnificadorContexto.ID_EMPRESA_MATRIZ));
        ov.put(Mapas.COL_ID_ORIGEM,     "e.id");
        ov.put(Mapas.COL_SCHEMA_ORIGEM, "'" + ctx.getSchemaFilial() + "'");

        long inseridos = executar(ctx, montarCopia(ctx, "cliente", ov, "e", novos));

        executar(ctx,
                "UPDATE " + mapa + " x "
              + "JOIN " + tabela(ctx.getSchemaMatriz(), "cliente") + " cl "
              + "  ON cl." + ident(Mapas.COL_SCHEMA_ORIGEM) + " = x.schema_origem "
              + " AND cl." + ident(Mapas.COL_ID_ORIGEM)     + " = x.id_origem "
              + "SET x.id_destino = cl.id "
              + "WHERE x.schema_origem = '" + ctx.getSchemaFilial() + "' AND x.id_destino IS NULL");

        // Irmaos do mesmo documento herdam o destino do lider — e' o que impede o mesmo
        // CPF/CNPJ de virar dois cadastros dentro de uma loja so'.
        long seguidores = executar(ctx,
                "UPDATE " + mapa + " x "
              + "JOIN " + mapa + " l "
              + "  ON l.schema_origem = x.schema_origem AND l.id_origem = x.id_lider "
              + "SET x.id_destino = l.id_destino "
              + "WHERE x.schema_origem = '" + ctx.getSchemaFilial() + "' "
              + "  AND x.id_destino IS NULL AND l.id_destino IS NOT NULL");
        if (seguidores > 0) {
            ctx.log("[Cliente]  " + seguidores + " cadastro(s) agrupado(s) no irmao de mesmo documento.");
        }

        // Sem destino só pode sobrar quem foi deliberadamente deixado de fora (balcão).
        long semDestino = umNumero(ctx,
                "SELECT COUNT(*) FROM " + mapa + " WHERE schema_origem = '" + ctx.getSchemaFilial()
              + "' AND id_destino IS NULL AND criterio <> '" + DestinoCadastro.IGNORADO + "'");

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(inseridos);
        c.detalhe(inseridos + " cliente(s) novo(s) na matriz");
        ctx.log("[Cliente] " + inseridos + " cliente(s) criado(s) na matriz.");

        exigirIgual(0, semDestino, "cliente da filial sem destino apos a insercao");
    }
}
