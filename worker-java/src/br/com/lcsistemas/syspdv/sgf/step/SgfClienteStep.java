package br.com.lcsistemas.syspdv.sgf.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SGF ({@code TABCLI}) → {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT SERVSIC: {@code insert into lc_sistemas.cliente(numero_cartao, limite_credito, nome,
 * razao_social, endereco, bairro, cep, obs, data_cadastro, email_adi, cpf_cnpj, ie, rg,
 * nascimento_adi, apelido_adi, referencia, numero, ...) ... where length(trim(nome))>=1}, com
 * {@code razao_social} só para quem NÃO é pessoa física e {@code cpf_cnpj = if(cgc='', cpf, cgc)}.
 *
 * <p><b>Chave medida.</b> O script usa {@code tabcli.controle}; neste banco {@code CONTROLE}
 * está <b>nulo em todas as 2.998 linhas</b> e quem casa com o {@code LKCLIENTE} do contas a
 * receber é o {@code CODIGO} (16.097 dos 16.109 títulos). A ligação é pelo CODIGO.
 *
 * <p><b>Telefone nos campos próprios.</b> O script empilha tudo na obs; aqui
 * {@code TELEFONE → telefone} e {@code FAX → fax}, com a limpeza do worker (a origem tem texto
 * livre do tipo "CEL 99268895"), e a obs fica com contato e o histórico.
 *
 * <p>Deixa {@code ctx["mapaClienteSgf"]} ({@code CODIGO sem zeros → cliente.id}) para o
 * ReceberStep.
 */
public class SgfClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;

    public static final String CHAVE_MAPA = "mapaClienteSgf";

    private static final Set<String> BALCAO = new HashSet<String>(
        Arrays.asList("CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE FINAL"));

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = SgfUtil.hoje();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, NOME, COGNOME, ENDERECO, NUMERO, COMPLEMENTO, BAIRRO, CEP, "
                + "CODMUNICIPIO, TELEFONE, FAX, CONTATO, EMAIL, CNPJ, CPF, INSC, RG, DATANASC, "
                + "DATA, LIMITECRED, TAGFISICA FROM TABCLI");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, limite_credito, nome, razao_social, "
                + "endereco, numero, referencia, bairro, cep, telefone, fax, obs, cpf_cnpj, ie, rg, "
                + "nascimento_adi, apelido_adi, data_cadastro, email_adi, ativo, id_cidade, "
                + "id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, '1', ?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SgfUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                String chave = SgfUtil.chave(rs.getString("CODIGO"));
                String cnpj  = extrairNumeros(rs.getString("CNPJ"));
                String cpf   = extrairNumeros(rs.getString("CPF"));
                String doc   = !cnpj.isEmpty() ? cnpj : cpf;      // SCRIPT: if(cgc='', cpf, cgc)

                // SCRIPT: razao_social = if(tagFisica=0, nome, '') — aqui a marca é 'S'/'N'.
                boolean fisica = !"N".equalsIgnoreCase(SgfUtil.txt(rs.getString("TAGFISICA")));
                String razao = fisica ? "" : nome;

                String fone    = rs.getString("TELEFONE");
                String fax     = rs.getString("FAX");
                String contato = SgfUtil.txt(rs.getString("CONTATO"));

                int[] cid = mapaCidade.get(SgfFornecedorStep.ibge(rs.getString("CODMUNICIPIO")));
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                StringBuilder obs = new StringBuilder();
                obs.append("Tel: ").append(SgfUtil.txt(fone));
                if (!contato.isEmpty()) obs.append(" | Contato: ").append(contato);
                obs.append(" | Migracao: ").append(hoje);

                try {
                    pst.setString(1,  fit(chave, 20));
                    pst.setDouble(2,  numBR(rs, "LIMITECRED"));
                    pst.setString(3,  fit(nome, 80));
                    pst.setString(4,  fit(razao, 80));
                    pst.setString(5,  fit(SgfUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(6,  fit(SgfUtil.txt(rs.getString("NUMERO")), 10));
                    pst.setString(7,  fit(SgfUtil.txt(rs.getString("COMPLEMENTO")), 80));
                    pst.setString(8,  fit(SgfUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(9,  fit(extrairNumeros(rs.getString("CEP")), 15));
                    pst.setString(10, limparTelefone(fone, 14));
                    pst.setString(11, limparTelefone(fax, 14));
                    pst.setString(12, fit(obs.toString(), 100));
                    pst.setString(13, fit(doc, 19));
                    pst.setString(14, fit(SgfUtil.txt(rs.getString("INSC")), 20));
                    pst.setString(15, fit(SgfUtil.txt(rs.getString("RG")), 17));
                    pst.setString(16, SgfUtil.data(rs, "DATANASC"));
                    pst.setString(17, fit(SgfUtil.txt(rs.getString("COGNOME")), 20));
                    pst.setString(18, SgfUtil.data(rs, "DATA"));
                    pst.setString(19, fit(SgfUtil.txt(rs.getString("EMAIL")), 100));
                    pst.setInt(20, idCidade);
                    pst.setInt(21, idCidade);
                    pst.setInt(22, idEstado);
                    pst.setInt(23, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !chave.isEmpty()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgfClienteStep] CODIGO=" + chave + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod=" + chave + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABCLI: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}
