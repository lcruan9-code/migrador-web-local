package br.com.lcsistemas.syspdv.sicnet.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SICNET (SQL Server dbo.tabcli) → lc_sistemas.cliente
 *
 * <p>SCRIPT.txt (linhas 185-194): controle→numero_cartao, nome,
 * razao_social←IF(length(cgc)=18,nome,''), endereco, endnumero→numero,
 * endcomplemento→referencia, bairro, cep, email→email_adi,
 * cgc→cpf_cnpj, limite_credito←IF(limitecred&gt;1000000,0,limitecred), ie←insc,
 * rg←identidade, nascimento_adi←date(nascimento), cidade+estado por nome+uf,
 * id_pais=34, id_clientecanal=0. Filtro length(trim(nome))&gt;=1.
 *
 * <p>Telefones (padrão HOST-HOTLINE): gravados nos campos próprios via limparTelefone —
 * telefone←telefone, tel_comercial←celular, fax←fax; e o bloco 'TEL:/CEL:/FAX:/CONTATO:'
 * é preservado em obs (histórico; contato não tem campo próprio no destino).
 *
 * <p>Monta ctx["mapaClienteSicnet"]: tabcli.controle (String, = numero_cartao) →
 * cliente.id, consumido pelo ReceberStep (via tabcr1.lkcliente).
 *
 * <p>Obs.: o SCRIPT alarga obs/rg/numero via ALTER; no worker NÃO alteramos schema —
 * usamos fit() ao tamanho atual do banco_novo.sql (obs=100, rg=17, numero=10).
 */
public class SicnetClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        SicnetCidadeResolver cidades = SicnetCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(controle AS VARCHAR(30)) AS controle, nome, cgc, insc, identidade, " +
                "endereco, endnumero, endcomplemento, bairro, cep, telefone, celular, fax, contato, " +
                "email, limitecred, nascimento, cidade, estado " +
                "FROM dbo.tabcli WHERE LEN(LTRIM(RTRIM(ISNULL(nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, endereco, numero, referencia, bairro, cep, obs, " +
                "telefone, tel_comercial, fax, " +
                "email_adi, cpf_cnpj, limite_credito, ie, rg, nascimento_adi, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String controle = s(rs.getString("controle"));
                String nome     = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String cgc      = s(rs.getString("cgc"));
                String insc     = s(rs.getString("insc"));
                String ident    = s(rs.getString("identidade"));
                String endereco = s(rs.getString("endereco"));
                String numero   = s(rs.getString("endnumero"));
                String compl    = s(rs.getString("endcomplemento"));
                String bairro   = s(rs.getString("bairro"));
                String cep      = s(rs.getString("cep"));
                String telefone = s(rs.getString("telefone"));
                String celular  = s(rs.getString("celular"));
                String fax      = s(rs.getString("fax"));
                String contato  = s(rs.getString("contato"));
                String email    = s(rs.getString("email"));
                double limite   = clamp(rs.getDouble("limitecred"));
                Date   nasc     = safeGetDate(rs, "nascimento");
                String cidade   = s(rs.getString("cidade"));
                String estado   = s(rs.getString("estado"));

                // SCRIPT: razao_social = IF(length(cgc)=18, nome, '')  (cgc formatado de PJ tem 18 chars)
                String razao = cgc.length() == 18 ? nome : "";
                // SCRIPT: limitecred > 1000000 → 0
                if (limite > 1000000.0) limite = 0.0;
                // SCRIPT: obs = concat('TEL: ',tel,'\nCEL: ',cel,'\nFAX: ',fax,'\nCONTATO: ',contato)
                String obs = "TEL: " + telefone + "\nCEL: " + celular + "\nFAX: " + fax + "\nCONTATO: " + contato;

                int[] ce = cidades.resolve(cidade, estado);

                try {
                    pst.setString(1, fit(controle, 20));           // numero_cartao
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(razao, 80));
                    pst.setString(4, fit(endereco, 80));
                    pst.setString(5, fit(numero, 10));
                    pst.setString(6, fit(compl, 80));              // referencia
                    pst.setString(7, fit(bairro, 45));
                    pst.setString(8, fit(cep, 15));
                    pst.setString(9, fit(obs, 100));               // obs varchar(100) no schema atual
                    pst.setString(10, limparTelefone(telefone, 14)); // telefone varchar(14)
                    pst.setString(11, limparTelefone(celular, 25));  // tel_comercial varchar(25)
                    pst.setString(12, limparTelefone(fax, 14));      // fax varchar(14)
                    pst.setString(13, fit(email, 100));            // email_adi
                    pst.setString(14, fit(cgc, 19));               // cpf_cnpj
                    pst.setDouble(15, limite);
                    pst.setString(16, fit(insc, 20));              // ie
                    pst.setString(17, fit(ident, 17));             // rg varchar(17) no schema atual
                    if (nasc != null) pst.setDate(18, nasc); else pst.setNull(18, Types.DATE);
                    pst.setInt(19, ce[0]);                         // id_cidade
                    pst.setInt(20, ce[0]);                         // id_cidade2
                    pst.setInt(21, ce[1]);                         // id_estado
                    pst.setInt(22, ce[1]);                         // id_estado2
                    pst.setInt(23, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !controle.isEmpty()) mapa.put(controle, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicnetClienteStep] controle=" + controle + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente controle=" + controle + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tabcli: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteSicnet", mapa);            // controle(String, = numero_cartao) → id (Receber)
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback SicnetClienteStep");
    }
}
