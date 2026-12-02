package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.cliente
 * PESSOA onde CLI='S'. CODMUN = IBGE. numero_cartao = PESSOA.CODIGO.
 * RG/IE separados por TIPO ('FÍSICA' → rg, 'JURÍDICA' → ie).
 * Salva mapa PESSOA.CODIGO → cliente.id (para o ReceberStep).
 */
public class AgilizeClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb  = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();
        int cidadeDef  = ctx.getConfig().getCidadeDefaultId();
        int estadoDef  = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<Integer, int[]>    mapaCidade = carregarMapaCidade(my, getNome());
        Map<Integer, String[]> semBridge  = new HashMap<>();

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        Map<Integer, Integer> mapaCliente = new HashMap<>();
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT CODIGO, CNPJ, IE, TIPO, FANTASIA, RAZAO, ENDERECO, NUMERO, COMPLEMENTO, BAIRRO, CEP, " +
                "FONE1, FONE2, CELULAR1, CELULAR2, EMAIL1, EMAIL2, DT_NASC, LIMITE, PAI, MAE, DT_CADASTRO, CODMUN " +
                "FROM PESSOA WHERE CLI = 'S'");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, cpf_cnpj, rg, ie, nome, razao_social, endereco, numero, referencia, bairro, cep, " +
                "obs, email_adi, nascimento_adi, limite_credito, pai_adi, mae_adi, data_cadastro, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod    = rs.getInt("CODIGO");
                String cnpj   = s(rs.getString("CNPJ"));
                String ie     = s(rs.getString("IE"));
                String tipoUp = s(rs.getString("TIPO")).toUpperCase();
                String fanta  = s(rs.getString("FANTASIA"));
                String razao  = s(rs.getString("RAZAO"));
                String nome   = !fanta.isEmpty() ? fanta : razao;
                if (nome.isEmpty()) continue;
                // Pular "CONSUMIDOR FINAL" (venda de balcao): usa o cliente padrao do LC. Como fica
                // fora do mapaCliente, a conta a receber dele tambem nao migra (ReceberStep ignora
                // quem nao esta no mapa). Alinha com a migracao manual (gabarito).
                String nomeUp = nome.toUpperCase();
                if (nomeUp.contains("CONSUMIDOR FINAL") || nomeUp.equals("CONSUMIDOR")) { contarIgnorados(ctx, 1); continue; }
                String end    = s(rs.getString("ENDERECO"));
                String num    = s(rs.getString("NUMERO"));
                String compl  = s(rs.getString("COMPLEMENTO"));
                String bai    = s(rs.getString("BAIRRO"));
                String cep    = s(rs.getString("CEP"));
                String fone1  = s(rs.getString("FONE1"));
                String fone2  = s(rs.getString("FONE2"));
                String cel1   = s(rs.getString("CELULAR1"));
                String cel2   = s(rs.getString("CELULAR2"));
                String email1 = s(rs.getString("EMAIL1"));
                String email2 = s(rs.getString("EMAIL2"));
                Date   dtNasc = safeGetDate(rs, "DT_NASC");
                double limite = clamp(rs.getDouble("LIMITE"));
                String pai    = s(rs.getString("PAI"));
                String mae    = s(rs.getString("MAE"));
                Date   dtCad  = safeGetDate(rs, "DT_CADASTRO");
                String codmun = s(rs.getString("CODMUN"));

                int[] cid = resolverCidade(codmun, semBridge, mapaCidade, cidadeDef, estadoDef);
                String rg     = tipoUp.startsWith("F") ? ie : "";   // FÍSICA → rg
                String ieOut  = tipoUp.startsWith("J") ? ie : "";   // JURÍDICA → ie
                String email  = !email1.isEmpty() ? email1 : email2;
                String obs = "Fone-1: " + fone1 + "\nFone-2: " + fone2 +
                             "\nCel-1: " + cel1 + "\nCel-2: " + cel2 +
                             "\n\nMigracao PRODO: " + stamp;

                try {
                    pst.setInt(1, cod);
                    pst.setString(2, fit(cnpj, 18));
                    pst.setString(3, fit(rg, 20));
                    pst.setString(4, fit(ieOut, 20));
                    pst.setString(5, fit(nome, 200));
                    pst.setString(6, fit(razao, 200));
                    pst.setString(7, fit(end, 100));
                    pst.setString(8, fit(num, 10));
                    pst.setString(9, fit(compl, 100));
                    pst.setString(10, fit(bai, 60));
                    pst.setString(11, fit(cep, 9));
                    pst.setString(12, fit(obs, 255));
                    pst.setString(13, fit(email, 100));
                    if (dtNasc != null) pst.setDate(14, dtNasc); else pst.setNull(14, Types.DATE);
                    pst.setDouble(15, limite);
                    pst.setString(16, fit(pai, 100));
                    pst.setString(17, fit(mae, 100));
                    if (dtCad != null) pst.setDate(18, dtCad); else pst.setNull(18, Types.DATE);
                    pst.setInt(19, cid[0]); pst.setInt(20, cid[0]);
                    pst.setInt(21, cid[1]); pst.setInt(22, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaCliente.put(cod, gk.getInt(1));
                    close(gk); ins++;
                } catch (SQLException e) {
                    LOG.warning("[AgilizeClienteStep] cod=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PESSOA (cli): " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaCliente(mapaCliente);
        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 1_000_000.0 || v < -1_000_000.0) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback AgilizeClienteStep");
    }
}
