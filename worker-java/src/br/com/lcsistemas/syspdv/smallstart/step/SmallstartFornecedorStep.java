package br.com.lcsistemas.syspdv.smallstart.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SMALL START CLIFOR (quem é fornecedor) → lc_sistemas.fornecedor
 *
 * <p><b>Do script:</b> o CLIFOR guarda cliente E fornecedor na mesma tabela; o script marca
 * {@code fornecedor='S'} para quem tem o nome citado em {@code ESTOQUE.FORNECEDOR} e migra só
 * esses. Aqui o mesmo critério é feito em memória: carrega os nomes de fornecedor do ESTOQUE e
 * usa como filtro — sem ALTER na origem do cliente.
 *
 * <p>Mapeamento do script: {@code nome=upper(nome)} ·
 * {@code razao_social = length(cgc)>=18 ? upper(nome) : ''} (CNPJ formatado tem 18) ·
 * {@code cnpj_cpf=cgc} · {@code endereco=upper(endere)} · {@code obs=FONE/FAX/CONTATO} ·
 * cidade/estado resolvidos por nome. Exclui "Clientes Diversos" e o consumidor de balcão.
 *
 * <p><b>Além do script:</b> FONE e FAX também vão para as colunas próprias
 * ({@code fone}, {@code fax}) — regra fixa da casa: telefone nunca fica só na observação.
 *
 * <p>Publica {@code mapaFornecedorSmallstart} (NOME em maiúsculas → id) para o produto e o pagar.
 */
public class SmallstartFornecedorStep extends SmallstartStepBase {

    /** Nomes que o script exclui explicitamente (balcão / genérico). */
    static final String[] NOMES_EXCLUIDOS = {
        "CLIENTES DIVERSOS", "* * * * * * * CONSUMIDOR * * * * *", "CONSUMIDOR", "CONSUMIDOR FINAL"
    };

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Set<String> ehFornecedor = nomesDeFornecedor(fb);
        if (ehFornecedor.isEmpty()) {
            LOG.warning("[SmallstartFornecedorStep] ESTOQUE.FORNECEDOR sem nomes — nenhum fornecedor.");
        }

        Map<String, int[]> cidades;
        try {
            cidades = SmallstartCidadeResolver.carregar(my);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando cidades: " + e.getMessage(), e);
        }
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT NOME, CGC, IE, ENDERE, CEP, FONE, FAX, CONTATO, EMAIL, CIDADE, ESTADO "
                + "FROM CLIFOR WHERE CHAR_LENGTH(TRIM(NOME)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor("
                + "nome, razao_social, ie, cnpj_cpf, endereco, cep, fone, fax, obs, email_site, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = sCol(rs, "NOME");
                String chave = nome.toUpperCase();
                if (!ehFornecedor.contains(chave) || excluido(chave)) { ign++; continue; }
                if (mapa.containsKey(chave)) { ign++; continue; }   // script agrupa por nome

                String cgc = sCol(rs, "CGC");
                String ie = sCol(rs, "IE");
                String fone = limparTelefone(sCol(rs, "FONE"), 14);
                String fax = limparTelefone(sCol(rs, "FAX"), 14);
                int[] ce = SmallstartCidadeResolver.resolver(cidades, sCol(rs, "CIDADE"),
                    sCol(rs, "ESTADO"), cidadeDef, estadoDef);

                try {
                    pst.setString(1, fit(nome.toUpperCase(), 80));
                    // CNPJ formatado tem 18 caracteres — critério do script para pessoa jurídica
                    pst.setString(2, fit(cgc.length() >= 18 ? nome.toUpperCase() : "", 80));
                    pst.setString(3, fit(ie, 20));
                    pst.setString(4, fit(cgc, 19));
                    pst.setString(5, fit(sCol(rs, "ENDERE").toUpperCase(), 80));
                    pst.setString(6, fit(digits(sCol(rs, "CEP")), 9));
                    pst.setString(7, fone);
                    pst.setString(8, fax);
                    pst.setString(9, fit(obsCadastro(sCol(rs, "FONE"), sCol(rs, "FAX"), sCol(rs, "CONTATO")), 255));
                    pst.setString(10, fit(sCol(rs, "EMAIL").toLowerCase(), 60));
                    pst.setInt(11, ce[0]);
                    pst.setInt(12, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmallstartFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIFOR (fornecedor): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorSmallstart", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
                   "rollback SmallstartFornecedorStep");
    }

    /** Nomes citados em ESTOQUE.FORNECEDOR — é o que define quem é fornecedor no script. */
    private Set<String> nomesDeFornecedor(Connection fb) throws MigracaoException {
        Set<String> out = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT FORNECEDOR FROM ESTOQUE "
                + "WHERE CHAR_LENGTH(TRIM(FORNECEDOR)) >= 1");
            while (rs.next()) {
                String f = s(rs.getString(1));
                if (!f.isEmpty()) out.add(f.toUpperCase());
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE.FORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return out;
    }

    static boolean excluido(String nomeMaiusculo) {
        for (String x : NOMES_EXCLUIDOS) if (x.equals(nomeMaiusculo)) return true;
        return false;
    }
}
