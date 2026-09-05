package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;
import br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump;
import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.ResultadoFilial;
import br.com.lcsistemas.syspdv.unificador.modelo.ResultadoUnificacao;
import br.com.lcsistemas.syspdv.unificador.step.CadastroAuxiliarStep;
import br.com.lcsistemas.syspdv.unificador.step.ClienteStep;
import br.com.lcsistemas.syspdv.unificador.step.ConferenciaStep;
import br.com.lcsistemas.syspdv.unificador.step.ContagemStep;
import br.com.lcsistemas.syspdv.unificador.step.EstoqueStep;
import br.com.lcsistemas.syspdv.unificador.step.FinanceiroStep;
import br.com.lcsistemas.syspdv.unificador.step.FornecedorStep;
import br.com.lcsistemas.syspdv.unificador.step.MapaClienteStep;
import br.com.lcsistemas.syspdv.unificador.step.MapaFornecedorStep;
import br.com.lcsistemas.syspdv.unificador.step.MapaProdutoStep;
import br.com.lcsistemas.syspdv.unificador.step.Mapas;
import br.com.lcsistemas.syspdv.unificador.step.ProdutoStep;
import br.com.lcsistemas.syspdv.unificador.step.UnificadorContexto;
import br.com.lcsistemas.syspdv.unificador.step.UnificadorStep;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Etapa 2 do unificador: grava o resultado e entrega o arquivo.
 *
 * Sobe um container próprio, restaura os dumps <b>já extraídos</b> em schemas
 * separados ({@code matriz}, {@code f1} … {@code fN}), roda os 10 steps uma vez por
 * filial <b>em sequência, contra a matriz que vai crescendo</b>, e exporta o schema
 * {@code matriz} para o arquivo que o operador baixa.
 *
 * Rodar cada filial contra a matriz já ampliada é o que faz a unificação de várias
 * lojas funcionar: um produto presente em três lojas e sem código de barras em
 * nenhuma entra uma vez só.
 *
 * O container é sempre destruído no fim — inclusive quando um step falha. O banco do
 * cliente nunca é tocado: tudo acontece dentro do container do job.
 */
public final class UnificadorExecutor {

    /** Ordem validada em 2026-09-03. Não reordene sem refazer a conferência. */
    private static List<UnificadorStep> steps() {
        List<UnificadorStep> lista = new ArrayList<UnificadorStep>();
        lista.add(new MapaFornecedorStep());
        lista.add(new MapaClienteStep());
        lista.add(new MapaProdutoStep());
        lista.add(new CadastroAuxiliarStep());
        lista.add(new FornecedorStep());
        lista.add(new ProdutoStep());
        lista.add(new EstoqueStep());
        lista.add(new ClienteStep());
        lista.add(new FinanceiroStep());
        lista.add(new ConferenciaStep());
        return lista;
    }

    private UnificadorExecutor() {}

