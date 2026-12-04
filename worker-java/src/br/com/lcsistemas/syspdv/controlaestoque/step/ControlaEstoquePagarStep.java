package br.com.lcsistemas.syspdv.controlaestoque.step;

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
 * CONTROLA ESTOQUE ({@code tbEntrada}) → {@code lc_sistemas.pagar}
 *
 * <p>Não existe tabela de contas a pagar na origem: a dívida com o fornecedor é a própria
 * nota de entrada. MEDIDO em 04/12/2026: 158 linhas na {@code tbEntrada}, sendo
 * <b>1 linha-semente</b> (id 1, com {@code fornecedor = '1'}, {@code numeroNota = '1'},
 * {@code totalGeral = '1'} — o registro que o instalador cria) e <b>157 notas de verdade,
 * somando R$ 670.736,92</b>. A semente é identificada pelo {@code fornecedor = '1'}, que
 * casa com exatamente uma linha, e não pelo id — id baixo não é critério.
 *
 * <p><b>Migrar as 157 como em aberto foi decisão do operador em 04/12/2026.</b> A
 * {@code situacao} é 'PENDENTE' nas 157 e a origem não tem campo de baixa: não há como
 * deduzir o que já foi pago, e quem sabe é o cliente.
 *
 * <h3>O {@code idFornecedor} da entrada aponta para a empresa ERRADA</h3>
 * Esta é a armadilha desta origem, e custa caro se passar batido. O
 * {@code tbEntrada.idFornecedor} <b>existe na {@code tbFornecedor} nas 157</b> — então um
 * JOIN por id roda liso e não acusa nada —, mas o nome gravado na própria entrada
 * <b>diverge do nome do cadastro em 112 das 157</b>. Exemplos MEDIDOS:
 * <pre>
 *   entrada 15: idFornecedor=1, nome na entrada "Maxi Vendas Brasil Televendas Ltda",
 *               nome do cadastro 1 "DEMOBILE INDUSTRIA DE MOVEIS LTDA"
 *   entrada 18: idFornecedor=1, nome na entrada "MERCOFRICON S/A"  → mesmo cadastro 1
 * </pre>
 * Ligar por id penduraria R$ 670 mil de dívida no credor errado, com o relatório de contas
 * a pagar por fornecedor inteiro mentindo — e sem nenhum erro no log.
 *
 * <p>O que fecha é o <b>CNPJ</b>: {@code tbEntrada.cnpjDeclarado} está preenchido nas 157 e
 * existe na {@code tbFornecedor.cpfCnpj} nas 157. É por ele que este step liga, usando o
 * mapa {@link ControlaEstoqueFornecedorStep#CHAVE_MAPA_CNPJ} — o mesmo CNPJ que serviu de
 * chave para deduplicar os 140 cadastros em 26.
 *
 * <p>Quando nem o CNPJ nem o nome resolvem, o título <b>não é descartado</b>: vai para o
 * fornecedor PADRAO (id 1), que o LC traz justamente para isso, e o nome do credor fica na
 * observação. Dívida não some por falta de cadastro do credor.
 *
 * <p>CONTRATO §5: o valor devido vai em {@code valor_original} e {@code valor}; o bloco da
 * baixa vai zerado e {@code data_pag} fica NULL.
 */
public class ControlaEstoquePagarStep extends StepBase {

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

        Map<String, Integer> porCnpj = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueFornecedorStep.CHAVE_MAPA_CNPJ);
        Map<String, Integer> porNome = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueFornecedorStep.CHAVE_MAPA_NOME);
        if (porCnpj.isEmpty())
            LOG.warning("[ControlaEstoquePagarStep] mapa de fornecedores por CNPJ vazio — "
                + "todos os titulos cairao no fornecedor PADRAO.");

        String stamp = new SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());

        int ins = 0, ign = 0, err = 0, porCnpjOk = 0, porNomeOk = 0, noPadrao = 0;
        double total = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, idNumeroPedido, numeroNota, serie, totalGeral, dataEmissao, "
                + "dataVencimento, dataEntrada, idFornecedor, fornecedor, cnpjDeclarado, "
                + "cpfDeclarado, formaPagamento, tipoDocumento, situacao, chaveAcesso, informacao "
                + "FROM tbEntrada "
                + "WHERE LTRIM(RTRIM(ISNULL(fornecedor, ''))) <> '1' "
                + "ORDER BY id");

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
                + "?,?,?,?,'1/1', ?,?,0.000,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','','', ?,0.000,?)");

            while (rs.next()) {
                String idEntrada = ControlaEstoqueUtil.txt(rs, "id");
                String nomeForn  = ControlaEstoqueUtil.txt(rs, "fornecedor");

                // CNPJ primeiro: é o unico identificador que fecha nesta origem (ver javadoc)
                String doc = extrairNumeros(rs.getString("cnpjDeclarado"));
                if (doc.isEmpty()) doc = extrairNumeros(rs.getString("cpfDeclarado"));
                Integer idForn = doc.isEmpty() ? null : porCnpj.get(doc);
                if (idForn != null) porCnpjOk++;

                if (idForn == null) {
                    idForn = porNome.get(ControlaEstoqueUtil.chaveNome(nomeForn));
                    if (idForn != null) porNomeOk++;
                }
                if (idForn == null) {
                    idForn = Integer.valueOf(FORNECEDOR_PADRAO);
                    noPadrao++;
                    LOG.warning("[ControlaEstoquePagarStep] entrada " + idEntrada
                        + ": credor '" + nomeForn + "' (doc " + doc + ") sem cadastro — "
                        + "titulo foi para o fornecedor PADRAO.");
                }

                double valor = ControlaEstoqueUtil.clamp(numBR(rs, "totalGeral"));
                if (valor < MINIMO) { ign++; continue; }

                Date vencto  = ControlaEstoqueUtil.data(rs, "dataVencimento");
                Date emissao = ControlaEstoqueUtil.data(rs, "dataEmissao");
                if (emissao == null) emissao = ControlaEstoqueUtil.data(rs, "dataEntrada");
                if (emissao == null) emissao = vencto;
                if (vencto == null)  vencto  = emissao;

                try {
                    int i = 1;
                    pst.setInt(i++, idForn.intValue());
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "numeroNota"), 12));
                    if (emissao != null) { pst.setDate(i++, emissao); pst.setDate(i++, emissao); }
                    else { pst.setNull(i++, Types.DATE); pst.setNull(i++, Types.DATE); }
                    if (vencto != null) { pst.setDate(i++, vencto); pst.setDate(i++, vencto); }
                    else { pst.setNull(i++, Types.DATE); pst.setNull(i++, Types.DATE); }
                    pst.setDouble(i++, valor);
                    pst.setDouble(i++, valor);
                    pst.setString(i++, "MIGRACAO CONTROLA ESTOQUE: " + stamp);
                    pst.setString(i++, montarObs(rs, idEntrada, nomeForn));
                    pst.executeUpdate();
                    ins++; total += valor;
                } catch (SQLException e) {
                    LOG.warning("[ControlaEstoquePagarStep] entrada " + idEntrada + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar entrada=" + idEntrada + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tbEntrada: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ControlaEstoquePagarStep] titulos=" + ins
            + " total=" + String.format("%.2f", total)
            + " ignorados=" + ign + " erros=" + err
            + " | credor achado por CNPJ=" + porCnpjOk + " por nome=" + porNomeOk
            + " no fornecedor PADRAO=" + noPadrao);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que o LC não tem campo para guardar: pedido, série, chave e o nome do credor. */
    private static String montarObs(ResultSet rs, String idEntrada, String nomeForn) {
        StringBuilder sb = new StringBuilder();
        sb.append("CONTROLA ESTOQUE entrada ").append(idEntrada);
        String pedido = ControlaEstoqueUtil.txt(rs, "idNumeroPedido");
        String serie  = ControlaEstoqueUtil.txt(rs, "serie");
        String forma  = ControlaEstoqueUtil.txt(rs, "formaPagamento");
        String chave  = ControlaEstoqueUtil.txt(rs, "chaveAcesso");
        String info   = ControlaEstoqueUtil.txt(rs, "informacao");
        if (!pedido.isEmpty())   sb.append(" | PEDIDO: ").append(pedido);
        if (!serie.isEmpty())    sb.append(" | SERIE: ").append(serie);
        if (!nomeForn.isEmpty()) sb.append(" | CREDOR: ").append(nomeForn);
        if (!forma.isEmpty())    sb.append(" | FORMA: ").append(forma);
        if (!chave.isEmpty())    sb.append(" | CHAVE: ").append(chave);
        if (!info.isEmpty())     sb.append(" | ").append(info);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar",
            "rollback ControlaEstoquePagarStep");
    }
}
