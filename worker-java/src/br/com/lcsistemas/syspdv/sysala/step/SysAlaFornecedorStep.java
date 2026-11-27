package br.com.lcsistemas.syspdv.sysala.step;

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
 * SYS ALA ({@code sys_fornecedor}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Medido na base de referência em 27/11/2026: <b>564 fornecedores</b>, 514 com CNPJ e 1 com
 * CPF. Telefone em 431, fax em 16 e <b>celular em nenhum</b> — a coluna {@code for_celular}
 * existe e está vazia nos 564.
 *
 * <p><b>Telefone vai no campo próprio</b> ({@code fornecedor.fone} e {@code fornecedor.fax}),
 * nunca só na observação — regra permanente do projeto. A {@code obs} leva o código de origem e
 * o contato, que são informação sem coluna própria no destino.
 *
 * <p><b>Cidade por nome + UF.</b> O SYS ALA não tem FK de cidade no cadastro: {@code for_cidade}
 * é {@code varchar(50)} com o nome digitado. Ver {@link SysAlaCidades} para a ponte em dois
 * saltos. Medido: dos 483 fornecedores com cidade preenchida, <b>483 casam</b> com o
 * {@code sys_cidade} da própria origem — nenhum fica no padrão da tela por falta de nome.
 *
 * <p>Deixa {@code ctx["mapaFornecedorSysAla"]} ({@code for_codigo} como texto &rarr;
 * {@code fornecedor.id}), que o produto usa.
 */
public class SysAlaFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 1;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = SysAlaUtil.MAPA_FORNECEDOR;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDORES_FIXOS + 1), "reset AI fornecedor");

        SysAlaCidades cidades = SysAlaCidades.carregar(pg, my,
            ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0, noPadrao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT for_codigo, for_nome, for_fantasia, for_cnpj, for_cpf, for_rgie,"
                + "       for_endereco, for_numero, for_complemento, for_bairro, for_cidade,"
                + "       for_estado, for_cep, for_telefone, for_fax, for_celular, for_email,"
                + "       for_site, for_contato, for_obs, for_ativo"
                + "  FROM sys_fornecedor ORDER BY for_codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, tipo, "
                + "endereco, numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, "
                + "id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SysAlaUtil.txt(rs, "for_nome");
                if (nome.isEmpty()) { ign++; continue; }

                String id = SysAlaUtil.txt(rs, "for_codigo");
                String cnpj = SysAlaUtil.digitos(SysAlaUtil.txt(rs, "for_cnpj"));
                String cpf  = SysAlaUtil.digitos(SysAlaUtil.txt(rs, "for_cpf"));
                String doc  = !cnpj.isEmpty() ? cnpj : cpf;
                String tipo = doc.length() == DIGITOS_CNPJ ? "J" : "F";
                String fantasia = SysAlaUtil.txt(rs, "for_fantasia");
                String celular = SysAlaUtil.txt(rs, "for_celular");

                int[] cid = cidades.resolve(SysAlaUtil.txt(rs, "for_cidade"),
                                            SysAlaUtil.txt(rs, "for_estado"));
                if (cidades.ehPadrao(cid)) noPadrao++;

                String obs = "SYS ALA " + id
                    + " | CONTATO: " + SysAlaUtil.txt(rs, "for_contato")
                    + (celular.isEmpty() ? "" : " | CEL: " + celular)
                    + " | COMPL: " + SysAlaUtil.txt(rs, "for_complemento")
                    + " | " + SysAlaUtil.txt(rs, "for_obs");

                try {
                    pst.setString(1, fit(nome, 80));                             // razao_social
                    pst.setString(2, fit(fantasia.isEmpty() ? nome : fantasia, 80));
                    pst.setString(3, fit(doc, 19));
                    pst.setString(4, fit(SysAlaUtil.txt(rs, "for_rgie"), 20));
                    pst.setString(5, tipo);
                    pst.setString(6, fit(SysAlaUtil.txt(rs, "for_endereco"), 80));
                    pst.setString(7, fit(SysAlaUtil.txt(rs, "for_numero"), 10));
                    pst.setString(8, fit(SysAlaUtil.txt(rs, "for_bairro"), 45));
                    pst.setString(9, fit(SysAlaUtil.digitos(SysAlaUtil.txt(rs, "for_cep")), 15));
                    pst.setString(10, limparTelefone(telefonePrincipal(rs), 14));
                    pst.setString(11, limparTelefone(SysAlaUtil.txt(rs, "for_fax"), 14));
                    pst.setString(12, fit(emailOuSite(rs), 100));
                    pst.setString(13, obs);
                    pst.setString(14, SysAlaUtil.SIM.equalsIgnoreCase(
                        SysAlaUtil.txt(rs, "for_ativo")) ? "1" : "0");
                    pst.setInt(15, cid[0]);
                    pst.setInt(16, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SysAlaFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo sys_fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SysAlaFornecedorStep] " + ins + " fornecedor(es); " + noPadrao
            + " na cidade padrao da tela; " + ign + " sem nome.");

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Telefone do cadastro; o celular entra quando não há telefone fixo. */
    private static String telefonePrincipal(ResultSet rs) {
        String tel = SysAlaUtil.txt(rs, "for_telefone");
        return tel.isEmpty() ? SysAlaUtil.txt(rs, "for_celular") : tel;
    }

    /** O destino tem uma coluna só para os dois; o e-mail ganha a vez. */
    private static String emailOuSite(ResultSet rs) {
        String email = SysAlaUtil.txt(rs, "for_email");
        return email.isEmpty() ? SysAlaUtil.txt(rs, "for_site") : email;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
