package br.com.lcsistemas.syspdv.satfacil.step;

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
 * SAT FÁCIL — {@code CLIENTES} e {@code FORNECEDORES}, que são tabelas separadas (não há
 * pessoa única com flag).
 *
 * <p><b>MEDIDO na base do cliente em 17/12/2026: CLIENTES tem 1 linha e FORNECEDORES tem
 * 0.</b> O único cliente é o {@code CONSUMIDOR} do balcão, que o CONTRATO_MIGRACAO.md §5
 * manda NÃO migrar — então esta base entrega 0 cliente e 0 fornecedor. Os dois steps estão
 * escritos contra o schema real (66 e 34 colunas, lidos do RDB$) e vão funcionar na
 * próxima base que tiver cadastro, mas <b>nunca rodaram contra dado de verdade</b>.
 */
public final class SatPessoasStep {

    private SatPessoasStep() {}

    // Linhas de fábrica do destino — CONTRATO_MIGRACAO.md §2.
    private static final int CLIENTES_FIXOS    = 2;
    private static final int FORNECEDORES_FIXOS = 2;

    /** Nomes de balcão que não viram cliente. Espelha a regra do contrato. */
    private static boolean ehBalcao(String nome) {
        String n = nome.toUpperCase().trim();
        return n.equals("CONSUMIDOR") || n.startsWith("CONSUMIDOR FINAL")
            || n.equals("BALCAO") || n.equals("BALCÃO") || n.equals("A VISTA") || n.equals("À VISTA");
    }

    // =========================================================================
    //  CLIENTES → cliente
    // =========================================================================
    public static class Cliente extends StepBase {

        @Override public String getNome() { return "ClienteStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
            execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                       "reset AI cliente");

            Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
            int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
            int estadoDefault = ctx.getConfig().getEstadoDefaultId();

            Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
            int ins = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT CODIGO, NOME, FANTASIA, CPF_CNPJ, RG, INSCRICAO_ESTADUAL, "
                    + "ENDERECO, NUMERO, COMPLEMENTO, BAIRRO, CEP, IBGE_CODIGO_CIDADE, "
                    + "FONE, CELULAR, EMAIL, TIPO_PESSOA, ATIVO, LIMITE_CREDITO, "
                    + "OBSERVACOES1, OBSERVACOES2 "
                    + "FROM CLIENTES ORDER BY CODIGO");

