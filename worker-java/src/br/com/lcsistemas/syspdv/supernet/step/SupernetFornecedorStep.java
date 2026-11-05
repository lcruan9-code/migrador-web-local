package br.com.lcsistemas.syspdv.supernet.step;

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
 * SUPERNET ({@code supernet_fornec}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Deixa {@code mapaFornecedorSupernet} ({@code codigo} &rarr; {@code fornecedor.id}) para o
 * produto, que liga por {@code supernet_produtos.fornec1}.
 *
 * <h3>Coisas desta origem</h3>
 *
 * <p><b>O nome de tela é a fantasia.</b> {@code fornec} tem {@code nome} (razão social) e
 * {@code fantasia}. O LC tem os dois campos: {@code nome} é o que aparece nas telas e
 * {@code razao_social} o que vai na nota. A fantasia, quando existe, vira o {@code nome}; é a
 * regra do script do setor ({@code if(fantasia='',nome,...)}).
 *
 * <p><b>{@code rg_ie} é um campo só para RG e inscrição estadual</b>, como no cliente: vira
 * {@code ie} na pessoa jurídica. O LC não tem RG de fornecedor, então na física ele fica na obs.
 *
 * <p><b>Telefone em campo próprio</b> (contrato §5): {@code fone} em {@code fone}, {@code fax} em
 * {@code fax}. O celular não tem campo no fornecedor do LC — vai para a obs, com rótulo, junto
 * com as duas observações da origem ({@code obs1}/{@code obs2}, que nesta base guardam coisas
 * como "Status:ATIVA Complemento:GALPAOKM 1").
 *
 * <p><b>Base de referência: 2 fornecedores</b> (J. R. COMERCIO E EXPORTACAO DE CAFE e ITABERABA
 * DISTRIBUIDORA DE BEBIDAS), os dois pessoa jurídica, de BA. E {@code supernet_produtos.fornec1}
 * está vazio em todos os 6.314 produtos — ou seja, os dois fornecedores entram no cadastro mas
 * nenhum produto aponta para eles. Não é defeito da migração: é a base.
 */
public class SupernetFornecedorStep extends StepBase {

    static final String CHAVE_MAPA = "mapaFornecedorSupernet";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        SupernetCidadeResolver cidades = SupernetCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        String hoje = new SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, fantasia, cpf_cnpj, rg_ie, fisica, endereco, num_ender, "
                + "bairro, cep, cidade, estado, fone, fax, celular, email, paginaweb, contato, "
                + "obs1, obs2 "
                + "FROM supernet_fornec WHERE " + SnUtil.VIVO
                + " AND length(trim(COALESCE(nome, ''))) >= 1 ORDER BY codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, tipo, cnpj_cpf, ie, "
                + "endereco, numero, bairro, cep, fone, fax, email_site, obs, "
                + "id_cidade, id_estado, id_planocontas, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,NULL," + ID_EMPRESA + ",'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo  = SnUtil.chave(rs.getString("codigo"));
                String razao   = SnUtil.s(rs.getString("nome"));
                String fantasia= SnUtil.s(rs.getString("fantasia"));
                if (razao.isEmpty()) { ign++; continue; }

                String nome    = fantasia.isEmpty() ? razao : fantasia;
                String tipo    = tipoPessoa(rs.getString("fisica"), rs.getString("cpf_cnpj"));
                String rgIe    = SnUtil.s(rs.getString("rg_ie"));
                String fone    = SnUtil.s(rs.getString("fone"));
                String fax     = SnUtil.s(rs.getString("fax"));
                String celular = SnUtil.s(rs.getString("celular"));

                int[] cid = cidades.resolve(rs.getString("cidade"), rs.getString("estado"));

                StringBuilder obs = new StringBuilder();
                acrescentar(obs, "FONE", fone);
                acrescentar(obs, "FAX", fax);
                acrescentar(obs, "CEL", celular);
                acrescentar(obs, "CONTATO", rs.getString("contato"));
                acrescentar(obs, "SITE", rs.getString("paginaweb"));
                if (!"J".equals(tipo)) acrescentar(obs, "RG", rgIe);
                acrescentar(obs, "", rs.getString("obs1"));
                acrescentar(obs, "", rs.getString("obs2"));
                acrescentar(obs, "MIGRACAO SUPERNET", hoje);

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(razao, 80));
                    pst.setString(3,  tipo);
                    pst.setString(4,  fit(SnUtil.digitos(rs.getString("cpf_cnpj")), 19));
                    pst.setString(5,  "J".equals(tipo) ? fit(rgIe, 20) : "");
                    pst.setString(6,  fit(rs.getString("endereco"), 80));
                    pst.setString(7,  fit(rs.getString("num_ender"), 10));
                    pst.setString(8,  fit(rs.getString("bairro"), 45));
                    pst.setString(9,  fit(SnUtil.digitos(rs.getString("cep")), 20));
                    pst.setString(10, limparTelefone(fone, 14));
                    pst.setString(11, limparTelefone(fax, 14));
                    pst.setString(12, fit(SnUtil.primeiroPreenchido(
                        rs.getString("email"), rs.getString("paginaweb")), 80));
                    pst.setString(13, obs.toString());
                    pst.setInt(14, cid[0]);
                    pst.setInt(15, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    try {
                        if (gk != null && gk.next() && !codigo.isEmpty()) {
                            mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                        }
                    } finally { close(gk); }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SupernetFornecedorStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_fornec: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[SupernetFornecedorStep] inseridos=" + ins + " ignorados=" + ign
            + " erros=" + err + "; " + cidades.resumo());
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * 'J' ou 'F'.
     *
     * <p>{@code fisica} da origem é lixo com frequência — no cliente desta mesma base há 'G',
     * 'P', 'A', 'E', 'C' e até '3' —, então o CNPJ de 14 dígitos vale como desempate: quem tem
     * CNPJ é jurídica, o resto é física.
     */
    static String tipoPessoa(String fisica, String cpfCnpj) {
        String f = SnUtil.s(fisica).toUpperCase();
        if ("J".equals(f)) return "J";
        if ("F".equals(f)) return "F";
        return SnUtil.digitos(cpfCnpj).length() == 14 ? "J" : "F";
    }

    private static void acrescentar(StringBuilder sb, String rotulo, String valor) {
        String v = SnUtil.s(valor);
        if (v.isEmpty()) return;
        if (sb.length() > 0) sb.append(" | ");
        if (!rotulo.isEmpty()) sb.append(rotulo).append(": ");
        sb.append(v);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
            "rollback SupernetFornecedorStep");
    }
}
