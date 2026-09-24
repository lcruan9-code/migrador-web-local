package br.com.lcsistemas.syspdv.unificador.modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Resultado da inspeção de um dump restaurado num schema do container do job. */
public class DumpInspecionado {

    private final String papel;    // "matriz" ou "filial"
    private final String schema;   // ex: f1
    private final String arquivo;  // nome do .sql enviado
    private final List<EmpresaEncontrada>      empresas;
    private final List<LocalEstoqueEncontrado> locais;
    /**
     * true quando o arquivo NAO tem a tabela empresa — e' a saida de uma migracao
     * (TabelasParaImportacao.sql), nao um banco LC. Nesse caso a loja e', por
     * construcao, a empresa 1, e nao ha' empresa/local para alocar: o cadastro das
     * outras lojas entra na MESMA empresa 1 e quem cria empresa e local e' o LC, na
     * instalacao.
     */
    private final boolean semCadastroEmpresa;

    public DumpInspecionado(String papel, String schema, String arquivo,
                            List<EmpresaEncontrada> empresas,
                            List<LocalEstoqueEncontrado> locais) {
        this(papel, schema, arquivo, empresas, locais, false);
    }

    public DumpInspecionado(String papel, String schema, String arquivo,
                            List<EmpresaEncontrada> empresas,
                            List<LocalEstoqueEncontrado> locais,
                            boolean semCadastroEmpresa) {
        this.semCadastroEmpresa = semCadastroEmpresa;
        this.papel    = papel;
        this.schema   = schema;
        this.arquivo  = arquivo;
        this.empresas = Collections.unmodifiableList(new ArrayList<EmpresaEncontrada>(empresas));
        this.locais   = Collections.unmodifiableList(new ArrayList<LocalEstoqueEncontrado>(locais));
    }

    public boolean isSemCadastroEmpresa() { return semCadastroEmpresa; }
    public String getPapel()   { return papel; }
    public String getSchema()  { return schema; }
    public String getArquivo() { return arquivo; }
    public List<EmpresaEncontrada>      getEmpresas() { return empresas; }
    public List<LocalEstoqueEncontrado> getLocais()   { return locais; }

    /**
     * Local de estoque ATIVO da empresa informada.
     *
     * O id do local NÃO acompanha o id da empresa. Em 2026-09-03 a empresa 2 usava o
     * local 3, enquanto o local 2 era da empresa 1 e estava inativo. Nunca derive
     * este número do id da empresa.
     */
    public Optional<LocalEstoqueEncontrado> localAtivoDaEmpresa(int idEmpresa) {
        for (LocalEstoqueEncontrado l : locais) {
            if (l.getIdEmpresa() == idEmpresa && l.isAtivo()) return Optional.of(l);
        }
        return Optional.empty();
    }
}
