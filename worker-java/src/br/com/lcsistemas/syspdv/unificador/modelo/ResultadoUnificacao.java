package br.com.lcsistemas.syspdv.unificador.modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** O resultado da etapa 2: o arquivo gerado e o que cada filial produziu. */
public class ResultadoUnificacao {

    private final String jobId;
    private final String caminhoArquivo;
    private final long   tamanhoBytes;
    private final List<ResultadoFilial> filiais;

    public ResultadoUnificacao(String jobId, String caminhoArquivo, long tamanhoBytes,
                               List<ResultadoFilial> filiais) {
        this.jobId          = jobId;
        this.caminhoArquivo = caminhoArquivo;
        this.tamanhoBytes   = tamanhoBytes;
        this.filiais        = Collections.unmodifiableList(new ArrayList<ResultadoFilial>(filiais));
    }

    public String getJobId()          { return jobId; }
    public String getCaminhoArquivo() { return caminhoArquivo; }
    public long   getTamanhoBytes()   { return tamanhoBytes; }
    public List<ResultadoFilial> getFiliais() { return filiais; }
}
