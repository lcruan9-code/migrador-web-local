package br.com.lcsistemas.syspdv.quicksys.step;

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
 * QUICKSYS ({@code saffrn}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: {@code where length(trim(nme))>=1}. A cidade sai do código IBGE
 * ({@code CODCID}); sem cidade casada vale o padrão da tela.
 *
 * <p>O script cria uma coluna {@code codigo} no fornecedor do LC só para ligar o produto e
 * depois a apaga. Aqui isso é um mapa em memória — {@code ctx["mapaFornecedorQs"]}
 * ({@code CODFRN → fornecedor.id}) —, sem mexer no schema do destino.
 */
public class QsFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaFornecedorQs";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection mysqlOrigem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = mysqlOrigem.createStatement();
            rs = st.executeQuery(
                "SELECT CODFRN, NME, ENDE, BAI, TEL, TE1, FAX, CEP, CNPJ, INC, EMAIL, NUMERO, "
                + "OBSFRN, ATIVO, CODCID FROM saffrn");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, bairro, fone, "
                + "fax, obs, cep, cnpj_cpf, ie, email_site, numero, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = QsUtil.txt(rs.getString("NME"));
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = QsUtil.txt(rs.getString("CODFRN"));
                String tel = rs.getString("TEL");
                String tel1 = rs.getString("TE1");
                String fax = rs.getString("FAX");

                Integer ibge = toIntOrNull(rs.getString("CODCID"));
                int[] cid = ibge == null ? null : mapaCidade.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                String obs = "Tel: " + QsUtil.txt(tel) + " | Tel-1: " + QsUtil.txt(tel1)
                           + " | Fax: " + QsUtil.txt(fax)
                           + " | Obs: " + QsUtil.txt(rs.getString("OBSFRN"));

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(QsUtil.txt(rs.getString("ENDE")), 80));
                    pst.setString(4,  fit(QsUtil.txt(rs.getString("BAI")), 45));
                    pst.setString(5,  limparTelefone(tel, 14));
                    pst.setString(6,  limparTelefone(fax, 14));
                    pst.setString(7,  fit(obs, 100));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("CEP")), 15));
                    pst.setString(9,  fit(extrairNumeros(rs.getString("CNPJ")), 19));
                    pst.setString(10, fit(QsUtil.txt(rs.getString("INC")), 20));
                    pst.setString(11, fit(QsUtil.txt(rs.getString("EMAIL")), 100));
                    pst.setString(12, fit(QsUtil.txt(rs.getString("NUMERO")), 10));
                    pst.setString(13, QsUtil.ativo(rs.getString("ATIVO")) ? "1" : "0");
                    pst.setInt(14, idCidade);
                    pst.setInt(15, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[QsFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo saffrn: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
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
