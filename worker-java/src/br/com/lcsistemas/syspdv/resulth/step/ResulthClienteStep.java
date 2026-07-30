package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RESULTH CLIENTE → lc_sistemas.cliente. Espelha o bloco CLIENTE do .txt.
 *
 * <p><b>Desvios (justificados):</b> telefone/celular/fax vão nos CAMPOS PRÓPRIOS
 * ({@code telefone}=FONE (ou CELULAR se sem fone), {@code tel_comercial}=CELULAR, {@code fax}=FAX)
 * via limparTelefone — a obs fica complementar (como no .txt). O .txt alterava obs p/ varchar(114);
 * aqui usamos fit(obs,100) (tamanho real do destino, sem ALTER).
 *
 * <p>numero_cartao = CODCLIENTE (chave de FK do ReceberStep) e também alimenta o mapa
 * {@code mapaCliResulth} (CODCLIENTE → id). Cidade: CLIENTE.CODCIDADE → CIDADES.CODMUNICIPIO (IBGE).
 */
public class ResulthClienteStep extends ResulthStepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 207;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 14;

        Map<String, Integer> codcidToIbge = new HashMap<>();
        Statement stc = null; ResultSet rsc = null;
        try {
            stc = fb.createStatement();
            rsc = stc.executeQuery("SELECT CODCIDADE, CODMUNICIPIO FROM CIDADES");
            while (rsc.next()) {
                String cc = sCol(rsc, "CODCIDADE");
                Integer ibge = toIntOrNull(digits(sCol(rsc, "CODMUNICIPIO")));
                if (!cc.isEmpty() && ibge != null) codcidToIbge.put(cc, ibge);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CIDADES: " + e.getMessage(), e);
        } finally { close(rsc); close(stc); }

        Map<String, Integer> mapaCli = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLIENTE, NOME, NOMEFANTASIA, ENDERECO, BAIRRO, CEP, CGCCPF, INSCEST, PESSOA_FJ, " +
                "CONTATO, FONE, FAX, CELULAR, EMAIL, LIMITECREDITO, DT_NASCIMENTO, NUMERO, COMPLEMENTO, " +
                "CODCIDADE FROM CLIENTE");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(telefone, tel_comercial, fax, numero_cartao, razao_social, nome, " +
                "endereco, bairro, cep, cpf_cnpj, ie, tipo, obs, email_adi, limite_credito, nascimento_adi, " +
                "numero, referencia, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codcliente = sCol(rs, "CODCLIENTE");
                String nome = sCol(rs, "NOME");
                if (nome.isEmpty()) { ign++; continue; }

                String fantasia = sCol(rs, "NOMEFANTASIA");
                String nomeFinal = fantasia.length() >= 1 ? fantasia : nome;

                int[] ce = mapaCidade.get(codcidToIbge.getOrDefault(sCol(rs, "CODCIDADE"), -1));
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String fone = sCol(rs, "FONE"), celular = sCol(rs, "CELULAR"), fax = sCol(rs, "FAX");
                String contato = sCol(rs, "CONTATO");
                String telefone = limparTelefone(!fone.isEmpty() ? fone : celular, 14);
                String obs = "CONTATO: " + contato + "\nFONE: " + fone + "\nFAX: " + fax + "\nCELULAR: " + celular;

                try {
                    pst.setString(1, telefone);                              // telefone
                    pst.setString(2, limparTelefone(celular, 25));           // tel_comercial
                    pst.setString(3, limparTelefone(fax, 14));               // fax
                    pst.setString(4, fit(codcliente, 20));                   // numero_cartao
                    pst.setString(5, fit(nome, 80));                         // razao_social
                    pst.setString(6, fit(nomeFinal, 80));                    // nome
                    pst.setString(7, fit(sCol(rs, "ENDERECO"), 80));         // endereco
                    pst.setString(8, fit(sCol(rs, "BAIRRO"), 45));           // bairro
                    pst.setString(9, fit(sCol(rs, "CEP"), 15));              // cep
                    pst.setString(10, fit(sCol(rs, "CGCCPF"), 19));          // cpf_cnpj
                    pst.setString(11, fit(sCol(rs, "INSCEST"), 20));         // ie
                    pst.setString(12, fit(sCol(rs, "PESSOA_FJ"), 1));        // tipo
                    pst.setString(13, fit(obs, 100));                        // obs
                    pst.setString(14, fit(sCol(rs, "EMAIL"), 100));          // email_adi
                    pst.setDouble(15, clampD(rs.getDouble("LIMITECREDITO")));// limite_credito
                    pst.setDate(16, safeGetDate(rs, "DT_NASCIMENTO"));       // nascimento_adi
                    pst.setString(17, fit(sCol(rs, "NUMERO"), 10));          // numero
                    pst.setString(18, fit(sCol(rs, "COMPLEMENTO").toUpperCase(), 80)); // referencia
                    pst.setInt(19, idCid);
                    pst.setInt(20, idCid);
                    pst.setInt(21, idEst);
                    pst.setInt(22, idEst);
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0 && !codcliente.isEmpty()) mapaCli.put(codcliente, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "cliente cod=" + codcliente + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaCliResulth", mapaCli);
        LOG.info("[ResulthClienteStep] mapaCliResulth: " + mapaCli.size() + " clientes");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ClienteStep");
    }
}
