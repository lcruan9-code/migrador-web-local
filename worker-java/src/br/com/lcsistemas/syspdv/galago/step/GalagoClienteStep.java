package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GALAGO CLIENTES → lc_sistemas.cliente. Espelha o bloco CLIENTE do .txt.
 *
 * <p><b>Telefone (regra obrigatória da skill, já prevista no próprio .txt):</b> FONERESIDENCIAL
 * vai para o campo próprio {@code telefone} e FONEMOVEL para {@code tel_comercial} — via
 * {@link #limparTelefone(String, int)} (o .txt fazia um REPLACE manual equivalente,
 * {@code replace(fone,') ',')9')}, só para o padrão "(DD) XXXX-XXXX" sem o 9º dígito;
 * limparTelefone cobre esse e outros formatos). FONECONTATO/CONTATO ficam só na obs
 * (sem coluna própria no destino para "contato").
 *
 * <p>numero_cartao = CODIGO (chave de FK do ReceberStep, via {@link MigracaoContext#setMapaCliente}).
 * Cidade: CLIENTES.CODCIDADER (IBGE) → mapa de cidades do destino, default Formosa/GO (5471/9),
 * mesmo valor do {@code DEFAULT} que o .txt usa no {@code ALTER TABLE ... id_cidade DEFAULT 5471}.
 */
public class GalagoClienteStep extends GalagoStepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        MigracaoConfig cfg = ctx.getConfig();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidDef = cfg.getCidadeDefaultId() > 0 ? cfg.getCidadeDefaultId() : 5471;
        int estDef = cfg.getEstadoDefaultId() > 0 ? cfg.getEstadoDefaultId() : 9;

        Map<Integer, Integer> mapaCli = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, ENDERECOR, BAIRROR, CEPR, RG, CPF, CNPJ, INSCRICAO, " +
                "FONERESIDENCIAL, FONEMOVEL, FONECONTATO, CONTATO, COMPLEMENTOR, NUMEROR, CODCIDADER FROM CLIENTES");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, bairro, cep, rg, " +
                "cpf_cnpj, ie, telefone, tel_comercial, obs, referencia, numero, id_cidade, id_cidade2, id_estado, " +
                "id_estado2, id_pais, id_clientecanal, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,34,0,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer codigo = toIntOrNull(sCol(rs, "CODIGO"));
                String nome = sCol(rs, "NOME");
                if (nome.isEmpty()) { ign++; continue; }

                String cnpj = sCol(rs, "CNPJ"), cpf = sCol(rs, "CPF");
                String razaoSocial = cnpj.isEmpty() ? "" : nome;      // só p/ pessoa jurídica (tem CNPJ)
                String cpfCnpj = cpf.isEmpty() ? cnpj : cpf;

                String codcidader = sCol(rs, "CODCIDADER");
                Integer ibge = toIntOrNull(digits(codcidader));
                int[] ce = (ibge != null) ? mapaCidade.get(ibge) : null;
                int idCid = ce != null ? ce[0] : cidDef;
                int idEst = ce != null ? ce[1] : estDef;

                String foneResid = sCol(rs, "FONERESIDENCIAL"), foneMovel = sCol(rs, "FONEMOVEL");
                String foneCtt = sCol(rs, "FONECONTATO"), contato = sCol(rs, "CONTATO");
                String obs = "FONE RESID: " + foneResid + "\nFONE MOV: " + foneMovel
                    + "\nFONE CTT: " + foneCtt + "\nCONTATO: " + contato + "\nMIGRACAO GALAGO: " + agoraTs();

                try {
                    pst.setString(1, fit(String.valueOf(codigo != null ? codigo : ""), 20)); // numero_cartao
                    pst.setString(2, fit(nome, 80));                       // nome
                    pst.setString(3, fit(razaoSocial, 80));                // razao_social
                    pst.setString(4, fit(sCol(rs, "ENDERECOR"), 80));      // endereco
                    pst.setString(5, fit(sCol(rs, "BAIRROR"), 45));        // bairro
                    pst.setString(6, fit(sCol(rs, "CEPR"), 15));           // cep
                    pst.setString(7, fit(sCol(rs, "RG"), 17));             // rg
                    pst.setString(8, fit(cpfCnpj, 19));                    // cpf_cnpj
                    pst.setString(9, fit(sCol(rs, "INSCRICAO"), 20));      // ie
                    pst.setString(10, limparTelefone(foneResid, 14));      // telefone
                    pst.setString(11, limparTelefone(foneMovel, 25));      // tel_comercial
                    pst.setString(12, fit(obs, 100));                      // obs
                    pst.setString(13, fit(sCol(rs, "COMPLEMENTOR"), 80));  // referencia
                    pst.setString(14, fit(sCol(rs, "NUMEROR"), 10));       // numero
                    pst.setInt(15, idCid);
                    pst.setInt(16, idCid);
                    pst.setInt(17, idEst);
                    pst.setInt(18, idEst);
                    pst.executeUpdate();

                    int novoId = 0;
                    try (ResultSet gk = pst.getGeneratedKeys()) { if (gk.next()) novoId = gk.getInt(1); }
                    if (novoId > 0 && codigo != null) mapaCli.put(codigo, novoId);
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCliente(mapaCli);
        LOG.info("[GalagoClienteStep] mapaCliente=" + mapaCli.size());
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2", "rollback ClienteStep");
    }
}
