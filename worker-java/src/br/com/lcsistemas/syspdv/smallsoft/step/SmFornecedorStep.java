package br.com.lcsistemas.syspdv.smallsoft.step;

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
 * SMALLSOFT ({@code CLIFOR} com CNPJ) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Mesma tabela do cliente: <b>quem tem CGC com 18 caracteres é fornecedor</b> (CNPJ
 * formatado). A coluna {@code CLIFOR} da origem não serve — vem nula em todas as linhas; é o
 * próprio script que a preenche por esse critério antes de usar. No banco de referência: 10
 * fornecedores e 2 clientes, de 12 cadastros.
 *
 * <p>O nome entra em MAIÚSCULA, como no script — e é assim que o produto e o contas a pagar
 * encontram o fornecedor, os dois por texto.
 *
 * <p>Deixa {@code ctx["mapaFornecedorNomeSm"]} (nome em maiúscula &rarr; id).
 */
public class SmFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA_NOME = "mapaFornecedorNomeSm";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        Map<String, int[]> cidades = SmCidades.carregar(my);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = SmUtil.hoje();

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT NOME, IE, CGC, ENDERE, COMPLE, CIDADE, ESTADO, CEP, FONE, FAX, CELULAR, "
                + "CONTATO, EMAIL FROM CLIFOR");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, ie, cnpj_cpf, endereco, "
                + "cep, fone, fax, obs, email_site, id_cidade, id_estado, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SmUtil.txt(rs.getString("NOME")).toUpperCase();
                String cgc  = SmUtil.txt(rs.getString("CGC"));
                if (nome.isEmpty() || !SmUtil.ehJuridica(cgc)) { ign++; continue; }

                String fone = rs.getString("FONE");
                String fax  = rs.getString("FAX");
                String endereco = SmUtil.txt(rs.getString("ENDERE")).toUpperCase();
                String comple   = SmUtil.txt(rs.getString("COMPLE")).toUpperCase();

                int[] cid = SmCidades.resolver(cidades, rs.getString("CIDADE"),
                                               rs.getString("ESTADO"), cidadeDef, estadoDef);

                String obs = "FONE: " + SmUtil.txt(fone) + " | FAX: " + SmUtil.txt(fax)
                           + " | CELULAR: " + SmUtil.txt(rs.getString("CELULAR"))
                           + " | CONTATO: " + SmUtil.txt(rs.getString("CONTATO"))
                           + " | MIGRACAO SMALLSOFT: " + hoje;

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(SmUtil.txt(rs.getString("IE")), 20));
                    pst.setString(4,  fit(extrairNumeros(cgc), 19));
                    pst.setString(5,  fit(comple.isEmpty() ? endereco : endereco + " - " + comple, 80));
                    pst.setString(6,  fit(extrairNumeros(rs.getString("CEP")), 15));
                    pst.setString(7,  limparTelefone(fone, 14));
                    pst.setString(8,  limparTelefone(fax, 14));
                    pst.setString(9,  fit(obs, 100));
                    pst.setString(10, fit(SmUtil.txt(rs.getString("EMAIL")), 100));
                    pst.setInt(11, cid[0]);
                    pst.setInt(12, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !porNome.containsKey(nome)) {
                        porNome.put(nome, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIFOR (fornecedor): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA_NOME, porNome);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
