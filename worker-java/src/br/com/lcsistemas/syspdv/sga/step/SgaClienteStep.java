package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGA SISTEMAS (Firebird CLIENTES + CEPS) → lc_sistemas.cliente
 *
 * <p>SCRIPT: source onde {@code length(trim(nomecliente))>=1}. numero_cartao=
 * CODIGOCLIENTE; razao_social=IF(len(cpfcnpj)=14,'',nomecliente); rg/ie: o SCRIPT
 * guarda a mesma coluna RGIE em rg (pessoa física) ou ie (jurídica) — não há RG
 * próprio na origem; referencia=COMPLEMENTO; data_cadastro=DATA_ADERE;
 * limite_credito=LIMITE. cep/endereco/bairro vêm de CEPS via IDCEP; id_cidade/
 * id_estado por IBGE direto (CEPS.IDCIDADE), default da tela.
 *
 * <p>Telefone/celular não estão nas colunas do INSERT do SCRIPT (só em texto no
 * obs) — regra da casa (MEMORIA_MIGRACAO.md §4) manda gravar também nos campos
 * próprios via limparTelefone. Monta ctx.put("mapaClienteSga"):
 * CLIENTES.IDCLIENTE (String) → cliente.id (consumido pelo ReceberStep via VENDAS).
 */
public class SgaClienteStep extends StepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        int ins = 0, err = 0;
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT c.IDCLIENTE, c.CODIGOCLIENTE, c.NOMECLIENTE, c.APELIDO, c.PAI, c.MAE, " +
                "c.TELEFONE, c.CELULAR, c.CPFCNPJ, c.RGIE, c.DATA_ADERE, c.LIMITE, c.E_MAIL, " +
                "c.NUMERO, c.COMPLEMENTO, cp.NUM_CEP, cp.ENDERECO, cp.BAIRRO, cp.IDCIDADE " +
                "FROM CLIENTES c LEFT JOIN CEPS cp ON cp.IDCEP = c.IDCEP " +
                "WHERE c.NOMECLIENTE IS NOT NULL AND CHAR_LENGTH(TRIM(c.NOMECLIENTE)) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(" +
                "numero_cartao, nome, razao_social, apelido_adi, pai_adi, mae_adi, obs, " +
                "telefone, tel_comercial, cep, endereco, bairro, numero, referencia, " +
                "cpf_cnpj, rg, ie, data_cadastro, limite_credito, email_adi, " +
                "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            String agora = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String idCliente = s(rs.getString("IDCLIENTE"));
                String codigoCliente = s(rs.getString("CODIGOCLIENTE"));
                String nome = s(rs.getString("NOMECLIENTE"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String apelido = s(rs.getString("APELIDO"));
                String pai = s(rs.getString("PAI"));
                String mae = s(rs.getString("MAE"));
                String telefone = s(rs.getString("TELEFONE"));
                String celular = s(rs.getString("CELULAR"));
                String cpfCnpj = s(rs.getString("CPFCNPJ"));
                String rgIe = s(rs.getString("RGIE"));
                Date dataAdere = safeGetDate(rs, "DATA_ADERE");
                double limite = numBR(rs, "LIMITE");
                String email = s(rs.getString("E_MAIL"));
                String numero = s(rs.getString("NUMERO"));
                String complemento = s(rs.getString("COMPLEMENTO"));
                String cep = s(rs.getString("NUM_CEP"));
                String endereco = s(rs.getString("ENDERECO"));
                String bairro = s(rs.getString("BAIRRO"));
                Integer ibge = toIntOrNull(rs.getString("IDCIDADE"));

                boolean juridica = cpfCnpj.length() == 14;
                String razaoSocial = juridica ? "" : nome;
                String rg = juridica ? "" : rgIe;
                String ie = juridica ? rgIe : "";
                String apelidoFinal = apelido.length() > 20 ? apelido.substring(0, 20) : apelido;
                String obs = "FONE: " + telefone + "\nCEL: " + celular + "\nMIGRACAO SGA: " + agora;

                int[] ce = (ibge != null) ? mapaCidade.get(ibge) : null;
                int idCidade = ce != null ? ce[0] : cidadeDefault;
                int idEstado = ce != null ? ce[1] : estadoDefault;

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigoCliente, 20));
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razaoSocial, 80));
                    pst.setString(i++, fit(apelidoFinal, 20));
                    pst.setString(i++, fit(pai, 80));
                    pst.setString(i++, fit(mae, 80));
                    pst.setString(i++, obs);
                    pst.setString(i++, limparTelefone(telefone, 14));
                    pst.setString(i++, limparTelefone(celular, 14));
                    pst.setString(i++, fit(cep, 15));
                    pst.setString(i++, fit(endereco, 80));
                    pst.setString(i++, fit(bairro, 45));
                    pst.setString(i++, fit(numero, 10));
                    pst.setString(i++, fit(complemento, 80));
                    pst.setString(i++, fit(cpfCnpj, 19));
                    pst.setString(i++, fit(rg, 17));
                    pst.setString(i++, fit(ie, 20));
                    if (dataAdere != null) pst.setDate(i++, dataAdere); else pst.setNull(i++, Types.DATE);
                    pst.setDouble(i++, limite);
                    pst.setString(i++, fit(email, 100));
                    pst.setInt(i++, idCidade);
                    pst.setInt(i++, idCidade);
                    pst.setInt(i++, idEstado);
                    pst.setInt(i++, idEstado);
                    pst.setInt(i++, ID_PAIS);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !idCliente.isEmpty()) mapa.put(idCliente, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgaClienteStep] IDCLIENTE=" + idCliente + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente IDCLIENTE=" + idCliente + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteSga", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback SgaClienteStep");
    }
}
