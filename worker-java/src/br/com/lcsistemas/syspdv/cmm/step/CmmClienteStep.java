package br.com.lcsistemas.syspdv.cmm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * CMM SISTEMAS (SQL Server dbo.Clientes) → lc_sistemas.cliente
 *
 * <p>SCRIPT: source onde {@code length(trim(Nome))>=1}. numero_cartao=CodCli;
 * razao_social=IF(TipoPessoa='J',Nome,''); rg=IF(TipoPessoa='F',IE,''); ie=IF(TipoPessoa='J',IE,'')
 * — o SCRIPT guarda a mesma coluna IE de origem em rg ou ie conforme o tipo (não há RG próprio
 * na origem); cpf_cnpj=IF(CNPJ IS NULL,CPF,CNPJ); limite_credito=IF(LimiteCompra&gt;1000000,100000,
 * LimiteCompra); tipo=TipoPessoa (repassado direto, sem inferir por tamanho de documento);
 * apelido_adi=IF(len(Fantasia)&gt;20,substr(Fantasia,1,20),Fantasia); id_pais=34, id_clientecanal=0,
 * id_empresa=1. id_cidade/id_estado por IBGE (CodMun) via {@link CmmCidadeResolver}.
 *
 * <p><b>Telefones nos campos próprios</b> (regra da casa — MEMORIA_MIGRACAO.md §4): telefone←Telefone,
 * tel_comercial←Celular, fax não existe neste INSERT (ausente da lista de colunas do SCRIPT para
 * cliente). Monta ctx["mapaClienteCmm"]: CodCli → cliente.id (consumido pelo ReceberStep).
 */
public class CmmClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        CmmCidadeResolver cidades = CmmCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CodCli, Nome, TipoPessoa, DataCadastro, Endereco, Complemento, Bairro, " +
                "Telefone, Celular, CEP, IE, CNPJ, CPF, DataNascimento, Email, LimiteCompra, " +
                "Fantasia, Numero, Ativo, IndIEDest, IM, CodMun " +
                "FROM dbo.Clientes WHERE LEN(LTRIM(RTRIM(ISNULL(Nome,'')))) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, data_cadastro, endereco, referencia, bairro, " +
                "telefone, tel_comercial, obs, cep, rg, ie, cpf_cnpj, nascimento_adi, email_adi, " +
                "limite_credito, tipo, apelido_adi, numero, ativo, ie_indicador, im, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?, ?,?,?,?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String codCli = s(rs.getString("CodCli"));
                String nome = s(rs.getString("Nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String tipoPessoa = s(rs.getString("TipoPessoa")).toUpperCase();
                Date dataCad = safeGetDate(rs, "DataCadastro");
                String endereco = s(rs.getString("Endereco"));
                String complemento = s(rs.getString("Complemento"));
                String bairro = s(rs.getString("Bairro"));
                String telefone = s(rs.getString("Telefone"));
                String celular = s(rs.getString("Celular"));
                String cep = s(rs.getString("CEP"));
                String ie = s(rs.getString("IE"));
                String cnpj = rs.getString("CNPJ");
                String cpf = s(rs.getString("CPF"));
                Date nascimento = safeGetDate(rs, "DataNascimento");
                String email = s(rs.getString("Email"));
                double limite = clamp(numBR(rs, "LimiteCompra"));
                String fantasia = s(rs.getString("Fantasia"));
                String numero = s(rs.getString("Numero"));
                boolean ativo = rs.getBoolean("Ativo");
                String indIeDest = s(rs.getString("IndIEDest"));
                String im = s(rs.getString("IM"));
                Integer codMun = getIntObj(rs, "CodMun");

                boolean juridica = "J".equals(tipoPessoa);
                String razaoSocial = juridica ? nome : "";
                String rg = !juridica ? ie : "";
                String ieOut = juridica ? ie : "";
                String cpfCnpj = (cnpj == null || cnpj.trim().isEmpty()) ? cpf : cnpj.trim();
                double limiteCred = limite > 1000000 ? 100000 : limite;
                String apelido = fantasia.length() > 20 ? fantasia.substring(0, 20) : fantasia;
                int[] ce = cidades.resolve(codMun);

                try {
                    int i = 1;
                    pst.setString(i++, fit(codCli, 20));
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razaoSocial, 80));
                    if (dataCad != null) pst.setDate(i++, dataCad); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(endereco, 80));
                    pst.setString(i++, fit(complemento, 80));
                    pst.setString(i++, fit(bairro, 45));
                    pst.setString(i++, limparTelefone(telefone, 14));
                    pst.setString(i++, limparTelefone(celular, 14));
                    pst.setString(i++, "MIGRACAO CMM SISTEMAS: " + agora);
                    pst.setString(i++, fit(cep, 15));
                    pst.setString(i++, fit(rg, 17));
                    pst.setString(i++, fit(ieOut, 20));
                    pst.setString(i++, fit(cpfCnpj, 19));
                    if (nascimento != null) pst.setDate(i++, nascimento); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(email.toLowerCase(), 100));
                    pst.setDouble(i++, limiteCred);
                    pst.setString(i++, fit(tipoPessoa, 1));
                    pst.setString(i++, fit(apelido, 20));
                    pst.setString(i++, fit(numero, 10));
                    pst.setString(i++, ativo ? "1" : "0");
                    pst.setString(i++, fit(indIeDest, 1));
                    pst.setString(i++, fit(im, 30));
                    pst.setInt(i++, ce[0]);
                    pst.setInt(i++, ce[0]);
                    pst.setInt(i++, ce[1]);
                    pst.setInt(i++, ce[1]);
                    pst.setInt(i++, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codCli.isEmpty()) mapa.put(codCli, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CmmClienteStep] CodCli=" + codCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente CodCli=" + codCli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteCmm", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback CmmClienteStep");
    }
}
