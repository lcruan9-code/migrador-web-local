package br.com.lcsistemas.syspdv.cplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * {@code CONTAPAGAR → lc_sistemas.pagar}
 *
 * <p><b>Só título em aberto:</b> {@code WHERE FLAGPAGO = 'N'}, como o script.
 *
 * <pre>
 * id_fornecedor  ← fornecedor.nome = FORNECEDOR.NOMEFORN   (o script casa por NOME, não por código)
 * documento      ← NUMDOC        numero_nf ← '' (o script insere vazio)
 * lancamento     ← DATENTR       emissao ← DATENTR + '23:59:59' (literal do script)
 * vencimento     ← DATVENC       parcela ← '1/1'
 * valor_original ← VALOR − VALORPG     valor ← o mesmo saldo
 * tipo 'FP' · status 'CA' · id_pagamento 46 · id_planocontas 97 · id_contamovimento 1
 * historico ← UPPER(CREDOR)      obs ← 'MIGRACAO CPLUZ'
 * </pre>
 *
 * <p><b>Histórico e obs invertidos em relação ao receber</b> — no receber o script põe o carimbo em
 * {@code historico} e o devedor em {@code obs}; aqui é o contrário. Não é engano de leitura: é
 * assim no {@code .txt}, e foi mantido para o operador ver o mesmo que veria na migração manual.
 *
 * <p><b>Fornecedor sem correspondência vai para o id 1</b> ({@code update … set id_fornecedor = 1
 * where id_fornecedor is null} do script) — aqui, ao contrário do receber, o título não é
 * descartado. É a regra da memória §3.5, e é o que o script faz nesta tabela.
 *
 * <p><b>Haveres:</b> o script deixa um comentário avisando que, se {@code CONTAPAGARPAG} tiver
 * registros, é preciso seguir a lógica do contas a receber (subtrair os haveres). Aqui o saldo já
 * sai de {@code VALOR − VALORPG}, que é a coluna que a própria origem mantém acumulada; se um
 * cliente futuro tiver {@code CONTAPAGARPAG} divergindo disso, o log avisa.
 *
 * <p>No banco entregue {@code CONTAPAGAR} está <b>vazia</b> — o step fecha em 0 e é o dado.
 */
public class CplusPagarStep extends CplusStepBase {

    /** Plano de contas do pagar neste script — o .txt usa 97, não o 108 do padrão do framework. */
    private static final int ID_PLANOCONTAS_PAGAR_CPLUS = 97;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaPorNome = (Map<String, Integer>) ctx.get("mapaFornecedorNomeCplus");
        Map<String, Integer> mapaPorCod  = (Map<String, Integer>) ctx.get("mapaFornecedorCplus");
        if (mapaPorNome == null) mapaPorNome = new HashMap<String, Integer>();
        if (mapaPorCod == null)  mapaPorCod  = new HashMap<String, Integer>();
        if (mapaPorNome.isEmpty() && mapaPorCod.isEmpty()) {
            guardarAmostraErro(ctx, "[CplusPagarStep] mapaFornecedor vazio — todos os títulos vão "
                + "para o fornecedor 1. O grupo 'pagar' depende de 'fornecedores'.");
        }

        Map<String, String> nomePorCodigo;
        boolean temHaveres;
        try {
            nomePorCodigo = loadStrStr(fb, "SELECT CODFORN, NOMEFORN FROM FORNECEDOR");
            temHaveres = contarLinhas(fb, "CONTAPAGARPAG") > 0;
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tabelas de apoio do pagar: " + e.getMessage(), e);
        }
        if (temHaveres) {
            LOG.warning("[CplusPagarStep] CONTAPAGARPAG tem registros. O saldo migrado vem de "
                + "VALOR - VALORPG, que a origem mantém acumulado; se o setor apontar divergência, "
                + "é aqui que entra a soma dos haveres, igual ao receber.");
        }

        int ins = 0, ign = 0, err = 0, semFornecedor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODCP, CODFORN, NUMDOC, CREDOR, VALOR, VALORPG, DATENTR, DATVENC "
                + "FROM CONTAPAGAR WHERE UPPER(TRIM(FLAGPAGO)) = 'N'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, "
                + "lancamento, emissao, vencimento, parcela, valor_original, valor, historico, obs) "
                + "VALUES (?," + ID_USUARIO + "," + ID_EMPRESA + "," + ID_PAGAMENTO_PAGAR + ","
                + ID_PLANOCONTAS_PAGAR_CPLUS + "," + ID_CONTAMOV_PAGAR + ","
                + "'FP','CA',?,'',?,?,?,'1/1',?,?,?,?)");

            while (rs.next()) {
                String codcp  = txt(rs, "CODCP");
                String codforn = txt(rs, "CODFORN");

                // o script casa por NOME; o código serve para chegar ao nome
                Integer idForn = null;
                String nome = s(nomePorCodigo.get(codforn));
                if (!nome.isEmpty()) idForn = mapaPorNome.get(nome.toUpperCase());
                if (idForn == null && !codforn.isEmpty()) idForn = mapaPorCod.get(codforn);
                if (idForn == null) { idForn = Integer.valueOf(1); semFornecedor++; }

                java.sql.Date entrada = data(rs, "DATENTR");
                double saldo = num(rs, "VALOR") - num(rs, "VALORPG");
                if (saldo < 0) saldo = 0.0;

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(txt(rs, "NUMDOC"), 20));
                    setDataOrNull(pst, 3, entrada);
                    setTsOrNull(pst, 4, fimDoDia(entrada));
                    setDataOrNull(pst, 5, data(rs, "DATVENC"));
                    pst.setDouble(6, saldo);
                    pst.setDouble(7, saldo);
                    pst.setString(8, txt(rs, "CREDOR").toUpperCase());
                    pst.setString(9, CARIMBO_FINANCEIRO);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CplusPagarStep] codcp=" + codcp + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar codcp=" + codcp + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTAPAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.info("[CplusPagarStep] " + semFornecedor + " título(s) sem fornecedor "
                + "correspondente foram para o fornecedor 1, como o script manda. O nome do credor "
                + "está no histórico de cada título.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code concat(date(datentr), ' 23:59:59')} — literal do script no pagar. */
    private static java.sql.Timestamp fimDoDia(java.sql.Date d) {
        if (d == null) return null;
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(d.getTime());
        c.set(java.util.Calendar.HOUR_OF_DAY, 23);
        c.set(java.util.Calendar.MINUTE, 59);
        c.set(java.util.Calendar.SECOND, 59);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return new java.sql.Timestamp(c.getTimeInMillis());
    }

    private static long contarLinhas(Connection fb, String tabela) throws SQLException {
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT COUNT(*) FROM " + tabela);
            return rs.next() ? rs.getLong(1) : 0L;
        } finally { close(rs); close(st); }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback CplusPagarStep");
    }
}
