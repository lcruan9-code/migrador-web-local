package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RM SISTEMAS ({@code dbo.tab_estoque.MarcaEstoque}) → {@code lc_sistemas.fabricante}.
 *
 * <p><b>Marca vira fabricante, e isso é uma escolha.</b> A tela do RM tem os dois campos
 * separados (Marca e Fabricante), mas em {@code tab_estoque} só a <b>marca</b> existe como
 * texto; o fabricante aparece apenas como FK ({@code ID_FABRICANTE} → {@code TAB_FABRICANTE})
 * no cadastro de produto da versão nova. O LC tem um campo só, {@code produto.id_fabricante},
 * e no PDV é a marca que o operador procura — então é ela que vai. Se um cliente precisar do
 * fabricante da FK, é trocar a coluna sondada aqui, não inventar um segundo eixo.
 *
 * <p>DESTINO conferido em banco_novo.sql: {@code fabricante(nome, datahora_alteracao, ativo)},
 * {@code nome} varchar(150), {@code ativo} varchar(1).
 *
 * <p>Monta ctx["mapaFabricanteRm"]: chave do nome ({@link RmColunas#chave}) → fabricante.id.
 */
public class RmFabricanteStep extends StepBase {

    static final String MAPA = "mapaFabricanteRm";
    static final int ID_PADRAO = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        execIgnore(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "limpa fabricante");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        String col = RmColunas.colunaEstoque(ms, "MarcaEstoque", "MarcaProd");
        if (col == null) {
            RmColunas.avisaAusente(getNome(), "marca/fabricante", "MarcaEstoque", "MarcaProd");
            ctx.put(MAPA, mapa);
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT " + RmColunas.texto(col, 150) + " AS NOME, COUNT(*) AS N "
                + "FROM dbo.tab_estoque e "
                + "WHERE LEN(LTRIM(RTRIM(ISNULL(e." + col + ",'')))) >= 1 "
                + "GROUP BY " + RmColunas.texto(col, 150) + " ORDER BY N DESC, NOME");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?,NOW(),'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = rs.getString("NOME");
                if (nome == null || nome.trim().isEmpty()) continue;
                String chave = RmColunas.chave(nome);
                // Mesma regra da categoria: fica a grafia que a loja mais usa.
                if (mapa.containsKey(chave)) continue;
                if ("PADRAO".equals(chave) || "PADRÃO".equals(chave)) {
                    mapa.put(chave, ID_PADRAO);
                    continue;
                }
                try {
                    pst.setString(1, fit(nome.trim(), 150));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(chave, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "fabricante=" + fit(nome, 40) + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + col + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
            "rollback RmFabricanteStep");
    }
}