                pst = prepararInsert(my,
                    // O destino NAO tem cliente.complemento: o complemento entra na obs.
                    "INSERT INTO lc_sistemas.cliente(cpf_cnpj, rg, ie, razao_social, nome, "
                    + "endereco, numero, bairro, cep, telefone, tel_comercial, "
                    + "obs, email_adi, limite_credito, tipo, ativo, id_cidade, id_cidade2, "
                    + "id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                    + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,'1',?,?, ?,?, "
                    + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                    Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    Integer cod = toIntOrNull(rs.getString("CODIGO"));
                    String nome = SatCadastrosStep.txt(rs.getString("NOME"));
                    if (cod == null || nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                    // Balcão não é cliente — CONTRATO_MIGRACAO.md §5. Nesta base é o ÚNICO
                    // registro, então o step entrega 0 e isso está certo.
                    if (ehBalcao(nome)) { contarIgnorados(ctx, 1); continue; }

                    try {
                        String doc = extrairNumeros(SatCadastrosStep.txt(rs.getString("CPF_CNPJ")));
                        String tipo = doc.length() == 14 ? "J"
                                    : ("J".equalsIgnoreCase(
                                        SatCadastrosStep.txt(rs.getString("TIPO_PESSOA"))) ? "J" : "F");

                        int[] ce = cidadeOuDefault(cidades, rs.getString("IBGE_CODIGO_CIDADE"),
                                                   cidadeDefault, estadoDefault);

                        pst.setString(1, fit(doc, 19));
                        pst.setString(2, fit(SatCadastrosStep.txt(rs.getString("RG")), 17));
                        pst.setString(3, fit(SatCadastrosStep.txt(rs.getString("INSCRICAO_ESTADUAL")), 20));
                        pst.setString(4, fit(nome, 80));
                        pst.setString(5, fit(primeiroNaoVazio(
                            SatCadastrosStep.txt(rs.getString("FANTASIA")), nome), 80));
                        pst.setString(6, fit(SatCadastrosStep.txt(rs.getString("ENDERECO")), 80));
                        pst.setString(7, fit(SatCadastrosStep.txt(rs.getString("NUMERO")), 10));
                        pst.setString(8, fit(SatCadastrosStep.txt(rs.getString("BAIRRO")), 45));
                        pst.setString(9, fit(extrairNumeros(
                            SatCadastrosStep.txt(rs.getString("CEP"))), 15));
                        // Telefone em campo próprio — CONTRATO_MIGRACAO.md §5.
                        pst.setString(10, limparTelefone(rs.getString("FONE"), 14));
                        pst.setString(11, limparTelefone(rs.getString("CELULAR"), 25));
                        pst.setString(12, fit(juntarObs(
                            SatCadastrosStep.txt(rs.getString("COMPLEMENTO")),
                            juntarObs(rs.getString("OBSERVACOES1"),
                                      rs.getString("OBSERVACOES2"))), 100));
                        pst.setString(13, fit(SatCadastrosStep.txt(rs.getString("EMAIL")), 100));
                        Double limite = toDoubleOuZero(rs.getString("LIMITE_CREDITO"));
                        pst.setDouble(14, limite == null ? 0d : limite);
                        pst.setString(15, tipo);
                        pst.setInt(16, ce[0]);
                        pst.setInt(17, ce[0]);
                        pst.setInt(18, ce[1]);
                        pst.setInt(19, ce[1]);
                        pst.executeUpdate();

                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) mapa.put(cod, gk.getInt(1));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[" + getNome() + "] codigo=" + cod + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "cliente codigo=" + cod + " -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo CLIENTES: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.setMapaCliente(mapa);
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
        }
    }

    // =========================================================================
    //  FORNECEDORES → fornecedor
    // =========================================================================
    public static class Fornecedor extends StepBase {

        @Override public String getNome() { return "FornecedorStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
            execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                       "reset AI fornecedor");

            Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
            int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
            int estadoDefault = ctx.getConfig().getEstadoDefaultId();

            Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
            int ins = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT CODIGO, RAZAO_SOCIAL, NOME_FANTASIA, CNPJ, IE, ENDERECO, NUMERO, "
                    + "COMPLEMENTO, BAIRRO, CEP, IBGE_CODIGO_CIDADE, FONE, FAX, EMAIL, "
                    + "CONTATO, FONE_CONTATO, OBSERVACAO, ATIVO "
                    + "FROM FORNECEDORES ORDER BY CODIGO");

                pst = prepararInsert(my,
                    // O destino NAO tem fornecedor.complemento: o complemento entra na obs.
                    "INSERT INTO lc_sistemas.fornecedor(razao_social, nome, cnpj_cpf, ie, "
                    + "endereco, numero, bairro, cep, fone, fax, obs, email_site, "
                    + "id_cidade, id_estado, id_empresa, ativo) "
                    + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_EMPRESA + ", '1')",
                    Statement.RETURN_GENERATED_KEYS);

