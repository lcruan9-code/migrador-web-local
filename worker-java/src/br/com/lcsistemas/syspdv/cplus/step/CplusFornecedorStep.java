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
 * {@code FORNECEDOR → lc_sistemas.fornecedor}
 *
 * <p><b>Mapeamento do script</b> (bloco FORNECEDOR do {@code 2 - SCRIPT VERSÃO NOVA CPLUS.txt}):
 * <pre>
 * nome         ← NOMEFORN
 * razao_social ← NOMEFORN quando length(CNPJ) &gt;= 14 (pessoa jurídica), senão vazio
 * endereco     ← ENDERECO      bairro ← BAIRRO      cep ← CEP
 * ie           ← INSCR         cnpj_cpf ← CNPJ      email_site ← EMAIL
 * obs          ← 'TELEFONE: … \nFAX: … \nMIGRACAO CPLUS: &lt;data&gt;'
 * id_cidade / id_estado ← cidade resolvida pelo NOME (esta origem não tem UF no cadastro)
 * </pre>
 *
 * <p><b>Onde divergimos do script, de propósito:</b>
 * <ul>
 *   <li><b>Telefone.</b> O script grava {@code fone} só quando o número tem exatamente 13
 *       caracteres depois de tirar espaços, e joga o resto na observação. Isso deixa a maioria dos
 *       fornecedores sem telefone no campo próprio. Aqui vale a regra fixa da casa (memória §4):
 *       {@code fone ← limparTelefone(TELEFONE,14)} e {@code fax ← limparTelefone(FAX,14)}
 *       <b>sempre</b>, e a observação continua igual à do script, como histórico.</li>
 *   <li><b>numero.</b> O script insere {@code numerologradouro}, coluna que <b>não existe</b>
 *       nesta origem (verificado no banco). Fica de fora — inventar coluna é proibido.</li>
 * </ul>
 *
 * <p>Publica {@code CODFORN → id} em {@link MigracaoContext#setMapaFornecedor} e
 * {@code NOMEFORN → id} em {@code mapaFornecedorNomeCplus}: o produto casa por código
 * ({@code PRODUTO.CODFORN}) e o contas a pagar do script casa por <b>nome</b>.
 */
public class CplusFornecedorStep extends CplusStepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, Integer> porCodigoInt = new HashMap<Integer, Integer>();
        Map<String, Integer>  porCodigo    = new HashMap<String, Integer>();
        Map<String, Integer>  porNome      = new HashMap<String, Integer>();
        Map<String, int[]>    cidades;
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            cidades = carregarCidadesPorNome(my);

            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODFORN, NOMEFORN, ENDERECO, BAIRRO, CIDADE, CEP, TELEFONE, FAX, "
                + "INSCR, CNPJ, EMAIL FROM FORNECEDOR "
                + "WHERE CHAR_LENGTH(TRIM(NOMEFORN)) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor("
                + "nome, razao_social, endereco, bairro, cep, fone, fax, obs, ie, cnpj_cpf, "
                + "email_site, id_cidade, id_estado, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ",'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod   = txt(rs, "CODFORN");
                String nome  = txt(rs, "NOMEFORN");
                if (nome.isEmpty()) { ign++; continue; }

                String cnpj  = txt(rs, "CNPJ");
                // pessoa jurídica: o script usa length(cnpj) para decidir a razão social
                String razao = digits(cnpj).length() >= 14 ? nome : "";
                int[]  cid   = resolverCidade(cidades, txt(rs, "CIDADE"), cidadeDef, estadoDef);

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(razao, 80));
                    pst.setString(3,  fit(txt(rs, "ENDERECO"), 80));
                    pst.setString(4,  fit(txt(rs, "BAIRRO"), 45));
                    pst.setString(5,  fit(digits(txt(rs, "CEP")), 20));
                    pst.setString(6,  limparTelefone(txt(rs, "TELEFONE"), 14));
                    pst.setString(7,  limparTelefone(txt(rs, "FAX"), 14));
                    pst.setString(8,  obsFornecedor(txt(rs, "TELEFONE"), txt(rs, "FAX")));
                    pst.setString(9,  fit(txt(rs, "INSCR"), 20));
                    pst.setString(10, fit(cnpj, 19));
                    pst.setString(11, fit(txt(rs, "EMAIL"), 80));
                    pst.setInt(12, cid[0]);
                    pst.setInt(13, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        if (!cod.isEmpty()) {
                            porCodigo.put(cod, id);
                            Integer codNum = toIntOrNull(cod);
                            if (codNum != null) porCodigoInt.put(codNum, id);
                        }
                        if (!porNome.containsKey(nome.toUpperCase())) porNome.put(nome.toUpperCase(), id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CplusFornecedorStep] codforn=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codforn=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaFornecedor(porCodigoInt);
        ctx.put("mapaFornecedorCplus", porCodigo);
        ctx.put("mapaFornecedorNomeCplus", porNome);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
            "rollback CplusFornecedorStep");
    }
}
