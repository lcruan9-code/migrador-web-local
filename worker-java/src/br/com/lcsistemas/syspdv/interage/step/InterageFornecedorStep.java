package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * INTERAGE {@code TABFOR} → {@code lc_sistemas.fornecedor}
 *
 * <p><b>Mapeamento do script</b> ({@code 3 - Scrip INTERAGE.txt}, bloco do fornecedor):
 * <pre>
 * razao_social ← UPPER(NOMFOR)
 * nome         ← FANFOR vazio/nulo ? UPPER(NOMFOR) : UPPER(FANFOR)
 *                (e o script ainda faz "SET nome = razao_social WHERE nome = '' OR IS NULL")
 * endereco     ← UPPER(ENDFOR)          bairro ← UPPER(BAIFOR)        cep ← CEP
 * obs          ← 'CIDADE: &lt;cidade&gt; - &lt;uf&gt;\nFONE1: …\nFONE2: …'
 * email_site   ← EMAIL                  cnpj_cpf ← REPLACE(CNPJ,'*','')   ie ← INSCEST
 * id_cidade / id_estado ← cidade por NOME + UF, com o padrão do portal para quem não casa
 * id_empresa   ← 1                      ativo ← '1'
 * </pre>
 *
 * <p><b>Além do script (regra fixa da casa, memória §4):</b> {@code fone ← FONE1} e
 * {@code fax ← FAX} nos campos próprios via {@code limparTelefone(x,14)} — o script joga os
 * telefones só na {@code obs}, e a {@code obs} é complementar, nunca substitui os campos.
 *
 * <p><b>Não usado de propósito:</b> {@code NRENDFOR} e {@code TPPESSOA}. O script não os
 * seleciona, o gabarito mostra {@code fornecedor.numero} sempre vazia, e o
 * {@code AjusteGeralStep} já deriva {@code tipo} do tamanho do CNPJ/CPF.
 *
 * <p><b>O script cria uma coluna {@code fornecedor.codigo} na staging</b> só para religar a FK
 * do produto/pagar, e a apaga no fim. Aqui não se altera o schema de destino: o vínculo fica em
 * {@code ctx.setMapaFornecedor()} ({@code CODFOR} int → {@code fornecedor.id}), consumido pelo
 * {@link InterageProdutoStep} ({@code FORPRO01}) e pelo {@link InteragePagarStep}.
 *
 * <p><b>TABFOR vazia é caso real</b> (o banco de teste tem 0 fornecedores): o step termina com
 * {@code ins=0} e um aviso no log, sem falhar — quem depende dele (pagar) trata o mapa vazio.
 */
public class InterageFornecedorStep extends InterageStepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        Map<String, int[]> cidades;
        try {
            cidades = carregarCidadesPorNome(my);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando cidades: " + e.getMessage(), e);
        }
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODFOR, NOMFOR, FANFOR, ENDFOR, BAIFOR, CEP, CIDADE, UF, "
                + "FONE1, FONE2, FAX, EMAIL, CNPJ, INSCEST "
                + "FROM TABFOR ORDER BY CODFOR");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor("
                + "razao_social, nome, endereco, bairro, cep, obs, email_site, cnpj_cpf, ie, "
                + "fone, fax, id_cidade, id_estado, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ",'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer codfor = toIntOrNull(txt(rs, "CODFOR"));
                String nomfor = txt(rs, "NOMFOR");
                if (nomfor.isEmpty()) { ign++; continue; }

                String fanfor = txt(rs, "FANFOR");
                String nome = fanfor.isEmpty() ? nomfor.toUpperCase() : fanfor.toUpperCase();
                String cidade = txt(rs, "CIDADE");
                String uf = txt(rs, "UF");
                String fone1 = txt(rs, "FONE1");
                String fone2 = txt(rs, "FONE2");
                String fax = txt(rs, "FAX");
                // script: update tabfor set cnpj = replace(cnpj, '*', '')
                String cnpj = txt(rs, "CNPJ").replace("*", "").trim();

                int[] ce = resolverCidade(cidades, cidade, uf, cidadeDef, estadoDef);

                try {
                    pst.setString(1, fit(nomfor.toUpperCase(), 80));            // razao_social
                    pst.setString(2, fit(nome, 80));                            // nome
                    pst.setString(3, fit(txt(rs, "ENDFOR").toUpperCase(), 80)); // endereco
                    pst.setString(4, fit(txt(rs, "BAIFOR").toUpperCase(), 45)); // bairro
                    pst.setString(5, fit(txt(rs, "CEP"), 20));                  // cep
                    pst.setString(6, obsFornecedor(cidade, uf, fone1, fone2));  // obs (longtext)
                    pst.setString(7, fit(txt(rs, "EMAIL"), 80));                // email_site
                    pst.setString(8, fit(cnpj, 19));                            // cnpj_cpf
                    pst.setString(9, fit(txt(rs, "INSCEST"), 20));              // ie
                    // O destino so' tem 'fone': com o mapeamento fixo em FONE1, fornecedor
                    // que so' preencheu o FONE2 ficava sem telefone no cadastro, com o numero
                    // visivel apenas na obs.
                    pst.setString(10, primeiroFone(14, fone1, fone2));         // fone
                    pst.setString(11, limparTelefone(fax, 14));                 // fax
                    pst.setInt(12, ce[0]);                                      // id_cidade
                    pst.setInt(13, ce[1]);                                      // id_estado
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next() && codfor != null) {
                        mapa.put(codfor, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageFornecedorStep] codfor=" + codfor + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codfor=" + codfor + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABFOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaFornecedor(mapa);
        if (ins == 0) {
            LOG.info("[InterageFornecedorStep] TABFOR sem fornecedor migrável (ignorados=" + ign
                + "). É caso real neste sistema: produto fica sem id_fornecedor e o pagar sai vazio.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
                   "rollback InterageFornecedorStep");
    }
}
