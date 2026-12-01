package br.com.lcsistemas.syspdv.imendes.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * iMendes ({@code EMITENTE}) → {@code lc_sistemas.empresa} + {@code lc_sistemas.localestoque}.
 *
 * <p><b>Este step é o que torna a migração multi-loja possível.</b> Todo o resto do worker
 * grava {@code id_empresa = 1} fixo; aqui cada banco do pacote vira uma empresa própria, e o
 * número dela fica no contexto para os steps seguintes usarem.
 *
 * <p>O {@code EMITENTE} do iMendes tem <b>uma linha</b> — é o cadastro da própria loja. Como o
 * cliente manda um banco por loja, a conta é direta: um banco, uma empresa.
 *
 * <p><b>A empresa 1 não é criada, é sobrescrita.</b> O {@code banco_novo.sql} já traz a linha
 * id=1 ("Migração", CNPJ 14.988.683/0001-41, com o logo do LC) e meia dúzia de tabelas apontam
 * para ela. Apagá-la para inserir a loja no lugar quebraria essas referências e descartaria o
 * logo — então o step faz UPDATE na 1 e INSERT a partir da 2.
 *
 * <p>O mesmo vale para o {@code localestoque}: o id=1 já existe ("LOJA", empresa 1) e é para
 * onde o LC manda a venda. Cada empresa nova ganha o seu.
 *
 * <p><b>Cuidado com {@code empresa.cnpj}:</b> o engine do worker roda um
 * "[PRÉ] Atualizando CNPJ da empresa (id=1)" com o CNPJ digitado no portal, ANTES dos steps.
 * Este step passa por cima com o CNPJ do {@code EMITENTE}, que é o da loja de verdade. Se o
 * operador quiser o CNPJ do portal, ele tem que valer para a empresa 1 e nenhuma outra — e aí
 * seriam dois CNPJs diferentes para a mesma empresa, o que não existe.
 */
public class ImendesEmpresaStep extends StepBase {

    @Override public String getNome() { return "EmpresaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        int empresa = empresaAtual(ctx);

        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT NOME, FANTASIA, CNPJ, IE, INSCRICAO_MUNICIPAL, ENDERECO, NUMERO, BAIRRO,"
                + " CEP, CIDADE, COD_CIDADE, UF, TELEFONE, EMAIL, CRT, CNAE"
                + "  FROM EMITENTE");
            if (!rs.next()) {
                throw new MigracaoException(getNome(),
                    "EMITENTE vazio nesta base: sem ele nao da' para criar a empresa " + empresa);
            }

            String razao     = ImendesUtil.txt(rs, "NOME");
            String fantasia  = ImendesUtil.txt(rs, "FANTASIA");
            String cnpj      = ImendesUtil.digitos(ImendesUtil.txt(rs, "CNPJ"));
            String ie        = ImendesUtil.digitos(ImendesUtil.txt(rs, "IE"));
            String im        = ImendesUtil.digitos(ImendesUtil.txt(rs, "INSCRICAO_MUNICIPAL"));
            String endereco  = ImendesUtil.txt(rs, "ENDERECO");
            String numero    = ImendesUtil.txt(rs, "NUMERO");
            String bairro    = ImendesUtil.txt(rs, "BAIRRO");
            String cep       = ImendesUtil.digitos(ImendesUtil.txt(rs, "CEP"));
            String ibge      = ImendesUtil.digitos(ImendesUtil.txt(rs, "COD_CIDADE"));
            String uf        = ImendesUtil.txt(rs, "UF");
            String telefone  = limparTelefone(ImendesUtil.txt(rs, "TELEFONE"), 14);
            String email     = ImendesUtil.txt(rs, "EMAIL");
            String crt       = ImendesUtil.txt(rs, "CRT");
            String cnae      = ImendesUtil.digitos(ImendesUtil.txt(rs, "CNAE"));

            if (fantasia.isEmpty()) fantasia = razao;
            if (razao.isEmpty())    razao    = fantasia;

            int[] cidadeEstado = resolverCidade(my, ibge, uf, ctx);
            String regime = regimeDoCrt(crt);

