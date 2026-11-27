package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.clientes) -> lc_sistemas.cliente
 *
 * Le clientes do host. Resolve id_cidade/id_estado via codigo_municipio (IBGE).
 * Salva mapaCliente: id_cliente(host) -> id_cliente(lc) para uso no ReceberStep.
 *
 * ie/rg: cpf_cnpj de 11 digitos = PF -> rg=ie_rg, ie=''; senao ie=ie_rg, rg=''.
 */
public class ClienteStep extends StepBase {

    @Override
    public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        // AUTO_INCREMENT = 3, nao 1: o DELETE acima PRESERVA os clientes fixos de id 1 e 2 que
        // o banco_novo.sql cria ("CLIENTE FINAL" e "SAIDAS"), entao comecar em 1 faz as duas
        // primeiras linhas da origem colidirem com eles e serem rejeitadas por chave primaria.
        // Foi o que aconteceu no job 78f16de5 (HOST, 25/11/2026): "erros=2", e os clientes
        // perdidos eram VAREJO e LOJA ZE DA CEBOLA 02 — cadastros reais da loja. A mensagem do
        // H2 mostra a linha EXISTENTE no conflito, nao a que entrava: ler "CLIENTE FINAL" ali
        // e' armadilha.
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;
        Map<Integer, Integer> mapaCliente = new HashMap<Integer, Integer>();

        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT id_cliente, cliente, raz_social, cpf_cnpj, " +
                "logradouro, numero, complemento, bairro, cep, " +
                "FONE, CELULAR, CELULAR2, pai, mae, email, lmte_credito, ie_rg, " +
                "codigo_municipio " +
                "FROM CLIENTES " +
                "WHERE CHAR_LENGTH(TRIM(cliente)) >= 1");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao,nome,razao_social,cpf_cnpj," +
                "endereco,numero,referencia,bairro,cep," +
                "telefone,tel_comercial,fax,obs," +
                "pai_adi,mae_adi,email_adi,limite_credito,ie,rg," +
                "id_cidade,id_cidade2,id_estado,id_estado2,id_pais,id_clientecanal,id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    idCliente  = rs.getInt(1);
                String nome       = rs.getString(2);
                if (nome == null || nome.trim().isEmpty()) continue;
                String razSocial  = rs.getString(3);
                String cpfCnpj    = rs.getString(4);
                String logradouro = rs.getString(5);
                String numero     = rs.getString(6);
                String complement = rs.getString(7);
                String bairro     = rs.getString(8);
                String cep        = rs.getString(9);
                String fone       = rs.getString(10);
                String celular    = rs.getString(11);
                String celular2   = rs.getString(12);
                String pai        = rs.getString(13);
                String mae        = rs.getString(14);
                String email      = rs.getString(15);
                double limCred    = rs.getDouble(16);
                String ieRg       = rs.getString(17);
                int    codMunicio = rs.getInt(18);

                int[] cid = mapaCidade.get(codMunicio);
                int idCidade = (cid != null) ? cid[0] : cidadeDef;
                int idEstado = (cid != null) ? cid[1] : estadoDef;

                String razaoFinal = (razSocial != null && razSocial.trim().length() >= 1)
                                  ? razSocial.trim() : nome.trim();

                String cpf = cpfCnpj != null ? cpfCnpj.trim() : "";
                String ie  = (cpf.length() == 11) ? "" : (ieRg != null ? ieRg.trim() : "");
                String rg  = (cpf.length() == 11) ? (ieRg != null ? ieRg.trim() : "") : "";

                String obs = "FONE: " + (fone    != null ? fone    : "") +
                             "\nCELULAR: " + (celular  != null ? celular  : "") +
                             "\nCELULAR 2: " + (celular2 != null ? celular2 : "") +
                             "\n\nMIGRACAO HOST";

                try {
                    pst.setString(1, String.valueOf(idCliente));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(razaoFinal, 80));
                    pst.setString(4, cpf);
                    pst.setString(5, fit(logradouro, 80));
                    pst.setString(6, fit(numero, 10));
                    pst.setString(7, fit(complement, 80));
                    pst.setString(8, fit(bairro, 45));
                    pst.setString(9, fit(cep, 15));
                    pst.setString(10, limparTelefone(fone, 14));      // telefone   <- FONE
                    pst.setString(11, limparTelefone(celular, 14));   // tel_comercial <- CELULAR
                    pst.setString(12, limparTelefone(celular2, 14));  // fax        <- CELULAR2
                    pst.setString(13, fit(obs, 100));
                    pst.setString(14, fit(pai, 100));
                    pst.setString(15, fit(mae, 100));
                    pst.setString(16, fit(email, 100));
                    pst.setDouble(17, limCred);
                    pst.setString(18, fit(ie, 20));
                    pst.setString(19, fit(rg, 17));
                    pst.setInt(20, idCidade);
                    pst.setInt(21, idCidade);
                    pst.setInt(22, idEstado);
                    pst.setInt(23, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapaCliente.put(idCliente, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ClienteStep] Erro id_cliente=" + idCliente + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaCliente(mapaCliente);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ClienteStep");
    }
}
