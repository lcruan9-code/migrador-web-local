package br.com.lcsistemas.syspdv.syson.step;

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
 * SYSON ({@code cadfornecedor}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: {@code where length(rezao_social)>=1} (o nome da coluna vem escrito assim na
 * origem). O produto aponta para o fornecedor de <b>duas formas</b> — por
 * {@code cadproduto.idFornecedor} e pelo nome em {@code cadproduto.fornecedor} — então o step
 * deixa os dois mapas; o script usava só o nome.
 *
 * <p><b>Telefone nos campos próprios</b> ({@code fone} e {@code fax}), não só na observação
 * como no script: quem recebe a base precisa ligar para o fornecedor a partir da tela dele.
 *
 * <p>Cidade pelo nome digitado ({@link SysonCidadeResolver}) — a origem não tem IBGE nem UF no
 * fornecedor, e na base de referência 11 dos 12 estão sem cidade: esses ficam com o padrão da
 * tela.
 */
public class SysonFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA    = "mapaFornecedorSyson";
    public static final String CHAVE_MAPA_ID = "mapaFornecedorIdSyson";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        SysonCidadeResolver cidades = SysonCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Map<Integer, Integer> porId  = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, rezao_social, fantasia, cpf_CNPJ, endereco, bairro, cidade, cep, "
                + "telefone, celular, email, observacao, vendedor, tel_vendedor FROM cadfornecedor");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, endereco, "
                + "bairro, cep, fone, fax, email_site, obs, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, '1', ?, ?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String razao = SysonUtil.txt(rs.getString("rezao_social"));
                if (razao.isEmpty()) { ign++; continue; }

                String fantasia = SysonUtil.txt(rs.getString("fantasia"));
                String nome = fantasia.isEmpty() ? razao : fantasia;
                String tel = rs.getString("telefone");
                String cel = rs.getString("celular");
                int[] cid = cidades.resolve(rs.getString("cidade"), null);

                String obs = "FONE: " + SysonUtil.txt(tel) + "\nCEL: " + SysonUtil.txt(cel)
                    + "\nVENDEDOR: " + SysonUtil.txt(rs.getString("vendedor"))
                    + " " + SysonUtil.txt(rs.getString("tel_vendedor"))
                    + "\nOBS: " + SysonUtil.txt(rs.getString("observacao"))
                    + "\nMIGRACAO SYSON PDV: " + SysonUtil.hoje();

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(extrairNumeros(rs.getString("cpf_CNPJ")), 19));
                    pst.setString(4, fit(SysonUtil.txt(rs.getString("endereco")), 80));
                    pst.setString(5, fit(SysonUtil.txt(rs.getString("bairro")), 45));
                    pst.setString(6, fit(extrairNumeros(rs.getString("cep")), 20));
                    pst.setString(7, limparTelefone(tel, 14));
                    pst.setString(8, limparTelefone(cel, 14));
                    pst.setString(9, fit(SysonUtil.txt(rs.getString("email")), 80));
                    pst.setString(10, obs);
                    pst.setInt(11, cid[0]);
                    pst.setInt(12, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        porId.put(Integer.valueOf(rs.getInt("id")), id);
                        String chaveNome = SysonUtil.upper(nome);
                        if (!chaveNome.isEmpty() && !porNome.containsKey(chaveNome))
                            porNome.put(chaveNome, id);
                        String chaveRazao = SysonUtil.upper(razao);
                        if (!porNome.containsKey(chaveRazao)) porNome.put(chaveRazao, id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SysonFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadfornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porNome);
        ctx.put(CHAVE_MAPA_ID, porId);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
