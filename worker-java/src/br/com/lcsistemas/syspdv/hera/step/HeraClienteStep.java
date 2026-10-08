package br.com.lcsistemas.syspdv.hera.step;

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
 * HERA ({@code pessoas} com {@code cliente = 1}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>Mesma tabela do fornecedor, outro {@code bit}. O {@code numero_cartao} guarda o id da
 * pessoa na origem — é por ele que o {@link HeraReceberStep} acha o dono do título, e é o que
 * o script usa no JOIN.
 *
 * <p><b>IE e RG saem da mesma coluna.</b> O HERA tem um campo só, {@code inscricaoEstadual}:
 * em pessoa jurídica ele é a inscrição, em pessoa física é o RG. Quem decide é o documento —
 * tem CNPJ, é inscrição; tem CPF, é RG. ({@code registroGeral} existe no schema mas chegou
 * vazio nas 334 pessoas da base de referência.)
 *
 * <p><b>Telefones nos campos próprios.</b> A {@code cliente.obs} do LC tem só 100 caracteres —
 * a {@code concat} de cinco contatos que o script do setor fazia não caberia ali de qualquer
 * forma. Telefone fixo em {@code telefone}, celular em {@code tel_comercial}, e a obs guarda
 * o que não tem campo.
 */
public class HeraClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação (inclui o consumidor padrão). */
    private static final int CLIENTE_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaClienteHera";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT id, nome, nomeFantasia, cnpj, cpf, inscricaoEstadual, inscricaoMunicipal, "
                + "logradouro, numero, complemento, bairro, CEP, codigoMunicipio, dataNascimento, "
                + "emailPessoal, emailComercial, contato, telefoneComercial, telefoneResidencial, "
                + "celularComercial, celularPessoal, limite, excluido, inativo "
                + "FROM " + HeraUtil.SCHEMA + ".pessoas WHERE cliente = 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, tipo, "
                + "cpf_cnpj, ie, ie_indicador, rg, im, endereco, numero, referencia, bairro, cep, "
                + "telefone, tel_comercial, obs, email_adi, nascimento_adi, limite_credito, "
                + "ativo, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idPessoa = rs.getInt("id");
                String nome = HeraUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                String cnpj = HeraUtil.txt(rs.getString("cnpj"));
                String cpf  = HeraUtil.txt(rs.getString("cpf"));
                boolean juridica = !cnpj.isEmpty();
                String doc = extrairNumeros(juridica ? cnpj : cpf);
                // Campo único na origem: inscrição quando é PJ, RG quando é PF. Quem não tem
                // documento nenhum não ganha nem um nem outro — adivinhar qual dos dois é
                // colocaria IE de empresa no RG de pessoa física (na base de referência só 30
                // das 334 pessoas têm CNPJ e 63 têm CPF).
                String insc = HeraUtil.txt(rs.getString("inscricaoEstadual"));
                String ie = juridica ? insc : "";
                String rg = (!juridica && !cpf.isEmpty()) ? insc : "";

                String fantasia = HeraUtil.primeiro(rs.getString("nomeFantasia"), nome);
                String email = HeraUtil.primeiro(rs.getString("emailPessoal"),
                                                 rs.getString("emailComercial"));
                String foneFixo = HeraUtil.primeiro(rs.getString("telefoneComercial"),
                                                    rs.getString("telefoneResidencial"));
                String celular = HeraUtil.primeiro(rs.getString("celularComercial"),
                                                   rs.getString("celularPessoal"));

                int[] ce = mapaCidade.get(Integer.valueOf(
                    HeraUtil.inteiro(rs.getString("codigoMunicipio"))));
                int idCidade = ce != null ? ce[0] : cidadeDef;
                int idEstado = ce != null ? ce[1] : estadoDef;

                try {
                    pst.setString(1,  fit(String.valueOf(idPessoa), 20));   // numero_cartao
                    pst.setString(2,  fit(fantasia, 80));
                    pst.setString(3,  fit(nome, 80));                       // razao_social
                    pst.setString(4,  juridica ? "J" : "F");
                    pst.setString(5,  fit(doc, 19));
                    pst.setString(6,  fit(ie, 20));
                    pst.setString(7,  indicadorIe(null, ie, juridica ? "J" : "F"));
                    pst.setString(8,  fit(rg, 17));
                    pst.setString(9,  fit(HeraUtil.txt(rs.getString("inscricaoMunicipal")), 20));
                    pst.setString(10, fit(HeraUtil.txt(rs.getString("logradouro")), 80));
                    pst.setString(11, fit(HeraUtil.txt(rs.getString("numero")), 10));
                    pst.setString(12, fit(HeraUtil.txt(rs.getString("complemento")), 80));
                    pst.setString(13, fit(HeraUtil.txt(rs.getString("bairro")), 45));
                    pst.setString(14, fit(extrairNumeros(rs.getString("CEP")), 15));
                    pst.setString(15, limparTelefone(foneFixo, 14));
                    pst.setString(16, limparTelefone(celular, 25));
                    pst.setString(17, fit(observacao(rs), 100));
                    pst.setString(18, fit(email, 100));
                    pst.setString(19, HeraUtil.data(rs, "dataNascimento"));
                    pst.setDouble(20, numBR(rs, "limite"));
                    pst.setString(21, HeraUtil.ativo(rs.getString("excluido"),
                                                     HeraUtil.flag(rs, "inativo")));
                    pst.setInt(22, idCidade);
                    pst.setInt(23, idCidade);
                    pst.setInt(24, idEstado);
                    pst.setInt(25, idEstado);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(idPessoa), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HeraClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pessoas (cliente): "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Cabe pouco: a obs do cliente é varchar(100). Só o que não tem campo próprio. */
    private static String observacao(ResultSet rs) {
        String contato = HeraUtil.txt(rs, "contato");
        return contato.isEmpty() ? "MIGRACAO HERA" : "CONTATO: " + contato;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}
