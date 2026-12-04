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
 * CONTROLA ESTOQUE ({@code tbVendaAprazoParcela} ⋈ {@code tbVendaAprazo}) →
 * {@code lc_sistemas.receber}
 *
 * <p>O crediário da loja: a {@code tbVendaAprazo} é a venda a prazo (cliente, total, "12x")
 * e a {@code tbVendaAprazoParcela} é a parcela. <b>É a parcela que vira título no LC</b>,
 * não a venda — senão o cliente perderia o vencimento de cada uma.
 *
 * <p>MEDIDO em 04/12/2026: 44 aprazos e <b>345 parcelas, todas em aberto</b>
 * ({@code quitado = 'Não Quitado'}, {@code situacao = 'Válido'}), somando
 * <b>R$ 169.646,33</b>. Nenhuma parcela órfã: as 345 acham o aprazo pelo
 * {@code idNumeroPedido}. Vencimentos de 05/07/2025 a 16/09/2027 — há parcela vencida há
 * mais de um ano, e ela migra vencida, que é a verdade.
 *
 * <p><b>Migrar as 345 foi decisão do operador em 04/12/2026.</b>
 *
 * <h3>Dois detalhes da origem que enganam</h3>
 * <ul>
 *   <li>{@code dataPagamento} <b>não</b> marca pagamento: vem preenchida com a mesma data do
 *       cadastro em parcela que ninguém pagou. Quem diz se está em aberto é o
 *       {@code quitado}, e o saldo é o {@code valorRestante}.</li>
 *   <li><b>{@code tbVendaAprazo.idCliente} aponta para o cliente errado</b> — o mesmo
 *       defeito que a entrada tem com o fornecedor. MEDIDO nos 44 aprazos: em 39 o id
 *       existe e o nome do cadastro bate; em <b>1 o id existe e o nome é de outra
 *       pessoa</b> (aprazo 38, {@code idCliente = 23}, nome "EDUARDO CARVALHO FREIRE",
 *       enquanto o cadastro 23 é "EDJANE HONORATO ARRUDA" — 6 parcelas, R$ 910,02, que
 *       iriam parar na conta de quem não deve); e em 3 o id não existe ('0').
 *       <br>Por isso o id <b>só vale quando o nome do cadastro confirma</b>; quando
 *       diverge ou não existe, vale o nome. Usar o nome sempre também seria errado: dois
 *       nomes se repetem no cadastro (CARLOS ROBERTO SOARES e EDJANE HONORATO ARRUDA), e
 *       aí é o id que desempata.</li>
 * </ul>
 *
 * <p>O {@link ControlaEstoqueClienteStep} já criou o devedor que não tinha cadastro nenhum,
 * então nenhuma parcela precisa ser descartada aqui.
 *
 * <p>CONTRATO §5: o valor devido mora em {@code valor_original}; o bloco da baixa e o
 * {@code valor_arec} vão zerados.
 */
public class ControlaEstoqueReceberStep extends StepBase {

    /** Abaixo de um centavo é arredondamento, não dívida. */
    private static final double MINIMO = 0.01;

    @Override public String getNome() { return "ReceberStep"; }

