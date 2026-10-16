package br.com.lcsistemas.syspdv.alterdata.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ALTERDATA SHOP ({@code pessoas} com {@code sttipopessoa = 'F'}) &rarr;
 * {@code lc_sistemas.fornecedor}.
 *
 * <p><b>Cliente e fornecedor moram na mesma tabela</b>, separados pelo {@code sttipopessoa}:
 * {@code 'C'} é cliente, {@code 'F'} é fornecedor e {@code 'U'} é usuário do sistema (que não
 * é cadastro nenhum do LC). Na base de referência são 75 clientes, 4 fornecedores e 2 usuários.
 *
 * <p>O {@code stpessoa} é que diz física ou jurídica — vem por extenso
 * ({@code "Física"}/{@code "Jurídica"}), não como letra.
 *
 * <p><b>O fornecedor do LC só tem uma coluna de telefone</b> ({@code fone}) e não tem
 * complemento: o primeiro telefone preenchido vai para a coluna, os demais para a observação,
 * e o complemento entra colado no endereço.
 *
 * <p>Deixa {@code ctx[mapaFornecedorAd]} ({@code idpessoa} &rarr; {@code fornecedor.id}) para o
 * produto e o contas a pagar ligarem.
 */
public class AdFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDOR_FIXOS + 1),
                   "reset AI fornecedor");

        AdCidades cidades = AdCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, endereco, numero, bairro, "
                + "cep, fone, email_site, obs, cnpj_cpf, ie, tipo, ativo, id_cidade, id_estado, "
                + "id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT idpessoa, nmpessoa, nmfantasia, nmendereco, nrlogradouro, dscomplemento, "
              + "nmbairro, nmcep, nmcidade, iduf, email, nrtelefone, nrtelcomercial, nrtelfax, "
              + "nrtelcontato, nrcgc_cic, nrincrest_rg, stpessoa, stativo, nmobservacao "
              + "FROM " + AdUtil.SCHEMA + ".pessoas WHERE sttipopessoa = 'F' ORDER BY nmpessoa");

            while (rs.next()) {
                String razao = AdUtil.upper(rs, "nmpessoa");
                if (razao.isEmpty()) { ign++; continue; }
                String fantasia = AdUtil.upper(rs, "nmfantasia");
                if (fantasia.isEmpty()) fantasia = razao;

                String idpessoa = AdUtil.txt(rs, "idpessoa");
                String ie = AdUtil.txt(rs, "nrincrest_rg");
                int[] cid = cidades.resolver(AdUtil.txt(rs, "nmcidade"), AdUtil.txt(rs, "iduf"));

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(fantasia, 80));
                    pst.setString(3, fit(endereco(rs), 80));
                    pst.setString(4, fit(AdUtil.txt(rs, "nrlogradouro"), 10));
                    pst.setString(5, fit(AdUtil.upper(rs, "nmbairro"), 45));
                    pst.setString(6, fit(AdUtil.txt(rs, "nmcep"), 20));
                    pst.setString(7, limparTelefone(telefonePrincipal(rs), 14));
                    pst.setString(8, fit(AdUtil.txt(rs, "email"), 80));
                    pst.setString(9, obs(rs));
                    pst.setString(10, fit(AdUtil.txt(rs, "nrcgc_cic"), 19));
                    pst.setString(11, fit(ie, 20));
                    pst.setString(12, juridica(rs) ? "J" : "F");
                    pst.setString(13, AdUtil.ativo(AdUtil.txt(rs, "stativo")) ? "S" : "N");
                    pst.setInt(14, cid[0]);
                    pst.setInt(15, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !idpessoa.isEmpty()) {
                        mapa.put(idpessoa, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AdFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + razao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(AdUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O tipo de pessoa vem por extenso no ALTERDATA. */
    static boolean juridica(ResultSet rs) {
        String s = AdCidades.normalizar(AdUtil.txt(rs, "stpessoa"));
        return s.startsWith("JURIDICA");
    }

    /** O LC nao tem complemento no fornecedor: ele vai colado no endereco. */
    private static String endereco(ResultSet rs) {
        String rua = AdUtil.upper(rs, "nmendereco");
        String comp = AdUtil.upper(rs, "dscomplemento");
        if (comp.isEmpty()) return rua;
        return rua.isEmpty() ? comp : rua + " - " + comp;
    }

    /** O primeiro telefone preenchido — é o único que cabe na coluna do LC. */
    private static String telefonePrincipal(ResultSet rs) {
        String[] candidatos = { "nrtelefone", "nrtelcomercial", "nrtelcontato", "nrtelfax" };
        for (int i = 0; i < candidatos.length; i++) {
            String tel = AdUtil.txt(rs, candidatos[i]);
            if (!tel.isEmpty()) return tel;
        }
        return "";
    }

    /** Os telefones que sobraram e a observação da origem. */
    private static String obs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        anexar(sb, "TEL COMERCIAL", AdUtil.txt(rs, "nrtelcomercial"));
        anexar(sb, "FAX", AdUtil.txt(rs, "nrtelfax"));
        anexar(sb, "CONTATO", AdUtil.txt(rs, "nrtelcontato"));
        String livre = AdUtil.txt(rs, "nmobservacao");
        if (!livre.isEmpty()) sb.append(livre).append("\n");
        return sb.append("MIGRADO DO SISTEMA ALTERDATA").toString();
    }

    private static void anexar(StringBuilder sb, String rotulo, String valor) {
        if (valor != null && !valor.isEmpty()) sb.append(rotulo).append(": ").append(valor).append("\n");
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
