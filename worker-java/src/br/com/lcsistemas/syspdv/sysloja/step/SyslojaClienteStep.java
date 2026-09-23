package br.com.lcsistemas.syspdv.sysloja.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SYS LOJA / TK2000 ({@code clientes}) → {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.cliente(numero_cartao, nome, razao_social,
 * telefone, obs, limite_credito, data_Cadastro, endereco, numero, referencia, bairro, cep,
 * cpf_cnpj, ie, im, rg, nascimento_adi, email_adi, pai_adi, mae_adi, id_cidade, id_cidade2,
 * id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) ... where
 * length(trim(nomcli))>=1}, com {@code razao_social} só quando há CNPJ e
 * {@code cpf_cnpj = if(length(trim(cpf))>=1, cpf, cnpj)}.
 *
 * <p><b>Telefone vai nos campos próprios.</b> O script formata o celular em
 * {@code cliente.telefone} e empilha residencial/comercial/celular/fax dentro da {@code obs}.
 * Aqui cada telefone vai no seu campo: residencial (ou o celular, quando não há residencial)
 * em {@code telefone}, comercial em {@code tel_comercial}, fax em {@code fax}. A obs — que no
 * destino tem só 100 caracteres — fica com o que sobra.
 *
 * <p><b>Balcão não migra.</b> O cliente "CONSUMIDOR FINAL" é o do LC, criado na instalação;
 * migrar o da origem duplicaria o balcão.
 *
 * <p>Deixa {@code ctx.mapaCliente} ({@code CodCli → cliente.id}) para o ReceberStep — no lugar
 * do {@code update duplrece ... inner join cliente on c.numero_cartao = r.codcli} do script.
 */
public class SyslojaClienteStep extends StepBase {

    /** O LC já nasce com 2 clientes de sistema (o balcão entre eles). */
    private static final int CLIENTES_FIXOS = 2;

    /** Nomes de balcão que não entram (o LC já tem o seu). */
    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT CodCli, NomCli, RazSoc, TelRes, TelCom, TelCel, TelCel2, TelFax, LimCre, "
                + "DataCadastro, Rua, Numero, Comple, Bairro, cMunic, Cep, Cpf, Cnpj, InscEst, "
                + "InscMunic, Rg, DtNascto, email, NomePai, NomeMae, Contato "
                + "FROM " + SyslojaEsquema.tabela(ctx, origem, "clientes"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, telefone, "
                + "tel_comercial, fax, obs, limite_credito, data_cadastro, endereco, numero, "
                + "referencia, bairro, cep, cpf_cnpj, ie, im, rg, nascimento_adi, email_adi, "
                + "pai_adi, mae_adi, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, "
                + "id_clientecanal, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = txt(rs.getString("NomCli"));
                if (nome.isEmpty()) { ign++; continue; }        // SCRIPT: length(trim(nomcli))>=1
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                Integer codCli = toIntOrNull(rs.getString("CodCli"));
                String cpf  = txt(rs.getString("Cpf"));
                String cnpj = txt(rs.getString("Cnpj"));
                String doc  = !cpf.isEmpty() ? cpf : cnpj;                 // SCRIPT
                String razao = !cnpj.isEmpty() ? txt(rs.getString("RazSoc")) : "";

                String telRes  = rs.getString("TelRes");
                String telCom  = rs.getString("TelCom");
                String telCel  = rs.getString("TelCel");
                String telCel2 = rs.getString("TelCel2");
                String telFax  = rs.getString("TelFax");

                String telefone = limparTelefone(telRes, 14);
                boolean celularNoTelefone = false;
                if (telefone.isEmpty()) {
                    telefone = limparTelefone(telCel, 14);
                    celularNoTelefone = !telefone.isEmpty();
                }
                String comercial = limparTelefone(telCom, 25);
                if (comercial.isEmpty() && !celularNoTelefone) comercial = limparTelefone(telCel, 25);
                if (comercial.isEmpty()) comercial = limparTelefone(telCel2, 25);

                int[] cid = mapaCidade.get(SyslojaFornecedorStep.toIntZero(rs.getString("cMunic")));
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                try {
                    pst.setString(1,  fit(codCli == null ? "" : String.valueOf(codCli), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(razao, 80));
                    pst.setString(4,  telefone);
                    pst.setString(5,  comercial);
                    pst.setString(6,  limparTelefone(telFax, 14));
                    pst.setString(7,  fit(obs(rs, telCel, telCel2), 100));
                    pst.setDouble(8,  numBR(rs, "LimCre"));
                    pst.setString(9,  SyslojaData.data(rs, "DataCadastro"));
                    pst.setString(10, fit(txt(rs.getString("Rua")), 80));
                    pst.setString(11, fit(txt(rs.getString("Numero")), 10));
                    pst.setString(12, fit(txt(rs.getString("Comple")), 80));
                    pst.setString(13, fit(txt(rs.getString("Bairro")), 45));
                    pst.setString(14, fit(extrairNumeros(rs.getString("Cep")), 15));
                    pst.setString(15, fit(doc, 19));
                    pst.setString(16, fit(txt(rs.getString("InscEst")), 20));
                    pst.setString(17, fit(txt(rs.getString("InscMunic")), 20));
                    pst.setString(18, fit(txt(rs.getString("Rg")), 17));
                    pst.setString(19, SyslojaData.data(rs, "DtNascto"));
                    pst.setString(20, fit(txt(rs.getString("email")), 100));
                    pst.setString(21, fit(txt(rs.getString("NomePai")), 100));
                    pst.setString(22, fit(txt(rs.getString("NomeMae")), 100));
                    pst.setInt(23, idCidade);
                    pst.setInt(24, idCidade);
                    pst.setInt(25, idEstado);
                    pst.setInt(26, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && codCli != null) mapa.put(codCli, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SyslojaClienteStep] CodCli=" + codCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente CodCli=" + codCli + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCliente(mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que não coube em campo próprio: celulares e contato. A obs do LC tem 100 caracteres. */
    private static String obs(ResultSet rs, String celular, String celular2) {
        StringBuilder sb = new StringBuilder();
        String cel  = txt(celular);
        String cel2 = txt(celular2);
        String contato;
        try { contato = txt(rs.getString("Contato")); } catch (SQLException e) { contato = ""; }
        if (!cel.isEmpty())     sb.append("CEL: ").append(cel);
        if (!cel2.isEmpty())    sb.append(sb.length() > 0 ? " | " : "").append("CEL2: ").append(cel2);
        if (!contato.isEmpty()) sb.append(sb.length() > 0 ? " | " : "").append("CONTATO: ").append(contato);
        return sb.toString();
    }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}
