package br.com.lcsistemas.syspdv.farmax.step;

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
 * FARMAX ({@code LABORATORIOS}) → {@code lc_sistemas.fabricante}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.fabricante(nome, datahora_alteracao, ativo)
 * select nome, now(), 1 from farmax.laboratorios where length(trim(nome))>=1 and nome not
 * in('padrao','Geral','Diversos') group by nome}, e o produto casa por {@code CD_LABORATORIO}.
 *
 * <p>O {@code update produtos ... inner join} do script vira o mapa
 * {@code CD_LABORATORIO → fabricante.id} em memória — a origem do worker é somente-leitura.
 */
public class FarmaxFabricanteStep extends StepBase {

    /** Nomes genéricos que o SCRIPT deixa de fora — o LC já tem o fabricante padrão. */
    private static final String[] IGNORADOS = { "PADRAO", "GERAL", "DIVERSOS" };

    public static final String CHAVE_MAPA = "mapaFabricanteFarmax";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Map<String, Integer> porNome   = new HashMap<String, Integer>();
        Map<Integer, Integer> porCodigo = new HashMap<Integer, Integer>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CD_LABORATORIO, NOME FROM LABORATORIOS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer codigo = FarmaxUtil.codigoInt(rs.getString(1));
                String nome = FarmaxUtil.txt(rs.getString(2));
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
            throw new MigracaoException(getNome(), "Erro lendo LABORATORIOS: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
                   "rollback fabricante");
    }
}
