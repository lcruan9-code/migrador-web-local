package br.com.lcsistemas.syspdv.datacaixa.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * DATACAIXA ({@code EMPRESAS} com {@code FORNECEDOR = 'S'}) &rarr;
 * {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: a razão social só entra quando o documento é CNPJ; o nome usual é o fantasia,
 * caindo para a razão quando vazio.
 *
 * <p>Deixa {@code ctx["mapaFornecedorDc"]} (ID_EMPRESA &rarr; fornecedor.id) para o
 * {@link DcProdutoStep}.
 */
public class DcFornecedorStep extends DcEmpresaStep {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaFornecedorDc";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDOR_FIXOS + 1), "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = cidades(my);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = novoMapa();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = abrir(st, "FORNECEDOR");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, endereco, "
                + "numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idOrigem = rs.getInt("ID_EMPRESA");
                String nome = DcUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }

                boolean pj = juridica(rs);
                int[] ce = cidadeEstado(rs, mapaCidade, cidadeDef, estadoDef);
                String site = DcUtil.txt(rs.getString("SITE"));
                if (site.isEmpty()) site = DcUtil.txt(rs.getString("EMAIL"));

                try {
                    pst.setString(1,  fit(DcUtil.nomeUsual(rs.getString("NOME_FANTASIA"), nome), 80));
                    pst.setString(2,  pj ? fit(nome, 80) : null);
                    pst.setString(3,  fit(extrairNumeros(rs.getString("CNPJ_CPF")), 19));
                    pst.setString(4,  fit(DcUtil.txt(rs.getString("IE_RG")), 20));
                    pst.setString(5,  fit(DcUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(6,  fit(DcUtil.txt(rs.getString("ENDERECO_NUMERO")), 10));
                    pst.setString(7,  fit(DcUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("CEP")), 20));
                    pst.setString(9,  limparTelefone(rs.getString("TELEFONE"), 14));
                    pst.setString(10, limparTelefone(rs.getString("CELULAR"), 14));
                    pst.setString(11, fit(site, 80));
                    pst.setString(12, observacao(rs));
                    pst.setString(13, DcUtil.ativo(rs.getString("ATIVO")));
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(idOrigem), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[DcFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo EMPRESAS (fornecedor): "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
