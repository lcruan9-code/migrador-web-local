package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;

/**
 * HIPER (SQL Server dbo.entidade flag_cliente=1 + pessoa_fisica/juridica) → lc_sistemas.cliente
 *
 * <p>SCRIPT.txt (linhas 284-334): numero_cartao←id_entidade, cpf_cnpj←IF(documento_estrangeiro,
 * documento_estrangeiro, pf.cpf|pj.cnpj), rg←pf.rg, ie←pj.ie, pai_adi←pf.nome_pai,
 * mae_adi←pf.nome_mae, nome←entidade.nome, razao_social←IF(len(cpf_cnpj)&gt;=14,nome,''),
 * endereco←logradouro, numero←numero_endereco, bairro (trunc 45), referencia←complemento, cep,
 * limite_credito, obs←bloco fones+MIGRACAO HIPER, email_adi←email, id_cidade/2 e id_estado/2 por
 * IBGE, id_pais=34, id_clientecanal=0, tipo='E' se estrangeiro. Filtro length(nome)&gt;=1.
 *
 * <p><b>Telefones nos campos próprios</b> (regra LC): telefone←fone primário, tel_comercial←fone
 * secundário (limparTelefone), ALÉM do bloco em obs. documento_estrangeiro: descarta se contém
 * '(' e remove 'X' (SCRIPT linhas 327-328).
 */
public class HiperClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        HiperCidadeResolver cidades = HiperCidadeResolver.carregar(
            ms, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(c.id_entidade AS VARCHAR(30)) AS id_entidade, c.nome, c.documento_estrangeiro, " +
                "c.logradouro, c.numero_endereco, c.bairro, c.complemento, c.cep, c.limite_credito, c.email, c.id_cidade, " +
                "c.fone_primario_ddd, c.fone_primario_numero, c.fone_secundario_ddd, c.fone_secundario_numero, " +
                "pf.cpf, pf.rg, pf.nome_pai, pf.nome_mae, pj.cnpj, pj.ie " +
                "FROM dbo.entidade c " +
                "LEFT JOIN dbo.pessoa_fisica pf ON pf.id_entidade = c.id_entidade " +
                "LEFT JOIN dbo.pessoa_juridica pj ON pj.id_entidade = c.id_entidade " +
                "WHERE c.flag_cliente = 1 AND LEN(LTRIM(RTRIM(ISNULL(c.nome,'')))) >= 1 " +
                "AND UPPER(c.nome) NOT LIKE '%CONSUMIDOR FINAL%'");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, cpf_cnpj, rg, ie, pai_adi, mae_adi, nome, razao_social, endereco, numero, " +
                "bairro, referencia, cep, limite_credito, obs, email_adi, telefone, tel_comercial, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa, tipo) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,1,?)");

            while (rs.next()) {
                String idEnt = s(rs.getString("id_entidade"));
                String nome  = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String docEstr = limparDocEstrangeiro(s(rs.getString("documento_estrangeiro")));
                String cpf   = s(rs.getString("cpf"));
                String cnpj  = s(rs.getString("cnpj"));
                String cpfCnpj = !docEstr.isEmpty() ? docEstr : (!cpf.isEmpty() ? cpf : cnpj);
                String rg    = s(rs.getString("rg"));
                String ie    = s(rs.getString("ie"));
                String paiAdi = s(rs.getString("nome_pai"));
                String maeAdi = s(rs.getString("nome_mae"));
                String logr  = s(rs.getString("logradouro"));
                String numero = s(rs.getString("numero_endereco"));
                String bairro = s(rs.getString("bairro"));
                String compl  = s(rs.getString("complemento"));
                String cep    = s(rs.getString("cep"));
                double limite = clamp(rs.getDouble("limite_credito"));
                String email  = s(rs.getString("email"));
                Integer idCid = getIntObj(rs, "id_cidade");
                String fone1  = juntarFone(s(rs.getString("fone_primario_ddd")), s(rs.getString("fone_primario_numero")));
                String fone2  = juntarFone(s(rs.getString("fone_secundario_ddd")), s(rs.getString("fone_secundario_numero")));

                String razao = cpfCnpj.replaceAll("[^0-9]", "").length() >= 14 ? nome : "";
                String tipo  = !docEstr.isEmpty() ? "E" : null;   // demais tipos: AjusteGeral por tamanho do doc
                String obs = "FONE-1 : (" + s(rs.getString("fone_primario_ddd")) + ") " + s(rs.getString("fone_primario_numero"))
                    + "\nFONE-2 : (" + s(rs.getString("fone_secundario_ddd")) + ") " + s(rs.getString("fone_secundario_numero"))
                    + "\nMIGRACAO HIPER";
                int[] ce = cidades.resolve(idCid);

                try {
                    pst.setString(1, fit(idEnt, 20));
                    pst.setString(2, fit(cpfCnpj, 19));
                    pst.setString(3, fit(rg, 17));
                    pst.setString(4, fit(ie, 20));
                    pst.setString(5, fit(paiAdi, 150));
                    pst.setString(6, fit(maeAdi, 150));
                    pst.setString(7, fit(nome, 80));
                    pst.setString(8, fit(razao, 80));
                    pst.setString(9, fit(logr, 80));
                    pst.setString(10, fit(numero, 10));
                    pst.setString(11, fit(bairro, 45));
                    pst.setString(12, fit(compl, 80));
                    pst.setString(13, fit(cep, 15));
                    pst.setDouble(14, limite);
                    pst.setString(15, obs);
                    pst.setString(16, fit(email, 100));
                    pst.setString(17, limparTelefone(fone1, 14));
                    pst.setString(18, limparTelefone(fone2, 25));
                    pst.setInt(19, ce[0]);
                    pst.setInt(20, ce[0]);
                    pst.setInt(21, ce[1]);
                    pst.setInt(22, ce[1]);
                    pst.setInt(23, ID_PAIS);
                    if (tipo != null) pst.setString(24, tipo); else pst.setNull(24, Types.VARCHAR);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HiperClienteStep] id_entidade=" + idEnt + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente id_entidade=" + idEnt + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo entidade (cliente): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SCRIPT: descarta se contém '(' e remove 'X'/'x'. */
    private static String limparDocEstrangeiro(String d) {
        if (d == null) return "";
        d = d.trim();
        if (d.contains("(")) return "";
        return d.replace("X", "").replace("x", "").trim();
    }
    private static String juntarFone(String ddd, String num) {
        String d = ddd == null ? "" : ddd.trim();
        String n = num == null ? "" : num.trim();
        return (d + n).trim();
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback HiperClienteStep");
    }
}
