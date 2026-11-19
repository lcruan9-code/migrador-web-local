package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SISCOM SQL Server ({@code INT003}) &rarr; {@code lc_sistemas.fornecedor}. 195 fornecedores
 * na base medida em 19/11/2026.
 *
 * <p><b>O nome vem de {@code FANTASIA}, não de {@code RAZAO_SOCIAL}.</b> Medido: a
 * {@code RAZAO_SOCIAL} está <b>vazia nos 195</b> e a {@code FANTASIA} preenchida nos 195. Usar
 * a razão social — que é o que o nome da coluna sugere — entregaria 195 fornecedores sem nome.
 *
 * <p><b>A cidade vem por NOME, não por IBGE.</b> Esta tabela não tem código de município (o
 * cliente tem), só {@code CIDADE} em texto e {@code ESTADO} com a UF. Por isso o
 * {@link SiscomSqlUtil#mapaCidadePorNome} existe: a chave é normalizada sem acento e em
 * maiúscula, porque a origem escreve "Imperatriz" e o LC "IMPERATRIZ".
 *
 * <p>O mapa que sai daqui é por {@code INT003.CODIGO}, que é o número que o produto guarda em
 * {@code ESTO01.FORNECEDOR}.
 */
public class SiscomSqlFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        Map<String, int[]> cidades = SiscomSqlUtil.mapaCidadePorNome(my, getNome());
        int cidadePadrao = ctx.getConfig().getCidadeDefaultId();
        int estadoPadrao = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0, semCidade = 0;

        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(id_empresa, id_estado, id_cidade, "
                + "id_planocontas, tipo, nome, razao_social, cnpj_cpf, ie, endereco, numero, "
                + "bairro, cep, fone, fax, email_site, obs, ativo) "
                + "VALUES (1,?,?,NULL,?,?,?,?,?,?,?,?,?,?,'',?,?,'1')",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, Object> r : SiscomSqlUtil.banco(ctx).ler(SiscomSqlUtil.T_FORNECEDOR)) {
                int    codigo = SiscomSqlUtil.inteiro(r, "CODIGO");
                String nome   = SiscomSqlUtil.txt(r, "FANTASIA");
                if (nome.isEmpty()) nome = SiscomSqlUtil.txt(r, "RAZAO_SOCIAL");
                if (nome.isEmpty() || codigo <= 0) { ign++; continue; }

                String doc = SiscomSqlUtil.digitos(SiscomSqlUtil.txt(r, "CGC"));
                // 14 dígitos é CNPJ; abaixo disso é CPF, e o LC separa os dois por `tipo`
                boolean pj = doc.length() > 11;

                String cidade = SiscomSqlUtil.txt(r, "CIDADE");
                String uf     = SiscomSqlUtil.upper(r, "ESTADO");
                int[] cid = cidades.get(SiscomSqlUtil.chaveCidade(cidade, uf));
                if (cid == null && !cidade.isEmpty()) semCidade++;
                int idCidade = cid != null ? cid[0] : cidadePadrao;
                int idEstado = cid != null ? cid[1] : estadoPadrao;

                try {
                    pst.setInt(1, idEstado);
                    pst.setInt(2, idCidade);
                    pst.setString(3, pj ? "J" : "F");
                    pst.setString(4, fit(nome, 80));
                    pst.setString(5, pj ? fit(nome, 80) : "");
                    pst.setString(6, fit(doc, 19));
                    pst.setString(7, fit(SiscomSqlUtil.txt(r, "INSCRICAO"), 20));
                    pst.setString(8, fit(SiscomSqlUtil.txt(r, "ENDERECO"), 80));
                    pst.setString(9, fit(SiscomSqlUtil.txt(r, "NUMERO"), 10));
                    pst.setString(10, fit(SiscomSqlUtil.txt(r, "BAIRRO"), 45));
                    pst.setString(11, fit(SiscomSqlUtil.digitos(SiscomSqlUtil.txt(r, "CEP")), 20));
                    pst.setString(12, limparTelefone(SiscomSqlUtil.txt(r, "TELEFONE"), 14));
                    pst.setString(13, fit(SiscomSqlUtil.txt(r, "EMAIL1"), 80));
                    pst.setString(14, "MIGRACAO SISCOM SQL · codigo de origem " + codigo);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(codigo), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] fornecedor=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        if (semCidade > 0) {
            LOG.info("[" + getNome() + "] " + semCidade + " fornecedor(es) com cidade que não"
                + " casou pelo nome — ficaram com a cidade padrão do portal.");
        }
        ctx.put(SiscomSqlUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
            "rollback SiscomSqlFornecedorStep");
    }
}
