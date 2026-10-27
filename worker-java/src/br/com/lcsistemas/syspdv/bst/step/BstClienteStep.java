package br.com.lcsistemas.syspdv.bst.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * {@code bst.clientes} ⋈ {@code bst.clientes2} → {@code lc_sistemas.cliente}.
 *
 * <p>A {@code clientes2} guarda os dados de crediário (RG e órgão emissor, cônjuge, pai e
 * mãe), ligada por {@code codcli}. Ela pode faltar: na base de referência as duas tabelas
 * existem mas estão <b>vazias</b>, então este step roda sem inserir nada — o que não é
 * defeito, é o que a base tem.
 *
 * <p>O balcão da origem não entra: o LC já traz o seu consumidor de fábrica. O telefone vai
 * para a coluna de telefone, não para a observação.
 */
public class BstClienteStep extends StepBase {

    /** Quantos registros o LC já traz de fábrica e a migração não toca. */
    private static final int FIXOS = 2;

    /** Brasil, na tabela de países do LC. */
    private static final int PAIS_BRASIL = 34;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (FIXOS + 1),
                   "reset AI cliente");

        if (!BstUtil.temTabela(origem, "clientes")) {
            LOG.warning("[" + getNome() + "] a base nao tem a tabela clientes.");
            contarInseridos(ctx, 0);
            return;
        }
        boolean temComplemento = BstUtil.temTabela(origem, "clientes2");

        BstCidades cidades = BstCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, ign = 0, err = 0, balcao = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, "
              + "ie_indicador, rg, orgao, emissao, conjuje, pai_adi, mae_adi, limite_credito, "
              + "endereco, numero, bairro, cep, telefone, email_adi, obs, id_cidade, "
              + "id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + PAIS_BRASIL + ",0,"
              + ID_EMPRESA + ")");

            String sql = temComplemento
                ? "SELECT c.codcli, c.cliente, c.razaosocial, c.cpfcgc, c.fornecedor, c.rg, "
                + "c.limite, c.endereco, c.numero, c.bairro, c.cep, c.fone, c.email, c.codIbge, "
                + "c2.ci, c2.ci_orgao, c2.ci_emissao, c2.conjuge, c2.pai, c2.mae "
                + "FROM " + BstUtil.ORIGEM + ".clientes c "
                + "LEFT JOIN " + BstUtil.ORIGEM + ".clientes2 c2 ON c2.codcli = c.codcli"
                : "SELECT c.codcli, c.cliente, c.razaosocial, c.cpfcgc, c.fornecedor, c.rg, "
                + "c.limite, c.endereco, c.numero, c.bairro, c.cep, c.fone, c.email, c.codIbge, "
                + "NULL AS ci, NULL AS ci_orgao, NULL AS ci_emissao, NULL AS conjuge, "
                + "NULL AS pai, NULL AS mae FROM " + BstUtil.ORIGEM + ".clientes c";

            st = origem.createStatement();
            rs = st.executeQuery(sql);

            while (rs.next()) {
                String nome = BstUtil.upper(rs, "cliente");
                if (nome.isEmpty()) { ign++; continue; }
                if (BstUtil.ehBalcao(nome)) { balcao++; ign++; continue; }

                String razao = BstUtil.upper(rs, "razaosocial");
                if (razao.isEmpty()) razao = nome;
                int[] cid = cidades.resolver(BstUtil.txt(rs, "codIbge"));
                String codcli = BstUtil.txt(rs, "codcli");

                // O RG mora nos dois lugares: a clientes2 e' a fonte boa, a clientes e' a
                // sobra do cadastro antigo.
                String rg = BstUtil.txt(rs, "ci");
                if (rg.isEmpty()) rg = BstUtil.txt(rs, "rg");

                try {
                    pst.setString(1, fit(codcli, 20));
                    pst.setString(2, fit(nome, 100));
                    pst.setString(3, fit(razao, 100));
                    pst.setString(4, fit(extrairNumeros(BstUtil.txt(rs, "cpfcgc")), 20));
                    // "fornecedor" aqui nao e' fornecedor: e' o indicador de IE do cadastro.
                    pst.setString(5, indicadorIe(null, BstUtil.txt(rs, "fornecedor"), null));
                    pst.setString(6, fit(rg, 30));
                    pst.setString(7, fit(BstUtil.upper(rs, "ci_orgao"), 30));
                    pst.setString(8, fit(BstUtil.txt(rs, "ci_emissao"), 20));
                    pst.setString(9, fit(BstUtil.upper(rs, "conjuge"), 50));
                    pst.setString(10, fit(BstUtil.upper(rs, "pai"), 50));
                    pst.setString(11, fit(BstUtil.upper(rs, "mae"), 50));
                    pst.setDouble(12, rs.getDouble("limite"));
                    pst.setString(13, fit(BstUtil.upper(rs, "endereco"), 100));
                    pst.setString(14, fit(BstUtil.txt(rs, "numero"), 10));
                    pst.setString(15, fit(BstUtil.upper(rs, "bairro"), 60));
                    pst.setString(16, fit(extrairNumeros(BstUtil.txt(rs, "cep")), 10));
                    pst.setString(17, limparTelefone(BstUtil.txt(rs, "fone"), 20));
                    pst.setString(18, fit(BstUtil.txt(rs, "email"), 100));
                    pst.setString(19, fit(BstProdutoStep.MARCA, 200));
                    pst.setInt(20, cid[0]);
                    pst.setInt(21, cid[0]);
                    pst.setInt(22, cid[1]);
                    pst.setInt(23, cid[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] codcli=" + codcli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codcli=" + codcli + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (balcao > 0) {
            LOG.info("[" + getNome() + "] " + balcao + " cadastro(s) de balcao de fora: o LC ja tem o seu.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXOS,
                   "rollback cliente");
    }
}
