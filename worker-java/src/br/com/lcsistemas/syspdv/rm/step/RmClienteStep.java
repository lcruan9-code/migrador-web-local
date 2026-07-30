package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RM SISTEMAS (SQL Server dbo.tab_cliente) → lc_sistemas.cliente
 *
 * <p>SCRIPT RM: source onde len(nomecliente) &gt;= 1. cgccliente sem '-'; cpfcliente sem '.';
 * inscricaoestadcliente sem '-'. numero_cartao=controlecliente; nome=upper(nomecliente);
 * razao_social=IF(cgc null,'',upper(nome)); endereco=IF('--','',upper); bairro=IF('--','',upper);
 * cep=cepcliente; email_adi=lower(email); cpf_cnpj=IF(cgc null,cpf,cgc);
 * limite_credito=IF(limite&gt;1000000,100000,limite); ie=IF(cgc null,'',inscricao);
 * rg=IF(cgc null,identidade,''); nascimento_adi=date(nascimento); referencia=complemento;
 * obs='FONE/CELULAR/APELIDO/MIGRACAO RM SISTEMAS' fit(100); data_cadastro=date(datacadastro);
 * id_cidade=id_cidade2 / id_estado=id_estado2 por IBGE (codmunicipiocliente); id_pais=34,
 * id_clientecanal=0, id_empresa=1.
 *
 * <p><b>Telefones nos campos próprios</b> (regra LC): telefone←telefonecliente,
 * tel_comercial←celularcliente (limparTelefone), além do bloco em obs. Monta
 * ctx["mapaClienteRm"]: controlecliente → cliente.id (consumido pelo ReceberStep).
 */
public class RmClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        RmCidadeResolver cidades = RmCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(controlecliente AS VARCHAR(30)) AS controlecliente, nomecliente, " +
                "CAST(cgccliente AS VARCHAR(30)) AS cgccliente, CAST(cpfcliente AS VARCHAR(30)) AS cpfcliente, " +
                "enderecocliente, bairrocliente, cepcliente, emailcliente, limitecliente, " +
                "inscricaoestadcliente, identidadecliente, nascimentocliente, complementocliente, " +
                "telefonecliente, celularcliente, fantasiaapelidocliente, datacadastrocliente, codmunicipiocliente " +
                "FROM dbo.tab_cliente WHERE LEN(LTRIM(RTRIM(ISNULL(nomecliente,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, endereco, bairro, cep, email_adi, cpf_cnpj, " +
                "limite_credito, ie, rg, nascimento_adi, referencia, obs, data_cadastro, " +
                "telefone, tel_comercial, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?, ?,?,?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String controle = s(rs.getString("controlecliente"));
                String nomeR = s(rs.getString("nomecliente"));
                if (nomeR.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String cgcRaw = rs.getString("cgccliente");
                String cpfRaw = s(rs.getString("cpfcliente"));
                String endereco = s(rs.getString("enderecocliente"));
                String bairro = s(rs.getString("bairrocliente"));
                String cep   = s(rs.getString("cepcliente"));
                String email = s(rs.getString("emailcliente"));
                double limite = clamp(numBR(rs, "limitecliente"));
                String inscricao = s(rs.getString("inscricaoestadcliente"));
                String identidade = s(rs.getString("identidadecliente"));
                Date   nascimento = safeGetDate(rs, "nascimentocliente");
                String complemento = s(rs.getString("complementocliente"));
                String telefone = s(rs.getString("telefonecliente"));
                String celular = s(rs.getString("celularcliente"));
                String apelido = s(rs.getString("fantasiaapelidocliente"));
                Date   dataCad = safeGetDate(rs, "datacadastrocliente");
                Integer codMun = getIntObj(rs, "codmunicipiocliente");

                String cgc = cgcRaw == null ? "" : cgcRaw.replace("-", "").trim();
                String cpf = cpfRaw.replace(".", "").trim();
                String ie  = inscricao.replace("-", "").trim();
                boolean hasCgc = !cgc.isEmpty();

                String nome  = nomeR.toUpperCase();
                String razao = hasCgc ? nome : "";
                String end   = "--".equals(endereco) ? "" : endereco.toUpperCase();
                String bai   = "--".equals(bairro) ? "" : bairro.toUpperCase();
                String cpfCnpj = hasCgc ? cgc : cpf;
                double limiteCred = limite > 1000000 ? 100000 : limite;
                String ieOut = hasCgc ? ie : "";
                String rg    = hasCgc ? "" : identidade;
                String obs = "FONE:  " + telefone + "\nCELULAR:  " + celular + "\nAPELIDO: " + apelido
                           + "\n\nMIGRACAO RM SISTEMAS:  " + agora;
                int[] ce = cidades.resolve(codMun);

                try {
                    pst.setString(1, fit(controle, 20));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(razao, 80));
                    pst.setString(4, fit(end, 80));
                    pst.setString(5, fit(bai, 45));
                    pst.setString(6, fit(cep, 15));
                    pst.setString(7, fit(email.toLowerCase(), 100));
                    pst.setString(8, fit(cpfCnpj, 19));
                    pst.setDouble(9, limiteCred);
                    pst.setString(10, fit(ieOut, 20));
                    pst.setString(11, fit(rg, 17));
                    if (nascimento != null) pst.setDate(12, nascimento); else pst.setNull(12, Types.DATE);
                    pst.setString(13, fit(complemento, 80));
                    pst.setString(14, fit(obs, 100));
                    if (dataCad != null) pst.setDate(15, dataCad); else pst.setNull(15, Types.DATE);
                    pst.setString(16, limparTelefone(telefone, 14));
                    pst.setString(17, limparTelefone(celular, 14));
                    pst.setInt(18, ce[0]);
                    pst.setInt(19, ce[0]);
                    pst.setInt(20, ce[1]);
                    pst.setInt(21, ce[1]);
                    pst.setInt(22, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !controle.isEmpty()) mapa.put(controle, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[RmClienteStep] controle=" + controle + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente controle=" + controle + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tab_cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteRm", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback RmClienteStep");
    }
}
