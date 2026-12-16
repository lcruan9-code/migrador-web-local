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
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
            + (FIXOS + 1), "reset AI fornecedor");

        // id_estado e id_cidade sao NOT NULL na fornecedor do LC (conferido no
        // banco_novo.sql). O validar_colunas nao pega isso: ele so' confere que a coluna
        // USADA existe, nao que a obrigatoria foi preenchida — por isso o step passou no
        // portao e so' quebrou na base real, com os 44 fornecedores em erro.
        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        int[] padrao = TorontoUtil.cidadePadrao(ctx);

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0, semIbge = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT f.sr_recno, f.RazaoSocial, f.NomeFantasia, f.Cnpj, f.cpf,"
              + " f.InscricaoEstadual, f.endereco, f.Numero, f.Bairro, f.CEP,"
              + " f.DDDFone, f.Fone, f.DDDCEL, f.Celular, f.DDDFAX, f.Fax,"
              + " f.email, f.TipoPessoa, f.codigoIBGE, f.observacao, f.Desativado,"
              + " f.Cidade, f.UF"
              + " FROM fontederecursos f WHERE " + TorontoUtil.naoApagado("f"));

            // A fornecedor do LC NAO tem ie_indicador nem id_pais (so' a cliente tem),
            // e o documento e' cnpj_cpf, nao cnpj. Conferido no banco_novo.sql.
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, tipo, tipo_fornecedor,"
              + " cnpj_cpf, ie, endereco, numero, bairro, cep, fone, fax,"
              + " email_site, obs, id_cidade, id_estado, id_empresa, ativo)"
              + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ",?)",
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

                // MEDIDO: 35 dos 44 tem codigoIBGE e UF, e sao de 6 estados (MG 24, SP 3,
                // SC 3, ES 2, PR 2, AM 1). Carimbar a cidade do operador em todos poria
                // fornecedor de Manaus em Ipatinga.
                int[] cidEst = TorontoUtil.cidadeDoIbge(
                    cidades, rs.getString("codigoIBGE"), padrao);
                if (cidEst == padrao) semIbge++;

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
                    // Telefone vai no campo PRÓPRIO, nunca só na obs. O DDD mora em coluna
                    // separada nesta origem (DDDFone/DDDCEL/DDDFAX), entao junta antes.
                    String fone = telefone(rs, "DDDFone", "Fone");
                    if (fone.isEmpty()) fone = telefone(rs, "DDDCEL", "Celular");
                    pst.setString(i++, fone);
                    pst.setString(i++, telefone(rs, "DDDFAX", "Fax"));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("email")), 80));
                    // obs e' complementar: telefone e endereco ja foram nos campos
                    // proprios. Guarda a cidade escrita na origem, que ajuda a conferir
                    // quando o IBGE nao casou.
                    String obsOrigem = TorontoUtil.s(rs.getString("observacao"));
                    String cidadeOrigem = TorontoUtil.s(rs.getString("Cidade"));
                    if (!cidadeOrigem.isEmpty()) {
                        String marca = "CIDADE NA ORIGEM: " + cidadeOrigem + "/"
                                     + TorontoUtil.s(rs.getString("UF"));
                        obsOrigem = obsOrigem.isEmpty() ? marca : obsOrigem + " | " + marca;
                    }
                    pst.setString(i++, obsOrigem);
                    pst.setInt(i++, cidEst[0]);
                    pst.setInt(i++, cidEst[1]);
                    pst.setString(i++, TorontoUtil.flag(rs, "Desativado") ? "0" : "1");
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
        LOG.info("[" + getNome() + "] inseridos=" + ins + " sem nome=" + ign
               + " | sem IBGE que casasse (ficaram na cidade do operador)=" + semIbge);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** DDD e número moram em colunas separadas nesta origem; o destino quer juntos. */
    private String telefone(ResultSet rs, String colDdd, String colNumero) throws SQLException {
        String num = TorontoUtil.s(rs.getString(colNumero));
        if (num.isEmpty()) return "";
        String ddd = extrairNumeros(TorontoUtil.s(rs.getString(colDdd)));
        return limparTelefone(ddd + num, 14);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXOS,
            "rollback TorontoFornecedorStep");
    }
}
