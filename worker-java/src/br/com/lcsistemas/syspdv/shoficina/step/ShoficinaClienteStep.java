package br.com.lcsistemas.syspdv.shoficina.step;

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
 * SHOFICINA ({@code CLIENTES}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>4.873 clientes, 4.872 com nome. É o cadastro mais cheio desta base. Documento: 203 com
 * CNPJ (14 dígitos), 168 com CPF (11) e <b>4.502 sem documento nenhum</b> — oficina de
 * bairro, cadastro feito no balcão.
 *
 * <p><b>Não há balcão para excluir.</b> Procurado por CONSUMIDOR, BALCÃO, À VISTA e FINAL,
 * com e sem acento. O único nome que casa é <b>"BALCÃO DE JUSTIÇA DE CIDADANIA"</b> (código
 * 3040) — que é um cliente de verdade, um serviço público, não uma conta de balcão. Fica.
 * Ver [[feedback_consumidor_final]]: a regra é não migrar a conta genérica de balcão, não
 * excluir todo mundo cujo nome tenha a palavra.
 *
 * <p><b>Telefone em campo próprio</b> (contrato §5). O script joga telefone, contato e
 * celular na {@code obs} e põe o telefone fixo em {@code fax} — um campo que não é dele.
 * Aqui: {@code TELEFONE} vai para {@code telefone} e {@code CELULAR} para
 * {@code tel_comercial}; o que não tem campo (contato e observação) fica na {@code obs}.
 *
 * <p><b>Nada de alterar o destino.</b> O script roda {@code ALTER TABLE lc_sistemas.cliente
 * MODIFY obs varchar(110)} (e o mesmo em {@code rg} e {@code bairro}) para o texto caber. O
 * destino é contrato: quem se ajusta é o valor, pelo {@code fit()}.
 *
 * <p>Deixa {@code ctx["mapaClienteShoficina"]} ligando {@code CODIGO} ao id do LC — é por
 * ele que o {@link ShoficinaReceberStep} acha o dono do título.
 */
public class ShoficinaClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação (contrato §2). */
    private static final int CLIENTE_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaClienteShoficina";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        ShoficinaCidades cidades = new ShoficinaCidades(my,
            ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId(),
            getNome());

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, nfantasia, cpf_cnpj, ie_rg, endereco, numero, complem, "
                + "bairro, cidade, uf, cep, telefone, celular, contato, email, observacao, "
                + "aniversario, cadastrado, limite, ins_mun "
                + "FROM " + ShUtil.ORIGEM + ".clientes ORDER BY codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, tipo, "
                + "cpf_cnpj, rg, ie, ie_indicador, im, endereco, numero, referencia, bairro, "
                + "cep, telefone, tel_comercial, email_adi, obs, nascimento_adi, "
                + "data_cadastro, limite_credito, ativo, id_cidade, id_cidade2, id_estado, "
                + "id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("codigo");
                String nome = ShUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                String fantasia = ShUtil.txt(rs.getString("nfantasia"));
                String doc = extrairNumeros(rs.getString("cpf_cnpj"));
                boolean juridica = doc.length() >= 14;
                // Campo único na origem: inscrição estadual em PJ, RG em PF — o mesmo
                // critério do script, decidido pelo tamanho do documento.
                String ieRg = ShUtil.txt(rs.getString("ie_rg"));
                String ie = juridica ? ieRg : "";
                String rg = juridica ? "" : ieRg;

                int[] ce = cidades.resolver(rs.getString("cidade"), rs.getString("uf"));

                try {
                    pst.setString(1,  fit(String.valueOf(cod), 20));   // numero_cartao
                    pst.setString(2,  fit(fantasia.isEmpty() ? nome : fantasia, 80));
                    pst.setString(3,  juridica ? fit(nome, 80) : "");
                    pst.setString(4,  juridica ? "J" : "F");
                    pst.setString(5,  fit(doc, 19));
                    pst.setString(6,  fit(rg, 17));
                    pst.setString(7,  fit(ie, 20));
                    pst.setString(8,  indicadorIe(null, ie, juridica ? "J" : "F"));
                    pst.setString(9,  fit(ShUtil.txt(rs.getString("ins_mun")), 20));
                    pst.setString(10, fit(ShUtil.txt(rs.getString("endereco")), 80));
                    pst.setString(11, fit(ShUtil.txt(rs.getString("numero")), 10));
                    pst.setString(12, fit(ShUtil.txt(rs.getString("complem")), 80));
                    pst.setString(13, fit(ShUtil.txt(rs.getString("bairro")), 45));
                    pst.setString(14, fit(extrairNumeros(rs.getString("cep")), 15));
                    pst.setString(15, limparTelefone(rs.getString("telefone"), 14));
                    pst.setString(16, limparTelefone(rs.getString("celular"), 25));
                    pst.setString(17, fit(ShUtil.txt(rs.getString("email")), 100));
                    pst.setString(18, fit(observacao(rs), 100));
                    pst.setString(19, ShUtil.data(rs, "aniversario"));
                    pst.setString(20, ShUtil.data(rs, "cadastrado"));
                    pst.setDouble(21, numBR(rs, "limite"));
                    pst.setString(22, "1");
                    pst.setInt(23, ce[0]);
                    pst.setInt(24, ce[0]);
                    pst.setInt(25, ce[1]);
                    pst.setInt(26, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ShoficinaClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ShoficinaClienteStep] " + ins + " clientes; " + cidades.resumo());
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A obs do cliente é varchar(100): só o que não tem campo próprio. */
    private static String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String obs = ShUtil.txt(rs, "observacao");
        String contato = ShUtil.txt(rs, "contato");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato);
        if (!obs.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(obs);
        }
        return sb.length() == 0 ? "MIGRACAO SHOFICINA" : sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
