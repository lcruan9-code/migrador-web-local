package br.com.lcsistemas.syspdv.hera.step;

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
 * HERA ({@code pessoas} com {@code fornecedor = 1}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>No HERA cliente e fornecedor moram na mesma tabela e se distinguem por dois
 * {@code bit(1)}: quem compra é {@code cliente}, quem vende é {@code fornecedor}. A mesma
 * pessoa pode ser os dois, e entra nos dois cadastros do LC.
 *
 * <p><b>Telefones vão nos campos próprios</b>, não só na observação: {@code fone} recebe o
 * telefone comercial (ou o residencial, quando aquele falta) e {@code fax} recebe o celular.
 * O script do setor jogava os cinco contatos numa {@code concat} dentro da {@code obs}; a obs
 * continua trazendo o que não tem campo no LC (o nome do contato e o segundo celular).
 *
 * <p>Cidade e estado saem do {@code codigoMunicipio} (IBGE), que vem preenchido nas 334
 * pessoas da base de referência; quem não casar fica com a cidade escolhida na tela.
 *
 * <p>Deixa {@code ctx["mapaFornecedorHera"]} (id da pessoa &rarr; fornecedor.id) para o
 * {@link HeraProdutoStep} e o {@link HeraPagarStep}.
 */
public class HeraFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaFornecedorHera";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
                   + (FORNECEDOR_FIXOS + 1), "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT id, nome, nomeFantasia, cnpj, cpf, inscricaoEstadual, logradouro, numero, "
                + "bairro, CEP, codigoMunicipio, emailPessoal, emailComercial, contato, "
                + "telefoneComercial, telefoneResidencial, celularComercial, celularPessoal, "
                + "excluido, inativo "
                + "FROM " + HeraUtil.SCHEMA + ".pessoas WHERE fornecedor = 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, endereco, "
                + "numero, bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idPessoa = rs.getInt("id");
                String nome = HeraUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                String fantasia = HeraUtil.primeiro(rs.getString("nomeFantasia"), nome);
                String doc = HeraUtil.primeiro(rs.getString("cnpj"), rs.getString("cpf"));
                String email = HeraUtil.primeiro(rs.getString("emailPessoal"),
                                                 rs.getString("emailComercial"));
                String foneFixo = HeraUtil.primeiro(rs.getString("telefoneComercial"),
                                                    rs.getString("telefoneResidencial"));
                String celular = HeraUtil.primeiro(rs.getString("celularComercial"),
                                                   rs.getString("celularPessoal"));

                int[] ce = mapaCidade.get(Integer.valueOf(
                    HeraUtil.inteiro(rs.getString("codigoMunicipio"))));
                int idCidade = ce != null ? ce[0] : cidadeDef;
                int idEstado = ce != null ? ce[1] : estadoDef;

                try {
                    pst.setString(1,  fit(fantasia, 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(extrairNumeros(doc), 19));
                    pst.setString(4,  fit(HeraUtil.txt(rs.getString("inscricaoEstadual")), 20));
                    pst.setString(5,  fit(HeraUtil.txt(rs.getString("logradouro")), 80));
                    pst.setString(6,  fit(HeraUtil.txt(rs.getString("numero")), 10));
                    pst.setString(7,  fit(HeraUtil.txt(rs.getString("bairro")), 45));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("CEP")), 20));
                    pst.setString(9,  limparTelefone(foneFixo, 14));
                    pst.setString(10, limparTelefone(celular, 14));
                    pst.setString(11, fit(email, 80));
                    pst.setString(12, observacao(rs));
                    pst.setString(13, HeraUtil.ativo(rs.getString("excluido"),
                                                     HeraUtil.flag(rs, "inativo")));
                    pst.setInt(14, idCidade);
                    pst.setInt(15, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(idPessoa), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HeraFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pessoas (fornecedor): "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que não tem campo próprio no LC: o nome do contato e o segundo celular. */
    private static String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String contato = HeraUtil.txt(rs, "contato");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato).append('\n');
        String celPes = HeraUtil.txt(rs, "celularPessoal");
        String celCom = HeraUtil.txt(rs, "celularComercial");
        if (!celPes.isEmpty() && !celCom.isEmpty())
            sb.append("CEL PESSOAL: ").append(celPes).append('\n');
        String tel = HeraUtil.txt(rs, "telefoneResidencial");
        String telCom = HeraUtil.txt(rs, "telefoneComercial");
        if (!tel.isEmpty() && !telCom.isEmpty())
            sb.append("TEL RESIDENCIAL: ").append(tel).append('\n');
        sb.append("MIGRACAO HERA");
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
