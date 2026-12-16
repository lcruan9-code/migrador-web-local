package br.com.lcsistemas.syspdv.torontoweb.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * TORONTO WEB (MySQL {@code consumidorvenda}) → {@code lc_sistemas.cliente}.
 *
 * <h3>A tabela não é cadastro de cliente — é a contraparte da nota</h3>
 *
 * <p>MEDIDO em 16/12/2026: {@code consumidorvenda} tem <b>207 linhas</b>, e elas ligam
 * 1-para-1 com a {@code venda} por {@code IDVenda = venda.sr_recno} (207 de 207 casam).
 * O que decide quem é quem é o <b>tipo da nota</b>:
 *
 * <ul>
 *   <li>{@code venda.tpNF = 0} (entrada): <b>163 linhas</b> — são FORNECEDORES. Dos 29
 *       CNPJs da {@code fontederecursos}, 21 aparecem aqui: é a mesma gente.</li>
 *   <li>{@code venda.tpNF = 1} (saída): <b>44 linhas</b> — essas sim são clientes.</li>
 * </ul>
 *
 * <p><b>O script do setor migra as 207 como cliente</b>, e com isso joga 163 fornecedores
 * dentro do cadastro de clientes. Aqui filtramos por nota de saída.
 *
 * <h3>Balcão não é cliente (decisão do operador, 16/12/2026)</h3>
 *
 * <p>Das 44 linhas de saída, <b>39 não têm razão social</b> e só 21 têm CPF ou CNPJ — são
 * vendas de balcão sem identificação. Pelo contrato (seção 5) o balcão não vira cadastro:
 * o LC já tem o cliente padrão para isso. Entram só os identificados.
 *
 * <p>Deduplicação por DOCUMENTO quando existe, por nome quando não: a mesma pessoa compra
 * várias vezes e cada compra é uma linha aqui.
 */
public class TorontoClienteStep extends StepBase {

    /** Quantos clientes o LC traz de fábrica. */
    private static final int FIXOS = 2;

