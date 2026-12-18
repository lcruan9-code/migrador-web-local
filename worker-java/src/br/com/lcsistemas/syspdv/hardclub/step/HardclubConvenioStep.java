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
 * HARDCLUB {@code empconv} (empresas conveniadas) → {@code lc_sistemas.convenio}.
 *
 * <p>No HARDCLUB não existe cliente avulso: quem compra a prazo é o <b>funcionário</b>
 * ({@code funcconv}) de uma <b>empresa conveniada</b> ({@code empconv}), e o fiado é cobrado
 * da empresa. É o mesmo modelo do HOS: a empresa vira convênio, o funcionário vira cliente,
 * e o {@code conveniocliente} amarra os dois.
 *
 * <p>40 linhas, todas pessoa jurídica (TIPO J), 37 ativas e 3 inativas. O código
 * {@code 00041} aparece duas vezes (filial {@code 02} e {@code N}); fica a da filial 02,
 * que é a única filial do cadastro de produtos. CNPJ é máscara vazia em 7.
 */
public class HardclubConvenioStep extends StepBase {

    static final String CHAVE_MAPA = "mapaConvenioHardclub";
    /** Nome da empresa por código — o ClienteStep grava em cliente.empresa. */
    static final String CHAVE_NOMES = "mapaConvenioNomeHardclub";

    @Override public String getNome() { return "ConvenioStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.convenio");
        execIgnore(my, "ALTER TABLE lc_sistemas.convenio AUTO_INCREMENT = 1",
            "reset AI convenio");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Map<String, String> nomes = new HashMap<String, String>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            // Filial 02 primeiro: no código repetido, ela é a que fica.
            rs = st.executeQuery("SELECT TRIM(COD_CLIENTE) AS COD, RAZ_CLIENTE, STATUS_CLIENTE, "
                + "CPF_CLIENTE, CNPJ_CLIENTE, IE_CLIENTE, LOGRA1_CLIENTE, NUM1_CLIENTE, "
                + "BAI1_CLIENTE, CID1_CLIENTE, UF1_CLIENTE, CEP1_CLIENTE, TEL1_CLIENTE, "
                + "TEL2_CLIENTE, CON1_CLIENTE, EMAIL_CLIENTE, OBS_CLIENTE "
                + "FROM " + HcUtil.schema(ctx, or) + ".empconv "
                + "ORDER BY COD_CLIENTE, CASE WHEN COD_FILIAL = '02' THEN 0 ELSE 1 END");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.convenio(id_empresa, id_estado, id_cidade, tipo, "
                + "cnpj_cpf, ie, nome, endereco, razao_social, complemento, numero, bairro, "
                + "cep, fone1, fone2, email, obs, ativo) "
                + "VALUES (" + ID_EMPRESA + ",?,?,?,?,?,?,?,?,NULL,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod = HcUtil.txt(rs.getString("COD"));
                String nome = HcUtil.txt(rs.getString("RAZ_CLIENTE"));
                if (cod.isEmpty() || nome.isEmpty() || mapa.containsKey(cod)) { ign++; continue; }

                String cnpj = HcUtil.doc(rs.getString("CNPJ_CLIENTE"));
                String doc = !cnpj.isEmpty() ? cnpj : HcUtil.doc(rs.getString("CPF_CLIENTE"));
                int[] cid = HcUtil.cidade(rs.getString("CID1_CLIENTE"),
                                          rs.getString("UF1_CLIENTE"), cidadeDef, estadoDef);
                String contato = HcUtil.txt(rs.getString("CON1_CLIENTE"));
                String obs = "COD HARDCLUB: " + cod
                    + (contato.isEmpty() ? "" : " | CONTATO: " + contato)
                    + (HcUtil.txt(rs.getString("OBS_CLIENTE")).isEmpty() ? ""
                        : " | " + HcUtil.txt(rs.getString("OBS_CLIENTE")));
                try {
                    pst.setInt(1,     cid[1]);
                    pst.setInt(2,     cid[0]);
                    pst.setString(3,  doc.length() == 11 ? "F" : "J");
                    pst.setString(4,  fit(doc, 20));
                    pst.setString(5,  fit(HcUtil.doc(rs.getString("IE_CLIENTE")), 20));
                    pst.setString(6,  fit(nome, 120));
                    pst.setString(7,  fit(HcUtil.txt(rs.getString("LOGRA1_CLIENTE")), 120));
                    pst.setString(8,  fit(nome, 120));
                    pst.setString(9,  fit(HcUtil.txt(rs.getString("NUM1_CLIENTE")), 20));
                    pst.setString(10, fit(HcUtil.txt(rs.getString("BAI1_CLIENTE")), 60));
                    pst.setString(11, fit(HcUtil.doc(rs.getString("CEP1_CLIENTE")), 20));
                    pst.setString(12, limparTelefone(rs.getString("TEL1_CLIENTE"), 20));
                    pst.setString(13, limparTelefone(rs.getString("TEL2_CLIENTE"), 20));
                    pst.setString(14, fit(HcUtil.txt(rs.getString("EMAIL_CLIENTE")), 80));
                    pst.setString(15, obs);
                    pst.setString(16, "I".equalsIgnoreCase(HcUtil.txt(rs.getString("STATUS_CLIENTE")))
                                      ? "0" : "1");
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    nomes.put(cod, nome);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "convenio " + cod + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo empconv: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        ctx.put(CHAVE_NOMES, nomes);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.convenio",
            "rollback convenio");
    }
}
