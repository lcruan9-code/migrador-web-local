package br.com.lcsistemas.syspdv.atualsistemas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ATUAL SISTEMAS ({@code cadfor}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>126 cadastros na base de referência. O produto aponta pelo {@code cadpro.fornecedor}, que
 * é a chave do mapa deixado no contexto.
 *
 * <p><b>O DDD é coluna separada</b> ({@code ddd}, {@code ddd_celular}): o número sozinho tem 8
 * ou 9 dígitos e sem o DDD não serve. O {@code limparTelefone} da casa junta os dois e
 * normaliza — é o que o script do setor faz à mão com quatro {@code UPDATE} por coluna.
 *
 * <p>O fornecedor do LC só tem uma coluna de telefone ({@code fone}); celular e fax vão para a
 * observação.
 */
public class AtFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDOR_FIXOS + 1),
                   "reset AI fornecedor");

        AtCidades cidades = AtCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, endereco, numero, bairro, "
                + "cep, fone, email_site, obs, cnpj_cpf, ie, tipo, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT fornecedor, razao_social, fantasia, endereco, numero, bairro, cep, "
              + "cidade, estado, ddd, fone, fax, ddd_celular, celular, cnpj, inscricao, ativo, "
              + "e_mail, web, texto FROM " + AtUtil.SCHEMA + ".cadfor ORDER BY razao_social");

            while (rs.next()) {
                String razao = AtUtil.upper(rs, "razao_social");
                if (razao.isEmpty()) { ign++; continue; }
                String fantasia = AtUtil.upper(rs, "fantasia");
                if (fantasia.isEmpty()) fantasia = razao;

                String codigo = AtUtil.txt(rs, "fornecedor");
                String documento = AtUtil.txt(rs, "cnpj").replaceAll("[^0-9]", "");
                int[] cid = cidades.resolver(AtUtil.txt(rs, "cidade"), AtUtil.txt(rs, "estado"));
                String email = AtUtil.txt(rs, "e_mail");
                if (email.isEmpty()) email = AtUtil.txt(rs, "web");

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(fantasia, 80));
                    pst.setString(3, fit(AtUtil.upper(rs, "endereco"), 80));
                    pst.setString(4, fit(AtUtil.txt(rs, "numero"), 10));
                    pst.setString(5, fit(AtUtil.upper(rs, "bairro"), 45));
                    pst.setString(6, fit(AtUtil.txt(rs, "cep"), 20));
                    pst.setString(7, limparTelefone(comDdd(rs, "ddd", "fone"), 14));
                    pst.setString(8, fit(email, 80));
                    pst.setString(9, obs(rs));
                    pst.setString(10, fit(documento, 19));
                    pst.setString(11, fit(AtUtil.txt(rs, "inscricao"), 20));
                    pst.setString(12, documento.length() > 11 ? "J" : "F");
                    pst.setString(13, AtUtil.ativo(AtUtil.txt(rs, "ativo")) ? "S" : "N");
                    pst.setInt(14, cid[0]);
                    pst.setInt(15, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AtFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(AtUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O número com o DDD da coluna ao lado; sem DDD o telefone de 8 digitos nao serve. */
    static String comDdd(ResultSet rs, String colDdd, String colFone) {
        String fone = AtUtil.txt(rs, colFone).replaceAll("[^0-9]", "");
        if (fone.isEmpty()) return "";
        String ddd = AtUtil.txt(rs, colDdd).replaceAll("[^0-9]", "");
        if (ddd.isEmpty() || fone.length() >= 10) return fone;
        return ddd + fone;
    }

    /** Celular, fax e o texto livre da origem, que o LC nao tem onde guardar. */
    private static String obs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        anexar(sb, "CELULAR", comDdd(rs, "ddd_celular", "celular"));
        anexar(sb, "FAX", comDdd(rs, "ddd", "fax"));
        String livre = AtUtil.txt(rs, "texto");
        if (!livre.isEmpty()) sb.append(livre).append("\n");
        return sb.append("MIGRADO DO SISTEMA ATUAL SISTEMAS").toString();
    }

    private static void anexar(StringBuilder sb, String rotulo, String valor) {
        if (valor != null && !valor.isEmpty()) sb.append(rotulo).append(": ").append(valor).append("\n");
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
