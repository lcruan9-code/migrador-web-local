package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.step.StepBase;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HIPER (SQL Server dbo.documento_receber) → lc_sistemas.receber
 *
 * <p><b>Fonte de verdade:</b> os scripts do setor em
 * {@code Script\HIPER\2 - SCRIPT SEM GRADE -.txt} e {@code 5 - HIPER VERSAO TRADICIONAL.txt}.
 * Regras que vieram de lá, sem invenção:
 * <ul>
 *   <li>Somente título EM ABERTO: {@code data_quitacao IS NULL AND data_hora_estorno IS NULL}.</li>
 *   <li>Cliente obrigatório — linha sem cliente resolvido é ignorada (o script filtra
 *       {@code id_cliente is not null}).</li>
 *   <li>{@code lancamento} = data_emissao (data) · {@code emissao} = data_emissao 23:59:59 ·
 *       {@code vencimento} = data_vencimento · {@code parcela} = "1/1" · demais valores
 *       zerados.</li>
 *   <li>{@code historico} = "&lt;&lt;MIGRAÇÃO HIPER&gt;&gt;" + descricao + numero_documento_receber.</li>
 *   <li>Fixos: tipo 'FD', status 'CA', documento '00', id_convenio 0.</li>
 * </ul>
 *
 * <p><b>Dois pontos onde o script do setor foi corrigido pela base real</b> (COMERCIAL DIAS,
 * 16/11/2026, conferido contra o CSV "Contas a receber" exportado do próprio Hiper):
 * <ul>
 *   <li><b>O valor do título é o {@code saldo}, não o {@code valor}.</b> A tabela tem as duas
 *       colunas e elas são diferentes: no CSV, os 285 títulos em aberto somam R$ 21.863,65 de
 *       face mas só <b>R$ 19.850,69 a receber</b> — R$ 2.012,96 já foram recebidos em títulos
 *       que continuam abertos (o REC-9 tem face 2.224,00, recebido 750,00, a receber 1.474,00).
 *       Gravar o valor de face cobraria do cliente final 2.012,96 que ele já pagou. O
 *       CONTRATO §5 manda o saldo no {@code valor_original}, com o bloco da baixa zerado.</li>
 *   <li><b>{@code n_documento} = numero_documento_receber</b> ("REC-9", "NFVC-2492-1-1/1"), que
 *       é o que o Hiper mostra na coluna "Número" e o que o operador confere. O
 *       {@code id_documento_receber} do script é um id interno de 9 dígitos
 *       (183647308 nesta base) que não aparece em tela nenhuma.</li>
 * </ul>
 *
 * <p><b>Nota:</b> o script usa {@code id_planocontas = 28}; a constante padrão do worker é 29
 * ({@code ID_PLANOCONTAS_REC}). Mantido o 28 do script — sinalizado para confirmação do setor.
 *
 * <p><b>Duas gerações de schema:</b> a versão "sem grade" traz a coluna {@code id_cliente} em
 * documento_receber, a "tradicional" traz {@code id_entidade}. O step descobre qual existe pelo
 * INFORMATION_SCHEMA e usa a que estiver presente — sem isso, metade das bases do Hiper falharia
 * na primeira consulta.
 *
 * <p>O id do cliente no LC vem de {@code lc_sistemas.cliente.numero_cartao}, onde o
 * {@link HiperClienteStep} grava o {@code id_entidade} de origem.
 */
public class HiperReceberStep extends StepBase {

