package br.com.lcsistemas.syspdv.hos.step;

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
 * HOS ({@code FORNECE}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>São 69 fornecedores na base de referência (10/11/2026): 66 com CNPJ <b>mascarado</b>
 * ({@code 44.015.477/0009-73}, 18 caracteres) e 3 sem documento. Nenhum tem CNPJ de 14
 * dígitos crus — por isso a razão social é preenchida para quem tem 14 <b>ou</b> 18, como no
 * script do setor; só assim os 66 ficam com razão social.
 *
 * <p><b>Telefone vai para o campo próprio</b> (contrato §5), e não só para a observação como
 * o script do setor faz. O cuidado extra é que o HOS grava {@code 0} e
 * {@code (00)00000-0000} em quem não tem telefone — 23 dos 69 estão assim —, e isso vira
 * vazio em vez de virar telefone falso no cadastro do cliente.
 *
 * <p>O mapa {@code CODIGO → id} que sobra é o que o {@link HosPagarStep} usa para ligar o
 * título ao fornecedor.
 */
public class HosFornecedorStep extends StepBase {

    static final String CHAVE_MAPA = "mapaFornecedorHos";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3",
            "reset AI fornecedor");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0, ign = 0, semCidade = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, NOME_FANTASIA, CGC, INSC, ENDERECO, BAIRRO, CEP, "
                + "CIDADE, UF, TELEFONE, FAX, EMAIL, SITE "
                + "FROM FORNECE "
                + "WHERE NOME IS NOT NULL AND TRIM(NOME) <> '' "
                + "ORDER BY CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, "
                + "endereco, bairro, cep, fone, fax, email_site, obs, ativo, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,'1',?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = HosUtil.numeroInteiro(rs, "CODIGO");
                String nome   = HosUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }

                String fantasia = HosUtil.txt(rs.getString("NOME_FANTASIA"));
                String cgc      = HosUtil.txt(rs.getString("CGC"));
                String email    = HosUtil.txt(rs.getString("EMAIL"));
                String site     = HosUtil.txt(rs.getString("SITE"));
                String fone     = HosUtil.telefoneOuVazio(rs.getString("TELEFONE"));
                String fax      = HosUtil.telefoneOuVazio(rs.getString("FAX"));

                // Documento de empresa: 14 dígitos crus ou 18 com máscara. Quem tem CNPJ tem
                // razão social; pessoa física e cadastro sem documento ficam sem.
                boolean temCnpj = cgc.length() == 14 || cgc.length() == 18;

                int[] cid = HosUtil.resolverCidade(rs.getString("CIDADE"), rs.getString("UF"),
                                                   cidadeDef, estadoDef);
                if (cid[0] == cidadeDef) semCidade++;

                try {
                    pst.setString(1,  fit(fantasia.isEmpty() ? nome : fantasia, 80));
                    pst.setString(2,  fit(temCnpj ? nome : "", 80));
                    pst.setString(3,  fit(cgc, 19));
                    pst.setString(4,  fit(HosUtil.txt(rs.getString("INSC")), 20));
                    pst.setString(5,  fit(HosUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(6,  fit(HosUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(7,  fit(HosUtil.txt(rs.getString("CEP")), 20));
                    pst.setString(8,  limparTelefone(fone, 14));
                    pst.setString(9,  limparTelefone(fax, 14));
                    pst.setString(10, fit(email.isEmpty() ? site : email, 80));
                    pst.setString(11, "FONE: " + fone + "\nFAX: " + fax);
                    pst.setInt(12, cid[0]);
                    pst.setInt(13, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) {
                        mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HosFornecedorStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + codigo + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HosFornecedorStep] " + ins + " fornecedor(es); " + semCidade
            + " ficaram na cidade padrao do portal.");
        // Chave de texto, e com nome só deste sistema: o código do HOS é DOUBLE na origem, e
        // o mapa padrão do contexto é de Integer. Converter abriria porta para erro de
        // arredondamento num campo que é identidade.
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
            "rollback fornecedor");
    }
}
