package br.com.lcsistemas.syspdv.sti3.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * STI3 (MySQL sti3database.clientes) → lc_sistemas.cliente
 *
 * <p>SCRIPT.txt (linhas 259-282): numero_cartao = codigo_cliente; nome;
 * razao_social = IF(length(cnpj_cpf)=18, nome, ''); nascimento_adi = data;
 * endereco = logradouro; numero; referencia = complemento; bairro/cep; email_adi = email;
 * cpf_cnpj = IF(cnpj_cpf LIKE '%PF%', null, cnpj_cpf); ie = IF(PJ, insc_rg, '');
 * rg = IF(PF, insc_rg, ''); apelido_adi = fantasia (≤20); limite_credito = limitecredito;
 * data_cadastro = date(datacadastro); id_pais=34, id_clientecanal=0; cidade/estado via
 * ponte codCidade. Filtro nome não vazio.
 *
 * <p>Telefones (padrão do projeto/skill): telefone/tel_comercial/fax nos campos próprios via
 * {@code limparTelefone} (telefone←fone, tel_comercial←celular, fax←fax); o bloco textual
 * FONE/FAX/CEL/CONTATO/OBS continua na obs (histórico).
 *
 * <p>Monta {@code ctx["mapaClienteSti3"]}: codigo_cliente(String, = numero_cartao) →
 * cliente.id, consumido pelo ReceberStep (via vendas.codCli).
 */
public class Sti3ClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        Sti3CidadeResolver cidades = Sti3CidadeResolver.carregar(
            origem, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT codigo_cliente, nome, data, logradouro, numero, complemento, bairro, cep, " +
                "fone, fax, celular, contato, email, cnpj_cpf, insc_rg, fantasia, obs, " +
                "limiteCredito, dataCadastro, codCidade " +
                "FROM sti3database.clientes WHERE nome IS NOT NULL AND TRIM(nome) <> ''");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, nascimento_adi, endereco, numero, referencia, " +
                "bairro, cep, telefone, tel_comercial, fax, obs, email_adi, cpf_cnpj, ie, rg, " +
                "apelido_adi, limite_credito, data_cadastro, id_cidade, id_cidade2, id_estado, " +
                "id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codCli   = s(rs.getString("codigo_cliente"));
                String nome     = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                Date   data     = safeGetDate(rs, "data");
                String logr     = s(rs.getString("logradouro"));
                String numero   = s(rs.getString("numero"));
                String compl    = s(rs.getString("complemento"));
                String bairro   = s(rs.getString("bairro"));
                String cep      = s(rs.getString("cep"));
                String fone     = s(rs.getString("fone"));
                String fax      = s(rs.getString("fax"));
                String celular  = s(rs.getString("celular"));
                String contato  = s(rs.getString("contato"));
                String email    = s(rs.getString("email"));
                String cnpjCpf  = s(rs.getString("cnpj_cpf"));
                String inscRg   = s(rs.getString("insc_rg"));
                String fantasia = s(rs.getString("fantasia"));
                String obsOrig  = s(rs.getString("obs"));
                double limite   = clamp(rs.getDouble("limiteCredito"));
                Date   dataCad  = safeGetDate(rs, "dataCadastro");
                int    codCid   = rs.getInt("codCidade");

                boolean pj = cnpjCpf.length() == 18;
                String razaoSocial = pj ? nome : "";
                // cpf_cnpj: LIKE '%PF%' → null (marcador legado)
                String cpfCnpjOut = cnpjCpf.toUpperCase().contains("PF") ? null : cnpjCpf;
                String ie = pj ? inscRg : "";
                String rg = pj ? "" : inscRg;
                String apelido = fantasia;   // fit(,20) trunca ≤20
                String obs = "FONE: " + fone + "\nFAX: " + fax + "\nCEL: " + celular
                    + "\nCONTATO: " + contato + "\nOBS: " + obsOrig;

                int[] ce = cidades.resolve(codCid);

                try {
                    pst.setString(1, fit(codCli, 20));             // numero_cartao
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(razaoSocial, 80));
                    if (data != null) pst.setDate(4, data); else pst.setNull(4, Types.DATE);  // nascimento_adi
                    pst.setString(5, fit(logr, 80));               // endereco
                    pst.setString(6, fit(numero, 10));
                    pst.setString(7, fit(compl, 80));              // referencia
                    pst.setString(8, fit(bairro, 45));
                    pst.setString(9, fit(cep, 15));
                    pst.setString(10, limparTelefone(fone, 14));   // telefone
                    pst.setString(11, limparTelefone(celular, 25));// tel_comercial
                    pst.setString(12, limparTelefone(fax, 14));    // fax
                    pst.setString(13, fit(obs, 100));              // obs varchar(100)
                    pst.setString(14, fit(email, 100));            // email_adi
                    if (cpfCnpjOut != null) pst.setString(15, fit(cpfCnpjOut, 19)); else pst.setNull(15, Types.VARCHAR);
                    pst.setString(16, fit(ie, 20));
                    pst.setString(17, fit(rg, 17));
                    pst.setString(18, fit(apelido, 20));           // apelido_adi
                    pst.setDouble(19, limite);
                    if (dataCad != null) pst.setDate(20, dataCad); else pst.setNull(20, Types.DATE);
                    pst.setInt(21, ce[0]);                         // id_cidade
                    pst.setInt(22, ce[0]);                         // id_cidade2
                    pst.setInt(23, ce[1]);                         // id_estado
                    pst.setInt(24, ce[1]);                         // id_estado2
                    pst.setInt(25, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codCli.isEmpty()) mapa.put(codCli, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[Sti3ClienteStep] codigo_cliente=" + codCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo_cliente=" + codCli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteSti3", mapa);              // codigo_cliente(String) → id (Receber)
        ctx.setMapaCliente(intKeys(mapa));              // compat
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Map<Integer, Integer> intKeys(Map<String, Integer> src) {
        Map<Integer, Integer> m = new HashMap<>();
        for (Map.Entry<String, Integer> e : src.entrySet()) {
            try { m.put(Integer.parseInt(e.getKey().trim()), e.getValue()); } catch (NumberFormatException ignored) {}
        }
        return m;
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback Sti3ClienteStep");
    }
}
