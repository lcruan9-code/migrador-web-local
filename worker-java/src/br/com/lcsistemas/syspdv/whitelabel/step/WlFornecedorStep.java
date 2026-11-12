package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * C000009 (FORNECEDOR) → lc_sistemas.fornecedor.
 *
 * <p><b>Telefone em campo próprio.</b> Os steps do ATHENAS despejavam todos os contatos só na
 * {@code obs}, e o destino tem {@code fone} e {@code fax} de verdade — quem abrisse o cadastro
 * no LC via o campo de telefone vazio e um bloco de texto embaixo. Aqui o primeiro telefone
 * preenchido vai para {@code fone} e o fax para {@code fax}; a obs continua trazendo a lista
 * completa, que é onde cabem os contatos que não têm campo (contato1, contato2, 2º celular).
 *
 * <p>{@code razao_social} só é preenchida quando o documento tem 18 caracteres (CNPJ
 * formatado) — pessoa física não tem razão social, e repetir o nome ali só polui o cadastro.
 *
 * <p>O destino não tem coluna de código do fornecedor: o vínculo código-origem → id-gerado fica
 * em memória ({@link #CHAVE_MAPA}) para Produto e Pagar, mantendo a origem somente-leitura.
 */
public class WlFornecedorStep extends WlStepBase {

    /** código do fornecedor na origem → id gerado no destino. */
    public static final String CHAVE_MAPA = "mapaFornWhitelabel";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();
        EsquemaWhitelabel esq = esquema(ctx);

        if (!esq.temTabela(EsquemaWhitelabel.T_FORNECEDOR)) {
            LOG.warning("[Whitelabel] C000009 (FORNECEDOR) não existe nesta base — fornecedor não migrado "
                + "(produto fica sem fornecedor e contas a pagar não terão a quem se ligar).");
            ctx.put(CHAVE_MAPA, new HashMap<Integer, Integer>());
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 184;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 14;

        final String T = EsquemaWhitelabel.T_FORNECEDOR;
        String sel = EsquemaWhitelabel.lista(
            esq.texto(T, "f_codigo",    "codigo", "cod", "id"),
            esq.texto(T, "f_nome",      "nome", "razao_social", "fantasia"),
            esq.texto(T, "f_fantasia",  "fantasia", "nome_fantasia"),
            esq.texto(T, "f_cnpj",      "cnpj", "cnpj_cpf", "cpf"),
            esq.texto(T, "f_ie",        "ie", "inscricao_estadual"),
            esq.texto(T, "f_endereco",  "endereco", "logradouro"),
            esq.texto(T, "f_bairro",    "bairro"),
            esq.texto(T, "f_cep",       "cep"),
            esq.texto(T, "f_numero",    "numero"),
            esq.texto(T, "f_tel1",      "telefone1", "telefone", "fone"),
            esq.texto(T, "f_tel2",      "telefone2"),
            esq.texto(T, "f_fax",       "fax"),
            esq.texto(T, "f_contato1",  "contato1", "contato"),
            esq.texto(T, "f_contato2",  "contato2"),
            esq.texto(T, "f_cel1",      "celular1", "celular"),
            esq.texto(T, "f_cel2",      "celular2"),
            esq.texto(T, "f_email",     "email"),
            esq.texto(T, "f_ibge",      "cod_municipio_ibge", "codigo_ibge", "ibge"));

        Map<Integer, Integer> mapaForn = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(T));
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, bairro, cep, fone, fax, obs, " +
                "email_site, cnpj_cpf, ie, numero, id_cidade, id_estado, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = agora();
            String marca = esq.marca().toUpperCase();
            while (rs.next()) {
                int codigo = iCol(rs, "f_codigo");
                String nome = sCol(rs, "f_nome");
                if (nome.isEmpty()) nome = sCol(rs, "f_fantasia");
                if (nome.isEmpty()) { ign++; continue; }

                String cnpj = sCol(rs, "f_cnpj");
                String razao = cnpj.length() == 18 ? nome : "";

                int[] ce = mapaCidade.get(iCol(rs, "f_ibge"));
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                // Campo próprio primeiro; a obs guarda a lista inteira, inclusive o que não tem campo.
                String fone = primeiroTelefone(14, sCol(rs, "f_tel1"), sCol(rs, "f_cel1"), sCol(rs, "f_tel2"));
                String fax  = limparTelefone(sCol(rs, "f_fax"), 14);

                String obs = "FONE-1: " + sCol(rs, "f_tel1") + "\nFONE-2: " + sCol(rs, "f_tel2")
                           + "\nFAX: " + sCol(rs, "f_fax") + "\nCONTATO-1: " + sCol(rs, "f_contato1")
                           + "\nCONTATO-2: " + sCol(rs, "f_contato2") + "\nCEL-1: " + sCol(rs, "f_cel1")
                           + "\nCEL-2: " + sCol(rs, "f_cel2") + "\nMIGRACAO " + marca + ": " + agora;

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(razao, 80));
                    pst.setString(3, fit(sCol(rs, "f_endereco"), 80));
                    pst.setString(4, fit(sCol(rs, "f_bairro"), 45));
                    pst.setString(5, fit(sCol(rs, "f_cep"), 20));
                    pst.setString(6, fone);
                    pst.setString(7, fax);
                    pst.setString(8, obs);
                    pst.setString(9, fit(sCol(rs, "f_email"), 80));
                    pst.setString(10, fit(cnpj, 19));
                    pst.setString(11, fit(sCol(rs, "f_ie"), 20));
                    pst.setString(12, fit(sCol(rs, "f_numero"), 10));
                    pst.setInt(13, idCid);
                    pst.setInt(14, idEst);
                    pst.executeUpdate();

                    int novoId = 0;
                    ResultSet gk = null;
                    try { gk = pst.getGeneratedKeys(); if (gk != null && gk.next()) novoId = gk.getInt(1); }
                    finally { close(gk); }
                    if (novoId > 0) mapaForn.put(codigo, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "fornecedor cod=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000009 (FORNECEDOR): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapaForn);
        LOG.info("[Whitelabel] " + CHAVE_MAPA + ": " + mapaForn.size() + " fornecedores");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    /** Primeiro dos candidatos que sobra com dígitos depois de limpo. */
    static String primeiroTelefone(int maxLen, String... candidatos) {
        for (String c : candidatos) {
            String t = limparTelefone(c, maxLen);
            if (!t.isEmpty()) return t;
        }
        return "";
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback FornecedorStep");
    }
}
