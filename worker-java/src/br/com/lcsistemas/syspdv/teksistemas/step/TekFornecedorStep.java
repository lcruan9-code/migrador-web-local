package br.com.lcsistemas.syspdv.teksistemas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * TEK Sistemas ({@code FORNECEDOR}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>103 cadastros na base de referência. O produto aponta pelo
 * {@code PRODUTO.FRK_FORNECEDORCOMPRA} e o contas a pagar pelo
 * {@code CONTASPAGAR.FRK_FORNECEDOR} — os dois pelo {@code PRK}, que é a chave do mapa.
 *
 * <p><b>A cidade é o código IBGE</b> ({@code FRK_CIDADE} = {@code CIDADE.PRK} = o próprio
 * IBGE), então não há casamento por nome: o número entra direto no mapa do LC. 86 dos 103
 * têm o código; o resto cai no padrão escolhido no portal.
 *
 * <p>O fornecedor do LC só tem uma coluna de telefone ({@code fone}) e <b>nenhuma de
 * complemento de endereço</b>; contato e complemento vão para a observação.
 */
public class TekFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                 + (FORNECEDOR_FIXOS + 1), "reset AI fornecedor");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, endereco, numero, "
                + "bairro, cep, fone, email_site, obs, cnpj_cpf, ie, tipo, ativo, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT PRK, RAZAOSOCIAL, NOMEFANTASIA, ENDERECO, NUMERO, COMPLEMENTO, BAIRRO, "
              + "CEP, TELEFONE, EMAIL, CNPJ, INSCRICAOESTADUAL, CONTATO, BLOQUEIO, FRK_CIDADE "
              + "FROM FORNECEDOR ORDER BY RAZAOSOCIAL");

            while (rs.next()) {
                String razao = TekUtil.upper(rs, "RAZAOSOCIAL");
                String fantasia = TekUtil.upper(rs, "NOMEFANTASIA");
                if (razao.isEmpty()) razao = fantasia;
                if (razao.isEmpty()) { ign++; continue; }
                if (fantasia.isEmpty()) fantasia = razao;

                String chave = TekUtil.txt(rs, "PRK");
                String documento = TekUtil.txt(rs, "CNPJ").replaceAll("[^0-9]", "");
                String ie = TekUtil.txt(rs, "INSCRICAOESTADUAL");
                int[] cid = resolverCidade(cidades, TekUtil.txt(rs, "FRK_CIDADE"),
                                           cidadeDefault, estadoDefault);

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(fantasia, 80));
                    pst.setString(3, fit(TekUtil.upper(rs, "ENDERECO"), 80));
                    pst.setString(4, fit(TekUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(5, fit(TekUtil.upper(rs, "BAIRRO"), 45));
                    pst.setString(6, fit(TekUtil.txt(rs, "CEP"), 20));
                    pst.setString(7, limparTelefone(TekUtil.txt(rs, "TELEFONE"), 14));
                    pst.setString(8, fit(TekUtil.txt(rs, "EMAIL"), 80));
                    pst.setString(9, obs(rs));
                    pst.setString(10, fit(documento, 19));
                    pst.setString(11, fit(ie, 20));
                    pst.setString(12, documento.length() > 11 ? "J" : "F");
                    pst.setString(13, TekUtil.ativo(TekUtil.txt(rs, "BLOQUEIO")) ? "S" : "N");
                    pst.setInt(14, cid[0]);
                    pst.setInt(15, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !chave.isEmpty()) {
                        mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TekFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(TekUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * A cidade pelo código IBGE que a origem guarda; sem código casável vai o padrão do portal.
     *
     * <p>O {@code FRK_CIDADE} do fornecedor é numérico e o do cliente é texto — os dois
     * carregam o mesmo IBGE, então a leitura é por texto e a conversão fica aqui.
     */
    static int[] resolverCidade(Map<Integer, int[]> cidades, String ibgeBruto,
                                int cidadeDefault, int estadoDefault) {
        Integer ibge = toIntOrNull((ibgeBruto == null ? "" : ibgeBruto).replaceAll("[^0-9]", ""));
        if (ibge != null) {
            int[] par = cidades.get(ibge);
            if (par != null) return par;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    /**
     * O que o LC não tem onde guardar no cadastro de fornecedor.
     *
     * <p>O {@code fornecedor} do LC não tem coluna de complemento de endereço (o
     * {@code cliente} tem), então o complemento vem para cá em vez de se perder.
     */
    private static String obs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        anexar(sb, "CONTATO", TekUtil.txt(rs, "CONTATO"));
        anexar(sb, "COMPLEMENTO", TekUtil.upper(rs, "COMPLEMENTO"));
        return sb.append("MIGRADO DO SISTEMA TEK SISTEMAS").toString();
    }

    private static void anexar(StringBuilder sb, String rotulo, String valor) {
        if (valor != null && !valor.isEmpty()) {
            sb.append(rotulo).append(": ").append(valor).append("\n");
        }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
