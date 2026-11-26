package br.com.lcsistemas.syspdv.uniplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * UNIPLUS ({@code entidade} com {@code fornecedor = 1}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>A {@code entidade} é cliente E fornecedor, separados pelas colunas {@code cliente} e
 * {@code fornecedor} (smallint 0/1).
 *
 * <p><b>Na base de referência não há UM fornecedor</b> — medido em 26/11/2026: a tabela tem
 * <b>5 entidades</b>, todas com {@code fornecedor = 0}, e o {@code produto.idfornecedor} é 0 em
 * 3.177 produtos e NULL em 199 (nenhum preenchido). O step existe porque a origem suporta e o
 * script do setor migra; por isso ele <b>loga a distribuição do {@code fornecedor}</b>: 0
 * inseridos sem essa linha no log parece defeito do worker, e não é.
 *
 * <p><b>Telefone nos campos próprios</b> ({@code fone} e {@code fax}), além da observação. O
 * script do setor gravava os três números só dentro de um {@code concat(...)} na {@code obs} e
 * deixava {@code fone} e {@code fax} em branco, o que deixa a tela do LC sem contato
 * (contrato §5). A máscara do UNIPLUS é {@code (0xx22)2768-1272} — o {@code limparTelefone} do
 * {@code StepBase} conhece esse "0xx" legado.
 *
 * <p>Deixa {@code ctx["mapaFornecedorUniplus"]} ({@code entidade.id → fornecedor.id}) — é por ele
 * que o produto encontra o fornecedor, pelo <b>código</b>, não pelo nome como fazia o script.
 */
public class UniFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = UniUtil.MAPA_FORNECEDOR;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDORES_FIXOS + 1), "reset AI fornecedor");

        logarDistribuicao(pg, "fornecedor");

        UniCidades cidades = UniCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                 ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(UniEntidadeSql.SELECT + " WHERE e.fornecedor = 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, tipo, "
                + "endereco, numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, "
                + "id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = UniUtil.txt(rs, "nome");
                if (nome.isEmpty()) { ign++; continue; }   // SCRIPT: length(trim(nome)) >= 1

                String id = UniUtil.txt(rs, "id");
                String razao = UniUtil.txt(rs, "razaosocial");
                String doc = UniUtil.digitos(UniUtil.txt(rs, "cnpjcpf"));
                String telefone = UniUtil.txt(rs, "telefone");
                String celular = UniUtil.txt(rs, "celular");
                String fax = UniUtil.txt(rs, "fax");
                int[] cid = cidades.resolve(UniUtil.inteiro(rs, "ibge"),
                                            UniUtil.txt(rs, "cidade_nome"), UniUtil.txt(rs, "uf"));

                String obs = "CODIGO ORIGEM: " + UniUtil.txt(rs, "codigo")
                    + "\nFONE: " + telefone + " / CEL: " + celular + " / FAX: " + fax
                    + "\nCONTATO: " + UniUtil.txt(rs, "nomecontato")
                    + " " + UniUtil.txt(rs, "telefonecontato")
                    + "\nMIGRACAO UNIPLUS";

                try {
                    pst.setString(1, fit((razao.isEmpty() ? nome : razao).toUpperCase(), 80));
                    pst.setString(2, fit(nome.toUpperCase(), 80));
                    pst.setString(3, fit(doc, 19));
                    pst.setString(4, fit(UniUtil.txt(rs, "inscricaoestadual"), 20));
                    pst.setString(5, doc.length() == DIGITOS_CNPJ ? "J" : "F");
                    pst.setString(6, fit(UniUtil.txt(rs, "endereco"), 80));
                    pst.setString(7, fit(UniUtil.txt(rs, "numeroendereco"), 10));
                    pst.setString(8, fit(UniUtil.txt(rs, "bairro"), 45));
                    pst.setString(9, fit(UniUtil.digitos(UniUtil.txt(rs, "cep")), 20));
                    pst.setString(10, limparTelefone(telefone.isEmpty() ? celular : telefone, 14));
                    pst.setString(11, limparTelefone(fax.isEmpty()
                                                     ? (telefone.isEmpty() ? "" : celular) : fax, 14));
                    pst.setString(12, fit(UniUtil.txt(rs, "email"), 80));
                    pst.setString(13, obs);
                    pst.setString(14, UniUtil.inteiro(rs, "inativo") == 0 ? "1" : "0");
                    pst.setInt(15, cid[0]);
                    pst.setInt(16, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[UniFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo entidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Por que o fornecedor pode sair zerado — sem isto no log, 0 inseridos parece defeito. */
    private void logarDistribuicao(Connection pg, String coluna) {
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT COALESCE(CAST(" + coluna + " AS varchar),'(nulo)'),"
                + " COUNT(*) FROM entidade GROUP BY 1");
            StringBuilder sb = new StringBuilder();
            while (rs.next()) sb.append(" ").append(rs.getString(1)).append("=").append(rs.getInt(2));
            LOG.info("[UniFornecedorStep] distribuicao de entidade." + coluna + ":" + sb);
        } catch (SQLException e) {
            LOG.warning("[UniFornecedorStep] lendo distribuicao de " + coluna + ": " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
