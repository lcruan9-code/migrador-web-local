package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;
import br.com.lcsistemas.syspdv.extracao.ResumoEstoque;
import br.com.lcsistemas.syspdv.extracao.SaldoPorEmpresa;
import br.com.lcsistemas.syspdv.extracao.modelo.EmpresaAlvo;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Step 2 — o estoque de cada empresa é reescrito como o trio
 * {@code ajusteestoque} → {@code estoque} → {@code estoquesaldo}, na empresa N e no
 * local N.
 *
 * Todas as empresas do banco são preservadas: diferente do guia manual, que
 * consolidava tudo na empresa 1, aqui o banco de saída continua multiempresa. O que
 * muda é a numeração do local, que passa a acompanhar a da empresa — o destino é um
 * banco novo, onde normalizar é o resultado desejado.
 *
 * <b>Coluna de trabalho.</b> {@code produto.estoque} é um número só por produto e
 * representa a empresa 1 — é o que o LC lê. Para cada empresa além da primeira o
 * step cria {@code estoque2}, {@code estoque3}… , usa como rascunho e derruba antes
 * de exportar. São andaime, como o {@code mig_id_origem} da unificação.
 *
 * <b>Sobre a transação.</b> ALTER TABLE dá commit implícito no MySQL, então o
 * rollback do executor não desfaz o que veio antes de um ALTER. Por isso todo o DDL
 * está concentrado nas pontas — as colunas nascem antes da primeira gravação e
 * morrem depois da última conferência —, e nada de DML fica espremido entre dois
 * ALTERs. Falhar aqui ainda deixa o banco do container inconsistente, mas o job para
 * e nenhum arquivo é entregue; o banco do cliente nunca é tocado.
 */
public class EstoqueStep extends StepExtracaoBase {

    /** Só produto de verdade entra no estoque; serviço e afins ficam de fora. */
    private static final String SO_PRODUTO = "UPPER(TRIM(IFNULL(tipo_produto,''))) = 'PRODUTO'";

    private final List<EmpresaAlvo> plano;
    private final ResumoEstoque     resumo;

    /** @param resumo onde anotar o que foi gravado, para o ConferenciaStep cobrar depois */
    public EstoqueStep(List<EmpresaAlvo> plano, ResumoEstoque resumo) {
        this.plano  = plano;
        this.resumo = resumo;
    }

    @Override public String nome() { return "Estoque"; }

    @Override
    public void executar(ExtracaoContexto ctx) throws Exception {
        if (!ctx.quer("ESTOQUE")) {
            ctx.contagem(nome()).detalhe("fora do escopo escolhido");
            return;
        }
        exigir(plano != null && !plano.isEmpty(),
               "Nenhuma empresa encontrada no banco enviado. Sem empresa nao ha estoque a extrair.");

        String schema  = ctx.getSchema();
        String carimbo = carimbo();   // uma vez por rodada: e' a chave que amarra estoque ao ajuste

        criarColunasDeTrabalho(ctx, schema);
        try {
            long total = 0;
            for (EmpresaAlvo alvo : plano) {
                total += umaEmpresa(ctx, schema, alvo, carimbo);
            }
            ctx.contagem(nome()).inseridos(total);
            ctx.contagem(nome()).detalhe(total + " saldo(s) em " + plano.size() + " empresa(s)");
        } finally {
            // Mesmo com falha: a coluna de trabalho nao pode sobreviver ao step, ou
            // vaza para o CREATE TABLE do arquivo entregue.
            derrubarColunasDeTrabalho(ctx, schema);
        }

        for (EmpresaAlvo alvo : plano) {
            if (!alvo.isColunaDeTrabalho()) continue;
            exigir(!temColuna(ctx, schema, "produto", alvo.getColunaEstoque()),
                   "a coluna de trabalho " + alvo.getColunaEstoque() + " sobrou em produto");
        }
    }

    // ── Uma empresa ─────────────────────────────────────────────────────────

