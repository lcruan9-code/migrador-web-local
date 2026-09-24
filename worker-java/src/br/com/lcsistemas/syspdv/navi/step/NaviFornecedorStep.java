package br.com.lcsistemas.syspdv.navi.step;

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
 * NAVI ({@code fornecedor}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: {@code where length(razao_social)>=1}. Aqui o fornecedor tem endereço, e a cidade
 * sai do IBGE de {@code cidade.codigo_cidade}; sem cidade casada, vale o padrão da tela. O
 * {@code complemento} da origem fica de fora: o fornecedor do LC não tem essa coluna.
 *
 * <p>A base de referência veio <b>sem nenhum fornecedor</b> — o step existe porque a tabela
 * existe, e um cliente com compras cadastradas vai trazê-la preenchida.
 */
public class NaviFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaFornecedorNavi";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        Map<String, Integer> ibgePorCidade = NaviCidades.carregar(sq);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery(
                "SELECT id_fornecedor, data_hora_deletado, razao_social, nome_fantasia, cpf_cnpj, "
                + "inscricao_estadual, fone, logradouro, numero, cep, bairro, id_cidade "
                + "FROM fornecedor");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, fone, "
                + "endereco, numero, cep, bairro, id_cidade, id_estado, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?, ?,?, " + ID_EMPRESA + ", ?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String razao = NaviUtil.txt(rs.getString("razao_social"));
                if (razao.isEmpty()) { ign++; continue; }     // SCRIPT: length(razao_social)>=1

                String id   = NaviUtil.txt(rs.getString("id_fornecedor"));
                String fone = rs.getString("fone");
                boolean ativo = !NaviUtil.deletado(rs, "data_hora_deletado");

                Integer ibge = ibgePorCidade.get(NaviUtil.txt(rs.getString("id_cidade")));
                int[] cid = ibge == null ? null : mapaCidade.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                try {
                    pst.setString(1,  fit(razao, 80));
                    pst.setString(2,  fit(NaviUtil.txt(rs.getString("nome_fantasia")), 80));
                    pst.setString(3,  fit(extrairNumeros(rs.getString("cpf_cnpj")), 19));
                    pst.setString(4,  fit(NaviUtil.txt(rs.getString("inscricao_estadual")), 20));
                    pst.setString(5,  limparTelefone(fone, 14));
                    pst.setString(6,  fit(NaviUtil.txt(rs.getString("logradouro")), 80));
                    pst.setString(7,  fit(NaviUtil.txt(rs.getString("numero")), 10));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("cep")), 15));
                    pst.setString(9,  fit(NaviUtil.txt(rs.getString("bairro")), 45));
                    pst.setInt(10, idCidade);
                    pst.setInt(11, idEstado);
                    pst.setString(12, ativo ? "1" : "0");
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NaviFornecedorStep] fornecedor=" + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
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
