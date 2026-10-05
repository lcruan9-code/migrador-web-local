package br.com.lcsistemas.syspdv.nex.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NEX ({@code Cliente.nx1} com {@code Fornecedor = true}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p><b>Cliente e fornecedor são a mesma tabela no NEX</b>, separados por um booleano. No banco
 * de referência são 582 cadastros, dos quais 42 têm a marca de fornecedor — e é por eles que o
 * produto ({@code Produto.Fornecedor}) e o contas a pagar ({@code CP.Fornecedor}) apontam, pelo
 * {@code ID} do cadastro.
 *
 * <p>Deixa {@code ctx["mapaFornecedorNex"]} ({@code Cliente.ID → fornecedor.id}).
 *
 * <p>Telefone e celular vão nos campos próprios ({@code fone} e {@code fax}, que são os dois que
 * o fornecedor do LC tem).
 */
public class NexFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA = NexUtil.MAPA_FORNECEDOR;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, Object>> linhas = NexUtil.banco(ctx).ler("Cliente");

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDORES_FIXOS + 1), "reset AI fornecedor");

        NexCidades cidades = NexCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                 ctx.getConfig().getEstadoDefaultId());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, endereco, "
                + "numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, Object> r : linhas) {
                if (!NexUtil.flag(r, "Fornecedor")) continue;
                String nome = NexUtil.txt(r, "Nome");
                if (nome.isEmpty()) { ign++; continue; }

                String fone = NexUtil.txt(r, "Telefone");
                String cel  = NexUtil.txt(r, "Celular");
                int[] cid = cidades.resolve(NexUtil.txt(r, "End_CodMun"),
                                            NexUtil.txt(r, "Cidade"), NexUtil.txt(r, "UF"));
                String obs = "CODIGO ORIGEM: " + NexUtil.txt(r, "Codigo")
                    + "\nCEL: " + cel
                    + "\nOBS: " + NexUtil.txt(r, "Obs")
                    + "\nMIGRACAO NEX";

                try {
                    pst.setString(1,  fit(nome.toUpperCase(), 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(NexUtil.digitos(NexUtil.txt(r, "Cpf")), 19));
                    pst.setString(4,  fit(endereco(r), 80));
                    pst.setString(5,  fit(NexUtil.txt(r, "End_Numero"), 10));
                    pst.setString(6,  fit(NexUtil.txt(r, "Bairro"), 45));
                    pst.setString(7,  fit(NexUtil.digitos(NexUtil.txt(r, "CEP")), 20));
                    pst.setString(8,  limparTelefone(fone, 14));
                    pst.setString(9,  limparTelefone(cel, 14));
                    pst.setString(10, fit(NexUtil.txt(r, "Email"), 80));
                    pst.setString(11, obs);
                    pst.setString(12, NexUtil.flag(r, "Inativo") ? "0" : "1");
                    pst.setInt(13, cid[0]);
                    pst.setInt(14, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    Integer idOrigem = NexUtil.inteiro(r, "ID");
                    if (gk.next() && idOrigem != null) mapa.put(idOrigem, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NexFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O LC tem uma coluna só de endereço; o NEX tem duas linhas + complemento. */
    static String endereco(Map<String, Object> r) {
        String e1 = NexUtil.txt(r, "Endereco");
        String e2 = NexUtil.txt(r, "Endereco2");
        return e2.isEmpty() ? e1 : (e1 + " - " + e2);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