    private long umaEmpresa(ExtracaoContexto ctx, String schema, EmpresaAlvo alvo, String carimbo)
            throws Exception {
        int    empresa = alvo.getIdEmpresa();
        int    local   = alvo.getIdLocalEstoque();
        String col     = ident(alvo.getColunaEstoque());
        String produto = tabela(schema, "produto");

        // Ler ANTES de apagar: a fonte do saldo e' o estoquesaldo atual desta empresa,
        // somado por produto (a empresa pode ter mais de um local de origem).
        Map<Integer, BigDecimal> agregado = lerSaldo(ctx, schema, empresa);
        BigDecimal totalEsperado = SaldoPorEmpresa.total(agregado);

        executar(ctx, "UPDATE " + produto + " SET " + col + " = 0");
        gravarNaColuna(ctx, schema, col, agregado);
        // Cinto e suspensorio: o agregador ja descarta <= 0, mas a coluna `estoque` da
        // empresa 1 e' real e pode chegar negativa de um saldo anterior.
        executar(ctx, "UPDATE " + produto + " SET " + col + " = 0 WHERE " + col + " < 0");

        for (String tab : new String[]{ "ajusteestoque", "estoque", "estoquesaldo" }) {
            executar(ctx, "DELETE FROM " + tabela(schema, tab) + " WHERE id_empresa = " + empresa);
        }

        executar(ctx,
                "INSERT INTO " + tabela(schema, "ajusteestoque")
              + " (id_empresa, id_localestoque, id_naturezaoperacao, id_produto, id_usuario,"
              + "  id_lote, estoque_desejado, estoque_antigo, diferenca, data_hora, obs, status) "
              + "SELECT " + empresa + ", " + local + ", " + ExtracaoContexto.ID_NATOP_AJUSTE_ENTRADA
              + ", id, " + ExtracaoContexto.ID_USUARIO_PADRAO + ", 0, " + col + ", 0.0000, " + col
              + ", NOW(), " + literal(carimbo) + ", 'AEC' "
              + "FROM " + produto + " WHERE " + col + " > 0 AND " + SO_PRODUTO);

        executar(ctx,
                "INSERT INTO " + tabela(schema, "estoque")
              + " (id_empresa, id_localestoque, id_naturezaoperacao, id_controle, id_produto,"
              + "  id_lote, quantidade, data_hora, operacao, tipo, descricao_tipo, descricao) "
              + "SELECT a.id_empresa, a.id_localestoque, a.id_naturezaoperacao, a.id, a.id_produto,"
              + " 0, a.diferenca, a.data_hora, 'E', 'AE',"
              + " 'AJUSTE DE ESTOQUE RAPIDO', 'AJUSTE DE ESTOQUE RAPIDO' "
              + "FROM " + tabela(schema, "ajusteestoque") + " a "
              + "WHERE a.id_empresa = " + empresa + " AND a.obs = " + literal(carimbo));

        long gravados = executar(ctx,
                "INSERT INTO " + tabela(schema, "estoquesaldo")
              + " (id_empresa, id_produto, id_localestoque, quantidade, datahora_alteracao) "
              + "SELECT " + empresa + ", id, " + local + ", " + col + ", NOW() "
              + "FROM " + produto + " WHERE " + col + " > 0 AND " + SO_PRODUTO);

        normalizarLocal(ctx, schema, alvo);

        // Conferencia do proprio step. A contagem esperada nao e' o tamanho do agregado
        // e sim o que a coluna guarda depois do filtro de tipo_produto: um produto de
        // servico com saldo na origem entra no agregado e NAO entra no trio.
        long esperado = umNumero(ctx, "SELECT COUNT(*) FROM " + produto
                + " WHERE " + col + " > 0 AND " + SO_PRODUTO);
        BigDecimal somaColuna = umValor(ctx, "SELECT IFNULL(SUM(" + col + "),0) FROM " + produto
                + " WHERE " + col + " > 0 AND " + SO_PRODUTO);

        exigirIgual(esperado, gravados, "linhas gravadas em estoquesaldo da empresa " + empresa);
        exigirIgual(esperado, contar(ctx, schema, "ajusteestoque", empresa),
                "linhas gravadas em ajusteestoque da empresa " + empresa);
        exigirIgual(esperado, contar(ctx, schema, "estoque", empresa),
                "linhas gravadas em estoque da empresa " + empresa);
        exigirValorIgual(somaColuna, somar(ctx, schema, "estoquesaldo", empresa),
                "total de estoquesaldo da empresa " + empresa);
        exigirValorIgual(somaColuna, somar(ctx, schema, "estoque", empresa),
                "total de estoque da empresa " + empresa);

        if (resumo != null) resumo.registrar(empresa, gravados, somaColuna, totalEsperado);

        long foraDoTrio = agregado.size() - esperado;
        ctx.log("[Estoque] Empresa " + empresa + " -> local " + local + ": " + gravados
                + " saldo(s), total " + somaColuna.toPlainString()
                + (foraDoTrio > 0 ? "; " + foraDoTrio + " produto(s) fora por nao ser tipo PRODUTO." : ".")
                + " Origem somava " + totalEsperado.toPlainString() + ".");
        return gravados;
    }

    // ── Leitura e gravação da coluna de trabalho ────────────────────────────

