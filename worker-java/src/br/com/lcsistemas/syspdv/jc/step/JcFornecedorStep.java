package br.com.lcsistemas.syspdv.jc.step;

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
 * JC Sistemas ({@code CADCLI} com {@code C18 = 'Fornecedor'}) &rarr;
 * {@code lc_sistemas.fornecedor}.
 *
 * <p>Cliente e fornecedor moram na MESMA tabela, separados por um texto na coluna
 * {@code C18}. As colunas não têm nome: {@code C2} nome, {@code C4} endereço, {@code C5}
 * bairro, {@code C8} CEP, {@code C10}/{@code C11} telefones, {@code C12} inscrição,
 * {@code C13} CNPJ/CPF, {@code C31} número, {@code C32} código IBGE da cidade.
 *
 * <p>Deixa dois mapas: {@code ctx["mapaFornecedorJc"]} por {@code C1} (código, usado pelo
 * produto) e {@code ctx["mapaFornecedorNomeJc"]} por nome em maiúscula — é por nome que o
 * contas a pagar do JC amarra o título, porque a conta guarda só o texto.
 */
public class JcFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA      = "mapaFornecedorJc";
    public static final String CHAVE_MAPA_NOME = "mapaFornecedorNomeJc";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> porCodigo = new HashMap<String, Integer>();
        Map<String, Integer> porNome   = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT C1, C2, C4, C5, C8, C10, C11, C12, C13, C31, C32 "
                + "FROM dbo.CadCli WHERE C18 = 'Fornecedor'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, bairro, cep, "
                + "fone, fax, obs, ie, cnpj_cpf, numero, id_cidade, id_estado, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = JcUtil.txt(rs.getString("C2")).toUpperCase();
                if (nome.isEmpty()) { ign++; continue; }     // SCRIPT: length(trim(c2))>=1

                String codigo = JcUtil.txt(rs.getString("C1"));
                String fone   = rs.getString("C10");
                String fone2  = rs.getString("C11");

                Integer ibge = toIntOrNull(rs.getString("C32"));
                int[] cid = ibge == null ? null : mapaCidade.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                String obs = "FONE: " + JcUtil.txt(fone) + " | FONE-2: " + JcUtil.txt(fone2)
                           + " | MIGRACAO JC SISTEMAS: " + JcUtil.hoje();

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(JcUtil.txt(rs.getString("C4")), 80));
                    pst.setString(4,  fit(JcUtil.txt(rs.getString("C5")), 45));
                    pst.setString(5,  fit(extrairNumeros(rs.getString("C8")), 15));
                    pst.setString(6,  limparTelefone(fone, 14));
                    pst.setString(7,  limparTelefone(fone2, 14));
                    pst.setString(8,  fit(obs, 100));
                    pst.setString(9,  fit(extrairNumeros(rs.getString("C12")), 20));
                    pst.setString(10, fit(extrairNumeros(rs.getString("C13")), 19));
                    pst.setString(11, fit(JcUtil.txt(rs.getString("C31")), 10));
                    pst.setInt(12, idCidade);
                    pst.setInt(13, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        if (!codigo.isEmpty()) porCodigo.put(codigo, id);
                        if (!porNome.containsKey(nome)) porNome.put(nome, id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[JcFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CadCli (fornecedor): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porCodigo);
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