    /** id_planocontas do RECEBER conforme SCRIPT HIPER (padrão do worker é 29). */
    private static final int ID_PLANOCONTAS_REC_HIPER = 28;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = carregarClientes(my);
        if (mapaCli.isEmpty()) {
            LOG.warning("[HiperReceberStep] nenhum cliente migrado — receber vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String colCliente = colunaDoCliente(ms);
        if (colCliente == null) {
            throw new MigracaoException(getNome(),
                "dbo.documento_receber não tem id_cliente nem id_entidade — schema do Hiper "
                + "não reconhecido. Enviar o banco para mapear esta variante.");
        }

        exigirFinanceiroNoBackup(ms, "documento_receber", "contas a receber", getNome());

        // A coluna do saldo existe na geração medida (decimal(12,2) NOT NULL). Se uma variante
        // mais antiga do Hiper não a tiver, cai no valor de face — que é o que o script do setor
        // sempre fez — em vez de quebrar a consulta.
        String colValor = existeColuna(ms, "documento_receber", "saldo") ? "saldo" : "valor";
        if ("valor".equals(colValor)) {
            LOG.warning("[HiperReceberStep] documento_receber sem coluna 'saldo' — usando o valor "
                + "de face. Título com recebimento parcial vai migrar cobrando o valor cheio.");
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0, quitados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(r." + colCliente + " AS VARCHAR(30)) AS id_cli, "
                + "CAST(r.numero_documento_receber AS VARCHAR(60)) AS num_doc, "
                + "r.data_emissao, r.data_vencimento, r." + colValor + " AS valor_titulo, "
                + "r.descricao "
                + "FROM dbo.documento_receber r "
                + "WHERE r.data_quitacao IS NULL AND r.data_hora_estorno IS NULL "
                + "AND r." + colCliente + " IS NOT NULL");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_cobrador, id_vendedor, id_operador, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, juros_rec, multa_rec, valor_arec, valor_desconto, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico) "
                + "VALUES (?," + ID_COBRADOR + "," + ID_VENDEDOR + "," + ID_OPERADOR + ","
                + ID_USUARIO + "," + ID_EMPRESA + "," + ID_PAGAMENTO_REC + ","
                + ID_PLANOCONTAS_REC_HIPER + "," + ID_CONTAMOV_REC + ",0,"
                + "'FD','CA','00',?,?,?,?,'1/1',?,0.000,0.000,0.000,0.000,0.000,"
                + "'','','','','',?)");

            while (rs.next()) {
                String idCli = s(rs.getString("id_cli"));
                Integer lcCliente = mapaCli.get(idCli);
                if (lcCliente == null) { ign++; continue; }   // cliente não migrado: título fica fora

                String nDoc = s(rs.getString("num_doc"));
                Date emissao = safeDate(rs, "data_emissao");
                Date vencimento = safeDate(rs, "data_vencimento");
                double valor = rs.getDouble("valor_titulo");
                // Saldo zerado (ou negativo) em título sem data de quitação: já foi pago por
                // outro caminho. Migrar viraria cobrança inventada — CONTRATO §5.
                if (valor <= 0) { quitados++; ign++; continue; }
                String historico = historicoMigracao(s(rs.getString("descricao")), nDoc);

                try {
                    pst.setInt(1, lcCliente);
                    pst.setString(2, fit(nDoc, 15));   // lc_sistemas.receber.n_documento é varchar(15)
                    if (emissao == null) pst.setNull(3, Types.DATE); else pst.setDate(3, emissao);
                    // emissao (datetime) = dia do lançamento no fim do dia, como no script
                    if (emissao == null) pst.setNull(4, Types.TIMESTAMP);
                    else pst.setTimestamp(4, Timestamp.valueOf(emissao.toString() + " 23:59:59"));
                    if (vencimento == null) pst.setNull(5, Types.DATE); else pst.setDate(5, vencimento);
                    pst.setDouble(6, valor);
                    pst.setString(7, fit(historico, 255));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HiperReceberStep] n_documento=" + nDoc + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber n_documento=" + nDoc + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.documento_receber: " + e.getMessage(), e);
        } finally { fechar(rs); fechar(st); fechar(pst); }

