package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGA SISTEMAS (Firebird FORNECEDORES + CEPS) → lc_sistemas.fornecedor
 *
 * <p>SCRIPT: source onde {@code length(trim(nomefornecedor))>=1}. razao_social =
 * IF(len(cpfcnpj)=14, nomefornecedor, ''); cep/endereco/bairro vêm de CEPS via
 * IDCEP; id_cidade/id_estado por IBGE direto (CEPS.IDCIDADE → lc_sistemas.cidades.
 * codigocidade), default = da tela (portal), não os hardcoded do SCRIPT.
 *
 * <p>O SCRIPT altera {@code lc_sistemas.fornecedor} para ganhar uma coluna
 * {@code codigo} temporária (usada depois para achar id_fornecedor do produto via
 * PROREFERENCIA). Aqui isso vira só um mapa Java — sem tocar o schema do destino.
 * Monta dois mapas: ctx.put("mapaFornecedorSgaCodigo") CODIGOFORNECEDOR→id (produto,
 * via PROREFERENCIA) e ctx.put("mapaFornecedorSgaNome") NOME(upper)→id (pagar, que o
 * SCRIPT liga por nome, não por código).
 *
 * <p>Telefone/fax não estão nas colunas do INSERT do SCRIPT (só aparecem em texto no
 * obs) — regra da casa (MEMORIA_MIGRACAO.md §4) manda gravar também nos campos
 * próprios via limparTelefone.
 */
public class SgaFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        int ins = 0, err = 0;
        Map<String, Integer> mapaCodigo = new HashMap<>();
        Map<String, Integer> mapaNome = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT f.CODIGOFORNECEDOR, f.NOMEFORNECEDOR, f.CPFCNPJ, f.RGIE, f.TELEFONE, f.FAX, " +
                "f.E_MAIL, f.NUMERO, c.NUM_CEP, c.ENDERECO, c.BAIRRO, c.IDCIDADE " +
                "FROM FORNECEDORES f LEFT JOIN CEPS c ON c.IDCEP = f.IDCEP " +
                "WHERE f.NOMEFORNECEDOR IS NOT NULL AND CHAR_LENGTH(TRIM(f.NOMEFORNECEDOR)) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, cep, endereco, bairro, obs, cnpj_cpf, ie, email_site, numero, " +
                "fone, fax, id_cidade, id_estado, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String codigo = s(rs.getString("CODIGOFORNECEDOR"));
                String nome = s(rs.getString("NOMEFORNECEDOR"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String cpfCnpj = s(rs.getString("CPFCNPJ"));
                String rgIe = s(rs.getString("RGIE"));
                String telefone = s(rs.getString("TELEFONE"));
                String fax = s(rs.getString("FAX"));
                String email = s(rs.getString("E_MAIL"));
                String numero = s(rs.getString("NUMERO"));
                String cep = s(rs.getString("NUM_CEP"));
                String endereco = s(rs.getString("ENDERECO"));
                String bairro = s(rs.getString("BAIRRO"));
                Integer ibge = toIntOrNull(rs.getString("IDCIDADE"));

                String razaoSocial = cpfCnpj.length() == 14 ? nome : "";
                String obs = "FONE: " + telefone + "\nFAX: " + fax + "\nMIGRACAO SGA: " + agora;

                int[] ce = (ibge != null) ? mapaCidade.get(ibge) : null;
                int idCidade = ce != null ? ce[0] : cidadeDefault;
                int idEstado = ce != null ? ce[1] : estadoDefault;

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razaoSocial, 80));
                    pst.setString(i++, fit(cep, 20));
                    pst.setString(i++, fit(endereco, 80));
                    pst.setString(i++, fit(bairro, 45));
                    pst.setString(i++, obs);
                    pst.setString(i++, fit(cpfCnpj, 19));
                    pst.setString(i++, fit(rgIe, 20));
                    pst.setString(i++, fit(email, 80));
                    pst.setString(i++, fit(numero, 10));
                    pst.setString(i++, limparTelefone(telefone, 14));
                    pst.setString(i++, limparTelefone(fax, 14));
                    pst.setInt(i++, idCidade);
                    pst.setInt(i++, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        int id = gk.getInt(1);
                        if (!codigo.isEmpty()) mapaCodigo.put(codigo, id);
                        mapaNome.put(nome.toUpperCase(), id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgaFornecedorStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECEDORES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorSgaCodigo", mapaCodigo);
        ctx.put("mapaFornecedorSgaNome", mapaNome);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback SgaFornecedorStep");
    }
}
