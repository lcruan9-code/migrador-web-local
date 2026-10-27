package br.com.lcsistemas.syspdv.gigatron.step;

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
 * GIGATRON ({@code PESSOAS} ⋈ {@code PESSOAS_ENDERECOS}) → {@code lc_sistemas.cliente}.
 *
 * <p>Esta origem tem um cadastro de pessoa só, com flags por papel: dos 1.006 registros,
 * 995 têm {@code FLAG_CLIENTE = 1} e 7 têm {@code FLAG_FORNECEDOR = 1} (4 são os dois). O
 * endereço mora em {@code PESSOAS_ENDERECOS}, uma linha por pessoa, todas com
 * {@code FLAG_PRINCIPAL = 1} — e é lá que estão o telefone, o CEP e o município, que
 * <b>não existem</b> em {@code PESSOAS}.
 *
 * <p>O balcão desta base é o {@code COD_PESSOA = 2}, "VENDA A CONSUMIDOR", com CNPJ de 11
 * zeros: não entra (contrato, seção 5). Nenhum dos 136 títulos em aberto é dele, então
 * nada se perde junto.
 *
 * <p><b>Texto em OCTETS.</b> A base tem bytes que o Firebird se recusa a transliterar para
 * WIN-1252 no fetch (ISC 335544565) — a medição bateu nisso contando
 * {@code NOME_FANTASIA}. Todas as colunas de texto vêm castadas e são decodificadas por
 * {@link StepBase#octets}.
 */
public class GigatronClienteStep extends StepBase {

    static final String TABELA      = "PESSOAS";
    static final String TABELA_END  = "PESSOAS_ENDERECOS";

    /** Linhas fixas do LC na tabela cliente (contrato, seção 2). */
    private static final int FIXAS = 2;

    /** Chave do mapa COD_PESSOA → cliente.id, consumido pelo ReceberStep. */
    static final String MAPA = "mapaClienteGigatron";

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

        int ins = 0, ign = 0, err = 0;
        int balcao = 0, semNome = 0, semCidade = 0, comTelefone = 0, comDocumento = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(GigatronPessoas.sql("p.FLAG_CLIENTE = 1"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente("
              + "nome, razao_social, cpf_cnpj, ie, ie_indicador, im, rg, isuf, tipo, "
              + "endereco, numero, referencia, bairro, cep, "
              + "telefone, tel_comercial, fax, email_adi, obs, numero_cartao, "
              + "data_cadastro, datahora_alteracao, ativo, "
              // id_clientecanal e' NOT NULL sem default no destino: sem ele o H2 recusa a
              // linha inteira com "NULL not allowed" (achado na prova contra a base real).
              + "id_clientecanal, id_cidade, id_estado, id_cidade2, id_estado2, id_pais, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,"
              + "?,?,?,?,?,"
              + "?,?,?,?,?,?,"
              + "?,CURRENT_TIMESTAMP,'1',"
              + "0,?,?,?,?," + ID_PAIS + "," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer cod = toIntOrNull(rs.getString("COD_PESSOA"));
                if (cod == null) { ign++; continue; }

                String razao   = octets(rs, "RAZAO_SOCIAL");
                String fantasia = octets(rs, "NOME_FANTASIA");

                if (GigatronUtil.ehBalcao(razao, fantasia)) { balcao++; ign++; continue; }

                // 64 clientes não têm nome fantasia e 8 não têm razão social; um dos dois
                // serve de nome, e só fica de fora quem não tem nenhum.
                String nome = fantasia.isEmpty() ? razao : fantasia;
                if (nome.isEmpty()) { semNome++; ign++; continue; }

                String documento = GigatronUtil.documento(octets(rs, "CNPJ_CPF"));
                if (!documento.isEmpty()) comDocumento++;
                String tipo = documento.length() == 14 ? "J" : "F";

                String ie = GigatronUtil.s(octets(rs, "INSCR_ESTADUAL"));
                String telefone = limparTelefone(octets(rs, "TELEFONE"), 14);
                if (!telefone.isEmpty()) comTelefone++;

                int idCidade = cidadeDefault, idEstado = estadoDefault;
                Integer ibge = toIntOrNull(octets(rs, "COD_MUNIC"));
                int[] par = ibge == null ? null : cidades.get(ibge);
                if (par != null) { idCidade = par[0]; idEstado = par[1]; }
                else semCidade++;

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razao.isEmpty() ? nome : razao, 80));
                    pst.setString(i++, fit(documento, 19));
                    pst.setString(i++, fit(ie, 20));
                    pst.setString(i++, fit(indicadorIe(null, ie, tipo), 2));
                    pst.setString(i++, fit(GigatronUtil.soDigitos(octets(rs, "INSCR_MUNICIPAL")), 20));
                    pst.setString(i++, fit(GigatronUtil.soDigitos(octets(rs, "RG")), 17));
                    pst.setString(i++, fit(octets(rs, "SUFRAMA"), 10));
                    pst.setString(i++, tipo);
                    pst.setString(i++, fit(octets(rs, "ENDERECO"), 80));
                    pst.setString(i++, fit(octets(rs, "NUMERO"), 10));
                    pst.setString(i++, fit(GigatronPessoas.referencia(
                        octets(rs, "COMPLEMENTO"), octets(rs, "PONTO_REFERENCIA")), 80));
                    pst.setString(i++, fit(octets(rs, "BAIRRO"), 45));
                    pst.setString(i++, fit(cep(octets(rs, "CEP")), 15));
                    pst.setString(i++, telefone);
                    pst.setString(i++, limparTelefone(octets(rs, "CELULAR"), 25));
                    pst.setString(i++, limparTelefone(octets(rs, "FAX"), 14));
                    pst.setString(i++, fit(octets(rs, "EMAIL"), 100));
                    pst.setString(i++, fit(octets(rs, "OBS_PESSOA"), 100));
                    pst.setString(i++, fit(String.valueOf(cod), 20));
                    setData(pst, i++, rs.getDate("DATA_CADASTRO"));
                    pst.setInt(i++, idCidade);
                    pst.setInt(i++, idEstado);
                    pst.setInt(i++, idCidade);
                    pst.setInt(i++, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] pessoa=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + cod + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        ctx.setMapaCliente(mapa);
        LOG.info("[" + getNome() + "] balcao fora=" + balcao + " sem nome=" + semNome
               + " | com telefone=" + comTelefone + " com documento=" + comDocumento
               + " na cidade padrao=" + semCidade);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O CEP da origem é {@code varchar(8)} livre: 955 têm 8 dígitos, 4 têm 7 (CEP que
     * perdeu o zero da frente) e 30 têm 3 ou menos, que não é CEP nenhum.
     */
    static String cep(String bruto) {
        String d = GigatronUtil.soDigitos(bruto);
        if (d.length() == 8) return d;
        if (d.length() == 7) return "0" + d;
        return "";
    }

    private static void setData(PreparedStatement pst, int i, Date d) throws SQLException {
        if (d == null) pst.setNull(i, Types.DATE); else pst.setDate(i, d);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXAS,
                   "rollback GigatronClienteStep");
    }
}
