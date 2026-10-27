package br.com.lcsistemas.syspdv.ssrestro.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * SS RESTRO ({@code dbo.Fornecedores}) → {@code lc_sistemas.fornecedor}.
 *
 * <p><b>Esta tabela é o cadastro de contrapartes, não só de fornecedores.</b> Ela tem
 * {@code CTPS}, {@code DataAdmissao}, {@code Salario} e {@code Jornada} ao lado de CNPJ e IE, e
 * cinco marcas de papel: {@code Funcionário}, {@code Vendedor}, {@code Garçon},
 * {@code Entregador}, {@code Transportador} e {@code Usuário}. Na base de referência 22 dos 135
 * têm algum papel marcado — gente da casa, com nome próprio (ADMIN, DIARISTA, ATENDIMENTO).
 *
 * <p><b>Por que todos os 135 entram assim mesmo.</b> O restaurante <i>paga</i> essas pessoas: a
 * tabela de históricos tem SALARIO, PRO LABORE, FERIAS, ADIANTAMENTO e COMISSOES, e um título a
 * pagar pendurado num funcionário é dívida de verdade. Deixar as 22 de fora derrubaria esses
 * títulos junto, que é perder dado real para ganhar arrumação. O papel vai registrado na
 * {@code obs}, para o cliente separar no LC depois.
 *
 * <p>Isso não contraria a regra do cadastro genérico: nenhum destes é placeholder. A medição
 * procurou "DIVERSOS", "GERAL", "PADRÃO" e "SEM FORNECEDOR" e não achou nenhum — os 135 são
 * pessoas e empresas com nome.
 *
 * <p><b>Documento.</b> {@code CNPJ} e {@code CPF} são {@code decimal(18,0)}: o zero à esquerda
 * se perdeu. Os 5 CNPJs desta base chegaram com 12 e 13 dígitos e são recompostos para 14 por
 * {@link SsrestroUtil#documento(String, int)}.
 */
public class SsrestroFornecedorStep extends StepBase {

    static final String TABELA = "Fornecedores";

    /** As marcas de papel da origem, na ordem em que entram na obs. */
    private static final String[][] PAPEIS = {
        { "Funcionário",   "FUNCIONARIO"   },
        { "Garçon",        "GARCOM"        },
        { "Entregador",    "ENTREGADOR"    },
        { "Vendedor",      "VENDEDOR"      },
        { "Transportador", "TRANSPORTADOR" },
        { "Usuário",       "USUARIO"       },
    };

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3",
                   "reset AI fornecedor");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0, comPapel = 0;

        if (!SsrestroUtil.temTabela(origem, TABELA)) {
            LOG.warning("[" + getNome() + "] " + TABELA + " nao existe nesta base.");
            ctx.put("mapaFornecedorSsrestro", mapa);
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
            rs = st.executeQuery(sqlFornecedor(cols));

            pst = prepararInsert(my,
                // A fornecedor do LC nao tem complemento nem id_pais — o complemento da origem
                // vai para a obs, que e' onde cabe sem inventar coluna.
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, endereco, "
              + "numero, bairro, cep, fone, fax, email_site, obs, id_cidade, id_estado, "
              + "ativo, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SsrestroUtil.txt(rs, "nome").toUpperCase();
                if (!SsrestroUtil.temNome(nome)) { ign++; continue; }

                String codigo = SsrestroUtil.chave(SsrestroUtil.txt(rs, "codigo"));

                String cnpj = SsrestroUtil.documento(SsrestroUtil.txt(rs, "cnpj"), 14);
                if (cnpj.isEmpty()) cnpj = SsrestroUtil.documento(SsrestroUtil.txt(rs, "cpf"), 11);

                String cep = SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "cep"));
                int[] cid = cidades.resolver(SsrestroUtil.txt(rs, "cidade"),
                                             SsrestroUtil.txt(rs, "uf"), cep, cidDef, estDef);

                String papel = papeis(rs);
                if (!papel.isEmpty()) comPapel++;

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(SsrestroUtil.txt(rs, "razaosocial").toUpperCase(), 80));
                    pst.setString(3,  fit(cnpj, 19));
                    pst.setString(4,  fit(SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "ie")), 20));
                    pst.setString(5,  fit(SsrestroUtil.txt(rs, "endereco").toUpperCase(), 80));
                    pst.setString(6,  fit(SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "numero")), 10));
                    pst.setString(7,  fit(SsrestroUtil.txt(rs, "bairro").toUpperCase(), 45));
                    pst.setString(8,  fit(cep, 20));
                    // Contrato: telefone em campo proprio, nunca so' na observacao.
                    pst.setString(9,  limparTelefone(SsrestroUtil.txt(rs, "telefones"), 14));
                    pst.setString(10, limparTelefone(SsrestroUtil.txt(rs, "fax"), 14));
                    pst.setString(11, fit(SsrestroUtil.txt(rs, "email"), 80));
                    pst.setString(12, observacao(papel, SsrestroUtil.txt(rs, "contato"),
                                                SsrestroUtil.txt(rs, "complemento")));
                    pst.setInt(13, cid[0]);
                    pst.setInt(14, cid[1]);
                    pst.setString(15, ativo(rs) ? "1" : "0");
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] fornecedor codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] " + comPapel + " com papel de gente da casa (marcado na obs); "
               + "cidade: " + cidades.resumo());
        ctx.put("mapaFornecedorSsrestro", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private String sqlFornecedor(Set<String> cols) {
        StringBuilder sb = new StringBuilder();
        sb.append("SELECT ")
          .append(SsrestroUtil.txt(cols, "f", "Código", "codigo", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Nome", "nome", 50)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "RazãoSocial", "razaosocial", 100)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "CNPJ", "cnpj", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "CPF", "cpf", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "IE", "ie", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "CEP", "cep", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Endereço", "endereco", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Número", "numero", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Complemento", "complemento", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Bairro", "bairro", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Cidade", "cidade", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "UF", "uf", 2)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Telefones", "telefones", 30)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "FAX", "fax", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "EMail", "email", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Contato", "contato", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "f", "Ativo", "ativoflag", 10));
        for (int i = 0; i < PAPEIS.length; i++) {
            sb.append(", ").append(SsrestroUtil.txt(cols, "f", PAPEIS[i][0], "papel" + i, 10));
        }
        sb.append(" FROM ").append(SsrestroUtil.ORIGEM).append(".")
          .append(SsrestroUtil.id(TABELA)).append(" f")
          .append(" ORDER BY f.").append(SsrestroUtil.id("Código"));
        return sb.toString();
    }

    /** Os papéis marcados na origem, separados por barra ("FUNCIONARIO/GARCOM"). */
    private static String papeis(ResultSet rs) throws SQLException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PAPEIS.length; i++) {
            String v = SsrestroUtil.txt(rs, "papel" + i);
            if ("1".equals(v) || "true".equalsIgnoreCase(v)) {
                if (sb.length() > 0) sb.append("/");
                sb.append(PAPEIS[i][1]);
            }
        }
        return sb.toString();
    }

    private static String observacao(String papel, String contato, String complemento) {
        StringBuilder sb = new StringBuilder(SsrestroProdutoStep.MARCA);
        if (!papel.isEmpty())       sb.append(" | ").append(papel);
        if (!contato.isEmpty())     sb.append(" | CONTATO: ").append(contato.toUpperCase());
        if (!complemento.isEmpty()) sb.append(" | COMPLEMENTO: ").append(complemento.toUpperCase());
        return sb.toString();
    }

    /** {@code Ativo = 0} nesta origem é cadastro afastado, não apagado: entra inativo. */
    private static boolean ativo(ResultSet rs) throws SQLException {
        String v = SsrestroUtil.txt(rs, "ativoflag");
        return !"0".equals(v) && !"false".equalsIgnoreCase(v);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
                   "rollback SsrestroFornecedorStep");
    }
}
