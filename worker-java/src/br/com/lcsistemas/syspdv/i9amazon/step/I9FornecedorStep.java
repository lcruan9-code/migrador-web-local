package br.com.lcsistemas.syspdv.i9amazon.step;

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
 * I9 ({@code cad_cliente} com {@code isFornecedor = 1}) → {@code lc_sistemas.fornecedor}.
 *
 * <p>Telefones vão nos campos próprios ({@code fone}, {@code fax}), não concatenados na
 * observação — o script do setor joga tudo na obs, o que o contrato proíbe (seção 5).
 * Quando o número vem sem DDD, completa com o do estado do cliente
 * ({@link I9Util#dddDaUf}).
 */
public class I9FornecedorStep extends StepBase {

    /** Linhas fixas do LC na tabela fornecedor (contrato, seção 2). */
    private static final int FIXAS = 2;

    /** Chave do mapa {@code cad_cliente.id → fornecedor.id}. */
    static final String MAPA = "mapaFornecedorI9";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();
        int ddd = I9Util.dddDaUf(ctx.getConfig().getClienteUf());

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0, deSistema = 0, naCidadePadrao = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(I9Produtos.sqlPessoa("isFornecedor"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor("
              + "nome, razao_social, cnpj_cpf, ie, tipo, "
              + "endereco, numero, bairro, cep, fone, fax, email_site, obs, "
              + "id_cidade, id_estado, ativo, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'1'," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer id = toIntOrNull(rs.getString("id"));
                String razao    = I9Util.s(rs.getString("razao_social"));
                String fantasia = I9Util.s(rs.getString("nome_fantasia"));
                if (id == null) { ign++; continue; }
                if (I9Util.ehClienteDeSistema(razao) || I9Util.ehClienteDeSistema(fantasia)) {
                    deSistema++; ign++; continue;
                }
                String nome = fantasia.isEmpty() ? razao : fantasia;
                if (nome.isEmpty()) { ign++; continue; }

                boolean juridica = "CNPJ".equalsIgnoreCase(I9Util.s(rs.getString("tipo")));
                int[] local = I9ClienteStep.resolver(cidades,
                    toIntOrNull(I9Util.soDigitos(rs.getString("cod_cidade"))),
                    cidadeDefault, estadoDefault);
                if (local[0] == cidadeDefault) naCidadePadrao++;

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome.toUpperCase(), 80));
                    pst.setString(i++, fit((razao.isEmpty() ? nome : razao).toUpperCase(), 80));
                    pst.setString(i++, fit(I9Util.documento(rs.getString("cnpj_cpf")), 19));
                    pst.setString(i++, fit(juridica ? I9Util.s(rs.getString("ie")) : "", 20));
                    pst.setString(i++, juridica ? "J" : "F");
                    pst.setString(i++, fit(I9Util.s(rs.getString("endereco")).toUpperCase(), 80));
                    pst.setString(i++, fit(I9Util.s(rs.getString("numero")), 10));
                    pst.setString(i++, fit(I9Util.s(rs.getString("bairro")).toUpperCase(), 45));
                    pst.setString(i++, fit(I9Util.soDigitos(rs.getString("cep")), 20));
                    pst.setString(i++, telefone(rs.getString("fone"), rs.getString("fonecel"), ddd));
                    pst.setString(i++, telefone(rs.getString("fax"), null, ddd));
                    pst.setString(i++, fit(I9Util.s(rs.getString("email")), 80));
                    pst.setString(i++, I9ClienteStep.observacao(rs.getString("obs"),
                                                                rs.getString("complemento")));
                    pst.setInt(i++, local[0]);
                    pst.setInt(i++, local[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] fornecedor=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        ctx.setMapaFornecedor(mapa);
        LOG.info("[" + getNome() + "] fornecedores=" + ins + " | do sistema (fora)=" + deSistema
               + " na cidade padrao=" + naCidadePadrao + " | DDD assumido=" + ddd);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Telefone no campo próprio: o principal quando há, senão o alternativo. */
    static String telefone(String principal, String alternativo, int ddd) {
        String p = I9Util.telefoneComDdd(principal, ddd);
        return p.isEmpty() ? I9Util.telefoneComDdd(alternativo, ddd) : p;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXAS,
                   "rollback I9FornecedorStep");
    }
}
