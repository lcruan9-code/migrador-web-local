package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * MODERNIZA (SQL Server dbo.entidade WHERE flag_fornecedor=1) → lc_sistemas.fornecedor
 *
 * <p>SCRIPT MODERNIZA (linhas 66-88 do .txt): {@code cpf_cnpj/rg} vêm de
 * {@code pessoa_fisica} (PF), {@code cpf_cnpj/ie/fantasia} vêm de {@code pessoa_juridica}
 * (PJ) — aqui resolvidos via LEFT JOIN direto na origem (SQL Server), em vez das colunas
 * temporárias que o .txt cria com ALTER TABLE. tipo=IF(tipo_entidade=1,'F','J');
 * razao_social=IF(tipo_entidade=2,nome,''); nome=IF(tipo_entidade=2,nome,fantasiaEfetiva)
 * — fantasiaEfetiva já contempla a CORRECAO do .txt (linha 75: fantasia nula/vazia → nome).
 * endereco=logradouro; numero=numero_endereco; obs monta o bloco
 * "TELEFONE :(DDD)NUMERO\nMIGRACAO MODERNIZA"; id_cidade/id_estado via
 * {@link ModernizaCidadeResolver} sobre o id_ibge (JOIN entidade→cidade feito no próprio
 * SELECT de origem, já que aqui o id_cidade da entidade é FK para moderniza.cidade, e não
 * o IBGE direto como no RM).
 *
 * <p><b>Telefones nos campos próprios</b> (regra LC): fone←fone1_ddd+fone1_numero
 * (limparTelefone), além do bloco em obs (fax não existe na origem MODERNIZA).
 *
 * <p>Monta dois mapas (o .txt usa critérios DIFERENTES em cada consumidor):
 * ctx["mapaFornecedorModernizaCodigo"]: id_entidade (origem) → fornecedor.id — usado pelo
 * {@link ModernizaProdutoStep} (produto.id_entidade_fornecedor = fornecedor.codigo, .txt
 * linhas 85-87). ctx["mapaFornecedorModernizaNome"]: nome final (upper) → fornecedor.id —
 * usado pelo {@link ModernizaPagarStep} (join por nome, .txt linhas 285-289).
 */
public class ModernizaFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        ModernizaCidadeResolver cidades = ModernizaCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapaCodigo = new HashMap<>();
        Map<String, Integer> mapaNome    = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT e.id_entidade, e.tipo_entidade, e.nome, pj.nome_fantasia AS fantasia, " +
                "CAST(e.fone1_ddd AS VARCHAR(10)) AS fone1_ddd, CAST(e.fone1_numero AS VARCHAR(20)) AS fone1_numero, " +
                "e.logradouro, e.numero_endereco, e.bairro, e.cep, e.email_principal, " +
                "pf.cpf AS pf_cpf, pf.rg AS pf_rg, " +
                "pj.cnpj AS pj_cnpj, pj.ie AS pj_ie, " +
                "c.id_ibge " +
                "FROM dbo.entidade e " +
                "LEFT JOIN dbo.pessoa_fisica pf ON pf.id_entidade = e.id_entidade " +
                "LEFT JOIN dbo.pessoa_juridica pj ON pj.id_entidade = e.id_entidade " +
                "LEFT JOIN dbo.cidade c ON c.id_cidade = e.id_cidade " +
                "WHERE e.flag_fornecedor = 1 AND LEN(LTRIM(RTRIM(ISNULL(e.nome,'')))) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, endereco, numero, bairro, cep, cnpj_cpf, ie, email_site, " +
                "fone, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int idEntidade = rs.getInt("id_entidade");
                int tipoEntidade = rs.getInt("tipo_entidade");
                String nomeR = s(rs.getString("nome"));
                if (nomeR.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fantasia = rs.getString("fantasia");
                String ddd = s(rs.getString("fone1_ddd"));
                String numeroFone = s(rs.getString("fone1_numero"));
                String logradouro = s(rs.getString("logradouro"));
                String numeroEnd = s(rs.getString("numero_endereco"));
                String bairro = s(rs.getString("bairro"));
                String cep = s(rs.getString("cep"));
                String email = s(rs.getString("email_principal"));
                String pfCpf = rs.getString("pf_cpf");
                String pfRg  = rs.getString("pf_rg");
                String pjCnpj = rs.getString("pj_cnpj");
                String pjIe   = rs.getString("pj_ie");
                Integer ibge  = getIntObj(rs, "id_ibge");

                // CORRECAO do SCRIPT (linha 75): fantasia nula/vazia -> nome.
                String fantasiaEfetiva = (fantasia == null || fantasia.trim().isEmpty()) ? nomeR : fantasia.trim();
                String nome  = (tipoEntidade == 2) ? nomeR : fantasiaEfetiva;
                String razao = (tipoEntidade == 2) ? nomeR : "";
                String tipo  = (tipoEntidade == 1) ? "F" : "J";

                String cpfCnpj = pjCnpj != null ? pjCnpj : (pfCpf != null ? pfCpf : "");
                String ie      = pjIe != null ? pjIe : "";

                String fonesConcat = ddd + numeroFone;
                String obs = "TELEFONE :(" + ddd + ")" + numeroFone + "\nMIGRACAO MODERNIZA";
                int[] ce = cidades.resolve(ibge);

                String nomeUpper = nome.toUpperCase().trim();

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(razao, 80));
                    pst.setString(3, fit(logradouro, 80));
                    pst.setString(4, fit(numeroEnd, 10));
                    pst.setString(5, fit(bairro, 45));
                    pst.setString(6, fit(cep, 20));
                    pst.setString(7, fit(cpfCnpj, 19));
                    pst.setString(8, fit(ie, 20));
                    pst.setString(9, fit(email, 80));
                    pst.setString(10, limparTelefone(fonesConcat, 14));
                    pst.setString(11, obs);
                    pst.setInt(12, ce[0]);
                    pst.setInt(13, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        int id = gk.getInt(1);
                        mapaCodigo.put(idEntidade, id);
                        mapaNome.put(nomeUpper, id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ModernizaFornecedorStep] id_entidade=" + idEntidade + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor id_entidade=" + idEntidade + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.entidade (fornecedor): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorModernizaCodigo", mapaCodigo);
        ctx.put("mapaFornecedorModernizaNome", mapaNome);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback ModernizaFornecedorStep");
    }
}
