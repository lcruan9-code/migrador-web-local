package br.com.lcsistemas.syspdv.ssrestro.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * SS RESTRO ({@code dbo.Clientes}) → {@code lc_sistemas.cliente}.
 *
 * <p><b>O balcão não entra.</b> Nesta origem ele é o {@code Código = 0}, de nome "(GERAL)", e é
 * nele que estão 39.746 dos 45.251 títulos a receber da base de referência — todos baixados.
 * O LC já traz o seu consumidor de fábrica, e migrar o da origem duplica o cadastro (contrato,
 * seção 5). Como nenhum título <b>em aberto</b> pertence a ele, nada de financeiro se perde
 * junto; o step registra no log quantos títulos foram descartados com ele.
 *
 * <p><b>Cliente e fornecedor são tabelas separadas aqui</b>, sem flag de papel e sem nenhum
 * CPF/CNPJ em comum entre as duas (0 pares na base de referência). Há 13 pares de nome igual,
 * que são homônimos ou a mesma pessoa cadastrada dos dois lados — não se deduplica por nome,
 * porque nome não é documento.
 *
 * <p><b>Endereço de entrega.</b> A origem tem um segundo endereço completo nas colunas
 * {@code Titular_*} (o titular do convênio). Ele vai para os campos {@code *2} do LC, que
 * existem exatamente para isso.
 *
 * <p><b>Documento.</b> {@code CNPJ}, {@code CPF} e {@code RG} são {@code decimal(18,0)}: o zero
 * à esquerda se perdeu e é recomposto por {@link SsrestroUtil#documento(String, int)}. Nesta
 * base só há 5 CNPJs e nenhum CPF.
 */
public class SsrestroClienteStep extends StepBase {

    static final String TABELA = "Clientes";

    /** Canal de cliente: 0 é "sem canal" no LC. */
    private static final int CLIENTE_CANAL = 0;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0, balcao = 0;

        if (!SsrestroUtil.temTabela(origem, TABELA)) {
            LOG.warning("[" + getNome() + "] " + TABELA + " nao existe nesta base.");
            ctx.put("mapaClienteSsrestro", mapa);
            contarInseridos(ctx, 0);
            return;
        }

        Set<String> cols = probeColumns(origem, SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(TABELA));
        SsrestroCidadeResolver cidades = new SsrestroCidadeResolver(my, origem);
        int cidDef = ctx.getConfig().getCidadeDefaultId();
        int estDef = ctx.getConfig().getEstadoDefaultId();

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(sqlCliente(cols));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(nome, razao_social, cpf_cnpj, ie_indicador, ie, "
              + "rg, endereco, numero, bairro, cep, referencia, telefone, tel_comercial, fax, "
              + "limite_credito, obs, endereco2, numero2, bairro2, cep2, apelido_adi, email_adi, "
              + "nascimento_adi, ativo, id_cidade, id_estado, id_cidade2, id_estado2, id_pais, "
              + "id_clientecanal, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_PAIS + ","
              + CLIENTE_CANAL + "," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = SsrestroUtil.chave(SsrestroUtil.txt(rs, "codigo"));
                String nome   = SsrestroUtil.txt(rs, "nome").toUpperCase();
                if (!SsrestroUtil.temNome(nome)) { ign++; continue; }

                if (SsrestroUtil.ehBalcao(codigo, nome)) { balcao++; ign++; continue; }

                String cnpj = SsrestroUtil.documento(SsrestroUtil.txt(rs, "cnpj"), 14);
                if (cnpj.isEmpty()) cnpj = SsrestroUtil.documento(SsrestroUtil.txt(rs, "cpf"), 11);
                String ie = SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "ie"));

                String cep  = SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "cep"));
                String cep2 = SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "cep2"));
                int[] cid  = cidades.resolver(SsrestroUtil.txt(rs, "cidade"),
                                              SsrestroUtil.txt(rs, "uf"), cep, cidDef, estDef);
                int[] cid2 = cidades.resolver(SsrestroUtil.txt(rs, "cidade2"),
                                              SsrestroUtil.txt(rs, "uf2"), cep2, cidDef, estDef);

                Date nascimento = safeGetDate(rs, "nascimento");
                boolean ativo = !"0".equals(SsrestroUtil.txt(rs, "ativoflag"))
                             && !"false".equalsIgnoreCase(SsrestroUtil.txt(rs, "ativoflag"));

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(SsrestroUtil.txt(rs, "razaosocial").toUpperCase(), 80));
                    pst.setString(3,  fit(cnpj, 19));
                    // Contrato: vazio nao e' NULL — a regra unica mora em StepBase.indicadorIe.
                    pst.setString(4,  indicadorIe(null, ie, null));
                    pst.setString(5,  fit(ie, 20));
                    // RG nao tem tamanho fixo: so' os digitos, sem recompor zero a esquerda.
                    pst.setString(6,  fit(SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "rg")), 17));
                    pst.setString(7,  fit(SsrestroUtil.txt(rs, "endereco").toUpperCase(), 80));
                    pst.setString(8,  fit(SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "numero")), 10));
                    pst.setString(9,  fit(SsrestroUtil.txt(rs, "bairro").toUpperCase(), 45));
                    pst.setString(10, fit(cep, 15));
                    pst.setString(11, fit(SsrestroUtil.txt(rs, "referencia").toUpperCase(), 80));
                    // Contrato: telefone em campo proprio, nunca so' na observacao.
                    pst.setString(12, limparTelefone(SsrestroUtil.txt(rs, "telefones"), 14));
                    pst.setString(13, fit(limparTelefone(SsrestroUtil.txt(rs, "telefones2"), 14), 25));
                    pst.setString(14, limparTelefone(SsrestroUtil.txt(rs, "fax"), 14));
                    pst.setDouble(15, SsrestroUtil.clamp(numBR(rs, "credito")));
                    pst.setString(16, fit(observacao(rs), 100));
                    pst.setString(17, fit(SsrestroUtil.txt(rs, "endereco2").toUpperCase(), 80));
                    pst.setString(18, fit(SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "numero2")), 10));
                    pst.setString(19, fit(SsrestroUtil.txt(rs, "bairro2").toUpperCase(), 45));
                    pst.setString(20, fit(cep2, 15));
                    pst.setString(21, fit(SsrestroUtil.txt(rs, "apelido").toUpperCase(), 20));
                    pst.setString(22, fit(SsrestroUtil.txt(rs, "email"), 100));
                    if (nascimento != null) pst.setDate(23, nascimento); else pst.setNull(23, Types.DATE);
                    pst.setString(24, ativo ? "1" : "0");
                    pst.setInt(25, cid[0]);
                    pst.setInt(26, cid[1]);
                    pst.setInt(27, cid2[0]);
                    pst.setInt(28, cid2[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] cliente codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] " + balcao + " cadastro(s) de balcao fora (o LC ja tem o seu); "
               + "cidade: " + cidades.resumo());
        ctx.put("mapaClienteSsrestro", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private String sqlCliente(Set<String> cols) {
        StringBuilder sb = new StringBuilder();
        sb.append("SELECT ")
          .append(SsrestroUtil.txt(cols, "c", "Código", "codigo", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Nome", "nome", 50)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Apelido", "apelido", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "RazãoSocial", "razaosocial", 100)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "CNPJ", "cnpj", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "CPF", "cpf", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "IE", "ie", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "RG", "rg", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Ativo", "ativoflag", 10)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "CEP", "cep", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Endereço", "endereco", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Número", "numero", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Complemento", "complemento", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Bairro", "bairro", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Cidade", "cidade", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "UF", "uf", 2)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Referência", "referencia", 80)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Telefones", "telefones", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "FAX", "fax", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "EMail", "email", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Crédito", "credito", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Contato", "contato", 40)).append(", ")
          .append(SsrestroUtil.data(cols, "c", "DataDeNascimento", "nascimento")).append(", ")
          // Endereco do titular do convenio → os campos *2 do LC.
          .append(SsrestroUtil.txt(cols, "c", "Titular", "titular", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Titular_Endereço", "endereco2", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Titular_Número", "numero2", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Titular_Bairro", "bairro2", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Titular_Cidade", "cidade2", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Titular_UF", "uf2", 2)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Titular_CEP", "cep2", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "c", "Titular_Telefones", "telefones2", 25))
          .append(" FROM ").append(SsrestroUtil.ORIGEM).append(".")
          .append(SsrestroUtil.id(TABELA)).append(" c")
          .append(" ORDER BY c.").append(SsrestroUtil.id("Código"));
        return sb.toString();
    }

    /** A obs é complementar: o que não tem coluna própria no LC entra aqui. */
    private static String observacao(ResultSet rs) throws SQLException {
        StringBuilder sb = new StringBuilder(SsrestroProdutoStep.MARCA);
        String contato = SsrestroUtil.txt(rs, "contato");
        String compl   = SsrestroUtil.txt(rs, "complemento");
        String titular = SsrestroUtil.txt(rs, "titular");
        if (!contato.isEmpty()) sb.append(" | CONTATO: ").append(contato.toUpperCase());
        if (!compl.isEmpty())   sb.append(" | COMPL: ").append(compl.toUpperCase());
        if (!titular.isEmpty()) sb.append(" | TITULAR: ").append(titular.toUpperCase());
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
                   "rollback SsrestroClienteStep");
    }
}
