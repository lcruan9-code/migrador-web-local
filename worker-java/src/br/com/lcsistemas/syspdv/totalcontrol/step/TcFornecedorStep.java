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
 * TOTAL CONTROL ({@code FORNECEDORES}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p><b>Na base de referência a tabela está VAZIA</b> — 0 registros. O mapeamento sai da
 * estrutura e ainda não foi conferido contra dado de cliente.
 *
 * <p>Duas peculiaridades da tabela: o documento mora numa coluna chamada {@code CPMF} (nome
 * herdado de um imposto que nem existe mais), e <b>não há coluna de telefone</b> — o sistema
 * não guarda o contato do fornecedor.
 */
public class TcFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDOR_FIXOS + 1),
                   "reset AI fornecedor");

        TcCidades cidades = TcCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, numero, "
                + "bairro, cep, obs, cnpj_cpf, ie, tipo, ativo, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,'S',?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery("SELECT CODIGO, RAZAO, CPMF, INSCRICAO, LOGRADOURO, NUMERO, "
                               + "COMPLEMENTO, BAIRRO, CEP, CIDADE, UF, OBS, INATIVO FROM FORNECEDORES");
            while (rs.next()) {
                String codigo = TcUtil.txt(rs, "CODIGO");
                String nome = TcUtil.upper(rs, "RAZAO");
                if (codigo.isEmpty() || nome.isEmpty()) { ign++; continue; }

                String doc = TcUtil.txt(rs, "CPMF");
                int[] cid = cidades.resolver(TcUtil.txt(rs, "CIDADE"), TcUtil.txt(rs, "UF"));
                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(endereco(rs), 80));
                    pst.setString(4, fit(TcUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(5, fit(TcUtil.upper(rs, "BAIRRO"), 45));
                    pst.setString(6, fit(TcUtil.txt(rs, "CEP"), 20));
                    pst.setString(7, obs(rs));
                    pst.setString(8, fit(doc, 19));
                    pst.setString(9, fit(TcUtil.txt(rs, "INSCRICAO"), 20));
                    // A tabela do LC nao tem ie_indicador no fornecedor; o tipo diz se e'
                    // pessoa juridica (CNPJ tem 14 digitos) ou fisica.
                    pst.setString(10, doc.replaceAll("[^0-9]", "").length() == 14 ? "J" : "F");
                    pst.setInt(11, cid[0]);
                    pst.setInt(12, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TcFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(TcUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O LC nao tem complemento: ele vai colado no endereco, que e' onde o operador procura. */
    private static String endereco(ResultSet rs) {
        String rua = TcUtil.upper(rs, "LOGRADOURO");
        String comp = TcUtil.upper(rs, "COMPLEMENTO");
        if (comp.isEmpty()) return rua;
        return rua.isEmpty() ? comp : rua + " - " + comp;
    }

    private static String obs(ResultSet rs) {
        String livre = TcUtil.txt(rs, "OBS");
        return livre.isEmpty() ? "MIGRACAO TOTAL CONTROL" : livre + "\nMIGRACAO TOTAL CONTROL";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
