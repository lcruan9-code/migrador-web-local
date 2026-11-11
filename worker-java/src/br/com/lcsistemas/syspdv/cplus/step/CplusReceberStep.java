package br.com.lcsistemas.syspdv.cplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;

/**
 * {@code CONTARECEBER (− CONTARECEBERREC) → lc_sistemas.receber}
 *
 * <p><b>Só título em aberto:</b> {@code WHERE FLAGPAGO = 'N'}, como o script.
 *
 * <p><b>O valor migrado é o saldo, não o valor da nota.</b> É o ponto mais importante deste step e
 * o script gasta um bloco inteiro nele: {@code CONTARECEBERREC} guarda os <i>haveres</i>
 * (pagamentos parciais) de cada título, e o que vai para o LC é
 * {@code VALOR − SUM(haveres)}. Migrar o {@code VALOR} cru cobraria do cliente o que ele já pagou.
 *
 * <pre>
 * id_cliente     ← cliente.numero_cartao = CODCLI   (mapa publicado pelo ClienteStep)
 * n_documento    ← NUMDOC
 * lancamento     ← DATENTR       emissao ← DATENTR + hora da migração
 * vencimento     ← DATVENC       parcela ← '1/1'
 * valor_original ← VALOR − SUM(CONTARECEBERREC.VALOR)
 * tipo 'FD' · status 'CA' · documento '00'
 * id_pagamento 6 · id_planocontas 29 · id_contamovimento 1 · id_convenio 1
 * historico ← 'MIGRACAO CPLUZ'   obs ← UPPER(DEVEDOR)
 * </pre>
 *
 * <p><b>Título sem cliente:</b> o script filtra {@code and id_cliente is not null}, ou seja,
 * descarta. Mantido — mas com aviso no log e contagem em "ignorados", porque descartar dívida em
 * silêncio é o tipo de coisa que ninguém percebe até o cliente reclamar. O nome do devedor está na
 * observação de cada título que <i>entrou</i>; para os descartados, o log diz quantos foram.
 *
 * <p>No banco entregue {@code CONTARECEBER} está <b>vazia</b> — o step fecha em 0 e é o dado.
 */
public class CplusReceberStep extends CplusStepBase {

    /** Plano de contas do receber neste script (o .txt usa 29, que é o ID_PLANOCONTAS_REC). */
    private static final int ID_PLANOCONTAS_REC_CPLUS = ID_PLANOCONTAS_REC;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente = (Map<String, Integer>) ctx.get("mapaClienteCplus");
        if (mapaCliente == null) mapaCliente = new HashMap<String, Integer>();
        if (mapaCliente.isEmpty()) {
            guardarAmostraErro(ctx, "[CplusReceberStep] mapaCliente vazio — nenhum título será "
                + "migrado. O grupo 'receber' depende de 'cliente'.");
        }

        Map<String, Double> haveres;
        try {
            haveres = carregarHaveres(fb);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTARECEBERREC: " + e.getMessage(), e);
        }

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODCR, CODCLI, NUMDOC, DEVEDOR, VALOR, DATENTR, DATVENC "
                + "FROM CONTARECEBER WHERE UPPER(TRIM(FLAGPAGO)) = 'N' ORDER BY CODCLI");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_operador, id_empresa, id_usuario, id_cobrador, id_vendedor, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, "
                + "valor_arec, valor_desconto, historico, obs) "
                + "VALUES (?," + ID_OPERADOR + "," + ID_EMPRESA + "," + ID_USUARIO + ","
                + ID_COBRADOR + "," + ID_VENDEDOR + "," + ID_PAGAMENTO_REC + ","
                + ID_PLANOCONTAS_REC_CPLUS + "," + ID_CONTAMOV_REC + "," + ID_CONVENIO + ","
                + "'FD','CA','00',?,?,?,?,'1/1',?,0.000,NULL,0.000,0.000,0.000,0.000,0.000,?,?)");

            while (rs.next()) {
                String codcr  = txt(rs, "CODCR");
                String codcli = txt(rs, "CODCLI");
                Integer idCliente = codcli.isEmpty() ? null : mapaCliente.get(codcli);
                if (idCliente == null) { semCliente++; ign++; continue; }

                java.sql.Date entrada = data(rs, "DATENTR");
                double saldo = num(rs, "VALOR");
                Double pago = haveres.get(codcr);
                if (pago != null) saldo -= pago.doubleValue();
                if (saldo < 0) saldo = 0.0;   // haver maior que o título: não migra dívida negativa

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(txt(rs, "NUMDOC"), 15));
                    setDataOrNull(pst, 3, entrada);
                    setTsOrNull(pst, 4, comHoraDaMigracao(entrada));
                    setDataOrNull(pst, 5, data(rs, "DATVENC"));
                    pst.setDouble(6, saldo);
                    pst.setString(7, CARIMBO_FINANCEIRO);
                    pst.setString(8, txt(rs, "DEVEDOR").toUpperCase());
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CplusReceberStep] codcr=" + codcr + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber codcr=" + codcr + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTARECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[CplusReceberStep] " + semCliente + " título(s) em aberto sem cliente "
                + "correspondente (CODCLI nulo ou fora do cadastro) NÃO foram migrados — é o que o "
                + "script faz. Se o setor quiser esses títulos, eles precisam ir para o cliente "
                + "padrão manualmente.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code SELECT SUM(valor) FROM contareceberrec GROUP BY codcr} — os haveres do título. */
    private Map<String, Double> carregarHaveres(Connection fb) throws SQLException {
        Map<String, Double> out = new HashMap<String, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODCR, VALOR FROM CONTARECEBERREC");
            while (rs.next()) {
                String cod = txt(rs, "CODCR");
                if (cod.isEmpty()) continue;
                Double atual = out.get(cod);
                out.put(cod, Double.valueOf((atual == null ? 0.0 : atual.doubleValue()) + num(rs, "VALOR")));
            }
        } finally { close(rs); close(st); }
        return out;
    }

    /** {@code concat(date(datentr),' ',time(now()))} do script. */
    static Timestamp comHoraDaMigracao(java.sql.Date d) {
        if (d == null) return null;
        java.util.Calendar agora = java.util.Calendar.getInstance();
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(d.getTime());
        c.set(java.util.Calendar.HOUR_OF_DAY, agora.get(java.util.Calendar.HOUR_OF_DAY));
        c.set(java.util.Calendar.MINUTE,      agora.get(java.util.Calendar.MINUTE));
        c.set(java.util.Calendar.SECOND,      agora.get(java.util.Calendar.SECOND));
        c.set(java.util.Calendar.MILLISECOND, 0);
        return new Timestamp(c.getTimeInMillis());
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback CplusReceberStep");
    }
}
