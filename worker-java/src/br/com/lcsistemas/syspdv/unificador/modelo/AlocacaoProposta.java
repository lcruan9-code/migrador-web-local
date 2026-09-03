package br.com.lcsistemas.syspdv.unificador.modelo;

/** Para onde uma filial vai: empresa e local de estoque de destino. */
public class AlocacaoProposta {

    private final String  schemaFilial;
    private final int     idEmpresa;
    private final Integer idLocalEstoque; // null quando o local ainda será criado
    private final boolean criarEmpresa;
    private final boolean criarLocal;
    private final String  motivo;

    public AlocacaoProposta(String schemaFilial, int idEmpresa, Integer idLocalEstoque,
                            boolean criarEmpresa, boolean criarLocal, String motivo) {
        this.schemaFilial   = schemaFilial;
        this.idEmpresa      = idEmpresa;
        this.idLocalEstoque = idLocalEstoque;
        this.criarEmpresa   = criarEmpresa;
        this.criarLocal     = criarLocal;
        this.motivo         = motivo;
    }

    public String  getSchemaFilial()   { return schemaFilial; }
    public int     getIdEmpresa()      { return idEmpresa; }
    public Integer getIdLocalEstoque() { return idLocalEstoque; }
    public boolean isCriarEmpresa()    { return criarEmpresa; }
    public boolean isCriarLocal()      { return criarLocal; }
    public String  getMotivo()         { return motivo; }
}
