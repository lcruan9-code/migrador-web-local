package br.com.lcsistemas.syspdv.extracao.modelo;

import br.com.lcsistemas.syspdv.unificador.step.ContagemStep;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** O resultado da extração: o arquivo gerado e o que cada step produziu. */
public class ResultadoExtracao {

    private final String jobId;
    private final String caminhoArquivo;
    private final long   tamanhoBytes;
    private final List<ContagemStep> steps;
    private final List<EmpresaAlvo>  empresas;
    private final List<String>       amostraErros;

    public ResultadoExtracao(String jobId, String caminhoArquivo, long tamanhoBytes,
                             List<ContagemStep> steps, List<EmpresaAlvo> empresas,
                             List<String> amostraErros) {
        this.jobId          = jobId;
        this.caminhoArquivo = caminhoArquivo;
        this.tamanhoBytes   = tamanhoBytes;
        this.steps          = imutavel(steps);
        this.empresas       = imutavel(empresas);
        this.amostraErros   = imutavel(amostraErros);
    }

    private static <T> List<T> imutavel(List<T> lista) {
        return Collections.unmodifiableList(
                new ArrayList<T>(lista == null ? Collections.<T>emptyList() : lista));
    }

    public String getJobId()          { return jobId; }
    public String getCaminhoArquivo() { return caminhoArquivo; }
    public long   getTamanhoBytes()   { return tamanhoBytes; }
    public List<ContagemStep> getSteps()        { return steps; }
    public List<EmpresaAlvo>  getEmpresas()     { return empresas; }
    public List<String>       getAmostraErros() { return amostraErros; }
}
