package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird;
import br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump;
import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;

/**
 * Orquestra a etapa 1: sobe o container do job, restaura os dumps em schemas
 * separados, inspeciona cada um e devolve a proposta de alocação.
 *
 * Nenhum dump toca o MySQL da máquina: tudo acontece dentro do container do job,
 * que é destruído quando o job termina.
 */
public final class UnificadorRunner {

    private UnificadorRunner() {}

    /** O primeiro arquivo é sempre a matriz; os demais são f1, f2, … */
    public static String nomeSchema(int indice) {
        return indice == 0 ? "matriz" : ("f" + indice);
    }

    public static String inspecionar(String jobId, List<String> caminhosArquivos,
                                     GerenciadorFirebird.LogCallback log) throws Exception {
        GerenciadorMysqlDump gerenciador = new GerenciadorMysqlDump(jobId);
        try {
            MigracaoConfig config = new MigracaoConfig();
            File primeiro = new File(caminhosArquivos.get(0));

            if (!gerenciador.prepararInstancia(config, primeiro, log::log)) {
                throw new IllegalStateException(
                        "Nao foi possivel subir o banco temporario do unificador.");
            }

            // O prepararInstancia ja importou o primeiro arquivo no schema padrao;
            // aqui recolocamos cada arquivo no seu proprio schema, inclusive a matriz,
            // para que todos fiquem lado a lado com nomes previsiveis.
            for (int i = 0; i < caminhosArquivos.size(); i++) {
                File arq = new File(caminhosArquivos.get(i));
                if (!gerenciador.restaurarEm(nomeSchema(i), arq, log)) {
                    throw new IllegalStateException(
                            "Falha ao restaurar " + arq.getName() + " em " + nomeSchema(i));
                }
            }

            String url = "jdbc:mysql://" + config.getMysqlOrigemHost() + ":"
                       + config.getMysqlOrigemPorta()
                       + "/?useSSL=false&allowPublicKeyRetrieval=true";

            try (Connection conn = DriverManager.getConnection(url,
                    config.getMysqlOrigemUsuario(), config.getMysqlOrigemSenha())) {
                InspetorDump          inspetor = new InspetorDump(conn);
                PreviaDedupCalculador calc     = new PreviaDedupCalculador(conn);

                DumpInspecionado matriz = inspetor.inspecionar(
                        "matriz", "matriz", new File(caminhosArquivos.get(0)).getName());

                List<DumpInspecionado> filiais = new ArrayList<DumpInspecionado>();
                List<PreviaDedup>      previas = new ArrayList<PreviaDedup>();

                for (int i = 1; i < caminhosArquivos.size(); i++) {
                    String schema = nomeSchema(i);
                    filiais.add(inspetor.inspecionar(schema, "filial",
                            new File(caminhosArquivos.get(i)).getName()));
                    previas.add(calc.calcular("matriz", schema,
                            UnificadorInspecao.LIMITE_AMOSTRA));
                }

                List<AlocacaoProposta> alocacao = AlocadorEmpresa.propor(matriz, filiais);
                return UnificadorInspecao.montarJson(jobId, matriz, filiais, previas, alocacao);
            }
        } finally {
            // Plano 1 encerra o container ao fim da inspeção. No Plano 2, quando a
            // execução usar os mesmos schemas, o container passa a viver até o COMMIT.
            gerenciador.encerrar(log);
        }
    }
}
