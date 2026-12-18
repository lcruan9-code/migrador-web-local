package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * HARDCLUB {@code fornecedores} → {@code lc_sistemas.fornecedor}.
 *
 * <p>134 fornecedores, códigos únicos, todos com CNPJ (132 formatados, 2 malformados) e
 * nenhum CPF. Cidade por nome + UF (não há IBGE). O telefone vem com o prefixo literal
 * {@code "(0xx)"} em 107 — o {@code limparTelefone} tira; os 45 que são só o prefixo ficam
 * vazios. O contato ({@code CON1_FORNEC}) não tem campo próprio e vai na obs.
 *
 * <p>O mapa {@code COD_FORNEC → id} alimenta o PagarStep ({@code duplicatas.FORNEC}).
 */
public class HardclubFornecedorStep extends StepBase {

    private static final int FORNECEDOR_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaFornecedorHardclub";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
            + (FORNECEDOR_FIXOS + 1), "reset AI fornecedor");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT TRIM(COD_FORNEC) AS COD, RAZ_FORNEC, TIPO_FORNEC, "
                + "CPF_FORNEC, CNPJ_FORNEC, IE_FORNEC, RG_FORNEC, LOGRA1_FORNEC, NUM1_FORNEC, "
                + "BAI1_FORNEC, CID1_FORNEC, UF1_FORNEC, CEP1_FORNEC, TEL1_FORNEC, "
                + "CON1_FORNEC, RAM1_FORNEC FROM " + HcUtil.schema(ctx, or) + ".fornecedores "
                + "ORDER BY COD_FORNEC");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, tipo, cnpj_cpf, ie, "
                + "endereco, numero, bairro, cep, fone, fax, email_site, obs, ativo, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,'','',?,'1',?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod = HcUtil.txt(rs.getString("COD"));
                String nome = HcUtil.txt(rs.getString("RAZ_FORNEC"));
                if (cod.isEmpty() || nome.isEmpty() || mapa.containsKey(cod)) { ign++; continue; }

                String cnpj = HcUtil.doc(rs.getString("CNPJ_FORNEC"));
                String cpf = HcUtil.doc(rs.getString("CPF_FORNEC"));
                String doc = !cnpj.isEmpty() ? cnpj : cpf;
                String tipo = doc.length() == 11 ? "F" : "J";
                int[] cid = HcUtil.cidade(rs.getString("CID1_FORNEC"),
                                          rs.getString("UF1_FORNEC"), cidadeDef, estadoDef);
                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  tipo);
                    pst.setString(4,  fit(doc, 19));
                    pst.setString(5,  fit(HcUtil.doc(rs.getString("IE_FORNEC")), 20));
                    pst.setString(6,  fit(HcUtil.txt(rs.getString("LOGRA1_FORNEC")), 80));
                    pst.setString(7,  fit(HcUtil.txt(rs.getString("NUM1_FORNEC")), 10));
                    pst.setString(8,  fit(HcUtil.txt(rs.getString("BAI1_FORNEC")), 45));
                    pst.setString(9,  fit(HcUtil.doc(rs.getString("CEP1_FORNEC")), 20));
                    pst.setString(10, limparTelefone(rs.getString("TEL1_FORNEC"), 14));
                    pst.setString(11, obs(rs));
                    pst.setInt(12, cid[0]);
                    pst.setInt(13, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "fornecedor " + cod + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedores: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Código de origem + contato e ramal, que não têm coluna no LC. */
    private static String obs(ResultSet rs) throws SQLException {
        StringBuilder sb = new StringBuilder("COD HARDCLUB: ").append(HcUtil.txt(rs.getString("COD")));
        String contato = HcUtil.txt(rs.getString("CON1_FORNEC"));
        String ramal = HcUtil.txt(rs.getString("RAM1_FORNEC"));
        if (!contato.isEmpty()) sb.append(" | CONTATO: ").append(contato);
        if (!ramal.isEmpty()) sb.append(" | RAMAL: ").append(ramal);
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
