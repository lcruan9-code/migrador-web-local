package br.com.lcsistemas.syspdv.farmax.step;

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
 * FARMAX ({@code DISTRIBUIDORES}) → {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.fornecedor(codigo, nome, endereco, bairro, cep,
 * obs, cnpj_cpf, ie, email_site, razao_social, numero, id_cidade, id_estado, id_empresa)
 * select cd_distribuidor, nome, ..., concat('FONE: ',...), if(length(trim(cnpj))>=1,cnpj,cpf),
 * if(length(trim(ie))>=1,ie,rg), email, if(length(trim(cnpj))>=1,razao,''), ... where
 * length(trim(nome))>=1}.
 *
 * <p><b>Telefone vai nos campos próprios.</b> O script só empilha fone/fax/contato na
 * {@code obs}. Aqui {@code FONE} vai para {@code fornecedor.fone} e {@code FAX} para
 * {@code fornecedor.fax}; a obs continua com os três como histórico.
 *
 * <p><b>Cidade.</b> O script cria {@code id_cidade} em DISTRIBUIDORES com {@code default 3260}
 * (Nova Iguaçu/RJ, colhido no banco daquele cliente) e casa
 * {@code cd_municipio = cidades.codigocidade} (IBGE). Aqui o de-para IBGE é em memória e o
 * fallback é a cidade/estado que o operador escolheu no portal.
 *
 * <p>Deixa {@code ctx.mapaFornecedor} ({@code CD_DISTRIBUIDOR → fornecedor.id}) para o
 * PagarStep — no lugar da coluna temporária {@code codigo} que o script criava no destino.
 */
public class FarmaxFornecedorStep extends StepBase {

    /** O LC já nasce com 2 fornecedores de sistema. */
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

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CD_DISTRIBUIDOR, NOME, RAZAO, ENDERECO, NUMERO, BAIRRO, CEP, CD_MUNICIPIO, "
                + "FONE, FAX, CONTATO, CNPJ, CPF, IE, RG, EMAIL FROM DISTRIBUIDORES");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, numero, bairro, "
                + "cep, obs, cnpj_cpf, ie, email_site, fone, fax, id_cidade, id_estado, "
                + "id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer codigo = FarmaxUtil.codigoInt(rs.getString("CD_DISTRIBUIDOR"));
                String nome = FarmaxUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }     // SCRIPT: length(trim(nome))>=1

                String cnpj = FarmaxUtil.txt(rs.getString("CNPJ"));
                String cpf  = FarmaxUtil.txt(rs.getString("CPF"));
                String ie   = FarmaxUtil.txt(rs.getString("IE"));
                String rg   = FarmaxUtil.txt(rs.getString("RG"));
                String fone = rs.getString("FONE");
                String fax  = rs.getString("FAX");
                String contato = FarmaxUtil.txt(rs.getString("CONTATO"));

                // SCRIPT: cnpj quando houver, senão cpf; ie quando houver, senão rg;
                //         razão social só para quem tem cnpj.
                String doc   = !cnpj.isEmpty() ? cnpj : cpf;
                String insc  = !ie.isEmpty() ? ie : rg;
                String razao = !cnpj.isEmpty() ? FarmaxUtil.txt(rs.getString("RAZAO")) : "";

                int[] cid = mapaCidade.get(ibge(rs.getString("CD_MUNICIPIO")));
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                StringBuilder obs = new StringBuilder();
                obs.append("FONE: ").append(FarmaxUtil.txt(fone))
                   .append("\nFAX: ").append(FarmaxUtil.txt(fax))
                   .append("\nCONTATO: ").append(contato);

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(razao, 80));
                    pst.setString(3,  fit(FarmaxUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(4,  fit(FarmaxUtil.txt(rs.getString("NUMERO")), 10));
                    pst.setString(5,  fit(FarmaxUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(6,  fit(extrairNumeros(rs.getString("CEP")), 20));
                    pst.setString(7,  obs.toString());
                    pst.setString(8,  fit(doc, 19));
                    pst.setString(9,  fit(insc, 20));
                    pst.setString(10, fit(FarmaxUtil.txt(rs.getString("EMAIL")), 80));
                    pst.setString(11, limparTelefone(fone, 14));
                    pst.setString(12, limparTelefone(fax, 14));
                    pst.setInt(13, idCidade);
                    pst.setInt(14, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && codigo != null) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FarmaxFornecedorStep] CD_DISTRIBUIDOR=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cd=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo DISTRIBUIDORES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaFornecedor(mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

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
