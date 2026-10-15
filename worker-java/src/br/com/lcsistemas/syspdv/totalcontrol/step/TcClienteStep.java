package br.com.lcsistemas.syspdv.totalcontrol.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * TOTAL CONTROL ({@code PESSOAFISICA} + {@code PESSOAJURIDICA}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p><b>O cadastro é partido em duas tabelas</b>, por tipo de pessoa, e as colunas não são as
 * mesmas: a física tem {@code CPF}, {@code NASCIMENTO} e {@code IDENTIDADE}; a jurídica tem
 * {@code CNPJ}, {@code RAZAO} e {@code INSCRICAO}. As duas entram na mesma tabela do LC, que
 * não separa por tipo.
 *
 * <p><b>Na base de referência as duas estão VAZIAS</b> — 0 registros. O mapeamento sai da
 * estrutura das tabelas e ainda não foi conferido contra números de cliente; o que há de
 * movimento ali é venda de balcão, sem cadastro.
 *
 * <p>Telefone, celular e fax vão para colunas próprias, não só para a observação — regra fixa
 * da casa.
 */
public class TcClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        TcCidades cidades = TcCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int[] conta = new int[3];   // inseridos, ignorados, erros
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, "
                + "numero, bairro, cep, telefone, tel_comercial, fax, email_adi, "
                + "obs, cpf_cnpj, ie, ie_indicador, rg, nascimento_adi, limite_credito, ativo, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_clientecanal, id_pais, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0," + ID_PAIS + ","
                + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            gravar(ctx, pst, cidades, mapa, conta, true);
            gravar(ctx, pst, cidades, mapa, conta, false);
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(TcUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, conta[0]);
        contarIgnorados(ctx, conta[1]);
        contarErros(ctx, conta[2]);
    }

    /**
     * Grava uma das duas tabelas de pessoa.
     *
     * <p>A chave do mapa é o {@code CADASTRO}, que é por onde o contas a receber aponta
     * ({@code RECEBER.FKCLIENTE}). Física e jurídica <b>compartilham a numeração</b> no TOTAL
     * CONTROL, então um mapa só atende as duas.
     */
    private void gravar(MigracaoContext ctx, PreparedStatement pst, TcCidades cidades,
                        Map<String, Integer> mapa, int[] conta, boolean fisica)
            throws MigracaoException {
        String tabela = fisica ? "PESSOAFISICA" : "PESSOAJURIDICA";
        String doc = fisica ? "CPF" : "CNPJ";
        String colunas = "CADASTRO, NOME, LOGRADOURO, NUMERO, COMPLEMENTO, BAIRRO, CEP, CIDADE, "
                       + "UF, TELEFONE, CELULAR, OBS, CREDITO, INATIVO, " + doc
                       + (fisica ? ", FAX, EMAIL, NASCIMENTO, IDENTIDADE"
                                 : ", RAZAO, INSCRICAO, EMAILNFE");

        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery("SELECT " + colunas + " FROM " + tabela);
            while (rs.next()) {
                String codigo = TcUtil.txt(rs, "CADASTRO");
                String nome = TcUtil.upper(rs, "NOME");
                if (codigo.isEmpty() || nome.isEmpty()) { conta[1]++; continue; }
                if (TcUtil.ehBalcao(nome)) { conta[1]++; continue; }

                String documento = TcUtil.txt(rs, doc);
                String ie = fisica ? "" : TcUtil.txt(rs, "INSCRICAO");
                int[] cid = cidades.resolver(TcUtil.txt(rs, "CIDADE"), TcUtil.txt(rs, "UF"));

                try {
                    pst.setString(1, fit(codigo, 20));
                    pst.setString(2, fit(nome, 60));
                    pst.setString(3, fit(fisica ? "" : TcUtil.upper(rs, "RAZAO"), 60));
                    pst.setString(4, fit(endereco(rs), 60));
                    pst.setString(5, fit(TcUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(6, fit(TcUtil.upper(rs, "BAIRRO"), 40));
                    pst.setString(7, fit(TcUtil.txt(rs, "CEP"), 9));
                    pst.setString(8, limparTelefone(TcUtil.txt(rs, "TELEFONE"), 15));
                    pst.setString(9, limparTelefone(TcUtil.txt(rs, "CELULAR"), 15));
                    pst.setString(10, limparTelefone(fisica ? TcUtil.txt(rs, "FAX") : "", 15));
                    pst.setString(11, fit(TcUtil.txt(rs, fisica ? "EMAIL" : "EMAILNFE"), 60));
                    pst.setString(12, fit(obs(rs), 250));
                    pst.setString(13, fit(documento, 18));
                    pst.setString(14, fit(ie, 20));
                    pst.setString(15, indicadorIe(null, ie, "CLIENTE"));
                    pst.setString(16, fit(fisica ? TcUtil.txt(rs, "IDENTIDADE") : "", 20));
                    pst.setString(17, fisica ? TcUtil.data(rs, "NASCIMENTO") : null);
                    pst.setDouble(18, TcUtil.num(rs, "CREDITO"));
                    pst.setInt(19, TcUtil.ativo(TcUtil.txt(rs, "INATIVO")) ? 1 : 0);
                    pst.setInt(20, cid[0]);
                    pst.setInt(21, cid[0]);
                    pst.setInt(22, cid[1]);
                    pst.setInt(23, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    conta[0]++;
                } catch (SQLException e) {
                    LOG.warning("[TcClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    conta[2]++;
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + tabela + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }
    }

    /** O LC nao tem complemento: ele vai colado no endereco, que e' onde o operador procura. */
    private static String endereco(ResultSet rs) {
        String rua = TcUtil.upper(rs, "LOGRADOURO");
        String comp = TcUtil.upper(rs, "COMPLEMENTO");
        if (comp.isEmpty()) return rua;
        return rua.isEmpty() ? comp : rua + " - " + comp;
    }

    /** O que o sistema guarda de solto; telefone não se repete aqui — já foi para coluna. */
    private static String obs(ResultSet rs) {
        String livre = TcUtil.txt(rs, "OBS");
        return livre.isEmpty() ? "MIGRACAO TOTAL CONTROL" : livre + "\nMIGRACAO TOTAL CONTROL";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
