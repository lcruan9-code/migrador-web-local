package br.com.lcsistemas.syspdv.atxxpert.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * ATX XPERT (SQL Server dbo.ENTIDADES) → lc_sistemas.cliente
 *
 * <p><b>O script do setor não cobre cliente</b> — mas a origem tem: 54 entidades, e elas são o
 * dono dos 4.370 títulos de {@code CONTASRECEBER} (MEDIDO em 03/12/2026).
 *
 * <p><b>Migram as 54, inclusive as que não são cliente de verdade.</b> A tabela mistura cliente
 * com conta interna da loja — "TRANSFERENCIA DE MERCADORIA SANTA CECILI I PARA II", "DESPESAS
 * FUNCIONÁRIOS", "PRODUTOS VENCIDOS", "BEBIDAS PARA DOSES", vários funcionários — e
 * <b>{@code CLIENTE_FORNECEDOR} é 0 em todas as 54</b>, então não há flag que separe. O único
 * critério possível seria o texto do nome, que apagaria junto o fiado de verdade (PAULO AUGUSTO
 * tem 100 títulos em aberto e nome de pessoa). Um cadastro a mais o operador apaga com um
 * clique; um cliente com título em aberto que não migrou vira dinheiro perdido.
 *
 * <p><b>Não há "CONSUMIDOR FINAL" para excluir</b> (regra do LC): a busca por CONSUM, BALC,
 * VISTA, PADRAO, FINAL e DIVERS no nome e na razão social não devolveu nenhuma linha. Cuidado
 * com a coluna {@code CONSUMIDOR_FINAL}: ela é 1 nas 54 e não distingue nada.
 *
 * <p><b>{@code TIPO_CONTRIBUINTE} é o {@code indIEDest} da NF-e</b> (1 contribuinte, 2 isento,
 * 9 não contribuinte), não um código interno: vale 9 em 52 entidades e 1 em 2 — e esses dois são
 * exatamente os dois documentos de 14 dígitos. Vai direto para {@code ie_indicador}.
 *
 * <p>Telefones nos campos próprios (regra LC): FONE → telefone, CELULAR → tel_comercial,
 * FAX → fax. Monta {@code ctx["mapaClienteAtxXpert"]}: ID_ENTIDADE (String) → cliente.id,
 * consumido pelo {@link AtxXpertReceberStep}.
 */
public class AtxXpertClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        AtxXpertCidadeResolver cidades = AtxXpertCidadeResolver.carregar(
            ms, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        // ENTIDADES tem 199 colunas e o conjunto varia entre versões do XPERT.
        Set<String> cols = probeColumns(ms, "dbo.ENTIDADES");
        String cNome  = pick(cols, "nomeentidade", "nome");
        String cRazao = pick(cols, "razaosocialentidade", "razaosocial");
        if (cNome == null)
            throw new MigracaoException(getNome(),
                "dbo.ENTIDADES sem coluna de nome reconhecida. Colunas: " + cols);

        String selRazao = cRazao != null ? cRazao : "''";

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(ID_ENTIDADE AS VARCHAR(30)) AS identidade, " +
                cNome + " AS nome, " + selRazao + " AS razao, " +
                colExpr(cols, "e", "CNPJCPF")          + " AS cnpjcpf, " +
                colExpr(cols, "e", "IEFISICA")         + " AS iefisica, " +
                colExpr(cols, "e", "IERG")             + " AS ierg, " +
                colExpr(cols, "e", "TIPO_CONTRIBUINTE")+ " AS tipocontrib, " +
                colExpr(cols, "e", "ENDERECO")         + " AS endereco, " +
                colExpr(cols, "e", "NUMERO")           + " AS numero, " +
                colExpr(cols, "e", "BAIRRO")           + " AS bairro, " +
                colExpr(cols, "e", "CEP")              + " AS cep, " +
                colExpr(cols, "e", "FONE")             + " AS fone, " +
                colExpr(cols, "e", "CELULAR")          + " AS celular, " +
                colExpr(cols, "e", "FAX")              + " AS fax, " +
                colExpr(cols, "e", "EMAIL")            + " AS email, " +
                colExpr(cols, "e", "ID_CIDADES")       + " AS idcidades, " +
                colExpr(cols, "e", "ATIVO")            + " AS ativo " +
                "FROM dbo.ENTIDADES e " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(e." + cNome + ",'')))) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, razao_social, nome, endereco, numero, bairro, cep, " +
                "cpf_cnpj, rg, ie, ie_indicador, tipo, ativo, " +
                "telefone, tel_comercial, fax, email_adi, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,?, ?,?,?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String identidade = s(rs.getString("identidade"));
                String nome  = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String razao = s(rs.getString("razao"));
                String doc   = s(rs.getString("cnpjcpf"));
                String docDig = doc.replaceAll("[^0-9]", "");
                boolean juridica = docDig.length() == 14;

                String ieFisica = s(rs.getString("iefisica"));
                String ierg     = s(rs.getString("ierg"));
                String ie   = juridica ? ieFisica : "";
                String rg   = juridica ? "" : (!ierg.isEmpty() ? ierg : ieFisica);
                String tipo = juridica ? "J" : "F";

                String fone    = s(rs.getString("fone"));
                String celular = s(rs.getString("celular"));
                String fax     = s(rs.getString("fax"));
                Integer idCid  = getIntObj(rs, "idcidades");
                int[] ce = cidades.resolve(idCid);

                boolean ativo;
                try { ativo = rs.getBoolean("ativo"); } catch (SQLException e) { ativo = true; }

                try {
                    pst.setString(1, fit(identidade, 20));
                    pst.setString(2, fit(juridica ? (razao.isEmpty() ? nome : razao) : "", 80));
                    pst.setString(3, fit(nome, 80));
                    pst.setString(4, fit(s(rs.getString("endereco")), 80));
                    pst.setString(5, fit(s(rs.getString("numero")), 10));
                    pst.setString(6, fit(s(rs.getString("bairro")), 45));
                    pst.setString(7, fit(extrairNumeros(s(rs.getString("cep"))), 15));
                    pst.setString(8, fit(doc, 19));
                    pst.setString(9, fit(rg, 17));
                    pst.setString(10, fit(ie, 20));
                    pst.setString(11, fit(indicadorIe(rs.getString("tipocontrib"), ie, tipo), 2));
                    pst.setString(12, tipo);
                    pst.setString(13, ativo ? "1" : "0");
                    pst.setString(14, limparTelefone(fone, 14));
                    pst.setString(15, limparTelefone(celular, 14));
                    pst.setString(16, limparTelefone(fax, 14));
                    pst.setString(17, fit(s(rs.getString("email")), 100));
                    pst.setInt(18, ce[0]);
                    pst.setInt(19, ce[0]);
                    pst.setInt(20, ce[1]);
                    pst.setInt(21, ce[1]);
                    pst.setInt(22, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !identidade.isEmpty()) mapa.put(identidade, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AtxXpertClienteStep] ID_ENTIDADE=" + identidade + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente ID_ENTIDADE=" + identidade + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.ENTIDADES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteAtxXpert", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback AtxXpertClienteStep");
    }
}
