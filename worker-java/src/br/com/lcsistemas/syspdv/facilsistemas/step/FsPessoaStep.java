package br.com.lcsistemas.syspdv.facilsistemas.step;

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
 * O esqueleto comum de {@link FsClienteStep} e {@link FsFornecedorStep}.
 *
 * <p>No FACIL SISTEMAS cliente e fornecedor são <b>tabelas separadas</b>
 * ({@code CLIENTES}, {@code FORNECEDORES}) com colunas de nomes diferentes — não há a tabela
 * {@code PESSOA} única de outros sistemas. O que os dois compartilham é o roteiro: apagar o
 * que está acima das linhas de fábrica, resolver cidade e estado <b>pelo CEP</b>, pular o
 * cadastro de balcão, gravar linha a linha e guardar o id no mapa para o financeiro achar.
 *
 * <p><b>Os telefones vão para colunas próprias</b>, regra fixa da casa (contrato seção 5).
 * O script do setor joga todos eles dentro da {@code obs} e deixa {@code telefone},
 * {@code tel_comercial} e {@code fax} vazios — é exatamente o que o gabarito da migração
 * entregue mostra, e é o que o contrato manda corrigir. A {@code obs} continua levando o que
 * não tem coluna (o contato) e a marca da migração.
 */
abstract class FsPessoaStep extends StepBase {

    abstract String tabelaDestino();
    abstract int registrosFixos();
    abstract String chaveMapa();
    abstract String insertSql();
    abstract String consultaOrigem();

    /** A coluna que guarda o id da origem — a chave por onde o financeiro aponta. */
    abstract String colunaChave();
    /** A coluna que guarda o nome, para o filtro de balcão e para a regra de nome vazio. */
    abstract String colunaNome();

    /** Preenche o INSERT; a cidade e o estado já vêm resolvidos. */
    abstract void preencher(PreparedStatement pst, ResultSet rs, int[] cidade) throws SQLException;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        String tabela = tabelaDestino();
        int fixos = registrosFixos();

        exec(my, "DELETE FROM lc_sistemas." + tabela + " WHERE id > " + fixos);
        execIgnore(my, "ALTER TABLE lc_sistemas." + tabela + " AUTO_INCREMENT = " + (fixos + 1),
                   "reset AI " + tabela);

        FsCidades cidades = FsCidades.carregar(ctx.getOrigemConn(), my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0, balcao = 0, semDdd = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my, insertSql(), Statement.RETURN_GENERATED_KEYS);

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(consultaOrigem());

            while (rs.next()) {
                // Regra do script: where length(trim(nome)) >= 1.
                String nome = FsUtil.upper(rs, colunaNome());
                if (nome.isEmpty()) { ign++; continue; }
                // O balcao da origem nao entra: o LC ja traz o seu (contrato secao 5).
                if (FsUtil.ehBalcao(nome)) { balcao++; ign++; continue; }

                String chave = FsUtil.txt(rs, colunaChave());
                int[] cid = cidades.resolverPorCep(FsUtil.txt(rs, "LOCALIDADE_CEP"));
                if (FsUtil.foneSemDdd(FsUtil.fone(FsUtil.txt(rs, colunaFonePrincipal())))) semDdd++;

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
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando " + tabela + ": "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        cidades.registrarNoLog(getNome());
        if (balcao > 0) {
            LOG.info("[" + getNome() + "] " + balcao + " cadastro(s) de balcao de fora: o LC ja tem o seu.");
        }
        if (semDdd > 0) {
            LOG.info("[" + getNome() + "] " + semDdd + " telefone(s) sem DDD na origem, gravados"
                   + " como estao — o script do setor completaria com 61 (Brasilia), que nao e'"
                   + " o DDD desta loja.");
        }
        ctx.put(chaveMapa(), mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A coluna de telefone principal, só para a contagem de "sem DDD" do log. */
    abstract String colunaFonePrincipal();

    /** Pessoa jurídica: quem tem documento de 14 dígitos. É o teste do script. */
    static boolean juridica(String documento) {
        return documento != null && documento.replaceAll("[^0-9]", "").length() == 14;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas." + tabelaDestino() + " WHERE id > " + registrosFixos(),
            "rollback " + tabelaDestino());
    }
}