                while (rs.next()) {
                    Integer cod = toIntOrNull(rs.getString("CODIGO"));
                    String razao = SatCadastrosStep.txt(rs.getString("RAZAO_SOCIAL"));
                    String fantasia = SatCadastrosStep.txt(rs.getString("NOME_FANTASIA"));
                    String nome = primeiroNaoVazio(razao, fantasia);
                    if (cod == null || nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                    try {
                        int[] ce = cidadeOuDefault(cidades, rs.getString("IBGE_CODIGO_CIDADE"),
                                                   cidadeDefault, estadoDefault);

                        pst.setString(1, fit(nome, 80));
                        pst.setString(2, fit(primeiroNaoVazio(fantasia, razao), 80));
                        pst.setString(3, fit(extrairNumeros(
                            SatCadastrosStep.txt(rs.getString("CNPJ"))), 19));
                        pst.setString(4, fit(SatCadastrosStep.txt(rs.getString("IE")), 20));
                        pst.setString(5, fit(SatCadastrosStep.txt(rs.getString("ENDERECO")), 80));
                        pst.setString(6, fit(SatCadastrosStep.txt(rs.getString("NUMERO")), 10));
                        pst.setString(7, fit(SatCadastrosStep.txt(rs.getString("BAIRRO")), 45));
                        pst.setString(8, fit(extrairNumeros(
                            SatCadastrosStep.txt(rs.getString("CEP"))), 20));
                        // Telefone em campo próprio — CONTRATO_MIGRACAO.md §5.
                        pst.setString(9, limparTelefone(rs.getString("FONE"), 14));
                        pst.setString(10, limparTelefone(rs.getString("FAX"), 14));
                        // Contato, o telefone dele e o complemento não têm coluna própria:
                        // vão na obs, que é COMPLEMENTAR — o fone acima continua preenchido.
                        pst.setString(11, obsFornecedor(rs.getString("CONTATO"),
                                                        rs.getString("FONE_CONTATO"),
                                                        juntarObs(rs.getString("COMPLEMENTO"),
                                                                  rs.getString("OBSERVACAO"))));
                        pst.setString(12, fit(SatCadastrosStep.txt(rs.getString("EMAIL")), 80));
                        pst.setInt(13, ce[0]);
                        pst.setInt(14, ce[1]);
                        pst.executeUpdate();

                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) mapa.put(cod, gk.getInt(1));
                        close(gk);
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[" + getNome() + "] codigo=" + cod + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "fornecedor codigo=" + cod + " -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo FORNECEDORES: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            ctx.setMapaFornecedor(mapa);
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
                "rollback fornecedor");
        }
    }

    // ── apoio ───────────────────────────────────────────────────────────────

    /**
     * IBGE da origem → [id_cidade, id_estado] do LC; cai no default do job quando não acha.
     *
     * <p>Nome próprio de propósito: o StepBase já tem um {@code resolverCidade} com outra
     * assinatura, que ganharia a resolução dentro das subclasses.
     */
    static int[] cidadeOuDefault(Map<Integer, int[]> cidades, String ibgeBruto,
                                 int cidadeDefault, int estadoDefault) {
        int ibge = SatCadastrosStep.toIntOuZero(ibgeBruto);
        if (ibge > 0) {
            int[] ce = cidades.get(Integer.valueOf(ibge));
            if (ce != null) return ce;
        }
        return new int[] { cidadeDefault, estadoDefault };
    }

    static String primeiroNaoVazio(String a, String b) {
        String x = SatCadastrosStep.txt(a);
        return x.isEmpty() ? SatCadastrosStep.txt(b) : x;
    }

    static String juntarObs(String a, String b) {
        String x = SatCadastrosStep.txt(a), y = SatCadastrosStep.txt(b);
        if (x.isEmpty()) return y;
        if (y.isEmpty()) return x;
        return x + " " + y;
    }

    static String obsFornecedor(String contato, String foneContato, String observacao) {
        StringBuilder sb = new StringBuilder();
        String c = SatCadastrosStep.txt(contato);
        String f = SatCadastrosStep.txt(foneContato);
        String o = SatCadastrosStep.txt(observacao);
        if (!c.isEmpty()) sb.append("CONTATO: ").append(c);
        if (!f.isEmpty()) { if (sb.length() > 0) sb.append("\n"); sb.append("FONE-2: ").append(f); }
        if (!o.isEmpty()) { if (sb.length() > 0) sb.append("\n"); sb.append(o); }
        return sb.toString();
    }

    static Double toDoubleOuZero(String v) {
        String s = SatCadastrosStep.txt(v);
        if (s.isEmpty()) return 0d;
        try { return Double.valueOf(s.replace(",", ".")); } catch (NumberFormatException e) { return 0d; }
    }
}
