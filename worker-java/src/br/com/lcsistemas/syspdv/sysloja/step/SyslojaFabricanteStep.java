package br.com.lcsistemas.syspdv.sysloja.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SYS LOJA / TK2000 ({@code cadlabor}, o cadastro de laboratórios/marcas) →
 * {@code lc_sistemas.fabricante}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.fabricante(nome, datahora_alteracao, ativo)
 * select med_des, now(), 1 from cadlabor where length(trim(med_des))>=1 and med_des not
 * in('PADRAO','DIVERSOS') group by med_des}, e o produto casa por {@code MED_LAB}.
 *
 * <p>A tabela pode vir vazia (é o caso da base de referência) — aí todo produto fica sem
 * fabricante, que é exatamente o que o INNER JOIN do script faria.
 */
public class SyslojaFabricanteStep extends StepBase {

    private static final String[] IGNORADOS = { "PADRAO", "DIVERSOS" };

    public static final String CHAVE_MAPA = "mapaFabricanteSysloja";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Map<Integer, Integer> porCodigo = new HashMap<Integer, Integer>();

        if (!SyslojaEsquema.existe(ctx, origem, "cadlabor")) {
            LOG.warning("[SyslojaFabricanteStep] A origem não tem a tabela cadlabor — "
                + "os produtos ficam sem fabricante.");
            ctx.put(CHAVE_MAPA, porCodigo);
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT MED_LAB, MED_DES FROM "
                + SyslojaEsquema.tabela(ctx, origem, "cadlabor"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer codigo = toIntOrNull(rs.getString(1));
                String nome = rs.getString(2) == null ? "" : rs.getString(2).trim();
                if (codigo == null || nome.isEmpty() || ignorado(nome)) continue;

                String chave = nome.toUpperCase();
                Integer id = porNome.get(chave);
                if (id == null) {
                    try {
                        pst.setString(1, fit(nome, 150));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) porNome.put(chave, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "fabricante " + nome + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (id != null) porCodigo.put(codigo, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadlabor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porCodigo);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static boolean ignorado(String nome) {
        for (String i : IGNORADOS) if (i.equalsIgnoreCase(nome)) return true;
        return false;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback fabricante");
    }
}
