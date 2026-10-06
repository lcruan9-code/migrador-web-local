package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EXCEL (campo {@code fornecedor} do produto) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>No relatório que o cliente exporta, o fornecedor vem como <b>uma coluna de texto dentro do
 * produto</b> — só o nome, sem CNPJ, endereço ou telefone (no cadastro de referência, 359 nomes
 * para 8.284 produtos). Até aqui essa coluna era descartada e o produto chegava ao LC sem
 * fornecedor.
 *
 * <p>O cadastro entra <b>só com o nome</b>, de propósito: o resto o AjusteGeral preenche com os
 * padrões do LC (documento e endereço vazios, telefone com a máscara, ativo, cidade/estado da
 * tela). É o que o operador faria à mão, e é melhor do que deixar 8.284 produtos órfãos.
 *
 * <p>Roda <b>depois</b> do {@link ExcelFornecedorStep} e não apaga nada: quando o cliente manda a
 * planilha de fornecedores, aquele cadastro — que tem documento e endereço — manda, e aqui só
 * entram os nomes que faltavam.
 *
 * <p>Deixa {@code ctx["mapaFornecedorExcel"]} (nome em maiúsculas → fornecedor.id).
 */
public class ExcelFornecedorNomeStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaFornecedorExcel";

    @Override public String getNome() { return "FornecedorNomeStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistros");
        if (regs == null) regs = Collections.emptyList();

        Map<String, Integer> mapa = carregarExistentes(my);
        int jaHavia = mapa.size();

        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, obs, ativo, id_cidade, "
                + "id_estado, id_empresa) VALUES (?,?,?,'1',?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, String> r : regs) {
                String nome = ExcelValores.campo(r, "fornecedor");
                if (nome.isEmpty()) continue;
                String chave = nome.toUpperCase();
                if (mapa.containsKey(chave)) continue;
                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(chave, 80));
                    pst.setString(3, "FORNECEDOR DA PLANILHA DE PRODUTOS (so' o nome)");
                    pst.setInt(4, cidadeDef);
                    pst.setInt(5, estadoDef);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[ExcelFornecedorNomeStep] " + ins + " criado(s) a partir do produto; "
            + jaHavia + " ja' existia(m) no cadastro.");
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** O que já está no destino — inclusive o que a planilha de fornecedores trouxe. */
    private Map<String, Integer> carregarExistentes(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome, razao_social FROM lc_sistemas.fornecedor "
                               + "WHERE id > " + FORNECEDORES_FIXOS);
            while (rs.next()) {
                int id = rs.getInt(1);
                for (int c = 2; c <= 3; c++) {
                    String n = rs.getString(c);
                    if (n == null) continue;
                    String chave = n.trim().toUpperCase();
                    if (!chave.isEmpty()) mapa.putIfAbsent(chave, Integer.valueOf(id));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelFornecedorNomeStep] lendo fornecedor: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** Não apaga nada: quem apaga é o {@link ExcelFornecedorStep}, dono do cadastro. */
    @Override
    public void rollback(MigracaoContext ctx) { }
}
