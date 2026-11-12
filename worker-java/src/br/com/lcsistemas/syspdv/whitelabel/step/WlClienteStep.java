package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * C000007 (CLIENTE) → lc_sistemas.cliente.
 *
 * <p><b>Telefone em campo próprio</b> ({@code telefone} e {@code tel_comercial}), não só na obs.
 * A obs continua trazendo a lista completa, porque a origem tem até quatro contatos e o destino
 * tem dois campos — mas o cadastro deixa de abrir no LC com o telefone em branco.
 *
 * <p><b>O balcão não migra.</b> "CONSUMIDOR FINAL" e variantes são o cliente-curinga do PDV,
 * não uma pessoa: o LC já tem o dele. Migrar duplicaria, e junto viriam as contas a receber
 * penduradas nesse código, que não são de ninguém.
 *
 * <p>PF × PJ decide para onde vai o documento de identidade: com CNPJ (14 dígitos) o campo da
 * origem é inscrição estadual; com CPF é RG. Trocar os dois é erro que só aparece na emissão
 * de nota, meses depois.
 *
 * <p>{@code obs} no destino é varchar(100) — o schema global não foi alterado por causa desta
 * migração, então a lista é truncada e não o contrário.
 */
public class WlClienteStep extends WlStepBase {

    /** código do cliente na origem → id gerado no destino. */
    public static final String CHAVE_MAPA = "mapaClienteWhitelabel";

    @Override public String getNome() { return "ClienteStep"; }

