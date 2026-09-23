package br.com.lcsistemas.syspdv.pontti.step;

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
 * PONTTI ({@code fornecedor}) → {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.fornecedor(codigo, nome, cnpj_cpf, email_site,
 * endereco, numero, cep, bairro, fone, fax, razao_social, ie, id_cidade, id_estado, id_empresa)
 * select id, titulo, cpf_cnpj, email, rua, numero, cep, bairro, formatar_telefone(fone1),
 * formatar_telefone(fone2), razao_social, estadual, ... where length(titulo)>=1}.
 *
 * <p><b>Fax.</b> O script manda o {@code Fone2} para a coluna {@code fax} — mas a origem tem
 * uma coluna {@code Fax} de verdade. Aqui o fax é o {@code Fax}; o {@code Fone2} só entra nele
 * quando não há fax, para não perder o telefone.
 *
 * <p>A chave do produto é o {@code Id} (texto de 32), guardado em
 * {@code ctx["mapaFornecedorPontti"]} no lugar da coluna temporária {@code codigo} que o script
 * criava no destino.
 */
public class PonttiFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaFornecedorPontti";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        PonttiUtil.Cidades cidades = new PonttiUtil.Cidades(my);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT Id, Titulo, Razao_Social, Cpf_Cnpj, Estadual, Email, Rua, Numero, Cep, "
                + "Bairro, Cidade, Estado, Fone1, Fone2, Fax, Contato FROM fornecedor");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, email_site, "
                + "endereco, numero, cep, bairro, fone, fax, obs, id_cidade, id_estado, "
                + "id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = PonttiUtil.txt(rs.getString("Titulo"));
                if (nome.isEmpty()) { ign++; continue; }   // SCRIPT: length(titulo)>=1

                String id    = PonttiUtil.txt(rs.getString("Id"));
                String fone1 = rs.getString("Fone1");
                String fone2 = rs.getString("Fone2");
                String fax   = rs.getString("Fax");
                String contato = PonttiUtil.txt(rs.getString("Contato"));

                String faxCampo = limparTelefone(fax, 14);
                if (faxCampo.isEmpty()) faxCampo = limparTelefone(fone2, 14);

                int[] cid = cidades.resolver(rs.getString("Cidade"), rs.getString("Estado"),
                                             cidadeDef, estadoDef);

                StringBuilder obs = new StringBuilder();
                obs.append("Fone1: ").append(PonttiUtil.txt(fone1))
                   .append("\nFone2: ").append(PonttiUtil.txt(fone2))
                   .append("\nFax: ").append(PonttiUtil.txt(fax));
                if (!contato.isEmpty()) obs.append("\nContato: ").append(contato);

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(PonttiUtil.txt(rs.getString("Razao_Social")), 80));
                    pst.setString(3,  fit(extrairNumeros(rs.getString("Cpf_Cnpj")), 19));
                    pst.setString(4,  fit(PonttiUtil.txt(rs.getString("Estadual")), 20));
                    pst.setString(5,  fit(PonttiUtil.txt(rs.getString("Email")), 80));
                    pst.setString(6,  fit(PonttiUtil.txt(rs.getString("Rua")), 80));
                    pst.setString(7,  fit(PonttiUtil.txt(rs.getString("Numero")), 10));
                    pst.setString(8,  fit(extrairNumeros(rs.getString("Cep")), 20));
                    pst.setString(9,  fit(PonttiUtil.txt(rs.getString("Bairro")), 45));
                    pst.setString(10, limparTelefone(fone1, 14));
                    pst.setString(11, faxCampo);
                    pst.setString(12, obs.toString());
                    pst.setInt(13, cid[0]);
                    pst.setInt(14, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PonttiFornecedorStep] Id=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor id=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor: " + e.getMessage(), e);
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
