package br.com.lcsistemas.syspdv.supernet.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SUPERNET ({@code supernet_clientes}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>Deixa {@code mapaClienteSupernet} ({@code codigo} &rarr; {@code cliente.id}) para o contas
 * a receber. <b>A chave é o {@code codigo}, não o {@code sr_recno}</b> — medido: os 28.605
 * títulos de {@code supernet_faturas} casam 100% por {@code codigo} e <b>0%</b> por
 * {@code sr_recno}. Trocar as duas colunas deixaria o receber inteiro órfão.
 *
 * <h3>Coisas desta origem</h3>
 *
 * <p><b>O balcão sai por dois caminhos</b> (contrato §5): pelo nome e pela coluna
 * {@code consumidor = 'S'}, que é a marca que o próprio SUPERNET usa.
 *
 * <p>Na base de referência o nome pega um ({@code codigo='000001'}, "CONSUMIDOR", apelido
 * "MERCADO DOURADO"), que já vem apagado, e a marca pega <b>dois</b> dos 280 vivos:
 * {@code 000000} "XXX" e {@code 000060} " ANTONIO PATRAO". O segundo tem cara de gente, então
 * vale o que foi medido antes de excluí-lo: <b>os dois estão sem CPF, sem telefone e sem
 * endereço</b> — nenhum dado de identificação —, são os <b>únicos</b> 2 de 280 com a marca
 * {@code consumidor}, e <b>nenhum dos dois tem título em aberto</b>, então tirá-los não mexe no
 * total do contas a receber. São as contas de balcão/casa da loja ("patrão"), não cadastro de
 * cliente. Se o operador quiser um deles, a decisão é dele: basta recadastrar no LC.
 *
 * <p><b>{@code fisica} é lixo.</b> Distribuição medida nos 283: vazio em 224, 'F' em 50, 'M' em
 * 2, e 'G','P','A','J','E','C','3' com 1 cada. Usar essa coluna direto no {@code tipo} do LC
 * (que é varchar(1) e espera F ou J) gravaria 'G' e '3' no cadastro. O desempate é o documento:
 * 14 dígitos é jurídica, o resto é física — ver
 * {@link SupernetFornecedorStep#tipoPessoa(String, String)}. Nesta base: 20 clientes com CPF de
 * 11 dígitos e 261 sem documento nenhum, ou seja, todos saem como física.
 *
 * <p><b>{@code rg_ie} é um campo só</b> para RG e inscrição estadual, como no fornecedor: vai
 * para {@code rg} na física e para {@code ie} na jurídica, com o {@code ie_indicador} pelo
 * {@link StepBase#indicadorIe} (contrato §5 — vazio não é NULL).
 *
 * <p><b>Telefones em campo próprio</b> (contrato §5): {@code fone} &rarr; {@code telefone},
 * {@code celular} &rarr; {@code tel_comercial}, {@code fax} &rarr; {@code fax}. Preenchimento
 * medido nos 280 vivos: fone 18, celular 15, fax 0. A obs repete os três com rótulo — o script
 * do setor jogava tudo só na obs, e o contrato é explícito que isso não basta.
 *
 * <p><b>A obs do LC é varchar(100)</b>, não 255. O script do setor fazia
 * {@code alter table cliente modify column obs varchar(255)} para caber o texto dele — alterar o
 * schema do cliente não é opção aqui, então a obs é montada curta e cortada pelo {@code fit}.
 */
public class SupernetClienteStep extends StepBase {

    static final String CHAVE_MAPA = "mapaClienteSupernet";

    /** O cliente padrão do balcão: o LC já tem o seu (ids 1 e 2). */
    private static final Set<String> EXCLUIR_NOME = new HashSet<String>(Arrays.asList(
        "CONSUMIDOR", "CONSUMIDOR FINAL", "BALCAO", "BALCÃO", "A VISTA", "À VISTA", "DIVERSOS"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        SupernetCidadeResolver cidades = SupernetCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        String hoje = new SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0, balcao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, apelido, fisica, consumidor, cpf_cnpj, rg_ie, oemissor, "
                + "endereco, num_ender, bairro, cep, cidade, estado, fone, celular, fax, email, "
                + "limite, datanasc, sexo, pai, mae, conjugue, empresa, funcao, cadastro, "
                + "obs1, obs2 "
                + "FROM supernet_clientes WHERE " + SnUtil.VIVO
                + " AND length(trim(COALESCE(nome, ''))) >= 1 ORDER BY codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, tipo, "
                + "cpf_cnpj, rg, ie, ie_indicador, endereco, numero, bairro, cep, "
                + "telefone, tel_comercial, fax, email_adi, limite_credito, obs, "
                + "apelido_adi, nascimento_adi, sexo_adi, pai_adi, mae_adi, conjuje, orgao, "
                + "empresa, cargo_emp, data_cadastro, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, "
                + "id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_PAIS + ",0," + ID_EMPRESA + ",'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = SnUtil.chave(rs.getString("codigo"));
                String nome   = SnUtil.s(rs.getString("nome")).toUpperCase();
                if (nome.isEmpty()) { ign++; continue; }
                if (ehBalcao(nome, rs.getString("consumidor"))) { balcao++; ign++; continue; }

                String tipo  = SupernetFornecedorStep.tipoPessoa(
                    rs.getString("fisica"), rs.getString("cpf_cnpj"));
                String rgIe  = SnUtil.s(rs.getString("rg_ie"));
                String ie    = "J".equals(tipo) ? rgIe : "";
                String fone  = SnUtil.s(rs.getString("fone"));
                String cel   = SnUtil.s(rs.getString("celular"));
                String fax   = SnUtil.s(rs.getString("fax"));

                int[] cid = cidades.resolve(rs.getString("cidade"), rs.getString("estado"));

                StringBuilder obs = new StringBuilder();
                acrescentar(obs, "FONE", fone);
                acrescentar(obs, "CEL", cel);
                acrescentar(obs, "FAX", fax);
                acrescentar(obs, "", rs.getString("obs1"));
                acrescentar(obs, "", rs.getString("obs2"));
                acrescentar(obs, "MIGRACAO SUPERNET", hoje);

                try {
                    pst.setString(1,  fit(codigo, 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  "J".equals(tipo) ? fit(nome, 80) : "");
                    pst.setString(4,  tipo);
                    pst.setString(5,  fit(SnUtil.digitos(rs.getString("cpf_cnpj")), 19));
                    pst.setString(6,  "J".equals(tipo) ? "" : fit(rgIe, 17));
                    pst.setString(7,  fit(ie, 20));
                    pst.setString(8,  indicadorIe(null, ie, tipo));
                    pst.setString(9,  fit(rs.getString("endereco"), 80));
                    pst.setString(10, fit(rs.getString("num_ender"), 10));
                    pst.setString(11, fit(rs.getString("bairro"), 45));
                    pst.setString(12, fit(SnUtil.digitos(rs.getString("cep")), 15));
                    pst.setString(13, limparTelefone(fone, 14));
                    pst.setString(14, limparTelefone(cel, 25));
                    pst.setString(15, limparTelefone(fax, 14));
                    pst.setString(16, fit(rs.getString("email"), 100));
                    pst.setDouble(17, SnUtil.clamp(numBR(rs, "limite")));
                    pst.setString(18, fit(obs.toString(), 100));
                    pst.setString(19, fit(rs.getString("apelido"), 20));
                    setData(pst, 20, rs.getString("datanasc"));
                    pst.setString(21, sexo(rs.getString("sexo")));
                    pst.setString(22, fit(rs.getString("pai"), 100));
                    pst.setString(23, fit(rs.getString("mae"), 100));
                    pst.setString(24, fit(rs.getString("conjugue"), 100));
                    pst.setString(25, fit(rs.getString("oemissor"), 20));
                    pst.setString(26, fit(rs.getString("empresa"), 100));
                    pst.setString(27, fit(rs.getString("funcao"), 50));
                    setData(pst, 28, rs.getString("cadastro"));
                    pst.setInt(29, cid[0]);
                    pst.setInt(30, cid[0]);
                    pst.setInt(31, cid[1]);
                    pst.setInt(32, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    try {
                        if (gk != null && gk.next() && !codigo.isEmpty()) {
                            mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                        }
                    } finally { close(gk); }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SupernetClienteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_clientes: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[SupernetClienteStep] inseridos=" + ins + " ignorados=" + ign
            + " (balcao=" + balcao + ") erros=" + err + "; " + cidades.resumo());
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O balcão do SUPERNET: pelo nome ou pela marca {@code consumidor = 'S'} da origem. */
    static boolean ehBalcao(String nome, String consumidor) {
        if ("S".equalsIgnoreCase(SnUtil.s(consumidor))) return true;
        return EXCLUIR_NOME.contains(SnUtil.s(nome).toUpperCase());
    }

    /** {@code sexo_adi} do LC é por extenso; a origem guarda a inicial. */
    static String sexo(String v) {
        String t = SnUtil.s(v).toUpperCase();
        if (t.startsWith("F")) return "Feminino";
        if (t.startsWith("M")) return "Masculino";
        return "";
    }

    private static void setData(PreparedStatement pst, int idx, String valor) throws SQLException {
        String d = SnUtil.soData(valor);
        if (d == null) pst.setNull(idx, Types.DATE); else pst.setString(idx, d);
    }

    private static void acrescentar(StringBuilder sb, String rotulo, String valor) {
        String v = SnUtil.s(valor);
        if (v.isEmpty()) return;
        if (sb.length() > 0) sb.append(" | ");
        if (!rotulo.isEmpty()) sb.append(rotulo).append(": ");
        sb.append(v);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback SupernetClienteStep");
    }
}
