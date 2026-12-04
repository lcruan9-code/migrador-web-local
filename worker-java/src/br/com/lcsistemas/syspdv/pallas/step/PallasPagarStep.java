package br.com.lcsistemas.syspdv.pallas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.Map;

/**
 * PALLAS ({@code conta} ⋈ {@code conta_itens}) → {@code lc_sistemas.pagar}
 *
 * <p>A {@code conta} é o título (fornecedor, valor total, documento, nº de parcelas) e a
 * {@code conta_itens} é a parcela (vencimento, valor, data de pagamento). É a parcela que
 * vira linha no LC.
 *
 * <p><b>Em aberto = {@code data_pagamento_ci IS NULL}.</b> Não há coluna de status para
 * confundir (CONTRATO §5). MEDIDO em 03/12/2026 na base KEROBIS: 5.471 parcelas no total,
 * <b>96 em aberto somando R$ 75.096,13</b> e 5.375 pagas (R$ 2.585.065,57). Das 96 abertas,
 * 8 já venceram e 88 vencem no futuro — de 02/12/2026 a 19/12/2027, coerente com um backup
 * tirado em 02/12/2026. As 96 têm {@code cod_forn} preenchido, mas <b>2 apontam para a
 * própria loja</b> (ver abaixo).
 *
 * <p>O {@code cod_forn} da conta aponta para {@code cliente.cod_cli}, a mesma tabela única
 * de pessoas — por isso o mapa vem do {@link PallasFornecedorStep}. Quando o credor é a
 * própria loja (o "sem fornecedor" do PALLAS), o título <b>não</b> é descartado: vai para o
 * fornecedor PADRÃO do LC. Dívida do cliente não some por falta de nome do credor.
 *
 * <p>CONTRATO §5: o valor devido vai em {@code valor_original} e {@code valor}; o bloco da
 * baixa vai zerado e {@code data_pag} fica NULL.
 */
public class PallasPagarStep extends StepBase {

    private static final double MINIMO = 0.01;

    /** Linha fixa nº 1 da {@code fornecedor} do LC — "PADRAO". Credor de título órfão. */
    private static final int FORNECEDOR_PADRAO = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaForn = PallasUtil.mapa(ctx, PallasFornecedorStep.CHAVE_MAPA);
        if (mapaForn.isEmpty())
            LOG.warning("[PallasPagarStep] mapa de fornecedores vazio — nenhum título será migrado.");

        String stamp = new SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());

        int ins = 0, ign = 0, err = 0, semFornecedor = 0;
        double total = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT ci.cod_ci, ci.cod_conta, ci.numero_parcela_ci, ci.numero_ci, ci.valor_ci, "
                + "ci.data_vencimento_ci, c.cod_forn, c.numero_doc_conta, c.numero_parcelas_conta, "
                + "c.data_emissao_conta, c.desc_conta, cc.desc_cc, cu.nome AS centro_custo "
                + "FROM conta_itens ci "
                + "JOIN conta c ON c.cod_conta = ci.cod_conta "
                + "LEFT JOIN conta_classificacao cc ON cc.cod_cc = c.cod_cc "
                + "LEFT JOIN centro_custo cu ON cu.id = c.id_centro_custo "
                + "WHERE ci.data_pagamento_ci IS NULL "
                + "ORDER BY ci.cod_conta, ci.numero_parcela_ci");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, "
                + "lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, "
                + "multa, juros, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, valor_arec, obs) "
                + "VALUES (?," + ID_USUARIO + "," + ID_EMPRESA + "," + ID_PAGAMENTO_PAGAR + ","
                + ID_PLANOCONTAS_PAGAR + "," + ID_CONTAMOV_PAGAR + ", 'FP','CA','00',?, "
                + "?,?,?,?,?, ?,?,0.000,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','','', ?,0.000,?)");

            while (rs.next()) {
                String codForn = PallasUtil.s(rs.getString("cod_forn"));
                Integer idForn = mapaForn.get(codForn);
                if (idForn == null) {
                    // MEDIDO na prova real de 03/12/2026: 2 das 96 parcelas em aberto
                    // (R$ 958,24, conta 4551 "rangel") apontam para cod_forn=1, que é a
                    // PRÓPRIA LOJA — o PALLAS usa a loja como "sem fornecedor", e o
                    // FornecedorStep não a migra. Ignorar aqui apagava dívida de verdade:
                    // o total do a pagar saía R$ 74.137,89 em vez de R$ 75.096,13.
                    // Vai para o fornecedor PADRÃO (id 1), que o LC traz justamente para
                    // isso, e o nome do credor fica na obs. Mesmo caminho do CplusPagarStep.
                    idForn = Integer.valueOf(FORNECEDOR_PADRAO);
                    semFornecedor++;
                }

                double valor = PallasUtil.clamp(rs.getDouble("valor_ci"));
                if (valor < MINIMO) { ign++; continue; }

                Date vencto  = PallasUtil.safeGetDate(rs, "data_vencimento_ci");
                Date emissao = PallasUtil.safeGetDate(rs, "data_emissao_conta");
                if (emissao == null) emissao = vencto;

                String parcela = PallasUtil.txt(rs, "numero_parcela_ci") + "/"
                               + PallasUtil.txt(rs, "numero_parcelas_conta");
                // documento da nota: o PALLAS guarda em numero_doc_conta; a parcela tem o seu
                // proprio numero_ci (nosso numero do boleto), que vai para a observacao
                String numeroNf = PallasUtil.txt(rs, "numero_doc_conta");

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, fit(numeroNf, 12));
                    if (emissao != null) { pst.setDate(3, emissao); pst.setDate(4, emissao); }
                    else { pst.setNull(3, Types.DATE); pst.setNull(4, Types.DATE); }
                    if (vencto != null) { pst.setDate(5, vencto); pst.setDate(6, vencto); }
                    else { pst.setNull(5, Types.DATE); pst.setNull(6, Types.DATE); }
                    pst.setString(7, fit(parcela, 6));
                    pst.setDouble(8, valor);
                    pst.setDouble(9, valor);
                    pst.setString(10, "MIGRACAO PALLAS: " + stamp);
                    pst.setString(11, montarObs(rs));
                    pst.executeUpdate();
                    ins++; total += valor;
                } catch (SQLException e) {
                    LOG.warning("[PallasPagarStep] cod_ci=" + PallasUtil.txt(rs, "cod_ci")
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar cod_ci=" + PallasUtil.txt(rs, "cod_ci")
                        + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo conta/conta_itens: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[PallasPagarStep] titulos=" + ins + " total=" + String.format("%.2f", total)
            + " ignorados=" + ign + " (credor era a propria loja, foi para o fornecedor PADRAO="
            + semFornecedor + ") erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que o LC não tem campo para guardar: classificação, centro de custo e descrição. */
    private static String montarObs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        sb.append("PALLAS conta ").append(PallasUtil.txt(rs, "cod_conta"));
        String numeroCi = PallasUtil.txt(rs, "numero_ci");
        String classif  = PallasUtil.txt(rs, "desc_cc");
        String centro   = PallasUtil.txt(rs, "centro_custo");
        String desc     = PallasUtil.txt(rs, "desc_conta");
        if (!numeroCi.isEmpty()) sb.append(" | NUMERO: ").append(numeroCi);
        if (!classif.isEmpty())  sb.append(" | CLASSIFICACAO: ").append(classif);
        if (!centro.isEmpty())   sb.append(" | CENTRO DE CUSTO: ").append(centro);
        if (!desc.isEmpty())     sb.append(" | ").append(desc);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback PallasPagarStep");
    }
}
