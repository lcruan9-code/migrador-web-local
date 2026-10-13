package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ACMIL (Firebird TB_CLIENTE) → lc_sistemas.cliente
 *
 * <p>ORIGEM: {@code TB_CLIENTE(COD, CLIENTE, NOME_FANTASIA, TPFISJUR, CPF, CNPJ, DOCUMENTO,
 * INSCEST, ENDERECO, NUMERO, COMPLEMENTO, CODCEP, CODCID, CODBAI, FONE, FONE2, FAX, EMAIL,
 * DTNASC, OBS, OUTRAS_OBS, IND_IE, REGIME_TRIB, EXCLUIDO)}. Filtro
 * {@code COALESCE(EXCLUIDO,'') <> '*'} e <b>PULA CONSUMIDOR FINAL</b>
 * ({@code UPPER(CLIENTE) LIKE '%CONSUMIDOR%FINAL%'}). CPF/CNPJ/DOCUMENTO/CODCEP mascarados →
 * {@code extrairNumeros}. Telefones nos campos próprios.
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code cliente(numero_cartao, cpf_cnpj,
 * ie, ie_indicador, nome, razao_social, apelido_adi, endereco, numero, referencia, cep, bairro,
 * telefone, tel_comercial, fax, email_adi, nascimento_adi, obs, tipo, id_cidade, id_cidade2,
 * id_estado, id_estado2, id_pais, id_clientecanal, id_empresa)}.
 */
public class AcmilClienteStep extends StepBase {

