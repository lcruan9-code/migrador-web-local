package br.com.lcsistemas.syspdv.nex.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NEX ({@code Produto.NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O NCM que interessa é o <b>do produto</b>, não a tabela {@code ncm.nx1} — aquela é a lista
 * oficial inteira (1.875 linhas no banco de referência) e migrá-la encheria o cadastro do LC com
 * NCM que a loja não usa. Aqui entram só os códigos que algum produto aponta.
 *
 * <p>No banco de referência o campo veio vazio nos 2.377 produtos; o step existe porque a coluna
 * é do sistema, não daquele cliente.
 */
public class NexNcmStep extends StepBase {

    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, Object>> produtos = NexUtil.banco(ctx).ler("Produto");

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCM_FIXOS + 1),
                   "reset AI ncm");

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1)");

            Set<String> vistos = new HashSet<String>();
            for (Map<String, Object> r : produtos) {
                String ncm = norm(NexUtil.txt(r, "NCM"));
                if (ncm.isEmpty() || !vistos.add(ncm)) continue;
                try {
                    pst.setString(1, ncm);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo ncm: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.setMapaNcm(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Oito dígitos; o resto (vazio, zerado, truncado) não é NCM. */
    static String norm(String raw) {
        if (raw == null) return "";
        String so = raw.replaceAll("[^0-9]", "");
        return (so.length() == 8 && !"00000000".equals(so)) ? so : "";
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rs.next()) {
                String c = rs.getString(2);
                if (c != null && !c.trim().isEmpty() && !mapa.containsKey(c.trim())) {
                    mapa.put(c.trim(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS, "rollback ncm");
    }
}
