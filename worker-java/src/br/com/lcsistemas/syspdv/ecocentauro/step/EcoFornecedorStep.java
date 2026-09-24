package br.com.lcsistemas.syspdv.ecocentauro.step;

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
 * ECO CENTAURO ({@code TPAGFORNECEDOR}) → {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: {@code razao_social ← fantasia}, {@code nome ← nome}, {@code ie ← rgie}; cidade
 * pelo IBGE de {@code TGERCIDADE}. O {@code codigo} que o script cria no destino (e apaga no
 * fim) vira o mapa {@code ctx["mapaFornecedorEco"]}, usado pelo PagarStep.
 *
 * <p><b>Telefone nos campos próprios</b> ({@code fone}/{@code fax}), além da obs.
 */
public class EcoFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaFornecedorEco";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        Map<String, Integer> ibgePorCidade = EcoCidades.carregar(fb);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, FANTASIA, CPFCNPJ, RGIE, ENDERECO, NUMEROENDERECO, BAIRRO, "
                + "CEP, CIDADE, FONE, FAX, EMAIL, CONTATO FROM TPAGFORNECEDOR");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, endereco, "
                + "numero, bairro, cep, fone, fax, obs, email_site, id_cidade, id_estado, "
                + "id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = EcoUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }        // SCRIPT: where nome <> ''

                String codigo  = EcoUtil.txt(rs.getString("CODIGO"));
                String fone    = rs.getString("FONE");
                String fax     = rs.getString("FAX");
                String contato = EcoUtil.txt(rs.getString("CONTATO"));

                Integer ibge = ibgePorCidade.get(EcoUtil.txt(rs.getString("CIDADE")));
                int[] cid = ibge == null ? null : mapaCidade.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                StringBuilder obs = new StringBuilder();
                obs.append("FONE: ").append(EcoUtil.txt(fone))
                   .append("\nFAX: ").append(EcoUtil.txt(fax));
                if (!contato.isEmpty()) obs.append("\nCONTATO: ").append(contato);

                try {
                    pst.setString(1,  fit(EcoUtil.txt(rs.getString("FANTASIA")), 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(extrairNumeros(rs.getString("CPFCNPJ")), 19));
                    pst.setString(4,  fit(EcoUtil.txt(rs.getString("RGIE")), 20));
                    pst.setString(5,  fit(EcoUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(6,  fit(EcoUtil.txt(rs.getString("NUMEROENDERECO")), 10));
                    pst.setString(7,  fit(EcoUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("CEP")), 20));
                    pst.setString(9,  limparTelefone(fone, 14));
                    pst.setString(10, limparTelefone(fax, 14));
                    pst.setString(11, obs.toString());
                    pst.setString(12, fit(EcoUtil.txt(rs.getString("EMAIL")), 80));
                    pst.setInt(13, idCidade);
                    pst.setInt(14, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EcoFornecedorStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod=" + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TPAGFORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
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
