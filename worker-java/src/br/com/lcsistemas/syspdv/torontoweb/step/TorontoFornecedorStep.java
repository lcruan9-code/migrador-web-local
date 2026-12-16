package br.com.lcsistemas.syspdv.torontoweb.step;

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
 * TORONTO WEB (MySQL {@code fontederecursos}) → {@code lc_sistemas.fornecedor}.
 *
 * <p><b>A origem não tem tabela de fornecedor.</b> O cadastro de pessoa jurídica dela
 * chama-se {@code fontederecursos} ("fontes de recurso") e é ele que guarda nome, CNPJ,
 * endereço e telefone. MEDIDO em 16/12/2026: 44 linhas, 29 pessoa jurídica com CNPJ e
 * 15 pessoa física; nenhuma desativada ({@code Desativado} é NULL em 42 e 0 em 2).
 *
 * <p><b>Por que é esta a tabela e não a {@code consumidorvenda}</b> (que também tem
 * fornecedor dentro): dos 29 CNPJs da {@code fontederecursos}, <b>21 aparecem nas notas
 * de ENTRADA</b> da {@code consumidorvenda} — são as mesmas empresas (ISAPA com 83 notas,
 * BARTOFIL com 19, TAKACICLO com 10). A {@code fontederecursos} é o CADASTRO; a
 * {@code consumidorvenda} é movimento. Cadastro não se monta a partir de movimento.
 *
 * <p>A chave é {@code sr_recno}. <b>CUIDADO:</b> existe uma coluna {@code ID} que parece
 * a chave e é <b>NULL nas 44 linhas</b> — não serve para nada.
 */
public class TorontoFornecedorStep extends StepBase {

    /** Quantos fornecedores o LC traz de fábrica (PADRAO e AJUSTE DE ESTOQUE). */
    private static final int FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXOS);

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT f.sr_recno, f.RazaoSocial, f.NomeFantasia, f.Cnpj, f.cpf,"
              + " f.InscricaoEstadual, f.endereco, f.Numero, f.Bairro, f.CEP,"
              + " f.Fone, f.Celular, f.Fax, f.email, f.TipoPessoa"
              + " FROM fontederecursos f");

            // A fornecedor do LC NAO tem ie_indicador nem id_pais (so' a cliente tem),
            // e o documento e' cnpj_cpf, nao cnpj. Conferido no banco_novo.sql.
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, tipo, tipo_fornecedor,"
              + " cnpj_cpf, ie, endereco, numero, bairro, cep, fone, fax,"
              + " email_site, id_empresa, ativo)"
              + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ",'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int origem = rs.getInt("sr_recno");
                String razao   = TorontoUtil.s(rs.getString("RazaoSocial"));
                String fantasia = TorontoUtil.s(rs.getString("NomeFantasia"));
                String nome = fantasia.isEmpty() ? razao : fantasia;
                if (nome.isEmpty()) nome = razao;

                // Sem nenhum nome não há cadastro que preste.
                if (nome.isEmpty()) { ign++; continue; }

                String cnpj = extrairNumeros(TorontoUtil.s(rs.getString("Cnpj")));
                String cpf  = extrairNumeros(TorontoUtil.s(rs.getString("cpf")));
                String doc  = !cnpj.isEmpty() ? cnpj : cpf;
                String tipo = "2".equals(TorontoUtil.s(rs.getString("TipoPessoa"))) ? "J" : "F";
                String ie   = TorontoUtil.s(rs.getString("InscricaoEstadual"));

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razao.isEmpty() ? nome : razao, 80));
                    pst.setString(i++, tipo);
                    // A origem não classifica o fornecedor; a regra única do destino decide.
                    pst.setString(i++, tipoFornecedor(null));
                    pst.setString(i++, fit(doc, 19));
                    pst.setString(i++, fit(ie, 20));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("endereco")), 80));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("Numero")), 10));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("Bairro")), 45));
                    pst.setString(i++, fit(extrairNumeros(
                                           TorontoUtil.s(rs.getString("CEP"))), 20));
                    // Telefone vai no campo PRÓPRIO, nunca só na obs.
                    String fone = TorontoUtil.s(rs.getString("Fone"));
                    if (fone.isEmpty()) fone = TorontoUtil.s(rs.getString("Celular"));
                    pst.setString(i++, limparTelefone(fone, 14));
                    pst.setString(i++, limparTelefone(TorontoUtil.s(rs.getString("Fax")), 14));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("email")), 80));
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(origem),
                                            Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] sr_recno=" + origem + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor sr_recno=" + origem
                        + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fontederecursos: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorToronto", mapa);
        LOG.info("[" + getNome() + "] inseridos=" + ins + " sem nome=" + ign);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXOS,
            "rollback TorontoFornecedorStep");
    }
}
