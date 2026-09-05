package br.com.lcsistemas.syspdv.unificador.modelo;

import br.com.lcsistemas.syspdv.unificador.step.ContagemStep;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** O que uma filial produziu dentro da matriz. */
public class ResultadoFilial {

    private final String schema;
    private final String arquivo;
    private final int    idEmpresa;
    private final int    idLocalEstoque;
    private final List<ContagemStep> contagens;
    private final List<String>       amostraErros;

    public ResultadoFilial(String schema, String arquivo, int idEmpresa, int idLocalEstoque,
                           List<ContagemStep> contagens, List<String> amostraErros) {
        this.schema         = schema;
        this.arquivo        = arquivo;
        this.idEmpresa      = idEmpresa;
        this.idLocalEstoque = idLocalEstoque;
        this.contagens      = Collections.unmodifiableList(new ArrayList<ContagemStep>(contagens));
        this.amostraErros   = Collections.unmodifiableList(new ArrayList<String>(amostraErros));
    }

    public String getSchema()         { return schema; }
    public String getArquivo()        { return arquivo; }
    public int    getIdEmpresa()      { return idEmpresa; }
    public int    getIdLocalEstoque() { return idLocalEstoque; }
    public List<ContagemStep> getContagens()    { return contagens; }
    public List<String>       getAmostraErros() { return amostraErros; }

    public long totalInserido() {
        long t = 0;
        for (ContagemStep c : contagens) t += c.getInseridos();
        return t;
    }
}