            if (empresa == 1) {
                atualizarEmpresaUm(my, razao, fantasia, cnpj, ie, im, endereco, numero, bairro,
                    cep, telefone, email, crt, regime, cnae, cidadeEstado);
                garantirLocalEstoque(my, 1, 1, fantasia);
                ctx.put(ImendesUtil.CHAVE_LOCAL, Integer.valueOf(1));
            } else {
                inserirEmpresa(my, empresa, razao, fantasia, cnpj, ie, im, endereco, numero,
                    bairro, cep, telefone, email, crt, regime, cnae, cidadeEstado);
                int local = garantirLocalEstoque(my, empresa, empresa, fantasia);
                ctx.put(ImendesUtil.CHAVE_LOCAL, Integer.valueOf(local));
            }
            my.commit();

            LOG.info("[ImendesEmpresaStep] empresa " + empresa + " = " + fantasia
                + " (CNPJ " + cnpj + ", " + regime + "), localestoque "
                + ctx.get(ImendesUtil.CHAVE_LOCAL) + ".");
            contarInseridos(ctx, 1);

        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo EMITENTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
    }

    /**
     * CRT da origem → o texto que o LC guarda em {@code empresa.regime_tributario}.
     *
     * <p>As duas lojas do cliente são CRT 1. O CRT fica gravado como veio: é o código do
     * documento fiscal, e quem decide a tributação do produto continua sendo o regime
     * escolhido no portal (contrato §5) — este campo é cadastro, não regra.
     */
    static String regimeDoCrt(String crt) {
        String c = crt == null ? "" : crt.trim();
        if ("1".equals(c)) return "Simples Nacional";
        if ("2".equals(c)) return "Simples Nacional - excesso";
        if ("3".equals(c)) return "Regime Normal";
        return "Simples Nacional";
    }

    /**
     * Cidade do LC pelo código IBGE; sem ela, o default que o portal mandou.
     *
     * <p>Usa o {@code carregarMapaCidade} do StepBase, e não SQL próprio: a tabela
     * {@code cidades} do LC <b>não tem</b> as colunas {@code ibge} nem {@code id_estados} —
     * o código do IBGE mora em {@code codigocidade} e o estado se alcança por {@code iduf},
     * passando pela tabela {@code estados}. Escrever a consulta à mão aqui custou uma rodada
     * inteira de prova: a cidade caía silenciosamente no default.
     */
    private int[] resolverCidade(Connection my, String ibge, String uf, MigracaoContext ctx) {
        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();
        if (ibge.length() != 7) return new int[]{ cidadeDefault, estadoDefault };

        java.util.Map<Integer, int[]> mapa = carregarMapaCidade(my, getNome());
        int[] achado = mapa.get(Integer.valueOf(Integer.parseInt(ibge)));
        if (achado != null) return achado;

        LOG.warning("[ImendesEmpresaStep] IBGE " + ibge + " (" + uf + ") nao existe na tabela"
            + " cidades do LC; usando a cidade default do portal (" + cidadeDefault + ").");
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private void atualizarEmpresaUm(Connection my, String razao, String fantasia, String cnpj,
            String ie, String im, String endereco, String numero, String bairro, String cep,
            String telefone, String email, String crt, String regime, String cnae,
            int[] cidadeEstado) throws SQLException {
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "UPDATE lc_sistemas.empresa SET id_estados=?, id_cidades=?, cnpj=?, ie=?, im=?,"
                + " fantasia=?, razao_social=?, endereco=?, numero=?, bairro=?, cep=?,"
                + " telefone=?, email=?, crt=?, regime_tributario=?, cnae=?,"
                + " tipo_empresa='MATRIZ', ativo='1', datahora_alteracao=CURRENT_TIMESTAMP"
                + " WHERE id = 1");
            preencher(pst, cidadeEstado, cnpj, ie, im, fantasia, razao, endereco, numero,
                bairro, cep, telefone, email, crt, regime, cnae);
            pst.executeUpdate();
        } finally { close(pst); }
    }

    private void inserirEmpresa(Connection my, int id, String razao, String fantasia, String cnpj,
            String ie, String im, String endereco, String numero, String bairro, String cep,
            String telefone, String email, String crt, String regime, String cnae,
            int[] cidadeEstado) throws SQLException {
        execIgnore(my, "DELETE FROM lc_sistemas.empresa WHERE id = " + id,
            "limpa empresa " + id + " de uma execucao anterior");
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.empresa(id, id_localestoquevenda, id_grupoempresa,"
                + " juros_diario, multa, pode_rtc, cnae_secundario, codigo_revenda,"
                + " tipo_empresa, ativo, datahora_alteracao,"
                + " id_estados, id_cidades, cnpj, ie, im, fantasia, razao_social, endereco,"
                + " numero, bairro, cep, telefone, email, crt, regime_tributario, cnae)"
                + " VALUES (" + id + ", " + id + ", 1, 0, 0, 'N', '', '', 'FILIAL', '1',"
                + " CURRENT_TIMESTAMP, ?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");
            preencher(pst, cidadeEstado, cnpj, ie, im, fantasia, razao, endereco, numero,
                bairro, cep, telefone, email, crt, regime, cnae);
            pst.executeUpdate();
        } finally { close(pst); }
    }

    /** A ordem dos 16 parâmetros é a mesma no UPDATE e no INSERT — um só preenchimento. */
    private void preencher(PreparedStatement pst, int[] cidadeEstado, String cnpj, String ie,
            String im, String fantasia, String razao, String endereco, String numero,
            String bairro, String cep, String telefone, String email, String crt, String regime,
            String cnae) throws SQLException {
        int i = 1;
        pst.setInt(i++, cidadeEstado[1]);          // id_estados
        pst.setInt(i++, cidadeEstado[0]);          // id_cidades
        pst.setString(i++, fit(cnpj, 18));
        pst.setString(i++, fit(ie, 15));
        pst.setString(i++, fit(im, 15));
        pst.setString(i++, fit(fantasia, 60));
        pst.setString(i++, fit(razao, 60));
        pst.setString(i++, fit(endereco, 80));
        pst.setString(i++, fit(numero, 10));
        pst.setString(i++, fit(bairro, 20));
        pst.setString(i++, fit(cep, 10));
        pst.setString(i++, fit(telefone, 14));
        pst.setString(i++, fit(email, 50));
        pst.setString(i++, fit(crt, 3));
        pst.setString(i++, fit(regime, 20));
        pst.setString(i++, fit(cnae, 8));
    }

    /**
     * Garante o {@code localestoque} da empresa e devolve o id usado.
     *
     * <p>O id=1 já vem no banco_novo (nome "LOJA", empresa 1): ele é reaproveitado e renomeado
     * com a fantasia da loja. Da empresa 2 em diante o local é criado com o mesmo número da
     * empresa — e isso é uma escolha, não uma regra do LC: nada obriga
     * {@code id_localestoque == id_empresa}, e numa base LC já existente eles costumam
     * divergir. Aqui a base nasce da migração, então manter os dois iguais é o que deixa o
     * resultado legível para quem for conferir.
     */
    private int garantirLocalEstoque(Connection my, int empresa, int idLocal, String nome)
            throws SQLException {
        PreparedStatement pst = null;
        try {
            if (idLocal == 1) {
                pst = prepararInsert(my,
                    "UPDATE lc_sistemas.localestoque SET id_empresa = ?, nome = ?, ativo = '1'"
                    + " WHERE id = 1");
                pst.setInt(1, empresa);
                pst.setString(2, fit(nome, 45));
                pst.executeUpdate();
                return 1;
            }
            execIgnore(my, "DELETE FROM lc_sistemas.localestoque WHERE id = " + idLocal,
                "limpa localestoque " + idLocal);
            close(pst);
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.localestoque(id, id_empresa, nome, ativo)"
                + " VALUES (" + idLocal + ", ?, ?, '1')");
            pst.setInt(1, empresa);
            pst.setString(2, fit(nome, 45));
            pst.executeUpdate();
            return idLocal;
        } finally { close(pst); }
    }

    /** Número da empresa cuja base está sendo lida agora (o adapter põe no contexto). */
    static int empresaAtual(MigracaoContext ctx) {
        Object v = ctx.get(ImendesUtil.CHAVE_EMPRESA);
        return (v instanceof Integer) ? ((Integer) v).intValue() : 1;
    }

    /** Id do localestoque da empresa corrente. */
    static int localAtual(MigracaoContext ctx) {
        Object v = ctx.get(ImendesUtil.CHAVE_LOCAL);
        return (v instanceof Integer) ? ((Integer) v).intValue() : 1;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        // A empresa 1 e o localestoque 1 são registros do próprio banco_novo: não se apagam.
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.empresa WHERE id > 1",
            "rollback ImendesEmpresaStep");
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.localestoque WHERE id > 1",
            "rollback ImendesEmpresaStep local");
    }
}
