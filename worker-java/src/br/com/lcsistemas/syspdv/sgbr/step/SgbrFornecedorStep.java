package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TFORNECEDOR) → lc_sistemas.fornecedor
 * Salva mapaFornecedorSgbr: controle → id
 *
 * Campos Firebird: controle, razaosocial, nomefantasia, cnpj, cpf, ie,
 *   telefone, celular, sac, email, site, endereco, complemento, bairro, cep,
 *   numero, codigocidadeibge, uf
 */
public class SgbrFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb  = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();
        int cidadeDef  = ctx.getConfig().getCidadeDefaultId();
        int estadoDef  = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor MODIFY COLUMN endereco VARCHAR(93)", "expand endereco");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor MODIFY COLUMN numero   VARCHAR(11)", "expand numero");

        // Mapa IBGE → {id_cidade, id_estado}
        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());

        Map<String, Integer> mapaForn = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT controle, razaosocial, nomefantasia, cnpj, cpf, ie, " +
                "telefone, celular, sac, email, site, " +
                "endereco, complemento, bairro, cep, numero, codigocidadeibge, uf " +
                "FROM TFORNECEDOR WHERE CHAR_LENGTH(TRIM(razaosocial)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor" +
                "(tipo, razao_social, nome, endereco, bairro, cep, cnpj_cpf, ie, " +
                " obs, email_site, numero, id_cidade, id_estado, id_empresa, ativo) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,1,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String controle   = rs.getString(1);
                String razao      = rs.getString(2);
                if (razao == null || razao.trim().isEmpty()) continue;
                String fantasia   = rs.getString(3);
                String cnpj       = rs.getString(4);
                String cpf        = rs.getString(5);
                String ie         = rs.getString(6);
                String tel        = rs.getString(7);
                String cel        = rs.getString(8);
                String sac        = rs.getString(9);
                String email      = rs.getString(10);
                String site       = rs.getString(11);
                String end        = rs.getString(12);
                String comp       = rs.getString(13);
                String bairro     = rs.getString(14);
                String cep        = rs.getString(15);
                String numero     = rs.getString(16);
                int    ibge       = 0;
                try { ibge = rs.getInt(17); } catch (Exception ignored) {}
                String uf         = rs.getString(18);

                // Tipo pelo tamanho do CNPJ: >= 18 chars formatados = J
                String cnpjCpf = (cpf == null || cpf.trim().isEmpty()) ? s(cnpj) : s(cpf);
                String tipo    = (s(cnpj).length() >= 18) ? "J" : "F";

                // Resolve cidade/estado
                int idCidade = cidadeDef, idEstado = estadoDef;
                if (ibge > 0 && mapaCidade.containsKey(ibge)) {
                    int[] cid = mapaCidade.get(ibge);
                    idCidade = cid[0]; idEstado = cid[1];
                } else if (uf != null && !uf.trim().isEmpty() && ibge == 0) {
                    // Fallback por UF
                    int[] cid = buscarCidadePorNomeUf(my, "", uf.trim(), cidadeDef, estadoDef);
                    if (cid != null) { idCidade = cid[0]; idEstado = cid[1]; }
                }

                String nomeForn = (fantasia != null && !fantasia.trim().isEmpty()) ? fantasia.trim() : razao.trim();
                String endFull  = concat(s(end), s(comp), "-");
                String obs      = "TELEFONE: " + s(tel) + "\nCELULAR: " + s(cel) + "\nSAC: " + s(sac) + "\nMIGRACAO SGBR";
                String emailSite = (email != null && !email.trim().isEmpty()) ? email.trim() : s(site);
                String bairroFin = (bairro != null && bairro.length() > 45) ? bairro.substring(0, 45) : s(bairro);

                try {
                    pst.setString(1, tipo);
                    pst.setString(2, razao.trim());
                    pst.setString(3, nomeForn);
                    pst.setString(4, endFull);
                    pst.setString(5, bairroFin);
                    pst.setString(6, s(cep));
                    pst.setString(7, cnpjCpf);
                    pst.setString(8, s(ie));
                    pst.setString(9, obs);
                    pst.setString(10, emailSite);
                    pst.setString(11, s(numero));
                    pst.setInt(12, idCidade);
                    pst.setInt(13, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && controle != null)
                        mapaForn.put(controle.trim(), gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgbrFornecedorStep] " + s(controle) + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TFORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.put("mapaFornecedorSgbr", mapaForn);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private int[] buscarCidadePorNomeUf(Connection my, String cidade, String uf,
                                         int cidadeDef, int estadoDef) {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, e.id FROM lc_sistemas.cidades c " +
                "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf " +
                "WHERE e.uf = '" + uf.replace("'","''") + "' LIMIT 1");
            if (rs.next()) return new int[]{rs.getInt(1), rs.getInt(2)};
        } catch (SQLException ignored) {}
        finally { close(rs); close(st); }
        return null;
    }

    private static String s(String v)  { return v != null ? v.trim() : ""; }
    private static String concat(String a, String b, String sep) {
        if (a.isEmpty()) return b;
        if (b.isEmpty()) return a;
        return a + sep + b;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback SgbrFornecedorStep");
    }
}
