package br.com.lcsistemas.syspdv.solucaomendes.step;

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
 * SOLUÇÃO MENDES ({@code CLIENTES} com {@code CLI_TIPO = '2'}) &rarr;
 * {@code lc_sistemas.fornecedor}.
 *
 * <p><b>Cliente e fornecedor moram na mesma tabela</b>, separados pelo {@code CLI_TIPO}:
 * {@code '1'} é cliente e {@code '2'} é fornecedor. Não é adivinhação — na base de referência
 * as 2.566 compras e o {@code PRODUTO.CLI_CODIGO} de 4.417 produtos apontam todos para
 * registros do tipo 2, e as vendas identificadas apontam para o tipo 1.
 *
 * <p>São 41 fornecedores: distribuidoras de medicamento do CE e do PI.
 *
 * <p><b>O fornecedor do LC só tem uma coluna de telefone</b> ({@code fone}) e não tem
 * complemento: o primeiro telefone preenchido vai para a coluna, os demais para a observação,
 * e o complemento entra colado no endereço.
 *
 * <p>Deixa {@code ctx[mapaFornecedorSm]} ({@code CLI_CODIGO} &rarr; {@code fornecedor.id}) para
 * o produto e o contas a pagar ligarem.
 */
public class SmFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDOR_FIXOS + 1),
                   "reset AI fornecedor");

        SmCidades cidades = SmCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, endereco, numero, bairro, "
                + "cep, fone, email_site, obs, cnpj_cpf, ie, tipo, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CLI_CODIGO, CLI_NOME, APELIDO, CONTATO, ENDERECO, NUMERO, COMPLEMENTO, "
              + "BAIRRO, CEP, CIDADE, UF, MUNI_CODIGO, CNPJ, CPF, INSCRICAO_ESTADUAL, "
              + "TIPO_PESSOA, TELEFONE_1, TELEFONE_2, CELULAR_1, FAX_1, CLI_EMAIL, CLI_BLOQUEADO "
              + "FROM CLIENTES WHERE CLI_TIPO = '" + SmUtil.TIPO_FORNECEDOR + "' ORDER BY CLI_NOME");

            while (rs.next()) {
                String razao = SmUtil.upper(rs, "CLI_NOME");
                if (razao.isEmpty()) { ign++; continue; }
                String fantasia = SmUtil.upper(rs, "APELIDO");
                if (fantasia.isEmpty()) fantasia = razao;

                String codigo = SmUtil.txt(rs, "CLI_CODIGO");
                String documento = documento(rs);
                int[] cid = cidades.resolver(SmUtil.inteiro(rs, "MUNI_CODIGO"),
                                             SmUtil.txt(rs, "CIDADE"), SmUtil.txt(rs, "UF"));

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(fantasia, 80));
                    pst.setString(3, fit(endereco(rs), 80));
                    pst.setString(4, fit(SmUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(5, fit(SmUtil.upper(rs, "BAIRRO"), 45));
                    pst.setString(6, fit(SmUtil.txt(rs, "CEP"), 20));
                    pst.setString(7, limparTelefone(telefonePrincipal(rs), 14));
                    pst.setString(8, fit(SmUtil.txt(rs, "CLI_EMAIL"), 80));
                    pst.setString(9, obs(rs));
                    pst.setString(10, fit(documento, 19));
                    pst.setString(11, fit(SmUtil.txt(rs, "INSCRICAO_ESTADUAL"), 20));
                    pst.setString(12, juridica(rs, documento) ? "J" : "F");
                    pst.setString(13, SmUtil.ativo(SmUtil.txt(rs, "CLI_BLOQUEADO")) ? "S" : "N");
                    pst.setInt(14, cid[0]);
                    pst.setInt(15, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) {
                        mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(SmUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** CNPJ e CPF são colunas separadas na origem; o LC tem uma só. */
    static String documento(ResultSet rs) {
        String cnpj = SmUtil.txt(rs, "CNPJ").replaceAll("[^0-9]", "");
        if (!cnpj.isEmpty()) return cnpj;
        return SmUtil.txt(rs, "CPF").replaceAll("[^0-9]", "");
    }

    /** O {@code TIPO_PESSOA} manda; sem ele, decide o tamanho do documento. */
    static boolean juridica(ResultSet rs, String documento) {
        String tp = SmUtil.upper(rs, "TIPO_PESSOA");
        if ("J".equals(tp)) return true;
        if ("F".equals(tp)) return false;
        return documento.length() > 11;
    }

    /** O LC nao tem complemento no fornecedor: ele vai colado no endereco. */
    private static String endereco(ResultSet rs) {
        String rua = SmUtil.upper(rs, "ENDERECO");
        String comp = SmUtil.upper(rs, "COMPLEMENTO");
        if (comp.isEmpty()) return rua;
        return rua.isEmpty() ? comp : rua + " - " + comp;
    }

    /** O primeiro telefone preenchido — é o único que cabe na coluna do LC. */
    private static String telefonePrincipal(ResultSet rs) {
        String[] candidatos = { "TELEFONE_1", "CELULAR_1", "TELEFONE_2", "FAX_1" };
        for (int i = 0; i < candidatos.length; i++) {
            String tel = SmUtil.txt(rs, candidatos[i]);
            if (!tel.isEmpty()) return tel;
        }
        return "";
    }

    /** Os telefones que sobraram, o contato e a marca da migração. */
    private static String obs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        anexar(sb, "CONTATO", SmUtil.txt(rs, "CONTATO"));
        anexar(sb, "TELEFONE 2", SmUtil.txt(rs, "TELEFONE_2"));
        anexar(sb, "CELULAR", SmUtil.txt(rs, "CELULAR_1"));
        anexar(sb, "FAX", SmUtil.txt(rs, "FAX_1"));
        return sb.append("MIGRADO DO SISTEMA SOLUCAO MENDES").toString();
    }

    private static void anexar(StringBuilder sb, String rotulo, String valor) {
        if (valor != null && !valor.isEmpty()) sb.append(rotulo).append(": ").append(valor).append("\n");
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
