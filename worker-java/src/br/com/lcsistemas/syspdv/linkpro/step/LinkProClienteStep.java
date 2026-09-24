package br.com.lcsistemas.syspdv.linkpro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LINK PRO (Postgres public.cliente) → lc_sistemas.cliente
 *
 * <p>Espelha o bloco CLIENTE do script (linhas 292-316). Resolve cidade/estado pelo
 * id_cidade (LinkProCidadeResolver).
 *
 * <p>Deixa {@code ctx["mapaClienteLinkPro"]} ({@code cliente.id_cliente da origem → cliente.id
 * do LC}) para o ReceberStep — o título do Link Pro chega pelo id, não pelo nome.
 *
 * <p><b>Consumidor final:</b> exclui nome in ('Não cadastrado','Consumidor','Diversos')
 * — é o cliente balcão padrão do LC (não migrar).
 *
 * <p>Telefones (se a tabela tiver colunas próprias) vão para os campos próprios
 * telefone/tel_comercial/fax via limparTelefone.
 */
public class LinkProClienteStep extends StepBase {

    /** {@code id_cliente} da origem &rarr; {@code cliente.id} do LC. */
    public static final String CHAVE_MAPA = "mapaClienteLinkPro";

    @Override public String getNome() { return "ClienteStep"; }

    private static final Set<String> EXCLUIR_NOME = new HashSet<>(Arrays.asList(
        "NÃO CADASTRADO", "CONSUMIDOR", "DIVERSOS"));

    private static final String PLACEHOLDER = "********";

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        LinkProCidadeResolver cidades = LinkProCidadeResolver.carregar(
            pg, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        // Telefones não estão no .txt — descobre colunas reais de forma adaptativa.
        // No Link PRO, cliente.fone é varchar[] (array): indexa [1]→telefone, [2]→tel_comercial.
        // Fallback defensivo p/ colunas escalares caso o schema varie entre versões.
        Set<String> cols = probeColumns(pg, "cliente");
        String cFone = pick(cols, "fone", "telefone", "tel", "fone1", "telefone1");
        String selFone, selCel;
        if ("fone".equals(cFone)) { selFone = "fone[1]"; selCel = "fone[2]"; }
        else {
            selFone = cFone != null ? cFone : "NULL";
            String cCel = pick(cols, "celular", "cel", "whatsapp", "fone2", "telefone2");
            selCel = cCel != null ? cCel : "NULL";
        }
        String cFax  = pick(cols, "fax");
        String selFax  = cFax  != null ? cFax : "NULL";

        Map<Integer, Integer> mapaCliente = new HashMap<>();
        int ins = 0, err = 0, ign = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_cliente, cliente_codigo, nome, razao_social, pessoa_fisica, cpf, cnpj, " +
                "logradouro, complemento, numero, bairro, cep, email, insc_estadual, rg, id_cidade, " +
                selFone + " AS fone_src, " + selCel + " AS cel_src, " + selFax + " AS fax_src " +
                "FROM cliente WHERE length(trim(nome)) >= 1");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, endereco, numero, bairro, cep, email_adi, " +
                "cpf_cnpj, ie, rg, tipo, id_cidade, id_cidade2, id_estado, id_estado2, " +
                "id_empresa, ativo, id_pais, id_clientecanal, telefone, tel_comercial, fax) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer idOrigem  = toIntOrNull(rs.getString("id_cliente"));
                String clienteCod = s(rs.getString("cliente_codigo"));
                String nome       = s(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }
                if (EXCLUIR_NOME.contains(nome.toUpperCase())) { ign++; continue; }   // consumidor final

                String razaoRaw = s(rs.getString("razao_social"));
                String pfRaw    = rs.getString("pessoa_fisica");
                String cpf      = s(rs.getString("cpf"));
                String cnpj     = s(rs.getString("cnpj"));
                String logr     = s(rs.getString("logradouro"));
                String compl    = s(rs.getString("complemento"));
                String numero   = s(rs.getString("numero"));
                String bairro   = s(rs.getString("bairro"));
                String cep      = s(rs.getString("cep"));
                String email    = s(rs.getString("email"));
                String ie       = s(rs.getString("insc_estadual"));
                String rg       = s(rs.getString("rg"));
                int    idCidade = rs.getInt("id_cidade");
                String foneSrc  = rs.getString("fone_src");
                String celSrc   = rs.getString("cel_src");
                String faxSrc   = rs.getString("fax_src");

                int[] ce = cidades.resolve(idCidade);

                // pessoa_fisica = 0 → Pessoa Jurídica (J); senão Física (F)
                boolean pj = ehZeroOuFalso(pfRaw);
                String cpfCnpj = pj ? cnpj : cpf;
                String tipo    = pj ? "J" : "F";

                // nome = IF(nome='********', upper(razao_social), upper(nome))
                String nomeFinal = PLACEHOLDER.equals(nome) ? razaoRaw.toUpperCase() : nome.toUpperCase();

                // razao_social = IF(length(cnpj)=14, razao_social||nome, '')
                String cnpjDigits = extrairNumeros(cnpj);
                String razaoFinal = "";
                if (cnpjDigits.length() == 14) {
                    razaoFinal = razaoRaw.isEmpty() ? nome.toUpperCase() : razaoRaw.toUpperCase();
                }

                // endereco = logradouro + ' - ' + (complemento placeholder/null → '')
                String complLimpo = (compl.isEmpty() || PLACEHOLDER.equals(compl)) ? "" : compl;
                String endereco   = logr + " - " + complLimpo;

                try {
                    pst.setString(1,  fit(clienteCod, 20));
                    pst.setString(2,  fit(nomeFinal, 80));
                    pst.setString(3,  fit(razaoFinal, 80));
                    pst.setString(4,  fit(endereco, 80));
                    pst.setString(5,  fit(numero, 10));
                    pst.setString(6,  fit(bairro, 45));
                    pst.setString(7,  fit(cep, 15));
                    pst.setString(8,  fit(email, 100));
                    pst.setString(9,  fit(cpfCnpj, 19));
                    pst.setString(10, fit(ie, 20));
                    pst.setString(11, fit(rg, 17));
                    pst.setString(12, tipo);
                    pst.setInt(13, ce[0]);
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[1]);
                    pst.setInt(16, ce[1]);
                    pst.setInt(17, ID_EMPRESA);
                    pst.setString(18, "1");                        // ativo
                    pst.setInt(19, ID_PAIS);
                    pst.setInt(20, 0);                             // id_clientecanal
                    pst.setString(21, limparTelefone(foneSrc, 14));
                    pst.setString(22, limparTelefone(celSrc, 14)); // tel_comercial ← celular
                    pst.setString(23, limparTelefone(faxSrc, 14));
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && idOrigem != null) {
                        mapaCliente.put(idOrigem, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LinkProClienteStep] codigo=" + clienteCod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + clienteCod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapaCliente);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** pessoa_fisica = 0 / false / f → Pessoa Jurídica. */
    private static boolean ehZeroOuFalso(String v) {
        if (v == null) return false;
        String t = v.trim().toLowerCase();
        return t.equals("0") || t.equals("false") || t.equals("f") || t.equals("n");
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback LinkProClienteStep");
    }
}
