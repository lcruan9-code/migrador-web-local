package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GFIL CLIENTES → lc_sistemas.cliente. Espelha o bloco CLIENTE do .txt:
 * tipopessoa 'Física'/'Juridica' → F/J; cidade por COD_MUN_IBGE; cpf_cnpj e razao_social
 * conforme PF/PJ; obs concatena os telefones; ie_indicador = parte antes do '-'.
 *
 * <p>Guarda {@code mapaClienteGfil} (CLIENTES.CODIGO → cliente.id) para o ReceberStep.
 * <p>Fallback de cidade: usa a cidade/UF selecionadas no portal (genérico), não o
 * hardcode 5191/13 do .txt (que era a cidade daquele cliente específico).
 */
public class GfilClienteStep extends GfilStepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override public void prepare(MigracaoContext ctx) throws MigracaoException {
        // obs/numero do seed são menores que o necessário — alarga como o .txt faz (best-effort).
        execIgnore(ctx.getDestinoConn(), "ALTER TABLE lc_sistemas.cliente ALTER COLUMN obs VARCHAR(255)", "widen cliente.obs");
        execIgnore(ctx.getDestinoConn(), "ALTER TABLE lc_sistemas.cliente ALTER COLUMN numero VARCHAR(50)", "widen cliente.numero");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 5191;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 13;

        Map<Integer, Integer> mapaCli = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, TIPOPESSOA, ENDERECO, PROXIMO, BAIRRO, DATACADASTRO, EMAIL, RG, " +
                "ESTADOCIVIL, NASCIMENTO, FILIACAO1, IE, SEXO, CEP, CNPJ, CPF, FONE1, FONE2, FONE3, FAX, CONTATO, " +
                "CELULAR, FANTASIA, LIM_CRED, ATIVO, NUMERO_RUA, INDICADOR_IE, COD_MUN_IBGE FROM CLIENTES");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, referencia, bairro, " +
                "data_cadastro, email_adi, rg, estcivil_adi, nascimento_adi, pai_adi, ie, tipo, sexo_adi, cep, " +
                "cpf_cnpj, obs, apelido_adi, limite_credito, ativo, numero, ie_indicador, id_cidade, id_cidade2, " +
                "id_estado, id_estado2, telefone, tel_comercial, fax, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 34, 0, 1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = agora();
            while (rs.next()) {
                int codigo = rs.getInt("CODIGO");
                String nome = sCol(rs, "NOME");
                if (nome.isEmpty()) { ign++; continue; }

                String tipo = tipoPF(sCol(rs, "TIPOPESSOA"));
                String cnpj = sCol(rs, "CNPJ");
                String cpf  = sCol(rs, "CPF");
                String cpfCnpj = cnpj.length() >= 1 ? cnpj : cpf;
                String fantasia = sCol(rs, "FANTASIA");
                String indIe = sCol(rs, "INDICADOR_IE");
                int dash = indIe.indexOf('-');
                if (dash >= 0) indIe = indIe.substring(0, dash).trim();

                int ibge = rs.getInt("COD_MUN_IBGE");
                int[] ce = mapaCidade.get(ibge);
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String obs = "FONE-1: " + sCol(rs, "FONE1") + "\nFONE-3: " + sCol(rs, "FONE3")
                           + "\nFAX: " + sCol(rs, "FAX") + "\nCONTATO: " + sCol(rs, "CONTATO")
                           + "\nCELULAR: " + sCol(rs, "CELULAR") + "\nMIGRADO EM: " + agora;

                Date dCad = safeGetDate(rs, "DATACADASTRO");
                Date dNasc = safeGetDate(rs, "NASCIMENTO");

                try {
                    pst.setString(1, String.valueOf(codigo));           // numero_cartao
                    pst.setString(2, fit(nome, 60));                    // nome
                    pst.setString(3, "J".equals(tipo) ? fit(nome, 60) : ""); // razao_social
                    pst.setString(4, fit(sCol(rs, "ENDERECO"), 60));    // endereco
                    pst.setString(5, fit(sCol(rs, "PROXIMO"), 80));     // referencia
                    pst.setString(6, fit(sCol(rs, "BAIRRO"), 60));      // bairro
                    if (dCad != null) pst.setDate(7, dCad); else pst.setNull(7, Types.DATE);
                    pst.setString(8, fit(sCol(rs, "EMAIL"), 60));       // email_adi
                    pst.setString(9, fit(sCol(rs, "RG"), 25));          // rg
                    pst.setString(10, fit(sCol(rs, "ESTADOCIVIL"), 12));// estcivil_adi
                    if (dNasc != null) pst.setDate(11, dNasc); else pst.setNull(11, Types.DATE);
                    pst.setString(12, fit(sCol(rs, "FILIACAO1"), 40));  // pai_adi
                    pst.setString(13, fit(sCol(rs, "IE"), 18));         // ie
                    pst.setString(14, tipo);                            // tipo
                    pst.setString(15, fit(sCol(rs, "SEXO"), 9));        // sexo_adi
                    pst.setString(16, fit(sCol(rs, "CEP"), 10));        // cep
                    pst.setString(17, fit(cpfCnpj, 18));                // cpf_cnpj
                    pst.setString(18, fit(obs, 255));                   // obs
                    pst.setString(19, fit(fantasia, 20));               // apelido_adi
                    pst.setDouble(20, clampD(rs.getDouble("LIM_CRED"))); // limite_credito
                    pst.setInt(21, "S".equalsIgnoreCase(sCol(rs, "ATIVO")) ? 1 : 0); // ativo
                    pst.setString(22, fit(sCol(rs, "NUMERO_RUA"), 50)); // numero
                    pst.setString(23, fit(indIe, 40));                  // ie_indicador
                    pst.setInt(24, idCid);                              // id_cidade
                    pst.setInt(25, idCid);                              // id_cidade2
                    pst.setInt(26, idEst);                              // id_estado
                    pst.setInt(27, idEst);                              // id_estado2
                    pst.setString(28, limparTelefone(sCol(rs, "FONE1"), 14)); // telefone
                    pst.setString(29, limparTelefone(sCol(rs, "FONE2"), 14)); // tel_comercial
                    pst.setString(30, limparTelefone(sCol(rs, "FAX"), 14));   // fax
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0) mapaCli.put(codigo, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "cliente cod=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteGfil", mapaCli);
        LOG.info("[GfilClienteStep] mapaClienteGfil: " + mapaCli.size() + " clientes");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    private static String tipoPF(String tp) {
        String t = s(tp);
        if (t.isEmpty()) return "F";
        char c = Character.toUpperCase(t.charAt(0));
        return c == 'J' ? "J" : "F";
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ClienteStep");
    }
}
