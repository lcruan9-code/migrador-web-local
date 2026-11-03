package br.com.lcsistemas.syspdv.lestore.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;

/**
 * LE STORE (Postgres {@code public.fornecedor}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Deixa {@code mapaFornecedorLestore} ({@code id_fornecedor} &rarr; {@code fornecedor.id}) para
 * o produto e para o contas a pagar.
 *
 * <p><b>Telefone por prioridade, não por posição.</b> A origem tem quatro colunas —
 * {@code telefone1}, {@code telefone2}, {@code celular1}, {@code celular2} — e o destino tem
 * duas ({@code fone} e {@code fax}). Mandar {@code telefone1} direto para {@code fone}, como o
 * script do setor faz, entrega fornecedor sem telefone quando o cadastro só tem celular: é
 * exatamente o caso do único fornecedor da base de referência (telefone1 e telefone2 vazios,
 * celular1 preenchido). Por isso {@code fone} recebe o primeiro preenchido entre telefone1 e
 * celular1, e {@code fax} o primeiro entre telefone2 e celular2. Os quatro continuam escritos na
 * obs, com rótulo, para ninguém perder a origem do número.
 *
 * <p>O script do setor também cria uma coluna {@code codigo} no fornecedor do LC
 * ({@code alter table ... add column codigo}) para fazer o join à mão. Isso é rascunho de quem
 * roda SQL no banco: a tabela de destino <b>não tem</b> essa coluna, e aqui o religamento é
 * pelo mapa em memória.
 */
public class LestoreFornecedorStep extends StepBase {

    static final String CHAVE_MAPA = "mapaFornecedorLestore";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        LestoreCidadeResolver cidades = LestoreCidadeResolver.carregar(
            pg, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        String hoje = new SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_fornecedor, razao_social, nome_fantasia, tipo_pessoa, cnpj, cpf, "
                + "inscricao_estadual, endereco_logradouro, endereco_numero, endereco_complemento, "
                + "endereco_bairro, endereco_cep, id_cidade, telefone1, telefone2, celular1, "
                + "celular2, email, site, nome_contato1, nome_contato2, observacoes "
                + "FROM fornecedor WHERE length(trim(razao_social)) >= 1 ORDER BY id_fornecedor");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, endereco, numero, bairro, "
                + "cep, cnpj_cpf, ie, tipo, email_site, fone, fax, obs, id_cidade, id_estado, "
                + "id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ",'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer idOrigem = toIntOrNull(rs.getString("id_fornecedor"));
                String razao = LeUtil.s(rs.getString("razao_social"));
                if (razao.isEmpty()) { ign++; continue; }

                String fantasia = LeUtil.s(rs.getString("nome_fantasia"));
                String tipo     = LeUtil.s(rs.getString("tipo_pessoa")).toUpperCase();
                boolean pj      = tipo.startsWith("J");
                String cnpj     = LeUtil.s(rs.getString("cnpj"));
                String cpf      = LeUtil.s(rs.getString("cpf"));
                String ie       = LeUtil.s(rs.getString("inscricao_estadual"));
                String logr     = LeUtil.s(rs.getString("endereco_logradouro"));
                String compl    = LeUtil.s(rs.getString("endereco_complemento"));
                String numero   = LeUtil.s(rs.getString("endereco_numero"));
                String bairro   = LeUtil.s(rs.getString("endereco_bairro"));
                String cep      = LeUtil.s(rs.getString("endereco_cep"));
                Integer cidade  = toIntOrNull(rs.getString("id_cidade"));
                String tel1     = LeUtil.s(rs.getString("telefone1"));
                String tel2     = LeUtil.s(rs.getString("telefone2"));
                String cel1     = LeUtil.s(rs.getString("celular1"));
                String cel2     = LeUtil.s(rs.getString("celular2"));
                String email    = LeUtil.s(rs.getString("email"));
                String site     = LeUtil.s(rs.getString("site"));
                String contato1 = LeUtil.s(rs.getString("nome_contato1"));
                String contato2 = LeUtil.s(rs.getString("nome_contato2"));
                String obsRaw   = LeUtil.s(rs.getString("observacoes"));

                int[] ce = cidades.resolve(cidade);

                String nome     = fantasia.isEmpty() ? razao : fantasia;
                String endereco = compl.isEmpty() ? logr : (logr + " - " + compl);
                String obs = "FONE-1: " + tel1 + "\nFONE-2: " + tel2
                           + "\nCEL-1: " + cel1 + "\nCEL-2: " + cel2
                           + "\nCONTATO: " + contato1 + (contato2.isEmpty() ? "" : " / " + contato2)
                           + (obsRaw.isEmpty() ? "" : "\nOBS: " + obsRaw)
                           + "\nMIGRACAO LE STORE: " + hoje;

                try {
                    pst.setString(1,  fit(pj ? razao : "", 80).toUpperCase());
                    pst.setString(2,  fit(nome, 80).toUpperCase());
                    pst.setString(3,  fit(endereco, 80).toUpperCase());
                    pst.setString(4,  fit(numero, 10));
                    pst.setString(5,  fit(bairro, 45).toUpperCase());
                    pst.setString(6,  fit(extrairNumeros(cep), 20));
                    pst.setString(7,  fit(pj ? cnpj : cpf, 19));
                    pst.setString(8,  fit(ie, 20));
                    pst.setString(9,  pj ? "J" : "F");
                    pst.setString(10, fit(LeUtil.primeiroPreenchido(site, email), 80));
                    pst.setString(11, limparTelefone(LeUtil.primeiroPreenchido(tel1, cel1), 14));
                    pst.setString(12, limparTelefone(LeUtil.primeiroPreenchido(tel2, cel2), 14));
                    pst.setString(13, obs);
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && idOrigem != null) {
                        mapa.put(idOrigem, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LestoreFornecedorStep] id=" + idOrigem + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor id=" + idOrigem + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[LestoreFornecedorStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
            "rollback LestoreFornecedorStep");
    }
}
