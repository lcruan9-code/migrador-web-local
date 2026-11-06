package br.com.lcsistemas.syspdv.shoficina.step;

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
 * SHOFICINA ({@code FORNECEDORES}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>213 fornecedores. {@code RAZAO} preenchida em todos; {@code FANTASIA} em 74. Telefone
 * em 69, fax em 13, cidade em 61.
 *
 * <p><b>Telefone em campo próprio.</b> O script do setor empilha telefone e fax numa
 * {@code concat} dentro da {@code obs}. O contrato §5 manda o contrário: {@code TELEFONE}
 * vai para {@code fone} e {@code FAX} para {@code fax}; a {@code obs} fica com o que não tem
 * campo (observação da origem e contato).
 *
 * <p><b>O id não é inserido à mão.</b> O script grava o {@code id} do LC com o código da
 * origem e precisa de um remendo para os códigos <b>1 e 2</b>, que colidem com as duas
 * linhas de fábrica do LC — e eles existem mesmo nesta base ({@code SHARMAQ Comércio} e
 * {@code Transfinal Transportadora}). Aqui o id é do banco e a ligação vive num mapa
 * {@code CODIGO → id}, que é o que o {@link ShoficinaPagarStep} usa.
 *
 * <p><b>Cuidado com o código, que é ambíguo.</b> 4.563 dos códigos usados em {@code CONTAS}
 * existem <b>nas duas</b> tabelas, {@code CLIENTES} e {@code FORNECEDORES}. Quem diz em qual
 * procurar é o {@code TIPO} do título, não o código.
 */
public class ShoficinaFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação (contrato §2). */
    private static final int FORNECEDOR_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaFornecedorShoficina";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
            + (FORNECEDOR_FIXOS + 1), "reset AI fornecedor");

        ShoficinaCidades cidades = new ShoficinaCidades(my,
            ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId(),
            getNome());

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, razao, fantasia, cnpj_cpf, ie_rg, endereco, bairro, "
                + "cidade, uf, cep, telefone, fax, email, obs, contato, ins_mun "
                + "FROM " + ShUtil.ORIGEM + ".fornecedores ORDER BY codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, tipo, cnpj_cpf, ie, "
                + "endereco, bairro, cep, fone, fax, email_site, obs, ativo, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("codigo");
                String razao = ShUtil.txt(rs.getString("razao"));
                if (razao.isEmpty()) { ign++; continue; }

                String fantasia = ShUtil.txt(rs.getString("fantasia"));
                String nome = fantasia.isEmpty() ? razao : fantasia;
                String doc = extrairNumeros(rs.getString("cnpj_cpf"));
                // 14 dígitos = CNPJ. É o teste que o script usa, e é o que decide se o
                // cadastro tem razão social e se o IE_RG é inscrição estadual ou RG.
                boolean juridica = doc.length() >= 14;
                String ieRg = ShUtil.txt(rs.getString("ie_rg"));

                int[] ce = cidades.resolver(rs.getString("cidade"), rs.getString("uf"));

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  juridica ? fit(razao, 80) : "");
                    pst.setString(3,  juridica ? "J" : "F");
                    pst.setString(4,  fit(doc, 19));
                    pst.setString(5,  fit(juridica ? ieRg : "", 20));
                    pst.setString(6,  fit(ShUtil.txt(rs.getString("endereco")), 80));
                    pst.setString(7,  fit(ShUtil.txt(rs.getString("bairro")), 45));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("cep")), 20));
                    pst.setString(9,  limparTelefone(rs.getString("telefone"), 14));
                    pst.setString(10, limparTelefone(rs.getString("fax"), 14));
                    pst.setString(11, fit(ShUtil.txt(rs.getString("email")), 80));
                    pst.setString(12, observacao(rs));
                    pst.setString(13, "1");
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ShoficinaFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedores: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ShoficinaFornecedorStep] " + ins + " fornecedores; " + cidades.resumo());
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Só o que não tem campo próprio — telefone e fax já foram para os deles. */
    private static String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String obs = ShUtil.txt(rs, "obs");
        String contato = ShUtil.txt(rs, "contato");
        if (!obs.isEmpty()) sb.append(obs);
        if (!contato.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("CONTATO: ").append(contato);
        }
        return sb.length() == 0 ? "MIGRACAO SHOFICINA" : sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