    /**
     * O {@code idCliente} do aprazo só pode ser usado quando o nome do cadastro apontado
     * confirma o nome gravado no próprio aprazo.
     *
     * <p>Sem esta conferência, o aprazo 38 penduraria 6 parcelas (R$ 910,02) de EDUARDO
     * CARVALHO FREIRE na conta de EDJANE HONORATO ARRUDA — e o JOIN por id não acusaria
     * nada, porque o id 23 existe. Ver o javadoc da classe.
     */
    static boolean idConfirmadoPeloNome(String nomeCadastro, String nomeAprazo) {
        String a = ControlaEstoqueUtil.chaveNome(nomeCadastro);
        String b = ControlaEstoqueUtil.chaveNome(nomeAprazo);
        return !a.isEmpty() && a.equals(b);
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> porId   = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueClienteStep.CHAVE_MAPA_ID);
        Map<String, Integer> porNome = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueClienteStep.CHAVE_MAPA_NOME);
        if (porId.isEmpty() && porNome.isEmpty())
            LOG.warning("[ControlaEstoqueReceberStep] mapa de clientes vazio — nenhum título será migrado.");

        String stamp = new SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());

        int ins = 0, ign = 0, err = 0, semCliente = 0, porIdOk = 0, porNomeOk = 0, idMentiu = 0;
        double total = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT p.id, p.idNumeroPedido, p.parcela, p.valor, p.valorRestante, "
                + "p.dataVencimento, p.dataCadastro, p.cliente AS nomeParcela, p.formaPagamento, "
                + "a.idCliente, a.cliente AS nomeAprazo, a.tipoVenda, a.dataVenda, a.observacao, "
                + "c.nome AS nomeCadastro, "
                + "(SELECT COUNT(*) FROM tbVendaAprazoParcela t "
                + " WHERE t.idNumeroPedido = p.idNumeroPedido) AS totalParcelas "
                + "FROM tbVendaAprazoParcela p "
                + "JOIN tbVendaAprazo a ON a.idNumeroPedido = p.idNumeroPedido "
                + "LEFT JOIN tbCliente c ON CAST(c.id AS VARCHAR(50)) = a.idCliente "
                + "WHERE UPPER(LTRIM(RTRIM(ISNULL(p.quitado, '')))) <> 'QUITADO' "
                + "ORDER BY p.idNumeroPedido, p.id");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, "
                + "lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, "
                + "retencao_rec, valor_arec, valor_desconto, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + "," + ID_COBRADOR + ","
                + ID_VENDEDOR + "," + ID_OPERADOR + ", "
                + ID_PAGAMENTO_REC + "," + ID_PLANOCONTAS_REC + "," + ID_CONTAMOV_REC + ","
                + ID_CONVENIO + ", "
                + "'FD','CA','00',?, ?,?,?,?, "
                + "?,0.000,NULL,0.000,0.000, 0.000,0.000,0.000, "
                + "'','','','','', ?,?)");

            while (rs.next()) {
                String pedido = ControlaEstoqueUtil.txt(rs, "idNumeroPedido");
                String nome   = ControlaEstoqueUtil.txt(rs, "nomeAprazo");
                if (nome.isEmpty()) nome = ControlaEstoqueUtil.txt(rs, "nomeParcela");

                // o id só vale quando o nome do cadastro confirma (ver javadoc da classe)
                String nomeCadastro = ControlaEstoqueUtil.txt(rs, "nomeCadastro");
                boolean idConfirmado = idConfirmadoPeloNome(nomeCadastro, nome);

                Integer idCliente = null;
                if (idConfirmado) {
                    idCliente = porId.get(ControlaEstoqueUtil.txt(rs, "idCliente"));
                    if (idCliente != null) porIdOk++;
                } else if (!nomeCadastro.isEmpty()) {
                    idMentiu++;
                }
                if (idCliente == null) {
                    idCliente = porNome.get(ControlaEstoqueUtil.chaveNome(nome));
                    if (idCliente != null) porNomeOk++;
                }
                if (idCliente == null) {
                    // não deve acontecer: o ClienteStep cria o devedor sem cadastro.
                    // Se acontecer, o título some — por isso vai para a amostra de erro.
                    guardarAmostraErro(ctx, "receber sem cliente (pedido=" + pedido
                        + " nome=" + nome + ")");
                    semCliente++; ign++; continue;
                }

                double saldo = ControlaEstoqueUtil.clamp(numBR(rs, "valorRestante"));
                if (saldo < MINIMO) saldo = ControlaEstoqueUtil.clamp(numBR(rs, "valor"));
                if (saldo < MINIMO) { ign++; continue; }

                Date vencto = ControlaEstoqueUtil.data(rs, "dataVencimento");
                Date venda  = ControlaEstoqueUtil.data(rs, "dataVenda");
                if (venda == null) venda = ControlaEstoqueUtil.data(rs, "dataCadastro");

                String parcela = ControlaEstoqueUtil.txt(rs, "parcela") + "/"
                               + ControlaEstoqueUtil.txt(rs, "totalParcelas");

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(pedido, 15));
                    if (venda != null) { pst.setDate(3, venda); pst.setDate(4, venda); }
                    else { pst.setNull(3, Types.DATE); pst.setNull(4, Types.DATE); }
                    if (vencto != null) pst.setDate(5, vencto); else pst.setNull(5, Types.DATE);
                    pst.setString(6, fit(parcela, 6));
                    pst.setDouble(7, saldo);
                    pst.setString(8, "MIGRACAO CONTROLA ESTOQUE: " + stamp);
                    pst.setString(9, montarObs(rs, pedido));
                    pst.executeUpdate();
                    ins++; total += saldo;
                } catch (SQLException e) {
                    LOG.warning("[ControlaEstoqueReceberStep] parcela id="
                        + ControlaEstoqueUtil.txt(rs, "id") + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber parcela id="
                        + ControlaEstoqueUtil.txt(rs, "id") + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo tbVendaAprazoParcela: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ControlaEstoqueReceberStep] titulos=" + ins
            + " total=" + String.format("%.2f", total)
            + " ignorados=" + ign + " (sem cliente=" + semCliente + ") erros=" + err
            + " | devedor achado pelo id confirmado=" + porIdOk + " pelo nome=" + porNomeOk
            + " (parcelas cujo idCliente apontava para OUTRA pessoa=" + idMentiu + ")");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que o LC não tem campo para guardar: pedido, forma de pagamento e a observação. */
    private static String montarObs(ResultSet rs, String pedido) {
        StringBuilder sb = new StringBuilder();
        sb.append("CONTROLA ESTOQUE pedido ").append(pedido);
        String tipo  = ControlaEstoqueUtil.txt(rs, "tipoVenda");
        String forma = ControlaEstoqueUtil.txt(rs, "formaPagamento");
        String obs   = ControlaEstoqueUtil.txt(rs, "observacao");
        if (!tipo.isEmpty())  sb.append(" | TIPO: ").append(tipo);
        if (!forma.isEmpty()) sb.append(" | FORMA: ").append(forma);
        if (!obs.isEmpty())   sb.append(" | ").append(obs);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber",
            "rollback ControlaEstoqueReceberStep");
    }
}
