package br.com.lcsistemas.syspdv.plana.step;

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
 * PLANA ({@code FORNECEDOR}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: {@code where length(trim(razao))>=1}; nome = fantasia quando existe, senão a razão.
 *
 * <p><b>Telefone nos campos próprios</b> ({@code fone} e {@code fax}), não só na observação:
 * o script jogava os três números na obs e deixava a tela do LC sem contato. O celular de 8
 * dígitos ganha o nono, que é o que o script fazia com {@code concat(substr(fone1,1,4),'9',...)}.
 *
 * <p>Deixa {@code ctx["mapaFornecedorPlana"]} ({@code FORNECEDOR.CODIGO → fornecedor.id}) — é
 * por ele que o item e o contas a pagar encontram o fornecedor.
 */
public class PlanaFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA = PlanaUtil.MAPA_FORNECEDOR;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDORES_FIXOS + 1), "reset AI fornecedor");

        PlanaCidades cidades = PlanaCidades.carregar(my, ctx.getConfig().getCidadeDefaultId(),
                                                     ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, RAZAO, FANTASIA, CNPJ, IE, ENDERECO, BAIRRO, CIDADE, UF, CEP, "
                + "FONE1, FONE2, FAX, OBS, OBS2, FOR_NUM, FOR_EMAIL FROM FORNECEDOR");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, endereco, "
                + "numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,'1',?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String razao = PlanaUtil.txt(rs, "RAZAO");
                if (razao.isEmpty()) { ign++; continue; }

                String codigo = PlanaUtil.txt(rs, "CODIGO");
                String fantasia = PlanaUtil.txt(rs, "FANTASIA");
                String fone1 = PlanaUtil.txt(rs, "FONE1");
                String fone2 = PlanaUtil.txt(rs, "FONE2");
                int[] cid = cidades.resolve(PlanaUtil.txt(rs, "CIDADE"), PlanaUtil.txt(rs, "UF"));

                String obs = "CODIGO ORIGEM: " + codigo
                    + "\nFONE-1: " + fone1 + "\nFONE-2: " + fone2
                    + "\nFAX: " + PlanaUtil.txt(rs, "FAX")
                    + "\nOBS: " + PlanaUtil.txt(rs, "OBS") + " " + PlanaUtil.txt(rs, "OBS2")
                    + "\nMIGRACAO PLANA";

                try {
                    pst.setString(1, fit(razao.toUpperCase(), 80));
                    pst.setString(2, fit(fantasia.isEmpty() ? razao : fantasia, 80));
                    pst.setString(3, fit(PlanaUtil.digitos(PlanaUtil.txt(rs, "CNPJ")), 19));
                    pst.setString(4, fit(PlanaUtil.txt(rs, "IE"), 20));
                    pst.setString(5, fit(PlanaUtil.txt(rs, "ENDERECO"), 80));
                    pst.setString(6, fit(PlanaUtil.txt(rs, "FOR_NUM"), 10));
                    pst.setString(7, fit(PlanaUtil.txt(rs, "BAIRRO"), 45));
                    pst.setString(8, fit(PlanaUtil.digitos(PlanaUtil.txt(rs, "CEP")), 20));
                    pst.setString(9, limparTelefone(fone1, 14));
                    pst.setString(10, limparTelefone(fone2, 14));
                    pst.setString(11, fit(PlanaUtil.txt(rs, "FOR_EMAIL"), 80));
                    pst.setString(12, obs);
                    pst.setInt(13, cid[0]);
                    pst.setInt(14, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PlanaFornecedorStep] " + razao + ": " + e.getMessage());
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
