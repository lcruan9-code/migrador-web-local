package br.com.lcsistemas.syspdv.torge.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;
import br.com.lcsistemas.syspdv.torge.RelatorioPdf;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

/**
 * TORGE (relatório de fornecedores em PDF) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>O cadastro de fornecedor <b>não existe</b> no SQLite do PDV — nem como tabela vazia — e o
 * sistema online só exporta essa listagem em PDF. Ler o PDF é o que separa o cliente de ficar
 * sem fornecedor nenhum. Ver {@link RelatorioPdf}.
 *
 * <p><b>O relatório não traz endereço</b>: só nome, CNPJ/CPF, inscrição, data de cadastro,
 * telefone, celular e o ativo. Cidade e estado ficam com o padrão escolhido na tela do portal.
 * No banco de referência são 33 fornecedores, 3 deles sem telefone.
 *
 * <p>Sem o PDF no ZIP o step migra zero e avisa — não derruba a migração.
 */
public class TorgeFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;
    /** Documento com 14 dígitos é CNPJ; abaixo disso é CPF. */
    private static final int CNPJ_DIGITOS = 14;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDOR_FIXOS + 1),
                   "reset AI fornecedor");

        java.io.File pdf = TorgeUtil.pasta(ctx).fornecedores();
        if (pdf == null) {
            LOG.warning("[TorgeFornecedorStep] o ZIP nao traz o relatorio de fornecedores (.pdf) "
                + "— o cadastro fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }
        List<RelatorioPdf.Fornecedor> lista = RelatorioPdf.fornecedores(pdf);
        LOG.info("[TorgeFornecedorStep] " + lista.size() + " fornecedor(es) no " + pdf.getName() + ".");

        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(tipo, cnpj_cpf, ie, nome, razao_social, "
                + "fone, fax, obs, ativo, id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")");

            for (RelatorioPdf.Fornecedor f : lista) {
                if (f.nome == null || f.nome.trim().isEmpty()) { ign++; continue; }
                boolean pj = f.documento != null && f.documento.length() >= CNPJ_DIGITOS;
                try {
                    pst.setString(1,  pj ? "J" : "F");
                    pst.setString(2,  fit(f.documento, 19));
                    pst.setString(3,  fit(f.inscricao, 20));
                    pst.setString(4,  fit(f.nome.toUpperCase(), 80));
                    pst.setString(5,  pj ? fit(f.nome.toUpperCase(), 80) : "");
                    pst.setString(6,  limparTelefone(f.telefone, 14));
                    pst.setString(7,  limparTelefone(f.celular, 14));
                    pst.setString(8,  observacao(f));
                    pst.setString(9,  f.ativo ? "1" : "0");
                    pst.setInt(10, cidadeDef);
                    pst.setInt(11, estadoDef);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TorgeFornecedorStep] " + f.nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + f.nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O relatório não tem endereço; o que sobra de útil vai para a observação. */
    private String observacao(RelatorioPdf.Fornecedor f) {
        StringBuilder sb = new StringBuilder();
        if (f.cadastro != null && !f.cadastro.isEmpty()) {
            sb.append("CADASTRO NA ORIGEM: ").append(f.cadastro).append("\n");
        }
        return sb.append("MIGRACAO TORGE (relatorio de fornecedores em PDF)").toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
