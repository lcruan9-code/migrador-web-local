package br.com.lcsistemas.syspdv.erpretaguarda.step;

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
 * ERP RETAGUARDA ({@code PESSOA} com {@code FORN = 'S'}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>A {@code PESSOA} é cliente E fornecedor, separados pelas colunas {@code CLI} e {@code FORN}.
 *
 * <p><b>Na base de referência não há UM fornecedor sequer</b> — medido em 24/11/2026:
 * {@code FORN = 'N'} nas 361 pessoas, e as tabelas que tocam fornecedor
 * ({@code COMPRA}, {@code COMPRA_ITENS}, {@code CPAGAR}, {@code XMLPRODUTO}) estão todas vazias.
 * O step existe porque a origem <b>suporta</b> fornecedor e o script do setor migra; esta base é
 * que não tem. Por isso ele <b>loga a distribuição do {@code FORN}</b>: 0 inseridos sem essa linha
 * no log parece defeito do worker, e não é.
 *
 * <p><b>Telefone nos campos próprios</b> ({@code fone} e {@code fax}), além da observação. O
 * script do setor gravava só
 * {@code concat('TELEFONE: ', fone1, '\nCELULAR: ', '\nFAX: ')} na obs — com celular e fax vazios
 * de propósito — e deixava `fone` e `fax` em branco, o que deixa a tela do LC sem contato
 * (contrato §5).
 *
 * <p>Deixa {@code ctx["mapaFornecedorErpRet"]} ({@code PESSOA.CODIGO → fornecedor.id}).
 */
public class ErpRetFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = ErpRetUtil.MAPA_FORNECEDOR;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDORES_FIXOS + 1), "reset AI fornecedor");

        logarDistribuicaoForn(fb);

        ErpRetCidades cidades = ErpRetCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                       ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, RAZAO, FANTASIA, CNPJ, IE, ENDERECO, NUMERO, COMPLEMENTO, "
                + "BAIRRO, CEP, CODMUN, MUNICIPIO, UF, FONE1, CELULAR1, WHATSAPP "
                + "FROM PESSOA WHERE UPPER(FORN) = 'S'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, tipo, "
                + "endereco, numero, bairro, cep, fone, fax, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,'1',?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String razao = ErpRetUtil.txt(rs, "RAZAO");
                if (razao.isEmpty()) { ign++; continue; }

                String codigo = ErpRetUtil.txt(rs, "CODIGO");
                String fantasia = ErpRetUtil.txt(rs, "FANTASIA");
                String doc = ErpRetUtil.digitos(ErpRetUtil.txt(rs, "CNPJ"));
                String[] fones = ErpRetTelefones.escolher(
                    ErpRetUtil.txt(rs, "CELULAR1"), ErpRetUtil.txt(rs, "WHATSAPP"),
                    ErpRetUtil.txt(rs, "FONE1"));
                int[] cid = cidades.resolve(ErpRetUtil.inteiro(rs, "CODMUN"),
                                            ErpRetUtil.txt(rs, "MUNICIPIO"),
                                            ErpRetUtil.txt(rs, "UF"));

                String obs = "CODIGO ORIGEM: " + codigo
                    + "\nCOMPLEMENTO: " + ErpRetUtil.txt(rs, "COMPLEMENTO")
                    + "\nFONE: " + ErpRetUtil.txt(rs, "FONE1")
                    + " / CEL: " + ErpRetUtil.txt(rs, "CELULAR1")
                    + " / ZAP: " + ErpRetUtil.txt(rs, "WHATSAPP")
                    + "\nMIGRACAO ERP RETAGUARDA";

                try {
                    pst.setString(1, fit(razao.toUpperCase(), 80));
                    pst.setString(2, fit(fantasia.isEmpty() ? razao : fantasia, 80));
                    pst.setString(3, fit(doc, 19));
                    pst.setString(4, fit(ErpRetUtil.txt(rs, "IE"), 20));
                    pst.setString(5, doc.length() == DIGITOS_CNPJ ? "J" : "F");
                    pst.setString(6, fit(ErpRetUtil.txt(rs, "ENDERECO"), 80));
                    pst.setString(7, fit(ErpRetUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(8, fit(ErpRetUtil.txt(rs, "BAIRRO"), 45));
                    pst.setString(9, fit(ErpRetUtil.digitos(ErpRetUtil.txt(rs, "CEP")), 20));
                    pst.setString(10, limparTelefone(fones[0], 14));
                    pst.setString(11, limparTelefone(fones[1], 14));
                    pst.setString(12, obs);
                    pst.setInt(13, cid[0]);
                    pst.setInt(14, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ErpRetFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PESSOA: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Por que o fornecedor pode sair zerado — sem isto no log, 0 inseridos parece defeito.
     * Na base de referência: {@code FORN=N} nas 361 pessoas.
     */
    private void logarDistribuicaoForn(Connection fb) {
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT COALESCE(FORN,'(nulo)'), COUNT(*) FROM PESSOA GROUP BY 1");
            StringBuilder sb = new StringBuilder();
            while (rs.next()) sb.append(" ").append(rs.getString(1)).append("=").append(rs.getInt(2));
            LOG.info("[ErpRetFornecedorStep] distribuicao de PESSOA.FORN:" + sb);
        } catch (SQLException e) {
            LOG.warning("[ErpRetFornecedorStep] lendo distribuicao de FORN: " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
