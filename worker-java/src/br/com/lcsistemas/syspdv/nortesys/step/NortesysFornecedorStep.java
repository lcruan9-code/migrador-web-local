package br.com.lcsistemas.syspdv.nortesys.step;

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
 * NORTESYS (SQL Server {@code dbo.cadfor}) → {@code lc_sistemas.fornecedor}
 *
 * <p>SCRIPT (bloco FORNECEDOR):
 * <pre>
 *   insert into lc_sistemas.fornecedor(nome, razao_social, fone, fax, obs, endereco, cep, bairro,
 *          ie, cnpj_cpf, email_site, tipo, numero, id_cidade, id_estado, id_empresa, ativo)
 *   select nome, razao, formatar_telefone(fone,63), formatar_telefone(fax,63),
 *          concat("FONE :",fone,"\nFAX :",fax,"\nCONTATO :",contato),
 *          endereco, cep, bairro, inscr, cgc, email, jf, numero_end,
 *          id_cidade, id_estado, 1, 1 from nortesys.cadfor
 *   WHERE NOME IS NOT NULL OR NOME &lt;&gt;'';
 * </pre>
 * O {@code WHERE} do script é um OR que, na prática, só exclui {@code nome IS NULL}
 * (nome vazio passa) — mantido como está.
 *
 * <p><b>Telefone em campo próprio</b> (regra da casa): {@code fone}/{@code fax} vão para as
 * colunas próprias via {@code limparTelefone(x,14)}. O script usa
 * {@code mysql.formatar_telefone(x,63)}, que devolve {@code "(63) 99999-9999"} — 15
 * caracteres numa coluna {@code varchar(14)}, ou seja, o próprio formato do script não cabe
 * no destino. Guardamos só os dígitos; o texto formatado continua no campo {@code obs},
 * montado exatamente como o script monta.
 *
 * <p><b>Cidade/estado</b>: por NOME+UF via {@link NortesysCidadeResolver}; sem casar, o padrão
 * escolhido no portal (o script usa ids fixos 315/27, que só valem no banco dele).
 *
 * <p>Monta ctx["mapaFornecedorNortesys"] ({@code cadfor.codigo → fornecedor.id}) — usado pelo
 * {@link NortesysProdutoStep} (via {@code prodlojas.fornecedor}) e pelo
 * {@link NortesysPagarStep} ({@code titulosp.credor}) — e ctx["mapaFornecedorNomeNortesys"]
 * ({@code cadfor.codigo → nome}), que o PAGAR usa no histórico (a coluna temporária
 * {@code fornecedor_nome} do script).
 */
public class NortesysFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        NortesysCidadeResolver cidades = new NortesysCidadeResolver(my);
        int cidDef = ctx.getConfig().getCidadeDefaultId();
        int estDef = ctx.getConfig().getEstadoDefaultId();

        Set<String> cols = probeColumns(ms, "dbo.cadfor");

        Map<String, Integer> mapaId   = new HashMap<>();
        Map<String, String>  mapaNome = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT " + NortesysCol.txt(cols, "c", "codigo", 50)
                + ", "    + NortesysCol.txt(cols, "c", "nome", 120)
                + ", "    + NortesysCol.txt(cols, "c", "razao", 120)
                + ", "    + NortesysCol.txt(cols, "c", "fone", 40)
                + ", "    + NortesysCol.txt(cols, "c", "fax", 40)
                + ", "    + NortesysCol.txt(cols, "c", "contato", 80)
                + ", "    + NortesysCol.txt(cols, "c", "endereco", 120)
                + ", "    + NortesysCol.txt(cols, "c", "cep", 20)
                + ", "    + NortesysCol.txt(cols, "c", "bairro", 60)
                + ", "    + NortesysCol.txt(cols, "c", "inscr", 30)
                + ", "    + NortesysCol.txt(cols, "c", "cgc", 30)
                + ", "    + NortesysCol.txt(cols, "c", "email", 120)
                + ", "    + NortesysCol.txt(cols, "c", "jf", 5)
                + ", "    + NortesysCol.txt(cols, "c", "numero_end", 20)
                + ", "    + NortesysCol.txt(cols, "c", "cidade", 80)
                + ", "    + NortesysCol.txt(cols, "c", "estado", 10)
                + " FROM dbo.cadfor c");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor("
                + "nome, razao_social, fone, fax, obs, endereco, cep, bairro, "
                + "ie, cnpj_cpf, email_site, tipo, numero, id_cidade, id_estado, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?, ?,?,?,?,?,?,?, 1, '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = NortesysCol.chave(rs.getString("codigo"));
                String nomeRaw = rs.getString("nome");
                if (nomeRaw == null) { ign++; continue; }   // SCRIPT: NOME IS NOT NULL

                String nome     = NortesysCol.s(nomeRaw);
                String razao    = NortesysCol.s(rs.getString("razao"));
                String fone     = NortesysCol.s(rs.getString("fone"));
                String fax      = NortesysCol.s(rs.getString("fax"));
                String contato  = NortesysCol.s(rs.getString("contato"));
                String endereco = NortesysCol.s(rs.getString("endereco"));
                String cep      = NortesysCol.s(rs.getString("cep"));
                String bairro   = NortesysCol.s(rs.getString("bairro"));
                String inscr    = NortesysCol.s(rs.getString("inscr"));
                String cgc      = NortesysCol.s(rs.getString("cgc"));
                String email    = NortesysCol.s(rs.getString("email"));
                String jf       = NortesysCol.s(rs.getString("jf"));
                String numero   = NortesysCol.s(rs.getString("numero_end"));
                String cidade   = NortesysCol.s(rs.getString("cidade"));
                String estado   = NortesysCol.s(rs.getString("estado"));

                String obs = "FONE :" + fone + "\nFAX :" + fax + "\nCONTATO :" + contato;
                int[] ce = cidades.resolver(cidade, estado, cidDef, estDef);

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(razao, 80));
                    pst.setString(3,  limparTelefone(fone, 14));
                    pst.setString(4,  limparTelefone(fax, 14));
                    pst.setString(5,  obs);
                    pst.setString(6,  fit(endereco, 80));
                    pst.setString(7,  fit(cep, 20));
                    pst.setString(8,  fit(bairro, 45));
                    pst.setString(9,  fit(inscr, 20));
                    pst.setString(10, fit(cgc, 19));
                    pst.setString(11, fit(email, 80));
                    pst.setString(12, fit(jf, 1));
                    pst.setString(13, fit(numero, 10));
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) {
                        mapaId.put(codigo, gk.getInt(1));
                        mapaNome.put(codigo, nome);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NortesysFornecedorStep] cadfor codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cadfor=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.cadfor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorNortesys", mapaId);
        ctx.put("mapaFornecedorNomeNortesys", mapaNome);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
                   "rollback NortesysFornecedorStep");
    }
}
