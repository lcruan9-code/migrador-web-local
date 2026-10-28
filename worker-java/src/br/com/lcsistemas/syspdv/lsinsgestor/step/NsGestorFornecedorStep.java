package br.com.lcsistemas.syspdv.lsinsgestor.step;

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
 * LSI NS GESTOR ({@code FORNECEDOR}) → {@code lc_sistemas.fornecedor}.
 *
 * <p>O "FORNECEDOR PADRAO" de id 1 é registro do sistema e fica de fora (contrato, seção 5).
 *
 * <p>O mapa que este step publica é {@code FORNECEDOR.ID → fornecedor.id}, e é por ele que
 * o {@link NsGestorPagarStep} acha o fornecedor do título: {@code CONTAS_PARCELAS.ID_PESSOA}
 * é o próprio {@code FORNECEDOR.ID} quando {@code TIPO = 'P'} (ver {@link NsGestorPessoas}).
 *
 * <p>Os telefones vão nos campos próprios ({@code fone}, {@code fax}), não na observação —
 * o script do setor joga todos na obs e deixa as colunas vazias, o que o contrato proíbe.
 */
public class NsGestorFornecedorStep extends StepBase {

    /** Linhas fixas do LC na tabela fornecedor (contrato, seção 2). */
    private static final int FIXAS = 2;

    /** Chave do mapa {@code FORNECEDOR.ID → fornecedor.id}. */
    static final String MAPA = "mapaFornecedorNsGestor";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0, deSistema = 0, semNome = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(NsGestorPessoas.sqlFornecedor());

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor("
              + "nome, razao_social, cnpj_cpf, ie, tipo, "
              + "endereco, numero, bairro, cep, fone, fax, email_site, obs, "
              + "id_cidade, id_estado, ativo, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'1'," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer id = toIntOrNull(rs.getString("ID"));
                if (id == null) { ign++; continue; }

                String razao    = NsGestorUtil.txt(rs, "RAZAO_SOCIAL");
                String fantasia = NsGestorUtil.txt(rs, "FANTASIA");
                if (NsGestorUtil.ehRegistroDeSistema(razao, fantasia)) {
                    deSistema++; ign++; continue;
                }
                String nome = fantasia.isEmpty() ? razao : fantasia;
                if (nome.isEmpty()) { semNome++; ign++; continue; }

                boolean juridica = NsGestorUtil.txt(rs, "TIPO_PESSOA")
                                               .toUpperCase().startsWith("J");
                int[] local = resolver(cidades,
                    NsGestorUtil.ibge(NsGestorUtil.txt(rs, "CODIGO_IBGE")),
                    cidadeDefault, estadoDefault);

                // fone principal: FONE1 quando há, senão o celular; FONE2 acompanha o fax.
                String fone1    = NsGestorUtil.txt(rs, "FONE1");
                String celular  = NsGestorUtil.txt(rs, "CELULAR");
                String fax      = NsGestorUtil.txt(rs, "FAX");
                String fone2    = NsGestorUtil.txt(rs, "FONE2");

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razao.isEmpty() ? nome : razao, 80));
                    pst.setString(i++, fit(NsGestorUtil.documento(
                        NsGestorUtil.txt(rs, "CNPJ_CPF")), 19));
                    pst.setString(i++, fit(juridica
                        ? NsGestorUtil.txt(rs, "INSCRICAO_ESTADUAL") : "", 20));
                    pst.setString(i++, juridica ? "J" : "F");
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "LOGRADOURO").toUpperCase(), 80));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "BAIRRO").toUpperCase(), 45));
                    pst.setString(i++, fit(NsGestorUtil.soDigitos(
                        NsGestorUtil.txt(rs, "CEP")), 20));
                    pst.setString(i++, NsGestorUtil.telefone(
                        limparTelefone(!fone1.isEmpty() ? fone1 : celular, 14)));
                    pst.setString(i++, NsGestorUtil.telefone(
                        limparTelefone(!fax.isEmpty() ? fax : fone2, 14)));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "EMAIL"), 80));
                    pst.setString(i++, NsGestorPessoas.observacao(
                        NsGestorUtil.txt(rs, "CONTATO"), NsGestorUtil.txt(rs, "COMPLEMENTO")));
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
        LOG.info("[" + getNome() + "] fornecedores=" + ins
               + " | registro de sistema fora=" + deSistema + " sem nome=" + semNome);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    static int[] resolver(Map<Integer, int[]> cidades, Integer ibge, int cidadeDef, int estadoDef) {
        int[] par = ibge == null ? null : cidades.get(ibge);
        return par != null ? par : new int[]{cidadeDef, estadoDef};
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXAS,
                   "rollback NsGestorFornecedorStep");
    }
}
