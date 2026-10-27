package br.com.lcsistemas.syspdv.bst.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * {@code bst.fornecedores} → {@code lc_sistemas.fornecedor}.
 *
 * <p>Na base de referência há exatamente um registro, {@code Diversos}, sem CNPJ, sem IBGE e
 * sem telefone: é o cabide onde a origem pendura produto sem fornecedor de verdade. Ele
 * <b>não</b> migra — viraria um fornecedor fantasma no cliente, e o produto do BST nem aponta
 * para fornecedor (o insert de produto do script não tem {@code id_fornecedor}).
 *
 * <p>O telefone vai para a coluna de telefone, não para dentro da observação como o script do
 * setor faz. É regra fixa da casa.
 */
public class BstFornecedorStep extends StepBase {

    /** Quantos registros o LC já traz de fábrica e a migração não toca. */
    private static final int FIXOS = 2;

    /** Nomes que não são fornecedor, são "sem fornecedor". */
    private static final String[] GENERICOS = {
        "DIVERSOS", "GERAL", "PADRAO", "NAO IDENTIFICADO", "SEM FORNECEDOR"
    };

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FIXOS + 1),
                   "reset AI fornecedor");

        if (!BstUtil.temTabela(origem, "fornecedores")) {
            LOG.warning("[" + getNome() + "] a base nao tem a tabela fornecedores.");
            contarInseridos(ctx, 0);
            return;
        }

        BstCidades cidades = BstCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, ign = 0, err = 0, genericos = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, endereco, "
              + "numero, bairro, cep, fone, email_site, obs, id_cidade, id_estado, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")");

            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT codforn, fornecedor, razaosocial, cpfcgc, ie, endereco, numero, bairro, "
              + "cep, fone, email, codIbge FROM " + BstUtil.ORIGEM + ".fornecedores");

            while (rs.next()) {
                String nome = BstUtil.upper(rs, "fornecedor");
                if (nome.isEmpty()) { ign++; continue; }
                if (BstUtil.generico(nome, GENERICOS)) { genericos++; ign++; continue; }

                String razao = BstUtil.upper(rs, "razaosocial");
                if (razao.isEmpty()) razao = nome;
                int[] cid = cidades.resolver(BstUtil.txt(rs, "codIbge"));
                String codforn = BstUtil.txt(rs, "codforn");

                try {
                    pst.setString(1, fit(nome, 100));
                    pst.setString(2, fit(razao, 100));
                    pst.setString(3, fit(extrairNumeros(BstUtil.txt(rs, "cpfcgc")), 20));
                    pst.setString(4, fit(BstUtil.upper(rs, "ie"), 20));
                    pst.setString(5, fit(BstUtil.upper(rs, "endereco"), 100));
                    pst.setString(6, fit(BstUtil.txt(rs, "numero"), 10));
                    pst.setString(7, fit(BstUtil.upper(rs, "bairro"), 60));
                    pst.setString(8, fit(extrairNumeros(BstUtil.txt(rs, "cep")), 10));
                    pst.setString(9, limparTelefone(BstUtil.txt(rs, "fone"), 20));
                    pst.setString(10, fit(BstUtil.txt(rs, "email"), 100));
                    pst.setString(11, fit(BstProdutoStep.MARCA, 200));
                    pst.setInt(12, cid[0]);
                    pst.setInt(13, cid[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] codforn=" + codforn + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codforn=" + codforn + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (genericos > 0) {
            LOG.info("[" + getNome() + "] " + genericos
                   + " cadastro(s) generico(s) de fora: nao sao fornecedor de verdade.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXOS,
                   "rollback fornecedor");
    }
}
