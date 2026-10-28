package br.com.lcsistemas.syspdv.lsinsgestor.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * LSI NS GESTOR ({@code CLIENTE}) → {@code lc_sistemas.cliente}.
 *
 * <p>O balcão — "CLIENTE CONSUMIDOR", id 1 nas duas bases medidas — fica de fora, e os
 * títulos dele somem junto (contrato, seção 5). Na base SQL Server ele carrega <b>10.165</b>
 * das 11.341 parcelas a receber, todas já pagas; na Firebird são 5.
 *
 * <p>O mapa que este step publica é {@code CLIENTE.ID → cliente.id}, e é por ele que o
 * {@link NsGestorReceberStep} acha o cliente do título: {@code CONTAS_PARCELAS.ID_PESSOA} é
 * o próprio {@code CLIENTE.ID} quando {@code TIPO = 'R'} (ver {@link NsGestorPessoas}).
 *
 * <p>Nesta origem a {@code INSCRICAO_ESTADUAL} do cliente pessoa física guarda o <b>RG</b> —
 * é assim que o sistema usa a coluna, e é o que o script do setor já fazia. Para pessoa
 * jurídica ela é a inscrição estadual de verdade.
 *
 * <p>Telefones vão em {@code telefone} / {@code tel_comercial} / {@code fax}, nunca só na
 * observação (contrato, seção 5).
 */
public class NsGestorClienteStep extends StepBase {

    /** Linhas fixas do LC na tabela cliente (contrato, seção 2). */
    private static final int FIXAS = 2;

    /** Situação do cadastro na origem que significa "ativo". */
    private static final int SITUACAO_ATIVO = 1;

    /** Chave do mapa {@code CLIENTE.ID → cliente.id}. */
    static final String MAPA = "mapaClienteNsGestor";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0, balcao = 0, semNome = 0;
        int comTelefone = 0, comDocumento = 0, naCidadePadrao = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(NsGestorPessoas.sqlCliente());

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente("
              + "nome, razao_social, cpf_cnpj, ie, ie_indicador, im, rg, tipo, "
              + "endereco, numero, referencia, bairro, cep, "
              + "telefone, tel_comercial, fax, email_adi, obs, numero_cartao, "
              + "data_cadastro, nascimento_adi, pai_adi, mae_adi, limite_credito, "
              + "ativo, datahora_alteracao, id_clientecanal, "
              + "id_cidade, id_estado, id_cidade2, id_estado2, id_pais, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,"
              + "?,?,?,?,?,"
              + "?,?,?,?,?,?,"
              + "?,?,?,?,?,"
              + "?,CURRENT_TIMESTAMP,0,"
              + "?,?,?,?," + ID_PAIS + "," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer id = toIntOrNull(rs.getString("ID"));
                if (id == null) { ign++; continue; }

                String nome = NsGestorUtil.txt(rs, "NOME");
                if (NsGestorUtil.ehRegistroDeSistema(nome, "")) { balcao++; ign++; continue; }
                if (nome.isEmpty()) { semNome++; ign++; continue; }

                boolean juridica = NsGestorUtil.txt(rs, "TIPO_PESSOA")
                                               .toUpperCase().startsWith("J");
                String documento = NsGestorUtil.documento(NsGestorUtil.txt(rs, "CPF_CNPJ"));
                String inscricao = NsGestorUtil.txt(rs, "INSCRICAO_ESTADUAL");
                String telefone  = NsGestorUtil.telefone(limparTelefone(NsGestorUtil.txt(rs, "FONE1"), 14));
                Integer ibge     = NsGestorUtil.ibge(NsGestorUtil.txt(rs, "CODIGO_IBGE_CIDADE"));
                int[] local = NsGestorFornecedorStep.resolver(cidades, ibge,
                                                              cidadeDefault, estadoDefault);
                if (ibge == null || cidades.get(ibge) == null) naCidadePadrao++;
                if (!telefone.isEmpty())  comTelefone++;
                if (!documento.isEmpty()) comDocumento++;

                Integer situacao = toIntOrNull(rs.getString("ID_SITUACAO_CLIENTE"));
                boolean ativo = situacao == null || situacao.intValue() == SITUACAO_ATIVO;
                String tipo = juridica ? "J" : "F";

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome.toUpperCase(), 80));
                    pst.setString(i++, fit(juridica ? nome.toUpperCase() : "", 80));
                    pst.setString(i++, fit(documento, 19));
                    pst.setString(i++, fit(juridica ? inscricao : "", 20));
                    pst.setString(i++, fit(indicadorIe(null, juridica ? inscricao : "", tipo), 2));
                    pst.setString(i++, fit(NsGestorUtil.soDigitos(
                        NsGestorUtil.txt(rs, "INSCRICAO_MUNICIPAL")), 20));
                    pst.setString(i++, fit(juridica ? ""
                        : NsGestorUtil.soDigitos(inscricao), 17));
                    pst.setString(i++, tipo);
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "LOGRADOURO").toUpperCase(), 80));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "NUMERO"), 10));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "COMPLEMENTO").toUpperCase(), 80));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "BAIRRO").toUpperCase(), 45));
                    pst.setString(i++, fit(NsGestorUtil.soDigitos(
                        NsGestorUtil.txt(rs, "CEP")), 15));
                    pst.setString(i++, telefone);
                    pst.setString(i++, NsGestorUtil.telefone(limparTelefone(NsGestorUtil.txt(rs, "CELULAR"), 25)));
                    pst.setString(i++, NsGestorUtil.telefone(limparTelefone(NsGestorUtil.txt(rs, "FAX"), 14)));
                    pst.setString(i++, fit(primeiro(NsGestorUtil.txt(rs, "EMAIL"),
                                                    NsGestorUtil.txt(rs, "SITE")), 100));
                    pst.setString(i++, fit(NsGestorPessoas.observacao(
                        NsGestorUtil.txt(rs, "CONTATO"), ""), 100));
                    pst.setString(i++, fit(String.valueOf(id), 20));
                    setData(pst, i++, rs.getDate("DATA_CADASTRO"));
                    setData(pst, i++, rs.getDate("DATA_NASCIMENTO"));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "NOMEDOPAI").toUpperCase(), 100));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "NOMEDAMAE").toUpperCase(), 100));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "LIMITE")));
                    pst.setString(i++, ativo ? "1" : "0");
                    pst.setInt(i++, local[0]);
                    pst.setInt(i++, local[1]);
                    pst.setInt(i++, local[0]);
                    pst.setInt(i++, local[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] cliente=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente=" + id + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        ctx.setMapaCliente(mapa);
        LOG.info("[" + getNome() + "] clientes=" + ins + " | balcao fora=" + balcao
               + " sem nome=" + semNome
               + " | com telefone=" + comTelefone + " com documento=" + comDocumento
               + " na cidade padrao=" + naCidadePadrao);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String primeiro(String a, String b) {
        return NsGestorUtil.s(a).isEmpty() ? NsGestorUtil.s(b) : NsGestorUtil.s(a);
    }

    private static void setData(PreparedStatement pst, int i, Date d) throws SQLException {
        if (d == null) pst.setNull(i, Types.DATE); else pst.setDate(i, d);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXAS,
                   "rollback NsGestorClienteStep");
    }
}
