package br.com.lcsistemas.syspdv.nortesys.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NORTESYS (SQL Server {@code dbo.clientes}) → {@code lc_sistemas.cliente}
 *
 * <p>SCRIPT (bloco CLIENTE), {@code where codigo &lt;&gt; 0}:
 * <pre>
 *   0, codigo, IF(nome='',upper(razao),upper(nome)), IF(jf='J',upper(razao),''),
 *   formatar_telefone(fone,63), formatar_telefone(fone2,63), formatar_telefone(celular,63),
 *   jf, concat("FONE1 :"...,"OBS :",'MIGRAÇÃO'), email, endereco, cep, bairro,
 *   if(jf='J', ins_rg, ''), if(jf='F', ins_rg, ''), cgc_cpf, n_pai, n_mae, date(data_cad),
 *   conjuge, limite_cr, rg_conj, cpf_conj, numero_end, contribui_icms,
 *   id_cidade, id_cidade, id_estado, id_estado, 34, 1, 1
 * </pre>
 * Note a ordem do script: {@code telefone←fone}, {@code tel_comercial←fone2} e
 * {@code fax←celular} (o {@code fax} da origem só aparece no bloco de observações) —
 * implementado assim, posição por posição, com {@code limparTelefone} nos três (regra da
 * casa: telefone SEMPRE em campo próprio).
 *
 * <p>Depois do INSERT o script limpa o documento:
 * {@code replace(cpf_cnpj, "'", "")} e {@code replace(cpf_cnpj, ".", "")} — feito aqui já na
 * gravação.
 *
 * <p><b>obs.</b> O script roda {@code alter table cliente modify column obs varchar(255)} para
 * caber o bloco; o worker não altera o schema do destino (banco_novo.sql: {@code varchar(100)}).
 * Montamos o MESMO bloco, na MESMA ordem, omitindo os itens vazios, e ajustamos para 100 —
 * assim o que sobrevive ao limite é dado de verdade (FONE3/CONTATO, que não têm campo próprio
 * no LC) em vez de rótulos vazios.
 *
 * <p><b>CONSUMIDOR FINAL não migra</b> (regra da casa): o LC já tem o cliente de balcão
 * próprio, e o duplicado ainda arrastaria as contas a receber dele.
 *
 * <p>Monta ctx["mapaClienteNortesys"]: {@code clientes.codigo → cliente.id}, usado pelo
 * {@link NortesysReceberStep}. O script resolvia isso gravando o id de origem direto em
 * {@code id_cliente} e remendando dois casos à mão
 * ({@code CASE credor WHEN 1 THEN 2690 WHEN 2 THEN 2689}), porque os ids 1 e 2 do destino são
 * reservados; o mapa dispensa o remendo.
 */
public class NortesysClienteStep extends StepBase {

    /** Balcão: não migra (o LC já tem o dele). */
    private static final String[] CONSUMIDOR = { "CONSUMIDOR FINAL", "CONSUMIDOR" };

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        NortesysCidadeResolver cidades = new NortesysCidadeResolver(my);
        int cidDef = ctx.getConfig().getCidadeDefaultId();
        int estDef = ctx.getConfig().getEstadoDefaultId();

