package br.com.lcsistemas.syspdv.hos.step;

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
import java.util.Set;

/**
 * HOS ({@code CONVENIO}) &rarr; {@code lc_sistemas.convenio}.
 *
 * <p>Convênio é o cadastro da empresa que paga a compra do funcionário — coisa comum em
 * farmácia. <b>Nenhum dos outros sistemas do worker migra convênio</b>; o HOS é o primeiro.
 *
 * <p><b>Nesta base de referência a tabela está vazia</b> (0 linhas em {@code CONVENIO} e em
 * {@code CLIENTES_CONVENIOS}, medido em 10/11/2026). O step existe mesmo assim, por decisão
 * do Ruan: o HOS tem 10 migrações no catálogo e o próximo cliente pode usar. Inserir zero
 * aqui não é defeito — e o step avisa no log do portal, para que isso não pareça falha na
 * hora da conferência.
 *
 * <p><b>O SELECT é adaptativo de propósito.</b> A tabela da origem tem 101 colunas e, como
 * esta base não tem nenhuma linha, não há como conferir contra dado real quais delas o
 * cliente usa. O {@link #probeColumns} resolve isso: a coluna que não existir vira
 * {@code NULL} em vez de derrubar o step na base do próximo cliente.
 */
public class HosConvenioStep extends StepBase {

    static final String CHAVE_MAPA = "mapaConvenioHos";

    @Override public String getNome() { return "ConvenioStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.convenio");
        execIgnore(my, "ALTER TABLE lc_sistemas.convenio AUTO_INCREMENT = 1",
            "reset AI convenio");

        Set<String> cols = probeColumns(fb, "CONVENIO");
        if (cols.isEmpty()) {
            LOG.info("[HosConvenioStep] origem sem tabela CONVENIO legivel - nada a migrar.");
            avisarVazio(ctx, "a origem nao tem a tabela CONVENIO");
            contarInseridos(ctx, 0);
            return;
        }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT c.CODIGO, c.NOME, "
                + texto(cols, "CGC")      + ", " + texto(cols, "INSC")  + ", "
                + texto(cols, "ENDERECO") + ", " + texto(cols, "NUM_END") + ", "
                + texto(cols, "BAIRRO")   + ", " + texto(cols, "CEP")   + ", "
                + texto(cols, "CIDADE")   + ", " + texto(cols, "UF")    + ", "
                + texto(cols, "TELEFONE") + ", " + texto(cols, "EMAIL") + ", "
                + texto(cols, "OBS")
                + " FROM CONVENIO c "
                + "WHERE c.NOME IS NOT NULL AND TRIM(c.NOME) <> '' "
                + "ORDER BY c.CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.convenio(id_empresa, id_estado, id_cidade, tipo, "
                + "cnpj_cpf, ie, nome, endereco, razao_social, complemento, numero, bairro, "
                + "cep, fone1, fone2, email, obs, ativo) "
                + "VALUES (" + ID_EMPRESA + ",?,?,?,?,?,?,?,?,NULL,?,?,?,?,'',?,?,'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = HosUtil.numeroInteiro(rs, "CODIGO");
                String nome   = HosUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) continue;

                String cgc  = HosUtil.txt(rs.getString("CGC"));
                String fone = HosUtil.telefoneOuVazio(rs.getString("TELEFONE"));
                int[] cid = HosUtil.resolverCidade(rs.getString("CIDADE"), rs.getString("UF"),
                                                   cidadeDef, estadoDef);

                try {
                    pst.setInt(1,     cid[1]);
                    pst.setInt(2,     cid[0]);
                    // 18 caracteres é CNPJ com máscara: pessoa jurídica.
                    pst.setString(3,  cgc.length() == 18 ? "J" : "F");
                    pst.setString(4,  fit(cgc, 20));
                    pst.setString(5,  fit(HosUtil.txt(rs.getString("INSC")), 20));
                    pst.setString(6,  fit(nome, 120));
                    pst.setString(7,  fit(HosUtil.txt(rs.getString("ENDERECO")), 120));
                    pst.setString(8,  fit(nome, 120));
                    pst.setString(9,  fit(HosUtil.txt(rs.getString("NUM_END")), 20));
                    pst.setString(10, fit(HosUtil.txt(rs.getString("BAIRRO")), 60));
                    pst.setString(11, fit(HosUtil.txt(rs.getString("CEP")), 20));
                    pst.setString(12, limparTelefone(fone, 20));
                    pst.setString(13, fit(HosUtil.txt(rs.getString("EMAIL")), 80));
                    pst.setString(14, HosUtil.txt(rs.getString("OBS")));
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) {
                        mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "convenio " + codigo + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONVENIO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HosConvenioStep] " + ins + " convenio(s).");
        if (ins == 0) avisarVazio(ctx, "a tabela CONVENIO da origem esta vazia");

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /**
     * A coluna, ou um nulo <b>tipado</b> quando ela não existe nesta origem.
     *
     * <p>O {@code colExpr} do StepBase devolve {@code NULL} cru, e no Firebird isso derruba a
     * consulta com "Datatype unknown" — a mesma pedra em que a projeção adaptativa do
     * whitelabel já tropeçou. Aqui o nulo vai com {@code CAST}.
     */
    private static String texto(Set<String> cols, String coluna) {
        String expr = (cols != null && cols.contains(coluna.toUpperCase()))
            ? "c." + coluna
            : "CAST(NULL AS VARCHAR(100))";
        return expr + " AS " + coluna;
    }

    /** ASCII puro: a mensagem vai para o log do portal (ver SISCOMERCIO). */
    private void avisarVazio(MigracaoContext ctx, String motivo) {
        guardarAmostraErro(ctx, "Nenhum convenio migrado porque " + motivo
            + " - nao e' erro, e' o que a origem tem.");
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.convenio",
            "rollback convenio");
    }
}
