package br.com.lcsistemas.syspdv.extracao;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;
import br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump;
import br.com.lcsistemas.syspdv.extracao.modelo.ResultadoExtracao;
import br.com.lcsistemas.syspdv.extracao.step.ConferenciaStep;
import br.com.lcsistemas.syspdv.extracao.step.EstoqueStep;
import br.com.lcsistemas.syspdv.extracao.step.ExtracaoStep;
import br.com.lcsistemas.syspdv.extracao.step.NivelamentoStep;
import br.com.lcsistemas.syspdv.extracao.step.PagarStep;
import br.com.lcsistemas.syspdv.extracao.step.PreparoStep;
import br.com.lcsistemas.syspdv.extracao.step.ReceberStep;
import br.com.lcsistemas.syspdv.extracao.step.TributacaoStep;
import br.com.lcsistemas.syspdv.unificador.Compactador;
import br.com.lcsistemas.syspdv.unificador.step.ContagemStep;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * A extração para novo CNPJ, de ponta a ponta.
 *
 * Sobe um container próprio, restaura o dump enviado, sanea o banco com os seis
 * steps e exporta as 18 tabelas de entrega no formato que o LC consome. O container
 * é sempre destruído no fim — inclusive quando um step falha —, e o banco do cliente
 * nunca é tocado: tudo acontece dentro do container do job.
 *
 * Separado do {@code UnificadorExecutor} de propósito: os dois se parecem por fora,
 * mas a unificação junta dois bancos e a extração sanea um. Compartilhar o executor
 * faria cada mudança futura num arriscar o outro.
 */
public final class ExtracaoExecutor {

    /** O schema de trabalho dentro do container. */
    static final String SCHEMA = "lc";

    /**
     * O que vai no arquivo entregue: as 16 tabelas da unificação mais
     * {@code usuario} e {@code funcao}.
     *
     * Venda, NF-e e histórico pertencem ao CNPJ antigo e não acompanham a empresa
     * nova — além de serem o grosso do peso do arquivo.
     */
    public static final List<String> TABELAS_ENTREGA =
        Collections.unmodifiableList(Arrays.asList(
            "produto", "unidade", "categoria", "subcategoria", "fabricante",
            "cst", "ncm", "cest", "grupotributacao",
            "fornecedor", "cliente",
            "ajusteestoque", "estoquesaldo", "estoque",
            "receber", "pagar",
            "usuario", "funcao"));

    private ExtracaoExecutor() {}

    /**
     * Ordem do gabarito. Preparo antes de tudo (os gatilhos de preço tornariam a
     * reescrita do produto lentíssima) e Conferência por último, com o banco pronto.
     */
    static List<ExtracaoStep> steps(ResumoEstoque resumo) {
        List<ExtracaoStep> lista = new ArrayList<ExtracaoStep>();
        // Antes de tocar em dado: acerta o schema do backup com a versao atual, para que um
        // backup de versao antiga nao mate um step la na frente por coluna inexistente.
        lista.add(new NivelamentoStep());
        lista.add(new PreparoStep());
        lista.add(new EstoqueStep(resumo));
        lista.add(new ReceberStep());
        lista.add(new PagarStep());
        lista.add(new TributacaoStep());
        lista.add(new ConferenciaStep(resumo));
        return lista;
    }

    /** Os nomes dos steps na ordem em que rodam — o que a tela mostra. */
    public static List<String> nomesDosSteps() {
        List<String> nomes = new ArrayList<String>();
        for (ExtracaoStep s : steps(new ResumoEstoque())) {
            nomes.add(s.nome());
        }
        return nomes;
    }