    /**
     * @param caminhosArquivos os {@code .sql} JÁ extraídos; o primeiro é a matriz
     * @param alocacao         o mapa confirmado pelo operador, um item por filial
     * @param saida            onde gravar o dump unificado
     * @return o resultado, com o caminho do arquivo entregue
     */
    public static ResultadoUnificacao executar(String jobId,
                                               List<String> caminhosArquivos,
                                               List<AlocacaoProposta> alocacao,
                                               boolean dedupProdutoPorNome,
                                               Set<String> tabelas,
                                               File saida,
                                               LogCallback log) throws Exception {
        if (caminhosArquivos == null || caminhosArquivos.size() < 2) {
            throw new IllegalArgumentException("Envie a matriz e ao menos uma filial.");
        }
        if (alocacao == null || alocacao.size() != caminhosArquivos.size() - 1) {
            throw new IllegalArgumentException(
                    "A alocacao precisa ter um destino para cada filial enviada.");
        }

        GerenciadorMysqlDump gerenciador = new GerenciadorMysqlDump(jobId);
        try {
            MigracaoConfig config = new MigracaoConfig();
            if (!gerenciador.prepararInstancia(config, null, log::log)) {
                throw new IllegalStateException(
                        "Nao foi possivel subir o banco temporario do unificador.");
            }

            for (int i = 0; i < caminhosArquivos.size(); i++) {
                File arq = new File(caminhosArquivos.get(i));
                String schema = UnificadorRunner.nomeSchema(i);
                if (!gerenciador.restaurarEm(schema, arq, log)) {
                    throw new IllegalStateException(
                            "Falha ao restaurar " + arq.getName() + " em " + schema);
                }
            }

            String url = "jdbc:mysql://" + config.getMysqlOrigemHost() + ":"
                       + config.getMysqlOrigemPorta()
                       + "/?useSSL=false&allowPublicKeyRetrieval=true";

            List<ResultadoFilial> resultados = new ArrayList<ResultadoFilial>();

            try (Connection conn = DriverManager.getConnection(url,
                    config.getMysqlOrigemUsuario(), config.getMysqlOrigemSenha())) {

                // O operador ajusta a proposta; não a contradiz. Empresa em uso ou
                // repetida é recusada aqui, ANTES de qualquer gravação.
                DumpInspecionado matriz = new InspetorDump(conn)
                        .inspecionar("matriz", "matriz", new File(caminhosArquivos.get(0)).getName());
                List<String> erros = AlocadorEmpresa.validar(matriz, alocacao);
                if (!erros.isEmpty()) {
                    throw new IllegalArgumentException(String.join(" ", erros));
                }

                Mapas.preparar(conn, "matriz");

                for (int i = 0; i < alocacao.size(); i++) {
                    AlocacaoProposta alvo = alocacao.get(i);
                    String schema  = UnificadorRunner.nomeSchema(i + 1);
                    String arquivo = new File(caminhosArquivos.get(i + 1)).getName();

                    if (!schema.equals(alvo.getSchemaFilial())) {
                        throw new IllegalArgumentException("A alocacao veio fora de ordem: esperado "
                                + schema + ", recebido " + alvo.getSchemaFilial() + ".");
                    }

                    resultados.add(unificarFilial(conn, jobId, schema, arquivo, alvo,
                            dedupProdutoPorNome, tabelas, log));
                }

                // O arquivo entregue tem que ser um LC comum: nada de de-para nem de
                // coluna de rastreio dentro dele.
                Mapas.remover(conn, "matriz");
            }

            if (!gerenciador.exportarSchema("matriz", saida, log)) {
                throw new IllegalStateException("Falha ao gerar o dump da matriz unificada.");
            }

            log.log("[Unificador] Arquivo pronto: " + saida.getName()
                    + " (" + (saida.length() / 1_048_576) + " MB).");
            return new ResultadoUnificacao(jobId, saida.getAbsolutePath(), saida.length(), resultados);

        } finally {
            gerenciador.encerrar(log);
        }
    }

    // ── Uma filial ──────────────────────────────────────────────────────────

    private static ResultadoFilial unificarFilial(Connection conn, String jobId,
                                                  String schema, String arquivo,
                                                  AlocacaoProposta alvo,
                                                  boolean dedupProdutoPorNome,
                                                  Set<String> tabelas,
                                                  LogCallback log) throws Exception {
        log.log("[Unificador] Filial " + schema + " (" + arquivo + ") → empresa "
                + alvo.getIdEmpresa() + ".");

        // Fora de transação de propósito: criar empresa/local envolve DDL implícito
        // no MySQL e precisa estar de pé antes do primeiro step.
        conn.setAutoCommit(true);
        Mapas.limpar(conn, "matriz", schema);
        int idLocal = PreparadorDestino.preparar(conn, "matriz", schema, alvo);
        log.log("[Unificador] Estoque da filial " + schema + " vai para o local " + idLocal
                + " da empresa " + alvo.getIdEmpresa() + ".");

        UnificadorContexto ctx = new UnificadorContexto(conn, "matriz", schema,
                alvo.getIdEmpresa(), idLocal, dedupProdutoPorNome, tabelas, log);

        for (UnificadorStep step : steps()) {
            conn.setAutoCommit(false);
            try {
                step.executar(ctx);
                conn.commit();
                ContagemStep c = ctx.contagem(step.nome());
                log.log("[Step] " + c.toString());
            } catch (Exception e) {
                try { conn.rollback(); } catch (Exception ignorado) { /* conexão já caída */ }
                log.log("[Step] ❌ " + step.nome() + " falhou: " + e.getMessage()
                        + " — nada foi gravado por este passo e a unificacao para aqui.");
                throw new Exception("Falha no step " + step.nome() + " da filial " + schema
                        + ": " + e.getMessage(), e);
            } finally {
                conn.setAutoCommit(true);
            }
        }

        return new ResultadoFilial(schema, arquivo, alvo.getIdEmpresa(), idLocal,
                new ArrayList<ContagemStep>(ctx.getContagens().values()),
                ctx.getAmostraErros());
    }
}