    /** O canal do cliente é SEMPRE 0 (contrato, seção 5). */
    private static final int CLIENTE_CANAL = 0;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = "
            + (FIXOS + 1), "reset AI cliente");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        Set<String> jaVisto = new HashSet<String>();

        int ins = 0, ign = 0, err = 0, semIdentificacao = 0, repetidos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT cv.sr_recno, cv.RazaoSocial, cv.NomeFantasia, cv.CNPJ, cv.CPF,"
              + " cv.RG, cv.InscricaoEstadual, cv.Endereco, cv.Numero, cv.Bairro, cv.CEP,"
              + " cv.complemento, cv.PontoReferencia, cv.Apelido, cv.datanasc,"
              + " cv.Cidade, cv.UF, cv.codigoIBGE, cv.email,"
              + " cv.dddFone, cv.Fone, cv.dddCel, cv.Celular, cv.dddFax, cv.Fax"
              + " FROM consumidorvenda cv"
              + " JOIN venda v ON v.sr_recno = cv.IDVenda"
              // MEDIDO: 2 das 44 notas de saida tem a linha do consumidor MARCADA como
              // apagada (sr_deleted='T'). Sem este filtro elas viravam cliente no LC.
              + " WHERE v.tpNF = 1 AND " + TorontoUtil.naoApagado("cv")
              // ordem de cadastro: deixa o dedup deterministico entre execucoes.
              + " ORDER BY cv.sr_recno");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social,"
              + " apelido_adi, cpf_cnpj, ie,"
              + " ie_indicador, tipo, rg, telefone, tel_comercial, fax, cep, endereco,"
              + " numero, referencia, bairro, email_adi, nascimento_adi, obs,"
              + " id_cidade, id_estado, id_cidade2, id_estado2,"
              + " id_clientecanal, id_pais, id_empresa, ativo)"
              + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
              + CLIENTE_CANAL + "," + ID_PAIS + "," + ID_EMPRESA + ",'1')");

            while (rs.next()) {
                String razao    = TorontoUtil.s(rs.getString("RazaoSocial"));
                String fantasia = TorontoUtil.s(rs.getString("NomeFantasia"));
                String cnpj = extrairNumeros(TorontoUtil.s(rs.getString("CNPJ")));
                String cpf  = extrairNumeros(TorontoUtil.s(rs.getString("CPF")));
                String doc  = !cnpj.isEmpty() ? cnpj : cpf;

                String nome = !fantasia.isEmpty() ? fantasia : razao;

                // Balcão sem identificação não vira cadastro.
                if (doc.isEmpty() && nome.isEmpty()) { semIdentificacao++; ign++; continue; }

                // A mesma pessoa aparece uma vez por compra.
                String chave = !doc.isEmpty() ? "D:" + doc : "N:" + nome.toUpperCase();
                if (!jaVisto.add(chave)) { repetidos++; ign++; continue; }

                String tipo = !cnpj.isEmpty() ? "J" : "F";
                String ie   = TorontoUtil.s(rs.getString("InscricaoEstadual"));

                // Sem IBGE que case, vai a cidade do operador — nao zero, que satisfaz o
                // NOT NULL e deixa o cadastro sem municipio nenhum no LC.
                int[] cidEst = TorontoUtil.cidadeDoIbge(
                    cidades, rs.getString("codigoIBGE"), TorontoUtil.cidadePadrao(ctx));
                int idCidade = cidEst[0], idEstado = cidEst[1];

                try {
                    int i = 1;
                    // numero_cartao guarda o codigo que a pessoa tinha na origem, para o
                    // cliente se achar no LC pelo numero antigo (padrao do projeto).
                    pst.setString(i++, fit(String.valueOf(rs.getInt("sr_recno")), 20));
                    pst.setString(i++, fit(nome.isEmpty() ? razao : nome, 80));
                    pst.setString(i++, fit(razao.isEmpty() ? nome : razao, 80));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("Apelido")), 80));
                    pst.setString(i++, fit(doc, 19));
                    pst.setString(i++, fit(ie, 20));
                    pst.setString(i++, indicadorIe(null, ie, tipo));
                    pst.setString(i++, tipo);
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("RG")), 17));
                    // Telefone nos campos PRÓPRIOS; a origem guarda o DDD separado.
                    pst.setString(i++, telefone(rs, "dddFone", "Fone", 14));
                    pst.setString(i++, telefone(rs, "dddCel", "Celular", 25));
                    pst.setString(i++, telefone(rs, "dddFax", "Fax", 14));
                    pst.setString(i++, fit(extrairNumeros(
                                           TorontoUtil.s(rs.getString("CEP"))), 15));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("Endereco")), 80));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("Numero")), 10));
                    pst.setString(i++, fit(TorontoUtil.s(
                        rs.getString("PontoReferencia")), 80));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("Bairro")), 45));
                    pst.setString(i++, fit(TorontoUtil.s(rs.getString("email")), 100));
                    pst.setDate(i++, rs.getDate("datanasc"));
                    // obs e' complementar: o telefone ja foi nos campos proprios acima.
                    // A cliente do LC nao tem coluna de complemento (conferido no
                    // banco_novo.sql), entao o complemento da origem vem para ca'.
                    pst.setString(i++, fit(obsDe(rs), 100));
                    pst.setInt(i++, idCidade);
                    pst.setInt(i++, idEstado);
                    pst.setInt(i++, idCidade);
                    pst.setInt(i++, idEstado);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] doc=" + doc + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente doc=" + doc + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo consumidorvenda: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] inseridos=" + ins
               + " | balcao sem identificacao=" + semIdentificacao
               + " repetidos (mesma pessoa em outra compra)=" + repetidos);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** DDD e número vêm em colunas separadas nesta origem. */
    /** O que nao tem campo proprio no destino: complemento e a cidade escrita na origem. */
    private static String obsDe(ResultSet rs) throws SQLException {
        StringBuilder sb = new StringBuilder();
        String compl = TorontoUtil.s(rs.getString("complemento"));
        if (!compl.isEmpty()) sb.append("COMPLEMENTO: ").append(compl);
        String cidade = TorontoUtil.s(rs.getString("Cidade"));
        if (!cidade.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("CIDADE NA ORIGEM: ").append(cidade)
              .append('/').append(TorontoUtil.s(rs.getString("UF")));
        }
        return sb.toString();
    }

    private String telefone(ResultSet rs, String colDdd, String colNumero, int max)
            throws SQLException {
        String ddd  = extrairNumeros(TorontoUtil.s(rs.getString(colDdd)));
        String num  = TorontoUtil.s(rs.getString(colNumero));
        if (num.isEmpty()) return "";
        return limparTelefone(ddd + num, max);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + FIXOS,
            "rollback TorontoClienteStep");
    }
}
