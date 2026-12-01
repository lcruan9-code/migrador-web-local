package br.com.lcsistemas.syspdv.imendes.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * iMendes ({@code CLIENTES}) → {@code lc_sistemas.cliente}.
 *
 * <p><b>A loja quase não usa cadastro de cliente.</b> Medido em 30/11/2026: a tabela tem
 * <b>2 linhas em cada base</b>, e uma delas é o "CONSUMIDOR" (código 0), que não migra pelo
 * padrão do LC. Sobra <b>um cliente por loja</b>: a Câmara Municipal de Manoel Urbano na
 * ALZEMIR e a Hernandes Atacado na PARAISO — os dois pessoa jurídica.
 *
 * <p>A busca foi exaustiva antes de aceitar esse número: nenhuma outra tabela com CLI, PESSOA,
 * CONSUMIDOR ou COMPRADOR no nome tem mais de 10 linhas, e o {@code VENDAS_NFCE.CLIENTE} é
 * zero em 43.992 das 43.996 vendas da ALZEMIR. É varejo de balcão — o cadastro não existe
 * mesmo.
 *
 * <p><b>{@code AUTO_INCREMENT = 3</b>, não 1: o {@code DELETE} preserva os clientes fixos de id
 * 1 e 2 do {@code banco_novo.sql}, e começar em 1 faria as duas primeiras linhas da origem
 * colidirem com eles por chave primária. Foi exatamente o defeito que custou 2 clientes no job
 * 78f16de5 do HOST/HOTLINE.
 *
 * <p>Telefone vai nos campos próprios ({@code telefone} e {@code tel_comercial}), nunca só na
 * observação.
 */
public class ImendesClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int empresa = ImendesEmpresaStep.empresaAtual(ctx);
        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        if (empresa == 1) {
            exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
            execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3",
                "reset AI cliente");
        }

        java.util.Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());

        int ins = 0, err = 0, balcao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, FANTASIA, CNPJ, CPF, IE, RG, ENDERECO, NUMERO,"
                + " COMPLEMENTO, BAIRRO, CEP, CIDADE, COD_CIDADE, UF, TELEFONE, CELULAR,"
                + " EMAIL, FISICA, ATIVO, LIMITE_CREDITO"
                + "  FROM CLIENTES ORDER BY CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente("
                + "nome, razao_social, cpf_cnpj, ie, rg, endereco, numero, referencia, bairro,"
                + " cep, telefone, tel_comercial, email_adi, limite_credito, obs, ativo,"
                + " id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal,"
                + " id_empresa)"
                + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,?)");

            while (rs.next()) {
                int codigo = rs.getInt("CODIGO");
                String nome = ImendesUtil.txt(rs, "NOME");
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                if (ImendesUtil.ehConsumidorFinal(codigo, nome)) {
                    balcao++;
                    contarIgnorados(ctx, 1);
                    continue;
                }

                String cnpj = ImendesUtil.digitos(ImendesUtil.txt(rs, "CNPJ"));
                String cpf  = ImendesUtil.digitos(ImendesUtil.txt(rs, "CPF"));
                String doc  = !cnpj.isEmpty() ? cnpj : cpf;
                boolean fisica = "F".equalsIgnoreCase(ImendesUtil.txt(rs, "FISICA"));

                String fantasia = ImendesUtil.txt(rs, "FANTASIA");
                String ie = ImendesUtil.digitos(ImendesUtil.txt(rs, "IE"));
                String rg = ImendesUtil.txt(rs, "RG");

                int[] cid = resolverCidade(mapaCidade,
                    ImendesUtil.digitos(ImendesUtil.txt(rs, "COD_CIDADE")),
                    cidadeDefault, estadoDefault);

                String obs = "MIGRACAO IMENDES — codigo de origem " + codigo
                    + " (loja " + empresa + ")";

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(fantasia.isEmpty() ? nome : fantasia, 80));
                    pst.setString(i++, fit(doc, 18));
                    pst.setString(i++, fisica ? "" : fit(ie, 20));
                    pst.setString(i++, fisica ? fit(rg, 20) : "");
                    pst.setString(i++, fit(ImendesUtil.txt(rs, "ENDERECO"), 80));
                    pst.setString(i++, fit(ImendesUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(i++, fit(ImendesUtil.txt(rs, "COMPLEMENTO"), 50));
                    pst.setString(i++, fit(ImendesUtil.txt(rs, "BAIRRO"), 40));
                    pst.setString(i++, fit(ImendesUtil.digitos(ImendesUtil.txt(rs, "CEP")), 9));
                    pst.setString(i++, limparTelefone(ImendesUtil.txt(rs, "TELEFONE"), 14));
                    pst.setString(i++, limparTelefone(ImendesUtil.txt(rs, "CELULAR"), 14));
                    pst.setString(i++, fit(ImendesUtil.txt(rs, "EMAIL"), 60));
                    pst.setDouble(i++, ImendesUtil.real(rs.getDouble("LIMITE_CREDITO")));
                    pst.setString(i++, obs);
                    pst.setString(i++, "0".equals(ImendesUtil.txt(rs, "ATIVO")) ? "0" : "1");
                    pst.setInt(i++, cid[0]);
                    pst.setInt(i++, cid[0]);
                    pst.setInt(i++, cid[1]);
                    pst.setInt(i++, cid[1]);
                    pst.setInt(i++, empresa);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ImendesClienteStep] empresa=" + empresa + " CODIGO=" + codigo
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente empresa=" + empresa + " CODIGO=" + codigo
                        + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ImendesClienteStep] empresa " + empresa + ": " + ins + " cliente(s), "
            + balcao + " de balcao descartado(s) (o LC ja' tem o consumidor final).");
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /**
     * Cidade do LC pelo código IBGE da origem; sem ela, o default que o portal mandou.
     *
     * <p>Pelo {@code carregarMapaCidade} do StepBase: a tabela {@code cidades} guarda o IBGE em
     * {@code codigocidade} e o estado em {@code iduf}, não em {@code ibge}/{@code id_estados}.
     */
    private int[] resolverCidade(java.util.Map<Integer, int[]> mapa, String ibge,
                                 int cidadeDefault, int estadoDefault) {
        if (ibge.length() != 7) return new int[]{ cidadeDefault, estadoDefault };
        int[] achado = mapa.get(Integer.valueOf(Integer.parseInt(ibge)));
        return achado != null ? achado : new int[]{ cidadeDefault, estadoDefault };
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback ImendesClienteStep");
    }
}