    /**
     * Saldo atual da empresa, somado por produto.
     *
     * A fonte é {@code estoquesaldo}, não {@code produto.estoque}: o campo do produto
     * é agregado e traz um número só, enquanto {@code estoquesaldo} guarda a verdade
     * por {@code id_localestoque}. Numa empresa com mais de um local, ler o campo
     * agregado traria um total que não corresponde a nenhum local.
     */
    private static Map<Integer, BigDecimal> lerSaldo(ExtracaoContexto ctx, String schema, int empresa)
            throws SQLException {
        List<Object[]> linhas = new ArrayList<Object[]>();
        String sql = "SELECT id_produto, quantidade FROM " + tabela(schema, "estoquesaldo")
                   + " WHERE id_empresa = " + empresa + " ORDER BY id_produto";
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                BigDecimal q = rs.getBigDecimal(2);
                linhas.add(new Object[]{ Integer.valueOf(rs.getInt(1)), q });
            }
        }
        return SaldoPorEmpresa.agregar(linhas);
    }

    private static void gravarNaColuna(ExtracaoContexto ctx, String schema, String col,
                                       Map<Integer, BigDecimal> agregado) throws SQLException {
        String sql = "UPDATE " + tabela(schema, "produto") + " SET " + col + " = ? WHERE id = ?";
        try (PreparedStatement ps = ctx.getConn().prepareStatement(sql)) {
            int naFila = 0;
            for (Map.Entry<Integer, BigDecimal> e : agregado.entrySet()) {
                ps.setBigDecimal(1, e.getValue());
                ps.setInt(2, e.getKey().intValue());
                ps.addBatch();
                if (++naFila % 1000 == 0) ps.executeBatch();
            }
            ps.executeBatch();
        }
    }

    // ── DDL das colunas de trabalho ─────────────────────────────────────────

    private void criarColunasDeTrabalho(ExtracaoContexto ctx, String schema) throws SQLException {
        for (EmpresaAlvo alvo : plano) {
            if (!alvo.isColunaDeTrabalho()) continue;
            if (temColuna(ctx, schema, "produto", alvo.getColunaEstoque())) continue;
            executar(ctx, "ALTER TABLE " + tabela(schema, "produto") + " ADD COLUMN "
                        + ident(alvo.getColunaEstoque()) + " DECIMAL(18,4) NULL");
        }
    }

    private void derrubarColunasDeTrabalho(ExtracaoContexto ctx, String schema) {
        for (EmpresaAlvo alvo : plano) {
            if (!alvo.isColunaDeTrabalho()) continue;
            try {
                if (!temColuna(ctx, schema, "produto", alvo.getColunaEstoque())) continue;
                executar(ctx, "ALTER TABLE " + tabela(schema, "produto") + " DROP COLUMN "
                            + ident(alvo.getColunaEstoque()));
            } catch (SQLException e) {
                // Não engolir: se a coluna ficar, a conferência logo abaixo (e a do
                // ConferenciaStep) reprova a rodada — mas o motivo precisa aparecer.
                ctx.guardarAmostraErro(nome(), "nao consegui derrubar "
                        + alvo.getColunaEstoque() + ": " + e.getMessage());
                ctx.log("[Estoque] ❌ Nao consegui derrubar a coluna de trabalho "
                        + alvo.getColunaEstoque() + ": " + e.getMessage());
            }
        }
    }

    // ── Local de estoque ────────────────────────────────────────────────────

    /**
     * Garante que o local N existe e pertence à empresa N.
     *
     * A {@code localestoque} não vai no arquivo entregue — quem a cria no destino é o
     * próprio LC. Normalizar aqui mantém o banco de trabalho coerente com o trio que
     * acabou de ser gravado, para que a conferência leia números que fecham.
     */
    private static void normalizarLocal(ExtracaoContexto ctx, String schema, EmpresaAlvo alvo)
            throws SQLException {
        if (!temTabela(ctx, schema, "localestoque")) return;
        executar(ctx,
                "INSERT INTO " + tabela(schema, "localestoque") + " (id, id_empresa, nome, ativo) "
              + "VALUES (" + alvo.getIdLocalEstoque() + ", " + alvo.getIdEmpresa()
              + ", 'PRINCIPAL', 'S') "
              + "ON DUPLICATE KEY UPDATE id_empresa = " + alvo.getIdEmpresa());
    }

    // ── Conferência ─────────────────────────────────────────────────────────

    private static long contar(ExtracaoContexto ctx, String schema, String tab, int empresa)
            throws SQLException {
        return umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, tab)
                + " WHERE id_empresa = " + empresa);
    }

    private static BigDecimal somar(ExtracaoContexto ctx, String schema, String tab, int empresa)
            throws SQLException {
        return umValor(ctx, "SELECT IFNULL(SUM(quantidade),0) FROM " + tabela(schema, tab)
                + " WHERE id_empresa = " + empresa);
    }
}
