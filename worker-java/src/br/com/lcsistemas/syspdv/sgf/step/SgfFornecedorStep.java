package br.com.lcsistemas.syspdv.sgf.step;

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

/**
 * SGF ({@code TABFORN}) → {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT SERVSIC: {@code insert into lc_sistemas.fornecedor(codigo, razao_social, endereco,
 * bairro, cep, obs, cnpj_cpf, ie, email_site, nome, numero, id_cidade, id_estado, id_empresa)
 * select controle, if(length(cgc)=14,empresa,''), ..., if(fantasia_apelido is null, empresa,
 * ...) ... where length(empresa)>=1} — ou seja, o <b>nome</b> é a fantasia quando existe, e a
 * razão social só vale para quem tem CNPJ.
 *
 * <p><b>Chave medida.</b> O script liga o produto por {@code tabfor.controle}; neste banco
 * {@code TABEST1.LKFORNEC} casa com {@code TABFORN.CODIGO} (6.935 produtos) e com
 * {@code CONTROLE} não casa com nenhum. A ligação é pelo CODIGO, comparado sem os zeros à
 * esquerda ({@code '0001'} x {@code '1'}).
 *
 * <p><b>Telefone nos campos próprios</b> ({@code fone}/{@code fax}), além da obs — o script só
 * empilhava na obs.
 */
public class SgfFornecedorStep extends StepBase {

    private static final int FORNECEDORES_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = SgfUtil.hoje();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, EMPRESA, FANTASIA, ENDERECO, NUMERO, BAIRRO, CEP, CODMUNICIPIO, "
                + "TELEFONE, FAX, CONTATO, CNPJ, INSC, EMAIL FROM TABFORN");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, numero, bairro, "
                + "cep, obs, cnpj_cpf, ie, email_site, fone, fax, id_cidade, id_estado, "
                + "id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String empresa = SgfUtil.txt(rs.getString("EMPRESA"));
                if (empresa.isEmpty()) { ign++; continue; }   // SCRIPT: length(empresa)>=1

                String chave    = SgfUtil.chave(rs.getString("CODIGO"));
                String fantasia = SgfUtil.txt(rs.getString("FANTASIA"));
                String cnpj     = extrairNumeros(rs.getString("CNPJ"));
                String fone     = rs.getString("TELEFONE");
                String fax      = rs.getString("FAX");
                String contato  = SgfUtil.txt(rs.getString("CONTATO"));

                // SCRIPT: nome = fantasia quando existe; razão social só para quem tem CNPJ.
                String nome  = !fantasia.isEmpty() ? fantasia : empresa;
                String razao = cnpj.length() == 14 ? empresa : "";

                int[] cid = mapaCidade.get(ibge(rs.getString("CODMUNICIPIO")));
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                StringBuilder obs = new StringBuilder();
                obs.append("Tel: ").append(SgfUtil.txt(fone))
                   .append("\nFax: ").append(SgfUtil.txt(fax));
                if (!contato.isEmpty()) obs.append("\nContato: ").append(contato);
                obs.append("\nMigracao: ").append(hoje);

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(razao, 80));
                    pst.setString(3,  fit(SgfUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(4,  fit(SgfUtil.txt(rs.getString("NUMERO")), 10));
                    pst.setString(5,  fit(SgfUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(6,  fit(extrairNumeros(rs.getString("CEP")), 20));
                    pst.setString(7,  obs.toString());
                    pst.setString(8,  fit(cnpj, 19));
                    pst.setString(9,  fit(SgfUtil.txt(rs.getString("INSC")), 20));
                    pst.setString(10, fit(SgfUtil.txt(rs.getString("EMAIL")), 80));
                    pst.setString(11, limparTelefone(fone, 14));
                    pst.setString(12, limparTelefone(fax, 14));
                    pst.setInt(13, idCidade);
                    pst.setInt(14, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !chave.isEmpty()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgfFornecedorStep] CODIGO=" + chave + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod=" + chave + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABFORN: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code TABFORN.CODIGO sem zeros → fornecedor.id} (o LKFORNEC do produto e do pagar). */
    public static final String CHAVE_MAPA = "mapaFornecedorSgf";

    static int ibge(String v) {
        Integer i = toIntOrNull(v);
        return i == null ? 0 : i.intValue();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