    /** COD do TB_CLIENTE &rarr; {@code cliente.id} do LC, para o {@link AcmilReceberStep}. */
    static final String CHAVE_MAPA = "mapaClienteAcmil";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        AcmilCidadeResolver cidades = AcmilCidadeResolver.carregar(
            fb, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // Colunas de texto castadas para OCTETS (ver AcmilFornecedorStep / StepBase.octets):
            // dados legados do ACMIL têm bytes fora do WIN-1252 e a transliteração no fetch
            // estourava (ISC 335544565). COD/CODCID/CODBAI numéricos; DTNASC segue como data.
            rs = st.executeQuery(
                "SELECT COD, CODCID, CODBAI, DTNASC, " +
                "CAST(CLIENTE AS VARCHAR(80) CHARACTER SET OCTETS) AS CLIENTE, " +
                "CAST(NOME_FANTASIA AS VARCHAR(80) CHARACTER SET OCTETS) AS NOME_FANTASIA, " +
                "CAST(TPFISJUR AS VARCHAR(10) CHARACTER SET OCTETS) AS TPFISJUR, " +
                "CAST(CPF AS VARCHAR(30) CHARACTER SET OCTETS) AS CPF, " +
                "CAST(CNPJ AS VARCHAR(30) CHARACTER SET OCTETS) AS CNPJ, " +
                "CAST(DOCUMENTO AS VARCHAR(30) CHARACTER SET OCTETS) AS DOCUMENTO, " +
                "CAST(INSCEST AS VARCHAR(30) CHARACTER SET OCTETS) AS INSCEST, " +
                "CAST(ENDERECO AS VARCHAR(120) CHARACTER SET OCTETS) AS ENDERECO, " +
                "CAST(NUMERO AS VARCHAR(20) CHARACTER SET OCTETS) AS NUMERO, " +
                "CAST(COMPLEMENTO AS VARCHAR(120) CHARACTER SET OCTETS) AS COMPLEMENTO, " +
                "CAST(CODCEP AS VARCHAR(20) CHARACTER SET OCTETS) AS CODCEP, " +
                "CAST(FONE AS VARCHAR(30) CHARACTER SET OCTETS) AS FONE, " +
                "CAST(FONE2 AS VARCHAR(30) CHARACTER SET OCTETS) AS FONE2, " +
                "CAST(FAX AS VARCHAR(30) CHARACTER SET OCTETS) AS FAX, " +
                "CAST(EMAIL AS VARCHAR(120) CHARACTER SET OCTETS) AS EMAIL, " +
                "CAST(OBS AS VARCHAR(500) CHARACTER SET OCTETS) AS OBS, " +
                "CAST(OUTRAS_OBS AS VARCHAR(500) CHARACTER SET OCTETS) AS OUTRAS_OBS, " +
                "CAST(IND_IE AS VARCHAR(10) CHARACTER SET OCTETS) AS IND_IE " +
                "FROM TB_CLIENTE WHERE COALESCE(EXCLUIDO,'') <> '*' " +
                "AND UPPER(CLIENTE) NOT LIKE '%CONSUMIDOR%FINAL%'");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, cpf_cnpj, ie, ie_indicador, nome, razao_social, apelido_adi, endereco, numero, " +
                "referencia, cep, bairro, telefone, tel_comercial, fax, email_adi, nascimento_adi, obs, tipo, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("COD");
                String nome = octets(rs, "CLIENTE");
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String fantasia = octets(rs, "NOME_FANTASIA");
                String cnpj = extrairNumeros(octets(rs, "CNPJ"));
                String cpf  = extrairNumeros(octets(rs, "CPF"));
                String doc  = extrairNumeros(octets(rs, "DOCUMENTO"));
                String cpfCnpj = !cnpj.isEmpty() ? cnpj : (!cpf.isEmpty() ? cpf : doc);
                String tipo = tipoFJ(octets(rs, "TPFISJUR"), cpfCnpj);
                String razao = "J".equals(tipo) ? nome : "";
                String ie = octets(rs, "INSCEST");
                String indIe = fit(octets(rs, "IND_IE"), 2);
                String endereco = octets(rs, "ENDERECO");
                String numero = octets(rs, "NUMERO");
                String compl = octets(rs, "COMPLEMENTO");
                String cep = extrairNumeros(octets(rs, "CODCEP"));
                String fone = octets(rs, "FONE");
                String fone2 = octets(rs, "FONE2");
                String fax = octets(rs, "FAX");
                String email = octets(rs, "EMAIL");
                String obsOrig = octets(rs, "OBS");
                String outrasObs = octets(rs, "OUTRAS_OBS");
                Integer codCid = getIntObj(rs, "CODCID");
                Integer codBai = getIntObj(rs, "CODBAI");
                Date dNasc = safeGetDate(rs, "DTNASC");

                String bairro = cidades.bairro(codCid, codBai);
                int[] ce = cidades.resolve(codCid);

                StringBuilder obs = new StringBuilder();
                if (!obsOrig.isEmpty())   obs.append(obsOrig);
                if (!outrasObs.isEmpty())  obs.append(obs.length() > 0 ? " | " : "").append(outrasObs);
                if (obs.length() > 0)      obs.append(" | ");
                obs.append("MIGRACAO ACMIL");

                try {
                    pst.setString(1, fit(String.valueOf(cod), 20));   // numero_cartao
                    pst.setString(2, fit(cpfCnpj, 19));               // cpf_cnpj
                    pst.setString(3, fit(ie, 20));                    // ie
                    pst.setString(4, indIe);                          // ie_indicador
                    pst.setString(5, fit(nome, 80));                  // nome
                    pst.setString(6, fit(razao, 80));                 // razao_social
                    pst.setString(7, fit(fantasia, 20));              // apelido_adi
                    pst.setString(8, fit(endereco, 80));              // endereco
                    pst.setString(9, fit(numero, 10));                // numero
                    pst.setString(10, fit(compl, 80));                // referencia (complemento)
                    pst.setString(11, fit(cep, 15));                  // cep
                    pst.setString(12, fit(bairro, 45));               // bairro
                    pst.setString(13, limparTelefone(fone, 14));      // telefone
                    pst.setString(14, limparTelefone(fone2, 25));     // tel_comercial
                    pst.setString(15, limparTelefone(fax, 14));       // fax
                    pst.setString(16, fit(email, 100));               // email_adi
                    if (dNasc != null) pst.setDate(17, dNasc); else pst.setNull(17, Types.DATE); // nascimento_adi
                    pst.setString(18, fit(obs.toString(), 100));      // obs
                    pst.setString(19, tipo);                          // tipo
                    pst.setInt(20, ce[0]);                            // id_cidade
                    pst.setInt(21, ce[0]);                            // id_cidade2
                    pst.setInt(22, ce[1]);                            // id_estado
                    pst.setInt(23, ce[1]);                            // id_estado2
                    pst.setInt(24, ID_PAIS);                          // id_pais
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AcmilClienteStep] COD=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente COD=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_CLIENTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** 'F'/'J' a partir de TPFISJUR; fallback pelo tamanho do documento (>=14 díg = J). */
    private static String tipoFJ(String tp, String doc) {
        String t = tp == null ? "" : tp.trim().toUpperCase();
        if (t.startsWith("J")) return "J";
        if (t.startsWith("F")) return "F";
        return doc != null && doc.length() >= 14 ? "J" : "F";
    }
    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback AcmilClienteStep");
    }
}
