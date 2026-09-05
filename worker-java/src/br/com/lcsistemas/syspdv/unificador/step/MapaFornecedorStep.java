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
 * Step 1 — de-para de fornecedor: CNPJ/CPF válido → nome.
 *
 * O fallback por nome não é opcional aqui: {@code PADRAO} e
 * {@code AJUSTE DE ESTOQUE} existem nos dois lados com {@code 00.000.000/0000-00}
 * e só se resolvem pelo nome. Documento zerado nunca é chave.
 */
public class MapaFornecedorStep extends StepUnificacaoBase {

    @Override public String nome() { return "MapaFornecedor"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        List<LinhaCadastro> filial = ler(ctx, ctx.getSchemaFilial());
        List<LinhaCadastro> matriz = ler(ctx, ctx.getSchemaMatriz());

        List<DestinoCadastro> destinos = DedupCadastro.resolverFornecedor(filial, matriz);
        Mapas.gravarCadastro(ctx.getConn(), ctx.getSchemaMatriz(), Mapas.MAP_FORNECEDOR,
                ctx.getSchemaFilial(), destinos);

        long casou = 0, novos = 0;
        for (DestinoCadastro d : destinos) {
            if (d.casou()) casou++; else novos++;
        }

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(destinos.size());
        c.detalhe(casou + " ja existem na matriz, " + novos + " serao criados");
        ctx.log("[MapaFornecedor] " + filial.size() + " fornecedores da filial: "
                + casou + " reaproveitados, " + novos + " novos.");

        // De-para completo: nenhum fornecedor da filial pode ficar sem linha.
        exigirIgual(filial.size(),
                umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), Mapas.MAP_FORNECEDOR)
                        + " WHERE schema_origem = '" + ctx.getSchemaFilial() + "'"),
                "de-para de fornecedor incompleto");
    }

    static List<LinhaCadastro> ler(UnificadorContexto ctx, String schema) throws SQLException {
        List<LinhaCadastro> linhas = new ArrayList<LinhaCadastro>();
        String sql = "SELECT id, cnpj_cpf, nome FROM " + tabela(schema, "fornecedor") + " ORDER BY id";
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                linhas.add(new LinhaCadastro(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return linhas;
    }
}
