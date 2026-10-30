package br.com.lcsistemas.syspdv.i9amazon.step;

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
 * I9 ({@code cad_cliente} com {@code isCliente = 1}) → {@code lc_sistemas.cliente}.
 *
 * <p>Ficam de fora os registros de sistema — "DIVERSOS", "1", "CONSUMIDOR FINAL" —, como o
 * script do setor já fazia. Na base de referência não existe nenhum deles: são 12 clientes,
 * todos pessoa física da mesma cidade.
 *
 * <p>A coluna {@code tipo} da origem é o texto {@code CNPJ} ou {@code CPF}, e é ela que diz
 * onde cada documento vai: para pessoa jurídica a inscrição estadual é a {@code ie}; para
 * física, o {@code rg} é o RG.
 *
 * <p>Telefones vão nos campos próprios, com o DDD do estado completado quando falta — o
 * script joga tudo na observação, o que o contrato proíbe (seção 5).
 */
public class I9ClienteStep extends StepBase {

    /** Linhas fixas do LC na tabela cliente (contrato, seção 2). */
    private static final int FIXAS = 2;

    /** Chave do mapa {@code cad_cliente.id → cliente.id}. */
    static final String MAPA = "mapaClienteI9";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();
        int ddd = I9Util.dddDaUf(ctx.getConfig().getClienteUf());

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0, deSistema = 0, naCidadePadrao = 0;
        int comTelefone = 0, comDocumento = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(I9Produtos.sqlPessoa("isCliente"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente("
              + "nome, razao_social, apelido_adi, cpf_cnpj, ie, ie_indicador, rg, tipo, "
              + "endereco, numero, referencia, bairro, cep, "
              + "telefone, tel_comercial, fax, email_adi, obs, numero_cartao, "
              + "nascimento_adi, pai_adi, mae_adi, limite_credito, "
              + "ativo, datahora_alteracao, id_clientecanal, "
              + "id_cidade, id_estado, id_cidade2, id_estado2, id_pais, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,"
              + "?,?,?,?,?,"
              + "?,?,?,?,?,?,"
              + "?,?,?,?,"
              + "'1',CURRENT_TIMESTAMP,0,"
              + "?,?,?,?," + ID_PAIS + "," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer id = toIntOrNull(rs.getString("id"));
                String razao    = I9Util.s(rs.getString("razao_social"));
                String fantasia = I9Util.s(rs.getString("nome_fantasia"));
                if (id == null) { ign++; continue; }
                if (I9Util.ehClienteDeSistema(razao) || I9Util.ehClienteDeSistema(fantasia)) {
                    deSistema++; ign++; continue;
                }
                String nome = razao.isEmpty() ? fantasia : razao;
                if (nome.isEmpty()) { ign++; continue; }

                boolean juridica = "CNPJ".equalsIgnoreCase(I9Util.s(rs.getString("tipo")));
                String documento = I9Util.documento(rs.getString("cnpj_cpf"));
                String ie = juridica ? I9Util.s(rs.getString("ie")) : "";
                String telefone = I9Util.telefoneComDdd(rs.getString("fone"), ddd);
                if (telefone.isEmpty()) telefone = I9Util.telefoneComDdd(rs.getString("fonecel"), ddd);
                if (!telefone.isEmpty())  comTelefone++;
                if (!documento.isEmpty()) comDocumento++;

                int[] local = resolver(cidades,
                    toIntOrNull(I9Util.soDigitos(rs.getString("cod_cidade"))),
                    cidadeDefault, estadoDefault);
                if (local[0] == cidadeDefault) naCidadePadrao++;

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome.toUpperCase(), 80));
                    pst.setString(i++, fit(juridica ? razao.toUpperCase() : "", 80));
                    pst.setString(i++, fit(fantasia, 20));
                    pst.setString(i++, fit(documento, 19));
                    pst.setString(i++, fit(ie, 20));
                    pst.setString(i++, fit(indicadorIe(null, ie, juridica ? "J" : "F"), 2));
                    pst.setString(i++, fit(juridica ? ""
                        : I9Util.soDigitos(rs.getString("rg")), 17));
                    pst.setString(i++, juridica ? "J" : "F");
                    pst.setString(i++, fit(I9Util.s(rs.getString("endereco")).toUpperCase(), 80));
                    pst.setString(i++, fit(I9Util.s(rs.getString("numero")), 10));
                    pst.setString(i++, fit(I9Util.s(rs.getString("complemento")).toUpperCase(), 80));
                    pst.setString(i++, fit(I9Util.s(rs.getString("bairro")).toUpperCase(), 45));
                    pst.setString(i++, fit(I9Util.soDigitos(rs.getString("cep")), 15));
                    pst.setString(i++, fit(telefone, 14));
                    pst.setString(i++, fit(I9Util.telefoneComDdd(rs.getString("fonecel"), ddd), 25));
                    pst.setString(i++, fit(I9Util.telefoneComDdd(rs.getString("fax"), ddd), 14));
                    pst.setString(i++, fit(I9Util.s(rs.getString("email")), 100));
                    pst.setString(i++, observacao(rs.getString("obs"), null));
                    pst.setString(i++, fit(String.valueOf(id), 20));
                    setData(pst, i++, rs.getDate("adi_nascimento"));
                    pst.setString(i++, fit(I9Util.s(rs.getString("fil_pai")).toUpperCase(), 100));
                    pst.setString(i++, fit(I9Util.s(rs.getString("fil_mae")).toUpperCase(), 100));
                    pst.setDouble(i++, I9Util.clamp(numBR(rs, "limite_credito")));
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
        LOG.info("[" + getNome() + "] clientes=" + ins + " | do sistema (fora)=" + deSistema
               + " | com telefone=" + comTelefone + " com documento=" + comDocumento
               + " na cidade padrao=" + naCidadePadrao + " | DDD assumido=" + ddd);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Cidade pelo IBGE.
     *
     * <p>{@code cad_cliente.cod_cidade} guarda o código do IBGE direto — na base de
     * referência os 12 clientes apontam para {@code 1500107} (Abaetetuba/PA), que existe na
     * tabela de cidades do próprio I9 e na do LC.
     */
    static int[] resolver(Map<Integer, int[]> cidades, Integer ibge, int cidadeDef, int estadoDef) {
        int[] par = ibge == null ? null : cidades.get(ibge);
        return par != null ? par : new int[]{cidadeDef, estadoDef};
    }

    /** O que não tem coluna própria no destino. Telefone não entra aqui: tem campo. */
    static String observacao(String obs, String complemento) {
        StringBuilder sb = new StringBuilder();
        String o = I9Util.s(obs);
        String c = I9Util.s(complemento);
        if (!o.isEmpty()) sb.append(o);
        if (!c.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("COMPL: ").append(c);
        }
        return sb.length() > 100 ? sb.substring(0, 100) : sb.toString();
    }

    private static void setData(PreparedStatement pst, int i, Date d) throws SQLException {
        if (d == null) pst.setNull(i, Types.DATE); else pst.setDate(i, d);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXAS,
                   "rollback I9ClienteStep");
    }
}
