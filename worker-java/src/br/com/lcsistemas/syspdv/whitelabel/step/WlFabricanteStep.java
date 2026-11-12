package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * C000019 (MARCA) → lc_sistemas.fabricante.
 *
 * <p><b>Step novo neste motor.</b> O ATHENAS deixava {@code id_fabricante} nulo porque o script
 * daquele cliente não tinha o bloco de marca. Dos 27 scripts do padrão, 10 têm — inclusive o do
 * Mastersys, que serviu de referência. Como a tabela é a mesma C000019 em todos, quem decide se
 * a marca é migrada passa a ser a base, não o script: existindo C000019, o fabricante vem.
 *
 * <p>É um dos pontos em que "usar o que tem no script completo para completar os outros" vira
 * código: bases que sempre tiveram marca e nunca a viam migrada agora a recebem.
 */
public class WlFabricanteStep extends WlStepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        if (!esq.temTabela(EsquemaWhitelabel.T_MARCA)) {
            LOG.info("[Whitelabel] C000019 (MARCA) não existe nesta base — fabricante fica nulo no produto.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        String sel = EsquemaWhitelabel.lista(
            esq.texto(EsquemaWhitelabel.T_MARCA, "nome_marca", "nome", "marca", "descricao", "fabricante"));

        Set<String> nomes = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(EsquemaWhitelabel.T_MARCA));
            while (rs.next()) {
                String d = sCol(rs, "nome_marca").toUpperCase();
                if (d.length() >= 1 && !d.equals("GERAL") && !d.equals("PADRAO")) nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000019 (MARCA): " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?, ?, 1)");
            String agora = agora();
            for (String n : nomes) {
                try {
                    pst.setString(1, fit(n, 45));
                    pst.setString(2, agora);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "fabricante " + n + " → " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fabricante: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback FabricanteStep");
    }
}
