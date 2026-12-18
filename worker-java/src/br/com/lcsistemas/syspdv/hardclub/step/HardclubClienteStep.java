package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HARDCLUB {@code funcconv} (beneficiários dos convênios) → {@code lc_sistemas.cliente}.
 *
 * <p><b>A chave é o par {@code (COD_EMPCONV, COD_FUNC)}, não o {@code COD_FUNC}.</b> Medido:
 * 4.683 linhas, 1.462 {@code COD_FUNC} distintos, 714 códigos repetidos em empresas
 * diferentes — e em 712 desses o nome é outro (o código é a matrícula <i>dentro</i> da
 * empresa). Chavear só pelo {@code COD_FUNC} juntaria pessoas diferentes num cliente. O par
 * tem 4.681 valores; os 2 repetidos (00009/…718 e 00011/…322) ficam com a primeira linha.
 *
 * <p>É também o par que o fiado usa: {@code pdvconv (COD_EMPRESA, COD_FUNC)} casa 49 de 49.
 *
 * <p>Dados pobres por natureza do cadastro: CPF real em só 170 (o resto é a máscara vazia
 * {@code ".   .   -"}), CEP/UF/cidade preenchidos em 11, telefone com número em 5. O que é
 * máscara vira vazio — nunca dígito inventado. Os inativos ({@code STATUS_FUNC='I'}, 1.105)
 * entram com {@code ativo=0}: têm histórico de crédito e podem voltar.
 *
 * <p>493 linhas apontam para 5 empresas que não estão em {@code empconv}: o cliente entra
 * mesmo assim, só sem vínculo de convênio.
 */
public class HardclubClienteStep extends StepBase {

    private static final int CLIENTE_FIXOS = 2;
    /** {@code "COD_EMPCONV|COD_FUNC" → cliente.id}. */
    static final String CHAVE_MAPA = "mapaClienteHardclub";
    /** Vínculos para o ConvenioClienteStep: {idCliente, codEmpresa, matricula, limite, ativo}. */
    static final String CHAVE_VINCULOS = "vinculosConvenioHardclub";

    @Override public String getNome() { return "ClienteStep"; }

    static String chave(String codEmpresa, String codFunc) {
        return HcUtil.txt(codEmpresa) + "|" + HcUtil.txt(codFunc);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = "
            + (CLIENTE_FIXOS + 1), "reset AI cliente");

