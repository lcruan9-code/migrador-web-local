package br.com.lcsistemas.syspdv.sigecomplus.step;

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
 * SIGECOM PLUS ({@code fornecedor}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: entra quem tem nome; {@code razao_social} só quando o CNPJ está formatado com 18
 * caracteres (pessoa jurídica). O endereço da origem é texto solto — cidade e estado saem do
 * padrão da tela, porque a tabela não guarda código de município.
 *
 * <p>Deixa {@code ctx["mapaFornecedorNomeSg"]} (nome em maiúscula &rarr; id) para o contas a
 * pagar, que amarra o título pelo nome.
 */
public class SgFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA_NOME = "mapaFornecedorNomeSg";

    private static final int TAM_CNPJ = 18;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        if (!SgEsquema.tem(ctx, pg, "fornecedor")) {
            LOG.info("[SgFornecedorStep] banco sem a tabela fornecedor (PDV) — nada a migrar.");
            ctx.put(CHAVE_MAPA_NOME, new HashMap<String, Integer>());
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = SgUtil.hoje();

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, fornecedor, contato, endereco, bairro, cep, cnpj, iest, fone, "
                + "fax, obs, email FROM fornecedor "
                + "WHERE fornecedor IS NOT NULL AND fornecedor <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, obs, endereco, bairro, "
                + "cep, cnpj_cpf, ie, email_site, fone, fax, id_cidade, id_estado, id_empresa, "
                + "ativo) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SgUtil.txt(rs.getString("fornecedor"));
                if (nome.isEmpty()) { ign++; continue; }

                String cnpj = SgUtil.txt(rs.getString("cnpj"));
                String fone = rs.getString("fone");
                String fax  = rs.getString("fax");
                String obs = "CONTATO: " + SgUtil.txt(rs.getString("contato"))
                           + " | FONE: " + SgUtil.txt(fone) + " | FAX: " + SgUtil.txt(fax)
                           + " | OBS: " + SgUtil.txt(rs.getString("obs"))
                           + " | MIGRACAO SIGECOMPLUS: " + hoje;

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(cnpj.length() == TAM_CNPJ ? nome : "", 80));
                    pst.setString(3,  fit(obs, 100));
                    pst.setString(4,  fit(SgUtil.txt(rs.getString("endereco")), 80));
                    pst.setString(5,  fit(SgUtil.txt(rs.getString("bairro")), 45));
                    pst.setString(6,  fit(extrairNumeros(rs.getString("cep")), 15));
                    pst.setString(7,  fit(extrairNumeros(cnpj), 19));
                    pst.setString(8,  fit(SgUtil.txt(rs.getString("iest")), 20));
                    pst.setString(9,  fit(SgUtil.txt(rs.getString("email")), 100));
                    pst.setString(10, limparTelefone(fone, 14));
                    pst.setString(11, limparTelefone(fax, 14));
                    pst.setInt(12, cidadeDef);
                    pst.setInt(13, estadoDef);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        String chave = nome.toUpperCase();
                        if (!porNome.containsKey(chave)) {
                            porNome.put(chave, Integer.valueOf(gk.getInt(1)));
                        }
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA_NOME, porNome);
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
