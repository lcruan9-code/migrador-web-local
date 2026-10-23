package br.com.lcsistemas.syspdv.exata.step;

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
 * A tabela {@code PESSOA} do EXATA, que é cliente <b>e</b> fornecedor.
 *
 * <p>Quem é o quê sai das colunas de papel: {@code CLI = 'S'} e {@code FORN = 'S'}. Elas não se
 * excluem — na base de referência são 1.002 clientes e 647 fornecedores para 1.646 cadastros,
 * ou seja, 3 pessoas são as duas coisas e entram <b>nos dois</b> cadastros do LC, como o script
 * do setor faz com seus dois INSERT.
 *
 * <p><b>Os telefones vão para colunas próprias</b> — regra fixa da casa. O script do setor joga
 * os três (`fone1`, `celular1`, fax) concatenados dentro da observação e só o primeiro no campo
 * {@code TELEFONE}; aqui {@code FONE1} vai para o telefone, {@code CELULAR1} para a comercial e
 * {@code FONE2} para o fax, e a observação fica com o que sobra.
 *
 * <p>Cliente e fornecedor compartilham a leitura e a resolução de cidade, por isso dividem esta
 * classe: {@link ExClienteStep} e {@link ExFornecedorStep} só dizem qual papel ler.
 */
abstract class ExPessoaStep extends StepBase {

    /** A coluna de papel na {@code PESSOA}: {@code CLI} ou {@code FORN}. */
    abstract String colunaPapel();
    abstract String tabelaDestino();
    abstract int registrosFixos();
    abstract String chaveMapa();
    abstract String insertSql();

    /** Preenche o INSERT; a cidade e o estado já vêm resolvidos. */
    abstract void preencher(PreparedStatement pst, ResultSet rs, int[] cidade) throws SQLException;

    static final String MARCA = "MIGRADO DO SISTEMA EXATA";

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        String tabela = tabelaDestino();
        int fixos = registrosFixos();

        exec(my, "DELETE FROM lc_sistemas." + tabela + " WHERE id > " + fixos);
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela + " AUTO_INCREMENT = " + (fixos + 1),
                   "reset AI " + tabela);

        ExCidades cidades = ExCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0, balcao = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my, insertSql(), Statement.RETURN_GENERATED_KEYS);

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, RAZAO, FANTASIA, CNPJ, IE, ENDERECO, NUMERO, COMPLEMENTO, "
              + "BAIRRO, CEP, CODMUN, MUNICIPIO, UF, FONE1, FONE2, CELULAR1, EMAIL1, "
              + "DT_NASC, PAI, MAE, LIMITE, ATIVO, TIPO FROM PESSOA "
              + "WHERE " + colunaPapel() + " = 'S' ORDER BY RAZAO");

            while (rs.next()) {
                // Regra do script: where length(razao) >= 1.
                String razaoBruta = ExUtil.upper(rs, "RAZAO");
                if (razaoBruta.isEmpty()) { ign++; continue; }
                // O balcao da origem nao entra: o LC ja traz o seu (contrato secao 5).
                // Confere o nome FANTASIA tambem porque ha base que so' preenche um dos dois.
                if (ExUtil.ehBalcao(razaoBruta)
                        || ExUtil.ehBalcao(ExUtil.upper(rs, "FANTASIA"))) { balcao++; ign++; continue; }
                String chave = ExUtil.txt(rs, "CODIGO");
                int[] cid = cidades.resolver(ExUtil.txt(rs, "CODMUN"),
                                             ExUtil.txt(rs, "MUNICIPIO"), ExUtil.txt(rs, "UF"));
                try {
                    preencher(pst, rs, cid);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !chave.isEmpty()) {
                        mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] codigo=" + chave + ": " + e.getMessage());
                    guardarAmostraErro(ctx, tabela + " codigo=" + chave + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando " + tabela + ": "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (balcao > 0) {
            LOG.info("[" + getNome() + "] " + balcao + " cadastro(s) de balcao de fora: o LC ja tem o seu.");
        }
        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Pessoa jurídica: o documento manda, com o {@code TIPO} da origem no desempate. */
    static boolean juridica(String tipo, String documento) {
        if (documento != null && documento.length() > 11) return true;
        String t = (tipo == null ? "" : tipo).trim().toUpperCase();
        return t.startsWith("J") || t.startsWith("PJ");
    }

    /** O que o LC não tem onde guardar. O e-mail e os telefones já têm coluna própria. */
    static String obs(ResultSet rs, int max) {
        StringBuilder sb = new StringBuilder(MARCA);
        String comp = ExUtil.upper(rs, "COMPLEMENTO");
        if (!comp.isEmpty()) sb.append(" | COMPL. ").append(comp);
        return fit(sb.toString(), max);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabelaDestino() + " WHERE id > " + registrosFixos(),
            "rollback " + tabelaDestino());
    }
}
