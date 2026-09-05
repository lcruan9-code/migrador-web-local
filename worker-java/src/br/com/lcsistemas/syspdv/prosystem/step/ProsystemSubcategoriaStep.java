package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * PROSYSTEM (MySQL prosystem.sub_grupo_produto) → lc_sistemas.subcategoria
 *
 * <p>1 - SCRIPT.txt (linhas 20-35): insere distinct sub_grupo_produto.descricao (não vazio,
 * excluindo 'Padrao'/'Diversos'/'Geral') em subcategoria(id_categoria=1 fixo — o .txt não
 * amarra a subcategoria à categoria pai real, apenas ao registro-padrão do LC), ativo=1.
 * Depois o produto resolve id_subcategoria via {@code produto.sub_grupo →
 * sub_grupo_produto.codigo → sub_grupo_produto.descricao → subcategoria.nome}. Aqui
 * montamos {@code ctx["mapaSubcategoriaProsystem"]}: sub_grupo_produto.codigo(int) →
 * subcategoria.id.
 */
public class ProsystemSubcategoriaStep extends StepBase {

    private static final Set<String> PLACEHOLDERS = new HashSet<>(
        java.util.Arrays.asList("PADRAO", "DIVERSOS", "GERAL"));

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2", "reset AI subcategoria");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT descricao FROM prosystem.sub_grupo_produto " +
                "WHERE descricao IS NOT NULL AND TRIM(descricao) <> ''");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (1, ?, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nomeRaw = rs.getString(1);
                if (nomeRaw == null) continue;
                String nomeTrim = nomeRaw.trim();
                if (nomeTrim.isEmpty() || PLACEHOLDERS.contains(nomeTrim.toUpperCase())) continue;
                String nome = fit(nomeTrim, 45);
                if (!vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo sub_grupo_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> subByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.subcategoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) subByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[ProsystemSubcategoriaStep] subByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = origem.createStatement();
            rg = sg.executeQuery("SELECT codigo, descricao FROM prosystem.sub_grupo_produto WHERE descricao IS NOT NULL");
            while (rg.next()) {
                int codigo = rg.getInt(1);
                String nome = fit(rg.getString(2), 45).trim().toUpperCase();
                Integer id = subByNome.get(nome);
                if (id != null) mapa.put(codigo, id);
            }
        } catch (SQLException e) { LOG.warning("[ProsystemSubcategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaSubcategoriaProsystem", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback ProsystemSubcategoriaStep");
    }
}
