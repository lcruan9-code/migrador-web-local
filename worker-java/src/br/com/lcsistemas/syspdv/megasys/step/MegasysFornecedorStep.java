package br.com.lcsistemas.syspdv.megasys.step;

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
 * MEGASYS ({@code FORNECEDOR}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Nome = fantasia quando existe, senão a razão. {@code FOR_INSC} é a inscrição estadual.
 *
 * <p><b>Cidade só pelo nome.</b> O {@code FOR_CIDADE_COD} (que seria o IBGE) é <b>0 nos 86
 * fornecedores</b> da base de referência, enquanto {@code FOR_CIDADE} está preenchido — por isso
 * o {@link MegasysCidades} precisa do caminho por nome. Atenção: {@code FOR_UF} é VARCHAR(10),
 * largo demais para uma sigla, então pode vir o estado por extenso; quando não tem 2 letras, só
 * o nome da cidade decide.
 *
 * <p><b>Telefone nos campos próprios</b> ({@code fone} e {@code fax}), além da observação —
 * é a regra do contrato, e sem isso a tela do LC fica sem contato.
 *
 * <p>Deixa {@code ctx["mapaFornecedorMegasys"]} ({@code FOR_CODIGO → fornecedor.id}) — é por ele
 * que o produto encontra o fornecedor.
 */
public class MegasysFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA = MegasysUtil.MAPA_FORNECEDOR;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDORES_FIXOS + 1), "reset AI fornecedor");

        MegasysCidades cidades = MegasysCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                         ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT FOR_CODIGO, FOR_RAZAO, FOR_FANTASIA, FOR_CNPJ, FOR_INSC, FOR_END, "
                + "FOR_END_NUN, FOR_BAIRRO, FOR_CIDADE_COD, FOR_CIDADE, FOR_UF, FOR_CEP, "
                + "FOR_FONE_I, FOR_FONE_II, FOR_FAX, FOR_CONTATO, FOR_EMAIL FROM FORNECEDOR");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, endereco, "
                + "numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,'1',?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String razao = MegasysUtil.txt(rs, "FOR_RAZAO");
                if (razao.isEmpty()) { ign++; continue; }

                String codigo = MegasysUtil.txt(rs, "FOR_CODIGO");
                String fantasia = MegasysUtil.txt(rs, "FOR_FANTASIA");
                String fone1 = MegasysUtil.txt(rs, "FOR_FONE_I");
                String fone2 = MegasysUtil.txt(rs, "FOR_FONE_II");
                String fax = MegasysUtil.txt(rs, "FOR_FAX");
                int[] cid = cidades.resolve(MegasysUtil.inteiro(rs, "FOR_CIDADE_COD"),
                                            MegasysUtil.txt(rs, "FOR_CIDADE"),
                                            MegasysUtil.txt(rs, "FOR_UF"));

                String obs = "CODIGO ORIGEM: " + codigo
                    + "\nCONTATO: " + MegasysUtil.txt(rs, "FOR_CONTATO")
                    + "\nFONE-1: " + fone1 + "\nFONE-2: " + fone2 + "\nFAX: " + fax
                    + "\nMIGRACAO MEGASYS";

                try {
                    pst.setString(1, fit(razao.toUpperCase(), 80));
                    pst.setString(2, fit(fantasia.isEmpty() ? razao : fantasia, 80));
                    pst.setString(3, fit(MegasysUtil.digitos(MegasysUtil.txt(rs, "FOR_CNPJ")), 19));
                    pst.setString(4, fit(MegasysUtil.txt(rs, "FOR_INSC"), 20));
                    pst.setString(5, fit(MegasysUtil.txt(rs, "FOR_END"), 80));
                    pst.setString(6, fit(MegasysUtil.txt(rs, "FOR_END_NUN"), 10));
                    pst.setString(7, fit(MegasysUtil.txt(rs, "FOR_BAIRRO"), 45));
                    pst.setString(8, fit(MegasysUtil.digitos(MegasysUtil.txt(rs, "FOR_CEP")), 20));
                    // fone principal e, no fax, o 2o numero quando nao ha fax de verdade
                    pst.setString(9, limparTelefone(fone1.isEmpty() ? fone2 : fone1, 14));
                    pst.setString(10, limparTelefone(fax.isEmpty() ? (fone1.isEmpty() ? "" : fone2)
                                                                   : fax, 14));
                    pst.setString(11, fit(MegasysUtil.txt(rs, "FOR_EMAIL"), 80));
                    pst.setString(12, obs);
                    pst.setInt(13, cid[0]);
                    pst.setInt(14, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[MegasysFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
