package br.com.lcsistemas.syspdv.ecocentauro.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ECO CENTAURO ({@code TRECCLIENTEGERAL}) → {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: {@code rg} só para pessoa física e {@code ie} só para jurídica (a origem guarda os
 * dois no mesmo campo {@code RGIE}); {@code razao_social ← fantasia}; cidade pelo IBGE de
 * {@code TGERCIDADE.CODIGOIBGE}.
 *
 * <p><b>Telefone nos campos próprios</b> — o script joga fone/fax/celular só na obs: aqui
 * {@code FONE → telefone}, {@code FONECELULAR → tel_comercial} e {@code FAX → fax}, com a obs
 * ficando como histórico.
 *
 * <p>Deixa {@code ctx["mapaClienteEco"]} ({@code CODIGO → cliente.id}) para o ReceberStep.
 */
public class EcoClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaClienteEco";

    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        Map<String, Integer> ibgePorCidade = EcoCidades.carregar(fb);
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = EcoUtil.hoje();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, PESSOA, CPFCNPJ, RGIE, ORGAOEXPEDIDOR, NOME, FANTASIA, ENDERECO, "
                + "NUMEROENDERECO, COMPLEMENTO, BAIRRO, CIDADE, CEP, FONE, FAX, FONECELULAR, "
                + "EMAIL, LIMITE, DATACADASTRO FROM TRECCLIENTEGERAL");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, cpf_cnpj, rg, ie, orgao, "
                + "razao_social, nome, endereco, numero, referencia, bairro, cep, telefone, "
                + "tel_comercial, fax, obs, data_cadastro, email_adi, limite_credito, ativo, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, '1', ?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = EcoUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }        // SCRIPT: where nome <> ''
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String codigo = EcoUtil.txt(rs.getString("CODIGO"));
                boolean fisica = "F".equalsIgnoreCase(EcoUtil.txt(rs.getString("PESSOA")));
                String rgie = EcoUtil.txt(rs.getString("RGIE"));
                String fone = rs.getString("FONE");
                String fax  = rs.getString("FAX");
                String cel  = rs.getString("FONECELULAR");

                Integer ibge = ibgePorCidade.get(EcoUtil.txt(rs.getString("CIDADE")));
                int[] cid = ibge == null ? null : mapaCidade.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                StringBuilder obs = new StringBuilder();
                obs.append("FONE: ").append(EcoUtil.txt(fone))
                   .append(" | FAX: ").append(EcoUtil.txt(fax))
                   .append(" | CEL: ").append(EcoUtil.txt(cel))
                   .append(" | MIGRACAO ECO CENTAURO: ").append(hoje);

                try {
                    pst.setString(1,  fit(codigo, 20));
                    pst.setString(2,  fit(extrairNumeros(rs.getString("CPFCNPJ")), 19));
                    pst.setString(3,  fit(fisica ? rgie : "", 17));
                    pst.setString(4,  fit(fisica ? "" : rgie, 20));
                    pst.setString(5,  fit(EcoUtil.txt(rs.getString("ORGAOEXPEDIDOR")), 20));
                    pst.setString(6,  fit(EcoUtil.txt(rs.getString("FANTASIA")), 80));
                    pst.setString(7,  fit(nome, 80));
                    pst.setString(8,  fit(EcoUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(9,  fit(EcoUtil.txt(rs.getString("NUMEROENDERECO")), 10));
                    pst.setString(10, fit(EcoUtil.txt(rs.getString("COMPLEMENTO")), 80));
                    pst.setString(11, fit(EcoUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(12, fit(extrairNumeros(rs.getString("CEP")), 15));
                    pst.setString(13, limparTelefone(fone, 14));
                    pst.setString(14, limparTelefone(cel, 25));
                    pst.setString(15, limparTelefone(fax, 14));
                    pst.setString(16, fit(obs.toString(), 100));
                    pst.setString(17, EcoUtil.data(rs, "DATACADASTRO"));
                    pst.setString(18, fit(EcoUtil.txt(rs.getString("EMAIL")), 100));
                    pst.setDouble(19, numBR(rs, "LIMITE"));
                    pst.setInt(20, idCidade);
                    pst.setInt(21, idCidade);
                    pst.setInt(22, idEstado);
                    pst.setInt(23, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EcoClienteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TRECCLIENTEGERAL: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}