    /** O cliente-curinga do PDV, que o LC já tem. */
    static boolean ehBalcao(String nome) {
        String n = nome.toUpperCase();
        return n.contains("CONSUMIDOR FINAL") || n.equals("CONSUMIDOR") || n.equals("CLIENTE FINAL");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();
        EsquemaWhitelabel esq = esquema(ctx);

        if (!esq.temTabela(EsquemaWhitelabel.T_CLIENTE)) {
            LOG.warning("[Whitelabel] C000007 (CLIENTE) não existe nesta base — cliente não migrado "
                + "(contas a receber não terão a quem se ligar).");
            ctx.put(CHAVE_MAPA, new HashMap<Integer, Integer>());
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 184;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 14;

        final String T = EsquemaWhitelabel.T_CLIENTE;
        String sel = EsquemaWhitelabel.lista(
            esq.texto(T, "c_codigo",     "codigo", "cod", "id"),
            esq.texto(T, "c_nome",       "nome", "razao_social", "cliente"),
            esq.texto(T, "c_apelido",    "apelido", "fantasia", "nome_fantasia"),
            esq.texto(T, "c_cpf",        "cpf", "cnpj", "cpf_cnpj", "documento"),
            esq.texto(T, "c_rg",         "rg", "inscricao", "ie"),
            esq.texto(T, "c_orgao",      "rg_orgao", "orgao"),
            esq.texto(T, "c_endereco",   "endereco", "logradouro"),
            esq.texto(T, "c_bairro",     "bairro"),
            esq.texto(T, "c_cep",        "cep"),
            esq.texto(T, "c_numero",     "numero"),
            esq.texto(T, "c_complemento","complemento"),
            esq.texto(T, "c_tel1",       "telefone1", "telefone", "fone"),
            esq.texto(T, "c_tel2",       "telefone2"),
            esq.texto(T, "c_tel3",       "telefone3"),
            esq.texto(T, "c_cel",        "celular", "celular1"),
            esq.texto(T, "c_email",      "email"),
            esq.texto(T, "c_conjuge",    "conjuge"),
            esq.numero(T, "c_limite",    "limite", "limite_credito"),
            esq.data (T, "c_cadastro",   "data_cadastro", "datacadastro", "dt_cadastro"),
            esq.texto(T, "c_ibge",       "cod_municipio_ibge", "codigo_ibge", "ibge"));

        Map<Integer, Integer> mapaCli = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(T));
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, apelido_adi, endereco, bairro, " +
                "cep, referencia, telefone, tel_comercial, obs, email_adi, rg, ie, cpf_cnpj, conjuje, limite_credito, " +
                "data_cadastro, numero, orgao, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, " +
                "id_clientecanal, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 34, 0, 1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = agora();
            String marca = esq.marca().toUpperCase();
            while (rs.next()) {
                // numero_cartao é VARCHAR no destino: guarda o código como veio, preservando
                // zeros à esquerda e alfanuméricos. A chave do mapa é o valor normalizado,
                // porque é assim que o ReceberStep lê o codcliente.
                String codigoStr = sCol(rs, "c_codigo");
                int codigo = numVal(codigoStr);

                String nome = sCol(rs, "c_nome");
                if (nome.isEmpty()) nome = sCol(rs, "c_apelido");
                if (nome.isEmpty()) { ign++; continue; }
                if (ehBalcao(nome)) { ign++; continue; }

                String cpfRaw = sCol(rs, "c_cpf");
                boolean pj = digits(cpfRaw).length() == 14;
                String doc = sCol(rs, "c_rg");

                int[] ce = mapaCidade.get(iCol(rs, "c_ibge"));
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String t1 = sCol(rs, "c_tel1"), t2 = sCol(rs, "c_tel2");
                String t3 = sCol(rs, "c_tel3"), cel = sCol(rs, "c_cel");
                String telefone = WlFornecedorStep.primeiroTelefone(14, t1, cel, t2, t3);
                String comercial = WlFornecedorStep.primeiroTelefone(25, t2, t3, cel, t1);
                if (comercial.equals(telefone)) comercial = "";

                String obs = "FONE-1: " + t1 + "\nFONE-2: " + t2 + "\nFONE-3: " + t3
                           + "\nCEL: " + cel + "\nMIGRACAO " + marca + ": " + agora;

                Date dCad = safeGetDate(rs, "c_cadastro");

                try {
                    pst.setString(1, fit(codigoStr, 20));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(pj ? nome : "", 80));
                    pst.setString(4, fit(sCol(rs, "c_apelido"), 20));
                    pst.setString(5, fit(sCol(rs, "c_endereco"), 80));
                    pst.setString(6, fit(sCol(rs, "c_bairro"), 45));
                    pst.setString(7, fit(sCol(rs, "c_cep"), 15));
                    pst.setString(8, fit(sCol(rs, "c_complemento"), 80));
                    pst.setString(9, telefone);
                    pst.setString(10, comercial);
                    pst.setString(11, fit(obs, 100));
                    pst.setString(12, fit(sCol(rs, "c_email"), 100));
                    pst.setString(13, fit(pj ? "" : doc, 17));   // rg: só PF
                    pst.setString(14, fit(pj ? doc : "", 20));   // ie: só PJ
                    pst.setString(15, fit(cpfRaw, 19));
                    pst.setString(16, fit(sCol(rs, "c_conjuge"), 100));
                    pst.setDouble(17, dCol(rs, "c_limite"));
                    if (dCad != null) pst.setDate(18, dCad); else pst.setNull(18, Types.DATE);
                    pst.setString(19, fit(sCol(rs, "c_numero"), 10));
                    pst.setString(20, fit(sCol(rs, "c_orgao"), 20));
                    pst.setInt(21, idCid);
                    pst.setInt(22, idCid);
                    pst.setInt(23, idEst);
                    pst.setInt(24, idEst);
                    pst.executeUpdate();

                    int novoId = 0;
                    ResultSet gk = null;
                    try { gk = pst.getGeneratedKeys(); if (gk != null && gk.next()) novoId = gk.getInt(1); }
                    finally { close(gk); }
                    if (novoId > 0) mapaCli.put(codigo, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "cliente cod=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000007 (CLIENTE): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapaCli);
        LOG.info("[Whitelabel] " + CHAVE_MAPA + ": " + mapaCli.size() + " clientes");
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ClienteStep");
    }
}
