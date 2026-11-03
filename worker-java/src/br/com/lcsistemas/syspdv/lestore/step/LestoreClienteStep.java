package br.com.lcsistemas.syspdv.lestore.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LE STORE (Postgres {@code public.clientes}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>Deixa {@code mapaClienteLestore} ({@code cli_001} &rarr; {@code cliente.id}) para o contas a
 * receber.
 *
 * <h3>Nomes de coluna que enganam</h3>
 *
 * <p>O endereço do cliente mora nas colunas com prefixo <b>{@code cep_}</b>, não em colunas
 * chamadas "endereco": {@code cep_004} é o logradouro, {@code cep_003} o bairro e {@code cep_002}
 * o CEP de verdade. E {@code cli_005} <b>não é telefone</b> — é o RG da pessoa física e a
 * inscrição estadual da jurídica, que é como o script do setor a usa (9 preenchidos na base de
 * referência, nenhum com cara de telefone).
 *
 * <h3>Telefones</h3>
 *
 * <p>A origem tem quatro: {@code cli_012} e {@code cli_013} (fixos, que o próprio script rotula
 * FONE-1 e FONE-2) e {@code celular1}/{@code celular2}. O destino tem três campos próprios.
 * Medido na base de referência: cli_012 em 10 dos 15 clientes, cli_013 em 5, celular1 em 2,
 * celular2 em nenhum — e todos os fixos com 10 ou 11 dígitos. Então {@code telefone} recebe
 * cli_012, {@code tel_comercial} recebe o celular (regra do contrato §5: celular vai para
 * tel_comercial) e o {@code fax} fica com o segundo fixo, que é o terceiro e último campo que o
 * LC oferece. A obs repete os quatro com rótulo, para ninguém ler o número do fax como fax.
 *
 * <p><b>Balcão não entra</b> (contrato §5). Na base de referência não há nenhum cliente
 * "CONSUMIDOR"/"BALCÃO" — a guarda fica pelo próximo cliente.
 */
public class LestoreClienteStep extends StepBase {

    static final String CHAVE_MAPA = "mapaClienteLestore";

    /** O cliente padrão do balcão: o LC já tem o seu (ids 1 e 2). */
    private static final Set<String> EXCLUIR_NOME = new HashSet<String>(Arrays.asList(
        "CONSUMIDOR", "CONSUMIDOR FINAL", "BALCAO", "BALCÃO", "A VISTA", "À VISTA", "DIVERSOS"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");

        LestoreCidadeResolver cidades = LestoreCidadeResolver.carregar(
            pg, my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        String hoje = new SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0, balcao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cli_001, cli_002, cli_004, cli_005, cli_008, cli_009, cep_004, cep_003, "
                + "cep_002, cid_001, cli_012, cli_013, celular1, celular2, email, tipo_pessoa, "
                + "limite_credito, observacao "
                + "FROM clientes WHERE length(trim(cli_002)) >= 1 ORDER BY cli_001");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, rg, "
                + "ie, ie_indicador, endereco, numero, referencia, bairro, cep, email_adi, "
                + "telefone, tel_comercial, fax, limite_credito, obs, tipo, id_cidade, id_cidade2, "
                + "id_estado, id_estado2, id_pais, id_clientecanal, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_PAIS + ",0," + ID_EMPRESA + ",'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer idOrigem = toIntOrNull(rs.getString("cli_001"));
                String nome = LeUtil.s(rs.getString("cli_002")).toUpperCase();
                if (nome.isEmpty()) { ign++; continue; }
                if (EXCLUIR_NOME.contains(nome)) { balcao++; ign++; continue; }

                String tipoRaw = LeUtil.s(rs.getString("tipo_pessoa")).toUpperCase();
                boolean pj     = tipoRaw.startsWith("J");
                String docOuIe = LeUtil.s(rs.getString("cli_005")).toUpperCase();
                String ie      = pj ? docOuIe : "";
                String rg      = pj ? "" : docOuIe;

                String tel1 = LeUtil.s(rs.getString("cli_012"));
                String tel2 = LeUtil.s(rs.getString("cli_013"));
                String cel1 = LeUtil.s(rs.getString("celular1"));
                String cel2 = LeUtil.s(rs.getString("celular2"));
                String obsRaw = LeUtil.s(rs.getString("observacao"));

                int[] ce = cidades.resolve(toIntOrNull(rs.getString("cid_001")));

                String obs = "FONE-1: " + tel1 + " | FONE-2: " + tel2
                           + " | CEL: " + LeUtil.primeiroPreenchido(cel1, cel2)
                           + (obsRaw.isEmpty() ? "" : " | " + obsRaw)
                           + " | MIGRACAO LE STORE: " + hoje;

                try {
                    pst.setString(1,  fit(idOrigem == null ? "" : idOrigem.toString(), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(pj ? nome : "", 80));
                    pst.setString(4,  fit(LeUtil.s(rs.getString("cli_004")), 19));
                    pst.setString(5,  fit(rg, 17));
                    pst.setString(6,  fit(ie, 20));
                    pst.setString(7,  indicadorIe(null, ie, pj ? "J" : "F"));
                    pst.setString(8,  fit(LeUtil.s(rs.getString("cep_004")), 80).toUpperCase());
                    pst.setString(9,  fit(LeUtil.s(rs.getString("cli_008")), 10));
                    pst.setString(10, fit(LeUtil.s(rs.getString("cli_009")), 80).toUpperCase());
                    pst.setString(11, fit(LeUtil.s(rs.getString("cep_003")), 45).toUpperCase());
                    pst.setString(12, fit(extrairNumeros(rs.getString("cep_002")), 15));
                    pst.setString(13, fit(LeUtil.s(rs.getString("email")).toLowerCase(), 100));
                    pst.setString(14, limparTelefone(tel1, 14));
                    pst.setString(15, limparTelefone(LeUtil.primeiroPreenchido(cel1, cel2), 14));
                    pst.setString(16, limparTelefone(tel2, 14));
                    pst.setDouble(17, LeUtil.clamp(numBR(rs, "limite_credito")));
                    pst.setString(18, fit(obs, 100));
                    pst.setString(19, pj ? "J" : "F");
                    pst.setInt(20, ce[0]);
                    pst.setInt(21, ce[0]);
                    pst.setInt(22, ce[1]);
                    pst.setInt(23, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && idOrigem != null) {
                        mapa.put(idOrigem, Integer.valueOf(gk.getInt(1)));
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LestoreClienteStep] cli_001=" + idOrigem + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cli_001=" + idOrigem + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        if (balcao > 0) {
            LOG.info("[LestoreClienteStep] " + balcao
                + " cliente(s) de balcao nao migrado(s) — o LC ja tem o seu.");
        }
        LOG.info("[LestoreClienteStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback LestoreClienteStep");
    }
}
