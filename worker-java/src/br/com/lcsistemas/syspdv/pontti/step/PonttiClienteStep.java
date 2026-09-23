package br.com.lcsistemas.syspdv.pontti.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * PONTTI ({@code cliente}) → {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.cliente(nome, numero_cartao, cpf_cnpj,
 * razao_social, ie, rg, email_adi, endereco, numero, cep, bairro, telefone, tel_comercial, fax,
 * id_cidade, id_cidade2, id_estado, id_estado2, id_clientecanal, id_pais, id_empresa) select
 * titulo, codigo, cpf_cnpj, razao_social, estadual, rg, email, endereco, numero, cep, bairro,
 * formatar_telefone(fone1), formatar_telefone(fone2), formatar_telefone(fax), ... where
 * length(titulo)>=1} — os três telefones já vão em campos próprios, que é a regra da casa.
 *
 * <p>A cidade sai do nome + UF ({@code Cidade}/{@code Estado}); 70 dos 220 clientes desta base
 * estão sem UF e caem na cidade/estado padrão que o operador escolheu no portal.
 *
 * <p><b>Balcão não migra</b> — o LC já tem o dele.
 */
public class PonttiClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        PonttiUtil.Cidades cidades = new PonttiUtil.Cidades(my);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT Titulo, Codigo, Cpf_Cnpj, Razao_Social, Estadual, Rg, Email, Endereco, "
                + "Numero, Cep, Bairro, Cidade, Estado, Fone1, Fone2, Fax, Aniversario "
                + "FROM cliente");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(nome, numero_cartao, cpf_cnpj, razao_social, ie, "
                + "rg, email_adi, endereco, numero, cep, bairro, telefone, tel_comercial, fax, "
                + "nascimento_adi, ativo, id_cidade, id_cidade2, id_estado, id_estado2, "
                + "id_clientecanal, id_pais, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, '1', ?,?,?,?, 0, "
                + ID_PAIS + ", " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = PonttiUtil.txt(rs.getString("Titulo"));
                if (nome.isEmpty()) { ign++; continue; }   // SCRIPT: length(titulo)>=1
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                int[] cid = cidades.resolver(rs.getString("Cidade"), rs.getString("Estado"),
                                             cidadeDef, estadoDef);

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(PonttiUtil.txt(rs.getString("Codigo")), 20));
                    pst.setString(3,  fit(extrairNumeros(rs.getString("Cpf_Cnpj")), 19));
                    pst.setString(4,  fit(PonttiUtil.txt(rs.getString("Razao_Social")), 80));
                    pst.setString(5,  fit(PonttiUtil.txt(rs.getString("Estadual")), 20));
                    pst.setString(6,  fit(PonttiUtil.txt(rs.getString("Rg")), 17));
                    pst.setString(7,  fit(PonttiUtil.txt(rs.getString("Email")), 100));
                    pst.setString(8,  fit(PonttiUtil.txt(rs.getString("Endereco")), 80));
                    pst.setString(9,  fit(PonttiUtil.txt(rs.getString("Numero")), 10));
                    pst.setString(10, fit(extrairNumeros(rs.getString("Cep")), 15));
                    pst.setString(11, fit(PonttiUtil.txt(rs.getString("Bairro")), 45));
                    pst.setString(12, limparTelefone(rs.getString("Fone1"), 14));
                    pst.setString(13, limparTelefone(rs.getString("Fone2"), 25));
                    pst.setString(14, limparTelefone(rs.getString("Fax"), 14));
                    pst.setString(15, dataOuNull(rs, "Aniversario"));
                    pst.setInt(16, cid[0]);
                    pst.setInt(17, cid[0]);
                    pst.setInt(18, cid[1]);
                    pst.setInt(19, cid[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PonttiClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String dataOuNull(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}
