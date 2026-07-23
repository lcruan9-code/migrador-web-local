package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ACMIL (Firebird TB_FORNECEDOR) → lc_sistemas.fornecedor
 *
 * <p>ORIGEM: {@code TB_FORNECEDOR(COD, RAZSOC, NOME, CGC, CPF, TIPOPJPF, ENDERECO, NUMERO,
 * COMPLEMENTO, CODCEP, CODBAI, CODCID, INSCEST, IND_IE, FONE, FONE2, FAX, EMAIL, CONTATO,
 * OBS, EXCLUIDO)}. Filtro {@code COALESCE(EXCLUIDO,'') <> '*'}.
 * CGC/CPF/CODCEP mascarados → {@code extrairNumeros}. Telefones nos campos próprios.
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code fornecedor(cnpj_cpf, ie, tipo,
 * nome, razao_social, endereco, numero, bairro, cep, email_site, fone, fax, obs, id_cidade,
 * id_estado, id_empresa)}.
 *
 * <p>Mapeamento de nomes: {@code razao_social} = RAZSOC (razão social); {@code nome} = NOME
 * (fantasia) com fallback RAZSOC. FONE2 (2º telefone, sem campo próprio no fornecedor) e
 * CONTATO vão para {@code obs}. Cidade/estado por IBGE via {@link AcmilCidadeResolver}.
 *
 * <p>Monta ctx["mapaFornecedorAcmil"]: TB_FORNECEDOR.COD (Integer) → fornecedor.id
 * (consumido pelo ProdutoStep via TB_PRODUTO_FORNECEDOR).
 */
public class AcmilFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        AcmilCidadeResolver cidades = AcmilCidadeResolver.carregar(
            fb, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD, RAZSOC, NOME, CGC, CPF, TIPOPJPF, ENDERECO, NUMERO, COMPLEMENTO, CODCEP, " +
                "CODBAI, CODCID, INSCEST, IND_IE, FONE, FONE2, FAX, EMAIL, CONTATO, OBS " +
                "FROM TB_FORNECEDOR WHERE COALESCE(EXCLUIDO,'') <> '*'");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "cnpj_cpf, ie, tipo, nome, razao_social, endereco, numero, bairro, cep, email_site, " +
                "fone, fax, obs, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("COD");
                String razsoc = s(rs.getString("RAZSOC"));
                String fantasia = s(rs.getString("NOME"));
                String nome = !fantasia.isEmpty() ? fantasia : razsoc;
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String cgc = extrairNumeros(s(rs.getString("CGC")));
                String cpf = extrairNumeros(s(rs.getString("CPF")));
                String cnpjCpf = !cgc.isEmpty() ? cgc : cpf;
                String tipo = tipoJF(s(rs.getString("TIPOPJPF")), cnpjCpf);
                String ie = s(rs.getString("INSCEST"));
                String endereco = s(rs.getString("ENDERECO"));
                String numero = s(rs.getString("NUMERO"));
                String cep = extrairNumeros(s(rs.getString("CODCEP")));
                String email = s(rs.getString("EMAIL"));
                String fone = s(rs.getString("FONE"));
                String fone2 = s(rs.getString("FONE2"));
                String fax = s(rs.getString("FAX"));
                String contato = s(rs.getString("CONTATO"));
                String obsOrig = s(rs.getString("OBS"));
                Integer codCid = getIntObj(rs, "CODCID");
                Integer codBai = getIntObj(rs, "CODBAI");

                String bairro = cidades.bairro(codCid, codBai);
                int[] ce = cidades.resolve(codCid);

                StringBuilder obs = new StringBuilder();
                if (!obsOrig.isEmpty()) obs.append(obsOrig);
                if (!contato.isEmpty()) obs.append(obs.length() > 0 ? " | " : "").append("CONTATO: ").append(contato);
                if (!fone2.isEmpty())   obs.append(obs.length() > 0 ? " | " : "").append("FONE2: ").append(fone2);
                if (obs.length() > 0)   obs.append(" | ");
                obs.append("MIGRACAO ACMIL");

                try {
                    pst.setString(1, fit(cnpjCpf, 19));
                    pst.setString(2, fit(ie, 20));
                    pst.setString(3, tipo);
                    pst.setString(4, fit(nome, 80));
                    pst.setString(5, fit(razsoc, 80));
                    pst.setString(6, fit(endereco, 80));
                    pst.setString(7, fit(numero, 10));
                    pst.setString(8, fit(bairro, 45));
                    pst.setString(9, fit(cep, 20));
                    pst.setString(10, fit(email, 80));
                    pst.setString(11, limparTelefone(fone, 14));
                    pst.setString(12, limparTelefone(fax, 14));
                    pst.setString(13, obs.toString());
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AcmilFornecedorStep] COD=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor COD=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_FORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorAcmil", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** 'J'/'F' a partir de TIPOPJPF; fallback pelo tamanho do documento (>=14 díg = J). */
    private static String tipoJF(String tp, String doc) {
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback AcmilFornecedorStep");
    }
}