        if (quitados > 0) {
            LOG.info("[HiperReceberStep] " + quitados + " título(s) sem data de quitação mas com "
                + "saldo zerado ficaram de fora — já estavam pagos.");
        }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback HiperReceberStep");
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    /** numero_cartao (id_entidade de origem) → id do cliente no LC. */
    static Map<String, Integer> carregarClientes(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT numero_cartao, id FROM lc_sistemas.cliente "
                + "WHERE numero_cartao IS NOT NULL AND numero_cartao <> ''");
            while (rs.next()) {
                String chave = s(rs.getString(1));
                if (!chave.isEmpty()) mapa.put(chave, Integer.valueOf(rs.getInt(2)));
            }
        } catch (SQLException e) {
            throw new MigracaoException("ReceberStep", "Erro lendo clientes migrados: " + e.getMessage(), e);
        } finally { fechar(rs); fechar(st); }
        return mapa;
    }

    /**
     * Descobre se documento_receber usa {@code id_cliente} (Hiper "sem grade") ou
     * {@code id_entidade} (Hiper "tradicional"). Devolve null se nenhuma existir.
     */
    static String colunaDoCliente(Connection ms) {
        for (String col : new String[]{"id_cliente", "id_entidade"}) {
            if (existeColuna(ms, "documento_receber", col)) return col;
        }
        return null;
    }

    /**
     * Reprova quando a tabela financeira do backup está <b>vazia</b>.
     *
     * <p><b>Por que isto existe.</b> O backup do COMERCIAL DIAS (16/11/2026, 97,9 MB, gerado no
     * próprio servidor COMERCIAL-DIAS\HIPER) trouxe {@code documento_receber} e
     * {@code documento_pagar} com <b>zero linhas</b> — medido no {@code .bak} restaurado e
     * confirmado no {@code .MDF} anexado à parte — enquanto o CSV que o Hiper exporta mostrava
     * 285 títulos a receber (R$ 21.863,65) e 27 a pagar (R$ 13.936,82). O resto do banco tem
     * dados: 83 entidades, 778 linhas de {@code recebimento_operacao_pdv}, e lá dentro aparece
     * o número "REC-9" apontando para um {@code id_documento_receber} que não existe.
     *
     * <p>Sem este guarda a migração termina <b>verde com zero títulos</b> e o cliente só
     * descobre depois de importar. É o mesmo risco do R3: o pior resultado não é o erro, é o
     * sucesso vazio. Aqui o operador precisa saber que falta ARQUIVO, não que falta código.
     */
    static void exigirFinanceiroNoBackup(Connection ms, String tabela, String rotulo, String step)
            throws MigracaoException {
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT COUNT(*) FROM dbo." + tabela);
            if (!rs.next() || rs.getInt(1) > 0) return;
        } catch (SQLException e) {
            // Não dá para contar? Deixa seguir: quem decide é a consulta principal.
            LOG.warning("[" + step + "] não consegui contar dbo." + tabela + ": " + e.getMessage());
            return;
        } finally { fechar(rs); fechar(st); }

        throw new MigracaoException(step,
            "A tabela dbo." + tabela + " deste backup está VAZIA — o " + rotulo + " do Hiper não "
            + "veio neste arquivo. O cadastro veio junto (entidades, produtos), só o financeiro "
            + "que não. Peça ao setor o backup que contém os títulos: confira no Hiper se o "
            + "financeiro está em outra base/filial do mesmo servidor, ou exporte os títulos em "
            + "planilha. Migrar assim entregaria o LC sem nenhuma conta, e isso só apareceria "
            + "depois da importação.");
    }

    public static boolean existeColuna(Connection ms, String tabela, String coluna) {
        PreparedStatement ps = null; ResultSet rs = null;
        try {
            // UPPER dos dois lados: o SQL Server costuma ser case-insensitive, mas outros
            // catálogos (H2, e SQL Server com collation CS) guardam o nome como foi criado.
            ps = ms.prepareStatement(
                "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE UPPER(TABLE_NAME) = ? AND UPPER(COLUMN_NAME) = ?");
            ps.setString(1, tabela.toUpperCase());
            ps.setString(2, coluna.toUpperCase());
            rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            LOG.warning("[HiperReceberStep] INFORMATION_SCHEMA " + tabela + "." + coluna
                + ": " + e.getMessage());
            return false;
        } finally { fechar(rs); fechar(ps); }
    }

    /** Carimbo do script: marcador + descrição + número do documento. */
    static String historicoMigracao(String descricao, String numeroDocumento) {
        StringBuilder sb = new StringBuilder("<<MIGRACAO HIPER>>");
        if (!descricao.isEmpty()) sb.append(" ").append(descricao);
        if (!numeroDocumento.isEmpty()) sb.append(" ").append(numeroDocumento);
        return sb.toString();
    }

    static Date safeDate(ResultSet rs, String col) {
        try { return rs.getDate(col); } catch (SQLException e) { return null; }
    }

    static String s(String v) { return v == null ? "" : v.trim(); }

    static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignore) {} }
}