        Map<String, String> nomesConvenio =
            (Map<String, String>) ctx.get(HardclubConvenioStep.CHAVE_NOMES);
        if (nomesConvenio == null) nomesConvenio = new HashMap<String, String>();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        List<Object[]> vinculos = new ArrayList<Object[]>();
        int ins = 0, ign = 0, err = 0, inativos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT COD_EMPCONV, COD_FUNC, RAZ_FUNC, TIPO_FUNC, STATUS_FUNC, "
                + "RG_FUNC, CPF_FUNC, CNPJ_FUNC, IE_FUNC, LOGRA1_FUNC, NUM1_FUNC, BAI1_FUNC, "
                + "CID1_FUNC, UF1_FUNC, CEP1_FUNC, LOGRA2_FUNC, TEL1_FUNC, TEL2_FUNC, "
                + "CON1_FUNC, CREDITO_FUNC, OBS_FUNC, EMAIL_FUNC, SEXO_FUNC, NASC_FUNC, "
                + "INICIO_FUNC FROM " + HcUtil.schema(ctx, or) + ".funcconv "
                + "ORDER BY COD_EMPCONV, COD_FUNC");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, tipo, "
                + "cpf_cnpj, rg, ie, ie_indicador, nascimento_adi, data_cadastro, "
                + "limite_credito, email_adi, sexo_adi, empresa, cep, endereco, numero, "
                + "bairro, referencia, telefone, tel_comercial, obs, ativo, id_cidade, "
                + "id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codEmp = HcUtil.txt(rs.getString("COD_EMPCONV"));
                String codFunc = HcUtil.txt(rs.getString("COD_FUNC"));
                String nome = HcUtil.txt(rs.getString("RAZ_FUNC"));
                String chave = chave(codEmp, codFunc);
                if (codFunc.isEmpty() || nome.isEmpty() || mapa.containsKey(chave)) {
                    ign++; continue;
                }

                String tipo = "J".equalsIgnoreCase(HcUtil.txt(rs.getString("TIPO_FUNC"))) ? "J" : "F";
                String doc = "J".equals(tipo) ? HcUtil.doc(rs.getString("CNPJ_FUNC"))
                                              : HcUtil.doc(rs.getString("CPF_FUNC"));
                String ie = HcUtil.doc(rs.getString("IE_FUNC"));
                boolean ativo = !"I".equalsIgnoreCase(HcUtil.txt(rs.getString("STATUS_FUNC")));
                double limite = numBR(rs, "CREDITO_FUNC");
                int[] cid = HcUtil.cidade(rs.getString("CID1_FUNC"), rs.getString("UF1_FUNC"),
                                          cidadeDef, estadoDef);
                String empresa = nomesConvenio.containsKey(codEmp) ? nomesConvenio.get(codEmp) : "";
                try {
                    pst.setString(1,  fit(codFunc, 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(nome, 80));
                    pst.setString(4,  tipo);
                    pst.setString(5,  fit(doc, 19));
                    pst.setString(6,  fit(HcUtil.txt(rs.getString("RG_FUNC")).replaceAll("[ .\\-]", ""), 17));
                    pst.setString(7,  fit(ie, 20));
                    pst.setString(8,  indicadorIe(null, ie, tipo));
                    pst.setString(9,  HcUtil.data(rs.getString("NASC_FUNC")));
                    pst.setString(10, HcUtil.data(rs.getString("INICIO_FUNC")));
                    pst.setDouble(11, limite);
                    pst.setString(12, fit(HcUtil.txt(rs.getString("EMAIL_FUNC")), 100));
                    pst.setString(13, sexo(rs.getString("SEXO_FUNC")));
                    pst.setString(14, fit(empresa, 100));
                    pst.setString(15, fit(HcUtil.doc(rs.getString("CEP1_FUNC")), 15));
                    pst.setString(16, fit(HcUtil.txt(rs.getString("LOGRA1_FUNC")), 80));
                    pst.setString(17, fit(HcUtil.txt(rs.getString("NUM1_FUNC")), 10));
                    pst.setString(18, fit(HcUtil.txt(rs.getString("BAI1_FUNC")), 45));
                    pst.setString(19, fit(HcUtil.txt(rs.getString("LOGRA2_FUNC")), 80));
                    pst.setString(20, limparTelefone(rs.getString("TEL1_FUNC"), 14));
                    pst.setString(21, limparTelefone(rs.getString("TEL2_FUNC"), 14));
                    pst.setString(22, fit(obs(codEmp, codFunc, rs), 100));
                    pst.setString(23, ativo ? "1" : "0");
                    pst.setInt(24, cid[0]);
                    pst.setInt(25, cid[0]);
                    pst.setInt(26, cid[1]);
                    pst.setInt(27, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        mapa.put(chave, id);
                        vinculos.add(new Object[] {id, codEmp, codFunc, Double.valueOf(limite),
                                                   Boolean.valueOf(ativo)});
                    }
                    close(gk);
                    ins++;
                    if (!ativo) inativos++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cliente " + chave + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
                if ((ins + err) % 1000 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo funcconv: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HardclubClienteStep] " + ins + " clientes (" + inativos + " inativos), "
            + ign + " ignorados (sem nome ou par repetido).");
        ctx.put(CHAVE_MAPA, mapa);
        ctx.put(CHAVE_VINCULOS, vinculos);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Empresa + matrícula de origem e o contato, que não tem campo no LC. */
    private static String obs(String codEmp, String codFunc, ResultSet rs) throws SQLException {
        String contato = HcUtil.txt(rs.getString("CON1_FUNC"));
        String livre = HcUtil.txt(rs.getString("OBS_FUNC"));
        return "CONV " + codEmp + " MAT " + codFunc
            + (contato.isEmpty() ? "" : " | CONTATO: " + contato)
            + (livre.isEmpty() ? "" : " | " + livre);
    }

    /** O LC guarda o sexo por extenso; a origem, em uma letra. */
    static String sexo(String v) {
        String s = HcUtil.txt(v).toUpperCase();
        if (s.startsWith("F")) return "FEMININO";
        if (s.startsWith("M")) return "MASCULINO";
        return "";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