    /**
     * @param caminhoSql o {@code .sql} JÁ extraído do que o operador enviou
     * @param tabelas    escopo escolhido; vazio significa tudo
     * @param saida      onde gravar o dump saneado (o {@code .zip} fica ao lado)
     * @return o resultado, com o caminho do <b>zip</b> entregue
     */
    public static ResultadoExtracao executar(String jobId,
                                             String caminhoSql,
                                             Set<String> tabelas,
                                             File saida,
                                             LogCallback log) throws Exception {
        File arquivo = new File(caminhoSql == null ? "" : caminhoSql);
        if (!arquivo.isFile()) {
            throw new IllegalArgumentException("Banco nao encontrado para extrair: " + caminhoSql);
        }

        GerenciadorMysqlDump gerenciador = new GerenciadorMysqlDump(jobId);
        try {
            MigracaoConfig config = new MigracaoConfig();
            if (!gerenciador.prepararInstancia(config, null, log::log)) {
                throw new IllegalStateException(
                        "Nao foi possivel subir o banco temporario da extracao.");
            }
            if (!gerenciador.restaurarEm(SCHEMA, arquivo, log)) {
                throw new IllegalStateException("Falha ao restaurar " + arquivo.getName() + ".");
            }

            String url = "jdbc:mysql://" + config.getMysqlOrigemHost() + ":"
                       + config.getMysqlOrigemPorta()
                       + "/?useSSL=false&allowPublicKeyRetrieval=true";

            List<ContagemStep> contagens;
            List<Integer>      empresasDoBanco;
            List<String>       amostraErros;

            try (Connection conn = DriverManager.getConnection(url,
                    config.getMysqlOrigemUsuario(), config.getMysqlOrigemSenha())) {

                List<Integer> empresas = lerEmpresas(conn);
                empresasDoBanco = empresas;
                if (empresas.isEmpty()) {
                    throw new IllegalStateException("O banco enviado nao tem nenhuma empresa "
                            + "cadastrada. Confira se o dump e' de um LC completo.");
                }
                // As empresas so' entram no log: a estrutura delas (e a dos locais) e'
                // preservada como esta', entao nao ha' nada a alocar ou remapear.
                log.log("[Extracao] " + empresas.size() + " empresa(s) no banco: " + empresas + ".");

                ResumoEstoque    resumo = new ResumoEstoque();
                ExtracaoContexto ctx    = new ExtracaoContexto(conn, SCHEMA, tabelas, log);

                rodarSteps(conn, ctx, resumo, log);

                contagens    = new ArrayList<ContagemStep>(ctx.getContagens().values());
                amostraErros = ctx.getAmostraErros();
            }

            if (!gerenciador.exportarSchema(SCHEMA, saida, TABELAS_ENTREGA, log)) {
                throw new IllegalStateException("Falha ao gerar o dump do banco extraido.");
            }

            // Entrega compactada, como a unificação: dump de texto encolhe muito, e
            // baixar o arquivo por um tunel domestico e' o gargalo do processo.
            File zip = new File(saida.getParentFile(), "TabelasParaImportacao.zip");
            Compactador.zipar(saida, "TabelasParaImportacao.sql", zip, log::log);
            long mbSql = saida.length() / 1_048_576;
            long mbZip = zip.length() / 1_048_576;
            if (!saida.delete()) saida.deleteOnExit();   // o .sql cru so' ocupa espaco

            long liberadoMb = apagarExtraido(arquivo, log);
            if (liberadoMb > 0) {
                log.log("[Extracao] Limpeza: " + liberadoMb + " MB de arquivos de trabalho removidos.");
            }

            log.log("[Extracao] Arquivo pronto: " + zip.getName() + " (" + mbZip
                    + " MB compactado, " + mbSql + " MB de SQL).");
            return new ResultadoExtracao(jobId, zip.getAbsolutePath(), zip.length(),
                    contagens, empresasDoBanco, amostraErros);

        } finally {
            gerenciador.encerrar(log);
        }
    }

    // ── Steps ───────────────────────────────────────────────────────────────

    /**
     * Um step por transação: commit ao fim e rollback na primeira falha, que para a
     * rodada. Nada de arquivo parcial oferecido para download.
     */
    private static void rodarSteps(Connection conn, ExtracaoContexto ctx,
                                   ResumoEstoque resumo,
                                   LogCallback log) throws Exception {
        for (ExtracaoStep step : steps(resumo)) {
            conn.setAutoCommit(false);
            try {
                step.executar(ctx);
                conn.commit();
                log.log("[Step] " + ctx.contagem(step.nome()).toString());
            } catch (Exception e) {
                try { conn.rollback(); } catch (Exception ignorado) { /* conexão já caída */ }
                log.log("[Step] ❌ " + step.nome() + " falhou: " + e.getMessage()
                        + " — a extracao para aqui e nenhum arquivo e' entregue.");
                throw new Exception("Falha no step " + step.nome() + ": " + e.getMessage(), e);
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /** As empresas do banco, em ordem. Quem decide local e coluna é o PlanoEmpresas. */
    private static List<Integer> lerEmpresas(Connection conn) throws Exception {
        List<Integer> ids = new ArrayList<Integer>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM `" + SCHEMA + "`.`empresa` ORDER BY id")) {
            while (rs.next()) ids.add(Integer.valueOf(rs.getInt(1)));
        }
        return ids;
    }

    /**
     * Remove o .sql extraido do compactado enviado. Devolve quantos MB liberou.
     *
     * O arquivo que o operador enviou fica, para reprocessar sem novo upload.
     */
    private static long apagarExtraido(File extraido, LogCallback log) {
        try {
            if (extraido == null || !extraido.isFile()) return 0;
            File avo = (extraido.getParentFile() != null)
                    ? extraido.getParentFile().getParentFile() : null;
            // So' apaga o que foi extraido por nos, nunca o upload original.
            if (avo == null || !avo.getName().startsWith("extraido")) return 0;
            long tam = extraido.length();
            return extraido.delete() ? tam / 1_048_576L : 0;
        } catch (Exception e) {
            if (log != null) log.log("[Extracao] Nao consegui apagar " + extraido + ": " + e.getMessage());
            return 0;
        }
    }
}
