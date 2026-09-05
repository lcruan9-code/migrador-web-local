package br.com.lcsistemas.syspdv.unificador.step;

import br.com.lcsistemas.syspdv.unificador.dedup.DedupCadastro;
import br.com.lcsistemas.syspdv.unificador.dedup.DestinoCadastro;
import br.com.lcsistemas.syspdv.unificador.dedup.LinhaCadastro;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Step 2 — de-para de cliente: só o CPF/CNPJ válido, desempate por {@code MIN(id)}.
 *
 * Sem fallback por nome, e sem documento zerado como chave: na unificação de
 * 2026-09-03 a filial tinha CLIENTE FINAL e SAIDAS com CPF zerado e a matriz tinha
 * dois clientes reais com o mesmo zero — casar pelo documento cru ligaria o balcão
 * da filial a uma pessoa física. Esses clientes de balcão também não são migrados.
 */
public class MapaClienteStep extends StepUnificacaoBase {

    @Override public String nome() { return "MapaCliente"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        List<LinhaCadastro> filial = ler(ctx, ctx.getSchemaFilial());
        List<LinhaCadastro> matriz = ler(ctx, ctx.getSchemaMatriz());

        List<DestinoCadastro> destinos = DedupCadastro.resolverCliente(filial, matriz);
        Mapas.gravarCadastro(ctx.getConn(), ctx.getSchemaMatriz(), Mapas.MAP_CLIENTE,
                ctx.getSchemaFilial(), destinos);

        long casou = 0, novos = 0, balcao = 0;
        for (DestinoCadastro d : destinos) {
            if (d.ehIgnorado())    balcao++;
            else if (d.casou())    casou++;
            else                   novos++;
        }

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(destinos.size());
        c.ignorados(balcao);
        c.detalhe(casou + " ja existem, " + novos + " serao criados, "
                + balcao + " de balcao ficam de fora");
        ctx.log("[MapaCliente] " + filial.size() + " clientes da filial: " + casou
                + " reaproveitados, " + novos + " novos, " + balcao + " de balcao ignorados.");

        exigirIgual(filial.size(),
                umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), Mapas.MAP_CLIENTE)
                        + " WHERE schema_origem = '" + ctx.getSchemaFilial() + "'"),
                "de-para de cliente incompleto");
    }

    static List<LinhaCadastro> ler(UnificadorContexto ctx, String schema) throws SQLException {
        List<LinhaCadastro> linhas = new ArrayList<LinhaCadastro>();
        String sql = "SELECT id, cpf_cnpj, nome FROM " + tabela(schema, "cliente") + " ORDER BY id";
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                linhas.add(new LinhaCadastro(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return linhas;
    }
}
