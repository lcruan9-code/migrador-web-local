package br.com.lcsistemas.syspdv.cplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * {@code CLIENTE → lc_sistemas.cliente}
 *
 * <p><b>Mapeamento do script</b> (bloco CLIENTE do {@code 2 - SCRIPT VERSÃO NOVA CPLUS.txt}):
 * <pre>
 * numero_cartao  ← CODCLI      (é por aqui que o contas a receber acha o cliente)
 * nome           ← NOMECLI
 * razao_social   ← NOMECLI quando o documento tem mais de 11 dígitos (jurídica), senão vazio
 * endereco/bairro/cep ← ENDERECO / BAIRRO / CEP
 * cpf_cnpj       ← CNPJ quando preenchido, senão CPF
 * ie ← INSCR     rg ← IDENTIDADE     limite_credito ← LIMITECRED
 * nascimento_adi ← DATNASC   data_cadastro ← DATCAD   email_adi ← EMAIL
 * obs            ← 'TELEFONE: … \nFAX: … \nCONTATO: …'
 * id_cidade/id_cidade2/id_estado/id_estado2 ← cidade resolvida pelo NOME
 * id_pais 34 · id_clientecanal 0 · id_empresa 1
 * </pre>
 *
 * <p><b>Correção de cadastro do C-PLUS</b> — o script tem quatro {@code UPDATE} no fim para isso,
 * e eles são regra, não enfeite (memória §3.4). O sistema de origem troca IE e RG entre si:
 * pessoa física com a inscrição preenchida no lugar do RG e jurídica com o RG no lugar da IE.
 * Resolvido aqui na hora de gravar: documento com menos de 14 dígitos é física — o valor vai para
 * {@code rg}; com 14 é jurídica — vai para {@code ie}. E quando os dois campos vinham iguais, os
 * dois ficam vazios, que é o que os dois últimos {@code UPDATE} do script fazem.
 *
 * <p><b>Onde divergimos do script, de propósito:</b>
 * <ul>
 *   <li><b>Telefone.</b> O script joga telefone/fax/contato só na observação. Aqui vale a regra
 *       fixa da casa (memória §4): {@code telefone}, {@code tel_comercial} e {@code fax} nos
 *       campos próprios, e a observação continua igual à do script, como histórico.</li>
 *   <li><b>Cliente balcão não migra.</b> "CONSUMIDOR", "CONSUMIDOR FINAL" e "CLIENTE FINAL" ficam
 *       de fora — o LC já tem o seu próprio. Some com ele a conta a receber correspondente.</li>
 *   <li><b>Tamanhos.</b> O script faz {@code ALTER TABLE} para caber {@code rg} em 20 e
 *       {@code obs} em 130. Não alteramos o schema do LC: {@code fit} corta em 17 e 100, que é o
 *       que a coluna aceita.</li>
 * </ul>
 *
 * <p>Publica {@code CODCLI → id} em {@code mapaClienteCplus} (chave textual, porque
 * {@code CODCLI} é {@code CHAR(8)}) e também em {@link MigracaoContext#setMapaCliente} para quem
 * espera a chave numérica.
 */
public class CplusClienteStep extends CplusStepBase {

    /** Nomes do cliente balcão que não devem ser migrados (regra fixa da casa). */
    private static final java.util.Set<String> BALCAO =
        new java.util.HashSet<String>(java.util.Arrays.asList(
            "CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<String, Integer>  porCodigo    = new HashMap<String, Integer>();
        Map<Integer, Integer> porCodigoInt = new HashMap<Integer, Integer>();
        Map<String, int[]>    cidades;
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            cidades = carregarCidadesPorNome(my);

            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLI, NOMECLI, ENDERECO, BAIRRO, CIDADE, CEP, TELEFONE, FAX, CONTATO, "
                + "CNPJ, CPF, LIMITECRED, INSCR, IDENTIDADE, DATNASC, DATCAD, EMAIL "
                + "FROM CLIENTE WHERE CHAR_LENGTH(TRIM(NOMECLI)) >= 1 ORDER BY CODCLI");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente("
                + "numero_cartao, nome, razao_social, endereco, bairro, cep, obs, cpf_cnpj, "
                + "limite_credito, ie, rg, telefone, tel_comercial, fax, "
                + "nascimento_adi, data_cadastro, email_adi, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_PAIS + ",0," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod  = txt(rs, "CODCLI");
                String nome = txt(rs, "NOMECLI");
                if (nome.isEmpty() || BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String cnpj = txt(rs, "CNPJ");
                String doc  = !cnpj.isEmpty() ? cnpj : txt(rs, "CPF");
                String docDigitos = digits(doc);
                boolean juridica = docDigitos.length() >= 14;
                // O script decide a razão social por length(cnpj) > 11 — em dígitos, é jurídica.
                String razao = docDigitos.length() > 11 ? nome : "";

                // Correção IE/RG: a origem troca os dois de lugar conforme o tipo de pessoa
                String inscr = txt(rs, "INSCR");
                String ident = txt(rs, "IDENTIDADE");
                String ie, rg;
                if (juridica) {
                    ie = !inscr.isEmpty() ? inscr : ident;
                    rg = "";
                } else {
                    rg = !ident.isEmpty() ? ident : inscr;
                    ie = "";
                }
                if (!ie.isEmpty() && ie.equalsIgnoreCase(rg)) { ie = ""; rg = ""; }

                int[] cid = resolverCidade(cidades, txt(rs, "CIDADE"), cidadeDef, estadoDef);

                try {
                    pst.setString(1,  fit(cod, 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(razao, 80));
                    pst.setString(4,  fit(txt(rs, "ENDERECO"), 80));
                    pst.setString(5,  fit(txt(rs, "BAIRRO"), 45));
                    pst.setString(6,  fit(digits(txt(rs, "CEP")), 15));
                    pst.setString(7,  fit(obsCliente(txt(rs, "TELEFONE"), txt(rs, "FAX"),
                                                     txt(rs, "CONTATO")), 100));
                    pst.setString(8,  fit(doc, 19));
                    pst.setDouble(9,  num(rs, "LIMITECRED"));
                    pst.setString(10, fit(ie, 20));
                    pst.setString(11, fit(rg, 17));
                    pst.setString(12, limparTelefone(txt(rs, "TELEFONE"), 14));
                    pst.setString(13, limparTelefone(txt(rs, "TELEFONE"), 25));
                    pst.setString(14, limparTelefone(txt(rs, "FAX"), 14));
                    setDataOrNull(pst, 15, data(rs, "DATNASC"));
                    setDataOrNull(pst, 16, data(rs, "DATCAD"));
                    pst.setString(17, fit(txt(rs, "EMAIL"), 100));
                    pst.setInt(18, cid[0]);
                    pst.setInt(19, cid[0]);
                    pst.setInt(20, cid[1]);
                    pst.setInt(21, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        if (!cod.isEmpty()) {
                            porCodigo.put(cod, id);
                            Integer codNum = toIntOrNull(cod);
                            if (codNum != null) porCodigoInt.put(codNum, id);
                        }
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CplusClienteStep] codcli=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codcli=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCliente(porCodigoInt);
        ctx.put("mapaClienteCplus", porCodigo);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback CplusClienteStep");
    }
}
