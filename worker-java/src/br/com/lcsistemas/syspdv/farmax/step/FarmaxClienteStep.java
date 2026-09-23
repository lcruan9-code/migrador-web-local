package br.com.lcsistemas.syspdv.farmax.step;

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
 * FARMAX ({@code CLIENTES}) → {@code lc_sistemas.cliente}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.cliente(numero_cartao, nome, endereco, bairro, cep,
 * telefone, tel_comercial, obs, cpf_cnpj, ie, data_cadastro, rg, nascimento_adi, conjuje,
 * mae_adi, limite_credito, email_adi, ativo, referencia, numero, id_cidade, id_cidade2,
 * id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) ... where
 * length(trim(nome))>=1}, com {@code cpf_cnpj = if(length(cnpj)>=1, cnpj, cpf)} e
 * {@code referencia = if(length(referencia)>=1, referencia, complemento)}.
 *
 * <p><b>Telefone.</b> O script padroniza fone/fax com uma série de UPDATEs que mascaram o
 * número e <b>acrescentam o DDD 21</b> quando faltam dígitos — isso vale para aquele cliente
 * (RJ), não para o sistema. Aqui a limpeza é a do worker ({@code limparTelefone}), que tira
 * marcações legadas sem inventar DDD: {@code FONE → telefone},
 * {@code FONE_COMERCIAL → tel_comercial} e {@code FAX → fax}, cada um no seu campo.
 *
 * <p><b>Balcão não migra</b> — o LC já tem o dele.
 *
 * <p>Deixa {@code ctx.mapaCliente} ({@code CD_CLIENTE → cliente.id}) para o ReceberStep.
 */
public class FarmaxClienteStep extends StepBase {

    /** O LC já nasce com 2 clientes de sistema (o balcão entre eles). */
    private static final int CLIENTES_FIXOS = 2;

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
        boolean somenteAtivos = ctx.getConfig().isSomenteClientesAtivos();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0, inativos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CD_CLIENTE, NOME, ENDERECO, NUMERO, COMPLEMENTO, REFERENCIA, BAIRRO, CEP, "
                + "CD_MUNICIPIO, FONE, FONE_COMERCIAL, FAX, CNPJ, CPF, INSCRICAO, DATA_FICHA, RG, "
                + "DT_NASCIMENTO, CONJUGE, NOME_MAE, LIMITE_CREDITO, EMAIL, STATUS, CONTATO "
                + "FROM CLIENTES");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, endereco, numero, referencia, "
                + "bairro, cep, telefone, tel_comercial, fax, obs, cpf_cnpj, ie, data_cadastro, rg, "
                + "nascimento_adi, conjuje, mae_adi, limite_credito, email_adi, ativo, id_cidade, "
                + "id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = FarmaxUtil.txt(rs.getString("NOME"));
                if (nome.isEmpty()) { ign++; continue; }     // SCRIPT: length(trim(nome))>=1
                if (BALCAO.contains(nome.toUpperCase())) { ign++; continue; }

                boolean inativo = "I".equalsIgnoreCase(FarmaxUtil.txt(rs.getString("STATUS")));
                if (inativo) inativos++;
                if (inativo && somenteAtivos) { ign++; continue; }

                Integer codigo = toIntOrNull(rs.getString("CD_CLIENTE"));
                String cnpj = FarmaxUtil.txt(rs.getString("CNPJ"));
                String cpf  = FarmaxUtil.txt(rs.getString("CPF"));
                String doc  = !cnpj.isEmpty() ? cnpj : cpf;   // SCRIPT

                // SCRIPT: referencia = if(length(referencia)>=1, referencia, complemento)
                String referencia = FarmaxUtil.txt(rs.getString("REFERENCIA"));
                if (referencia.isEmpty()) referencia = FarmaxUtil.txt(rs.getString("COMPLEMENTO"));

                String fone      = rs.getString("FONE");
                String comercial = rs.getString("FONE_COMERCIAL");
                String fax       = rs.getString("FAX");
                String contato   = FarmaxUtil.txt(rs.getString("CONTATO"));

                int[] cid = mapaCidade.get(FarmaxFornecedorStep.ibge(rs.getString("CD_MUNICIPIO")));
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                StringBuilder obs = new StringBuilder();
                if (!FarmaxUtil.txt(fone).isEmpty()) obs.append("FONE: ").append(FarmaxUtil.txt(fone));
                if (!FarmaxUtil.txt(fax).isEmpty())
                    obs.append(obs.length() > 0 ? " | " : "").append("FAX: ").append(FarmaxUtil.txt(fax));
                if (!contato.isEmpty())
                    obs.append(obs.length() > 0 ? " | " : "").append("CONTATO: ").append(contato);

                try {
                    pst.setString(1,  fit(codigo == null ? "" : String.valueOf(codigo), 20));
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  fit(FarmaxUtil.txt(rs.getString("ENDERECO")), 80));
                    pst.setString(4,  fit(FarmaxUtil.txt(rs.getString("NUMERO")), 10));
                    pst.setString(5,  fit(referencia, 80));
                    pst.setString(6,  fit(FarmaxUtil.txt(rs.getString("BAIRRO")), 45));
                    pst.setString(7,  fit(extrairNumeros(rs.getString("CEP")), 15));
                    pst.setString(8,  limparTelefone(fone, 14));
                    pst.setString(9,  limparTelefone(comercial, 25));
                    pst.setString(10, limparTelefone(fax, 14));
                    pst.setString(11, fit(obs.toString(), 100));
                    pst.setString(12, fit(doc, 19));
                    pst.setString(13, fit(FarmaxUtil.txt(rs.getString("INSCRICAO")), 20));
                    pst.setString(14, FarmaxUtil.data(rs, "DATA_FICHA"));
                    pst.setString(15, fit(FarmaxUtil.txt(rs.getString("RG")), 17));
                    pst.setString(16, FarmaxUtil.data(rs, "DT_NASCIMENTO"));
                    pst.setString(17, fit(FarmaxUtil.txt(rs.getString("CONJUGE")), 100));
                    pst.setString(18, fit(FarmaxUtil.txt(rs.getString("NOME_MAE")), 100));
                    pst.setDouble(19, numBR(rs, "LIMITE_CREDITO"));
                    pst.setString(20, fit(FarmaxUtil.txt(rs.getString("EMAIL")), 100));
                    pst.setString(21, inativo ? "0" : "1");
                    pst.setInt(22, idCidade);
                    pst.setInt(23, idCidade);
                    pst.setInt(24, idEstado);
                    pst.setInt(25, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && codigo != null) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FarmaxClienteStep] CD_CLIENTE=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cd=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[FarmaxClienteStep] inativos na origem: " + inativos
            + (somenteAtivos ? " (nenhum migrado — filtro 'só ativos')" : " (migrados como inativos)"));
        ctx.setMapaCliente(mapa);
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