        Set<String> cols = probeColumns(ms, "dbo.clientes");

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT " + NortesysCol.txt(cols, "c", "codigo", 50)
                + ", "    + NortesysCol.txt(cols, "c", "nome", 120)
                + ", "    + NortesysCol.txt(cols, "c", "razao", 120)
                + ", "    + NortesysCol.txt(cols, "c", "jf", 5)
                + ", "    + NortesysCol.txt(cols, "c", "fone", 40)
                + ", "    + NortesysCol.txt(cols, "c", "fone2", 40)
                + ", "    + NortesysCol.txt(cols, "c", "fone3", 40)
                + ", "    + NortesysCol.txt(cols, "c", "celular", 40)
                + ", "    + NortesysCol.txt(cols, "c", "fax", 40)
                + ", "    + NortesysCol.txt(cols, "c", "contato", 80)
                + ", "    + NortesysCol.txt(cols, "c", "email", 120)
                + ", "    + NortesysCol.txt(cols, "c", "endereco", 120)
                + ", "    + NortesysCol.txt(cols, "c", "cep", 20)
                + ", "    + NortesysCol.txt(cols, "c", "bairro", 60)
                + ", "    + NortesysCol.txt(cols, "c", "ins_rg", 30)
                + ", "    + NortesysCol.txt(cols, "c", "cgc_cpf", 30)
                + ", "    + NortesysCol.txt(cols, "c", "n_pai", 120)
                + ", "    + NortesysCol.txt(cols, "c", "n_mae", 120)
                + ", "    + NortesysCol.data(cols, "c", "data_cad")
                + ", "    + NortesysCol.txt(cols, "c", "conjuge", 120)
                + ", "    + NortesysCol.txt(cols, "c", "limite_cr", 40)
                + ", "    + NortesysCol.txt(cols, "c", "rg_conj", 30)
                + ", "    + NortesysCol.txt(cols, "c", "cpf_conj", 30)
                + ", "    + NortesysCol.txt(cols, "c", "numero_end", 20)
                + ", "    + NortesysCol.txt(cols, "c", "contribui_icms", 10)
                + ", "    + NortesysCol.txt(cols, "c", "cidade", 80)
                + ", "    + NortesysCol.txt(cols, "c", "estado", 10)
                + " FROM dbo.clientes c");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente("
                + "id_clientecanal, numero_cartao, nome, razao_social, telefone, tel_comercial, "
                + "fax, tipo, obs, email_adi, endereco, cep, bairro, ie, rg, cpf_cnpj, "
                + "pai_adi, mae_adi, data_cadastro, conjuje, limite_credito, rg_conj, cpf_conj, "
                + "numero, ie_indicador, id_cidade, id_cidade2, id_estado, id_estado2, "
                + "id_pais, id_empresa, ativo) "
                + "VALUES (0, ?,?,?,?,?,?,?,?, ?,?,?,?,?,?,?,?, ?,?,?,?,?,?,?,?, ?,?,?,?, 34, 1, '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = NortesysCol.chave(rs.getString("codigo"));
                // SCRIPT: where codigo <> 0
                if (codigo.isEmpty() || "0".equals(codigo)) { ign++; continue; }

                String nomeOrig = NortesysCol.s(rs.getString("nome"));
                String razao    = NortesysCol.s(rs.getString("razao"));
                String jf       = NortesysCol.s(rs.getString("jf"));
                String fone     = NortesysCol.s(rs.getString("fone"));
                String fone2    = NortesysCol.s(rs.getString("fone2"));
                String fone3    = NortesysCol.s(rs.getString("fone3"));
                String celular  = NortesysCol.s(rs.getString("celular"));
                String fax      = NortesysCol.s(rs.getString("fax"));
                String contato  = NortesysCol.s(rs.getString("contato"));
                String email    = NortesysCol.s(rs.getString("email"));
                String endereco = NortesysCol.s(rs.getString("endereco"));
                String cep      = NortesysCol.s(rs.getString("cep"));
                String bairro   = NortesysCol.s(rs.getString("bairro"));
                String insRg    = NortesysCol.s(rs.getString("ins_rg"));
                String cgcCpf   = NortesysCol.s(rs.getString("cgc_cpf"));
                String nPai     = NortesysCol.s(rs.getString("n_pai"));
                String nMae     = NortesysCol.s(rs.getString("n_mae"));
                Date   dataCad  = safeGetDate(rs, "data_cad");
                String conjuge  = NortesysCol.s(rs.getString("conjuge"));
                double limiteCr = NortesysCol.clamp(numBR(rs, "limite_cr"));
                String rgConj   = NortesysCol.s(rs.getString("rg_conj"));
                String cpfConj  = NortesysCol.s(rs.getString("cpf_conj"));
                String numero   = NortesysCol.s(rs.getString("numero_end"));
                String contrib  = NortesysCol.s(rs.getString("contribui_icms"));
                String cidade   = NortesysCol.s(rs.getString("cidade"));
                String estado   = NortesysCol.s(rs.getString("estado"));

                // SCRIPT: IF(nome = '', upper(razao), upper(nome))
                String nome = (nomeOrig.isEmpty() ? razao : nomeOrig).toUpperCase();
                if (ehConsumidorFinal(nome)) { ign++; continue; }

                boolean pj = "J".equalsIgnoreCase(jf);
                String razaoSocial = pj ? razao.toUpperCase() : "";
                String ie = pj ? insRg : "";
                String rg = "F".equalsIgnoreCase(jf) ? insRg : "";

                // SCRIPT: replace(cpf_cnpj, "'", "") + replace(cpf_cnpj, ".", "")
                String cpfCnpj = cgcCpf.replace("'", "").replace(".", "");

                String obs = montarObs(fone, fone2, fone3, celular, fax, contato);
                int[] ce = cidades.resolver(cidade, estado, cidDef, estDef);

                try {
                    pst.setString(1,  fit(codigo, 20));                  // numero_cartao
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(razaoSocial, 80));
                    pst.setString(4,  limparTelefone(fone, 14));         // telefone
                    pst.setString(5,  limparTelefone(fone2, 25));        // tel_comercial
                    pst.setString(6,  limparTelefone(celular, 14));      // fax (ordem do SCRIPT)
                    pst.setString(7,  fit(jf, 1));                       // tipo
                    pst.setString(8,  fit(obs, 100));
                    pst.setString(9,  fit(email, 100));
                    pst.setString(10, fit(endereco, 80));
                    pst.setString(11, fit(cep, 15));
                    pst.setString(12, fit(bairro, 45));
                    pst.setString(13, fit(ie, 20));
                    pst.setString(14, fit(rg, 17));
                    pst.setString(15, fit(cpfCnpj, 19));
                    pst.setString(16, fit(nPai, 100));
                    pst.setString(17, fit(nMae, 100));
                    if (dataCad != null) pst.setDate(18, dataCad); else pst.setNull(18, Types.DATE);
                    pst.setString(19, fit(conjuge, 100));
                    pst.setDouble(20, limiteCr);
                    pst.setString(21, fit(rgConj, 14));
                    pst.setString(22, fit(cpfConj, 19));
                    pst.setString(23, fit(numero, 10));
                    pst.setString(24, fit(contrib, 2));                  // ie_indicador
                    pst.setInt(25, ce[0]);                               // id_cidade
                    pst.setInt(26, ce[0]);                               // id_cidade2
                    pst.setInt(27, ce[1]);                               // id_estado
                    pst.setInt(28, ce[1]);                               // id_estado2
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NortesysClienteStep] cliente codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteNortesys", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Bloco de observações do SCRIPT, na mesma ordem, sem os itens vazios (coluna varchar(100)). */
    private static String montarObs(String fone, String fone2, String fone3,
                                    String celular, String fax, String contato) {
        List<String> partes = new ArrayList<>();
        if (!fone.isEmpty())    partes.add("FONE1 :" + fone);
        if (!fone2.isEmpty())   partes.add("FONE2 :" + fone2);
        if (!fone3.isEmpty())   partes.add("FONE3 :" + fone3);
        if (!celular.isEmpty()) partes.add("CELULAR :" + celular);
        if (!fax.isEmpty())     partes.add("FAX :" + fax);
        if (!contato.isEmpty()) partes.add("CONTATO :" + contato);
        partes.add("OBS :MIGRACAO");

        StringBuilder sb = new StringBuilder();
        for (String p : partes) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(p);
        }
        return sb.toString();
    }

    private static boolean ehConsumidorFinal(String nomeUpper) {
        for (String c : CONSUMIDOR) if (c.equals(nomeUpper)) return true;
        return false;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
                   "rollback NortesysClienteStep");
    }
}
