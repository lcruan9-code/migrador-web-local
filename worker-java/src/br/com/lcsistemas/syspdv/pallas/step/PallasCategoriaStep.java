package br.com.lcsistemas.syspdv.pallas.step;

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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * PALLAS ({@code grupo}) → {@code lc_sistemas.categoria}
 *
 * <p>MEDIDO em 03/12/2026 na base KEROBIS: a tabela tem <b>duas</b> linhas — "Fabricacao
 * Propria" (id 1) e "Terceiros" (id 2) — e os <b>9.257 produtos estão todos na primeira</b>.
 * A categoria aqui quase não classifica nada, mas migra assim mesmo: inventar categoria a
 * partir do nome do produto seria adivinhação, e o cliente reorganiza no LC se quiser.
 *
 * <p>Só entram os grupos que são mesmo categoria. O {@code grupo} do PALLAS acumula dois
 * papéis: a categoria do produto e o "grupo de adicionais" do cardápio — este último tem
 * {@code cod_prod} preenchido (FK para o produto dono do adicional) e não é categoria de
 * cadastro. Na base de referência nenhum grupo tem {@code cod_prod}, mas o filtro fica
 * porque a coluna existe e um cliente de restaurante vai usá-la.
 */
public class PallasCategoriaStep extends StepBase {

    static final String CHAVE_MAPA = "mapaCategoriaPallas";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<String, String> grupoParaNome = new LinkedHashMap<String, String>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, nome FROM grupo "
                + "WHERE cod_prod IS NULL AND CHAR_LENGTH(TRIM(COALESCE(nome,''))) >= 1");
            while (rs.next()) {
                String gid  = PallasUtil.s(rs.getString("id"));
                String nome = fit(PallasUtil.s(rs.getString("nome")), 45);
                if (gid.isEmpty() || nome.isEmpty()) continue;
                grupoParaNome.put(gid, nome);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo grupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) "
                + "VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<String>();
            for (String nome : grupoParaNome.values()) {
                if (!vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> catPorNome = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) catPorNome.put(n.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[PallasCategoriaStep] catPorNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        for (Map.Entry<String, String> e : grupoParaNome.entrySet()) {
            Integer catId = catPorNome.get(e.getValue().toUpperCase());
            if (catId != null) mapa.put(e.getKey(), catId);
        }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[PallasCategoriaStep] grupos mapeados=" + mapa.size() + " categorias novas=" + ins);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
            "rollback PallasCategoriaStep");
    }
}
