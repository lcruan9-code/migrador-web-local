package br.com.lcsistemas.syspdv.esystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ESYSTEM (SQL Server dbo.cliente + bairro) → lc_sistemas.cliente
 *
 * <p>SCRIPT.txt (linhas 268-320): numero_cartao←cdcliente, razao_social←IF(len(cgc)=14,nome,''),
 * nome←IF(fantasia='',nome,fantasia), endereco, bairro←bairro.nome (via cdbairro), cep,
 * cpf_cnpj←cgc, rg←IF(natureza≠JURIDICA,ie,''), ie←IF(natureza=JURIDICA,ie,''),
 * tipo←(JURIDICA→J, ESTRANGEIRO→E, else F), data_cadastro←date(data),
 * obs←'FONE:/FAX:/CONTATO:', referencia←concat(praca,' - ',referencia), email_adi←email, im, numero,
 * id_cidade/2 e id_estado/2 por IBGE, id_pais=34, id_clientecanal=0. Filtro nome&gt;=1.
 *
 * <p><b>Telefones nos campos próprios</b> (regra LC): telefone←telefones, fax←fax (limparTelefone),
 * além do bloco em obs. Monta ctx["mapaClienteEsystem"]: cdcliente (String) → cliente.id
 * (consumido pelo ReceberStep via titulo.cdcliente).
 */
public class EsystemClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        EsystemCidadeResolver cidades = EsystemCidadeResolver.carregar(
            ms, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(c.cdcliente AS VARCHAR(30)) AS cdcliente, c.nome, c.fantasia, c.endereco, " +
                "b.nome AS bairro, c.cep, CAST(c.cgc AS VARCHAR(30)) AS cgc, c.ie, c.natureza, c.data, " +
                "c.telefones, c.fax, c.contato, c.praca, c.referencia, c.email, c.im, c.numero, c.cdcidade " +
                "FROM dbo.cliente c LEFT JOIN dbo.bairro b ON b.cdbairro = c.cdbairro " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(c.nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, razao_social, nome, endereco, bairro, cep, cpf_cnpj, rg, ie, tipo, " +
                "data_cadastro, obs, referencia, email_adi, im, numero, telefone, fax, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?, ?,?,?,?,?,?,?,?, ?,?,?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cdcliente = s(rs.getString("cdcliente"));
                String nomeR = s(rs.getString("nome"));
                if (nomeR.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fant  = s(rs.getString("fantasia"));
                String endereco = s(rs.getString("endereco"));
                String bairro = s(rs.getString("bairro"));
                String cep   = s(rs.getString("cep"));
                String cgc   = s(rs.getString("cgc"));
                String ie    = s(rs.getString("ie"));
                String natureza = s(rs.getString("natureza")).toUpperCase();
                Date   data  = safeGetDate(rs, "data");
                String telefones = s(rs.getString("telefones"));
                String fax   = s(rs.getString("fax"));
                String contato = s(rs.getString("contato"));
                String praca = s(rs.getString("praca"));
                String refer = s(rs.getString("referencia"));
                String email = s(rs.getString("email"));
                String im    = s(rs.getString("im"));
                String numero = s(rs.getString("numero"));
                Integer cdcid = getIntObj(rs, "cdcidade");

                String cgcDig = cgc.replaceAll("[^0-9]", "");
                String nome  = fant.isEmpty() ? nomeR : fant;
                String razao = cgcDig.length() == 14 ? nomeR : "";
                boolean juridica = "JURIDICA".equals(natureza);
                String rg = juridica ? "" : ie;
                String ieOut = juridica ? ie : "";
                String tipo = juridica ? "J" : ("ESTRANGEIRO".equals(natureza) ? "E" : "F");
                String obs = "FONE: " + telefones + "\nFAX: " + fax + "\nCONTATO: " + contato;
                String referencia = (praca + " - " + refer).trim();
                int[] ce = cidades.resolve(cdcid);

                try {
                    pst.setString(1, fit(cdcliente, 20));
                    pst.setString(2, fit(razao, 80));
                    pst.setString(3, fit(nome, 80));
                    pst.setString(4, fit(endereco, 80));
                    pst.setString(5, fit(bairro, 45));
                    pst.setString(6, fit(cep, 15));
                    pst.setString(7, fit(cgc, 19));
                    pst.setString(8, fit(rg, 17));
                    pst.setString(9, fit(ieOut, 20));
                    pst.setString(10, tipo);
                    if (data != null) pst.setDate(11, data); else pst.setNull(11, Types.DATE);
                    pst.setString(12, fit(obs, 100));
                    pst.setString(13, fit(referencia, 80));
                    pst.setString(14, fit(email, 100));
                    pst.setString(15, fit(im, 20));
                    pst.setString(16, fit(numero, 10));
                    pst.setString(17, limparTelefone(telefones, 14));
                    pst.setString(18, limparTelefone(fax, 14));
                    pst.setInt(19, ce[0]);
                    pst.setInt(20, ce[0]);
                    pst.setInt(21, ce[1]);
                    pst.setInt(22, ce[1]);
                    pst.setInt(23, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !cdcliente.isEmpty()) mapa.put(cdcliente, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EsystemClienteStep] cdcliente=" + cdcliente + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cdcliente=" + cdcliente + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteEsystem", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback EsystemClienteStep");
    }
}
