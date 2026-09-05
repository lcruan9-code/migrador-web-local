package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * INTERAGE (Firebird TABFOR) → lc_sistemas.fornecedor
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 188-210): razao_social=nomfor; nome=fanfor
 * (senão nomfor); endereco/bairro/cep 1:1; obs = bloco CIDADE/FONE1/FONE2 (histórico);
 * cnpj_cpf=cnpj; ie=inscest; cidade/estado via nome+uf (InterageCidadeResolver — TABFOR não
 * guarda id_cidade/id_estado prontos, essas colunas só existiam após o ALTER+UPDATE em
 * MySQL do .txt original, linhas 28-44). Filtro nomfor não vazio.
 *
 * <p>O .txt cria uma coluna auxiliar {@code lc_sistemas.fornecedor.codigo} (linha 195) só
 * para religar o FK ao produto/pagar, e a remove no fim (linha 394-395) — NÃO alteramos o
 * schema de destino para isso (regra do projeto): o mapeamento fica em
 * {@code ctx.mapaFornecedor} (TABFOR.codfor(int) → fornecedor.id).
 *
 * <p>Telefones (regra obrigatória do projeto, mesmo o .txt só jogando tudo em obs): fone ←
 * FONE1, fax ← FONE2, via {@code limparTelefone}.
 */
public class InterageFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        InterageCidadeResolver cidades = InterageCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODFOR, NOMFOR, FANFOR, ENDFOR, BAIFOR, CEP, CIDADE, UF, FONE1, FONE2, " +
                "EMAIL, CNPJ, INSCEST FROM TABFOR WHERE CHAR_LENGTH(TRIM(NOMFOR)) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(" +
                "razao_social, nome, endereco, bairro, cep, obs, email_site, cnpj_cpf, ie, " +
                "fone, fax, id_cidade, id_estado, id_empresa, ativo) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,1,'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codfor  = rs.getInt("CODFOR");
                String nomfor  = s(rs.getString("NOMFOR"));
                if (nomfor.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String fanfor  = s(rs.getString("FANFOR"));
                String endfor  = s(rs.getString("ENDFOR"));
                String baifor  = s(rs.getString("BAIFOR"));
                String cep     = s(rs.getString("CEP"));
                String cidadeNome = s(rs.getString("CIDADE"));
                String uf         = s(rs.getString("UF"));
                String fone1   = s(rs.getString("FONE1"));
                String fone2   = s(rs.getString("FONE2"));
                String email   = s(rs.getString("EMAIL"));
                String cnpj    = s(rs.getString("CNPJ"));
                String inscest = s(rs.getString("INSCEST"));

                String nome = fanfor.isEmpty() ? nomfor : fanfor;
                String obs = "CIDADE: " + cidadeNome + " - " + uf + "\nFONE1: " + fone1 + "\nFONE2: " + fone2;

                int[] ce = cidades.resolve(cidadeNome, uf);

                try {
                    int i = 1;
                    pst.setString(i++, fit(nomfor, 80));       // razao_social
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(endfor, 80));
                    pst.setString(i++, fit(baifor, 45));
                    pst.setString(i++, fit(cep, 20));
                    pst.setString(i++, obs);                   // obs longtext
                    pst.setString(i++, fit(email, 80));
                    pst.setString(i++, fit(cnpj, 19));
                    pst.setString(i++, fit(inscest, 20));
                    pst.setString(i++, limparTelefone(fone1, 14));  // fone
                    pst.setString(i++, limparTelefone(fone2, 14));  // fax
                    pst.setInt(i++, ce[0]);
                    pst.setInt(i, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codfor, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageFornecedorStep] codfor=" + codfor + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codfor=" + codfor + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABFOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaFornecedor(mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback InterageFornecedorStep");
    }
}
