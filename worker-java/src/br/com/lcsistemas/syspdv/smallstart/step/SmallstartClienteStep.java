package br.com.lcsistemas.syspdv.smallstart.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SMALL START CLIFOR (quem NÃO é fornecedor) → lc_sistemas.cliente
 *
 * <p><b>Mapeamento do script</b> (bloco CLIENTE): {@code numero_cartao=REGISTRO} ·
 * {@code nome=upper(NOME)} · {@code razao_social = len(CGC)>=18 ? upper(NOME) : ''} ·
 * {@code ie = len(CGC)>=18 ? IE : ''} · {@code rg = len(CGC)<=14 ? IE : ''} ·
 * {@code cpf_cnpj=CGC} · {@code endereco=upper(ENDERE)} · {@code referencia=COMPLE} ·
 * {@code obs=FONE/FAX/CONTATO} · {@code limite_credito=CREDITO} ·
 * {@code nascimento_adi=date(DATANAS)} · {@code data_cadastro=date(CADASTRO)} ·
 * cidade/estado por nome · {@code id_pais=34}.
 *
 * <p><b>Além do script:</b> FONE vai para {@code telefone} e FAX para {@code fax} — telefone de
 * cliente nunca fica só na observação. E o cliente de balcão ("Clientes Diversos" e o
 * "* * * Consumidor * * *") não é migrado: o LC já tem o seu.
 *
 * <p>Publica {@code mapaClienteSmallstart} (NOME em maiúsculas → id) porque o RECEBER da origem
 * aponta para o cliente <b>pelo nome</b>, não por código.
 */
public class SmallstartClienteStep extends SmallstartStepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Set<String> ehFornecedor = nomesDeFornecedor(fb);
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
                "SELECT REGISTRO, NOME, CGC, IE, ENDERE, COMPLE, CEP, FONE, FAX, CONTATO, EMAIL, "
                + "CREDITO, DATANAS, CADASTRO, CIDADE, ESTADO "
                + "FROM CLIFOR WHERE CHAR_LENGTH(TRIM(NOME)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente("
                + "numero_cartao, nome, razao_social, ie, rg, cpf_cnpj, endereco, referencia, cep, "
                + "telefone, fax, obs, email_adi, limite_credito, nascimento_adi, data_cadastro, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_PAIS + ",0," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = sCol(rs, "NOME");
                String chave = nome.toUpperCase();
                // fornecedor puro não entra como cliente (script: where fornecedor = 'N')
                if (ehFornecedor.contains(chave)) { ign++; continue; }
                if (SmallstartFornecedorStep.excluido(chave)) { ign++; continue; }

                String cgc = sCol(rs, "CGC");
                String ie = sCol(rs, "IE");
                boolean pj = cgc.length() >= 18;    // CNPJ formatado
                boolean pf = cgc.length() <= 14;
                int[] ce = SmallstartCidadeResolver.resolver(cidades, sCol(rs, "CIDADE"),
                    sCol(rs, "ESTADO"), cidadeDef, estadoDef);

                try {
                    pst.setString(1, fit(sCol(rs, "REGISTRO"), 20));
                    pst.setString(2, fit(nome.toUpperCase(), 80));
                    pst.setString(3, fit(pj ? nome.toUpperCase() : "", 80));
                    pst.setString(4, fit(pj ? ie : "", 20));
                    pst.setString(5, fit(pf ? ie : "", 20));
                    pst.setString(6, fit(cgc, 19));
                    pst.setString(7, fit(sCol(rs, "ENDERE").toUpperCase(), 80));
                    pst.setString(8, fit(sCol(rs, "COMPLE"), 60));
                    pst.setString(9, fit(digits(sCol(rs, "CEP")), 9));
                    pst.setString(10, limparTelefone(sCol(rs, "FONE"), 14));
                    pst.setString(11, limparTelefone(sCol(rs, "FAX"), 14));
                    pst.setString(12, fit(obsCadastro(sCol(rs, "FONE"), sCol(rs, "FAX"), sCol(rs, "CONTATO")), 255));
                    pst.setString(13, fit(sCol(rs, "EMAIL").toLowerCase(), 60));
                    pst.setDouble(14, dCol(rs, "CREDITO"));
                    setDataOrNull(pst, 15, dataCol(rs, "DATANAS"));
                    setDataOrNull(pst, 16, dataCol(rs, "CADASTRO"));
                    pst.setInt(17, ce[0]);
                    pst.setInt(18, ce[0]);
                    pst.setInt(19, ce[1]);
                    pst.setInt(20, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next() && !mapa.containsKey(chave)) {
                        mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmallstartClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIFOR (cliente): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteSmallstart", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
                   "rollback SmallstartClienteStep");
    }

    /** Mesmo critério do FornecedorStep: nome citado em ESTOQUE.FORNECEDOR. */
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
}
