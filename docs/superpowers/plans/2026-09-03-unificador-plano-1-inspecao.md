# Unificador — Plano 1: Inspeção fim a fim

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** No site, escolher **LC Sistemas** → modo **Unificar empresas** → subir 1 dump de
matriz + N de filiais → ver na tela quais empresas existem em cada banco, quais têm
movimento, a alocação proposta de `id_empresa`/`id_localestoque` e a prévia de dedup.

**Architecture:** Pasta isolada `syspdv/unificador/` no worker. As regras que custaram
análise (documento zerado, empresa em uso, local de estoque) ficam em classes puras,
testadas sem banco. O banco de trabalho reusa o `GerenciadorMysqlDump` existente, que
sobe um `mysql:5.7` efêmero por job. No portal, o modo entra como um terceiro fluxo de
etapas, ao lado dos já existentes `ETAPAS_BANCO` e `ETAPAS_EXCEL`.

**Tech Stack:** Java 17, `javac` via `build.bat`, JUnit 5.11.4 (já em `lib/`), Docker,
MySQL 5.7 (container) / MySQL 5.5 (destino), Next.js + TypeScript.

**Escopo dos outros planos:**
- Plano 2 — os 10 steps de unificação, `/api/unificar/executar`, dump final
- Plano 3 — etapas 4 a 6 do modo unificar (tabelas, revisão, execução com log ao vivo)

## Global Constraints

- **Projeto:** `C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local`. O
  `migradorweb-deploy` é espelho defasado — não tocar.
- **Java 17.** `run-tests.bat` e `build.bat` já fixam `C:\Program Files\Java\jdk-17`.
  Não usar o JDK 21 do PATH.
- **Sem Maven/Gradle.** `build.bat` compila `syspdv` e `host_hotline` recursivamente via
  PowerShell — a pasta `syspdv/unificador/` entra sozinha, sem alterar o script.
- **Testes:** `run-tests.bat` na raiz de `worker-java`. Testes em
  `test/br/com/lcsistemas/syspdv/unificador/`.
- **MySQL 5.5 no destino.** Sem CTE, sem window functions.
- **Isolamento.** Nenhum step ou config de outro sistema pode ser alterado. As únicas
  alterações fora de `unificador/` são as nomeadas nas Tasks 4 e 7.
- **Nada toca o MySQL da máquina.** Todo dump é restaurado no container do job.
- **Commits locais apenas.** Deploy é por push; nenhuma task deste plano faz `git push`.

---

## File Structure

```
worker-java/src/br/com/lcsistemas/syspdv/
  config/RegistroSistemas.java              (modificar: registrar "lcsistemas")
  mysqldump/GerenciadorMysqlDump.java       (modificar: restaurar N dumps)
  AppWorker.java                            (modificar: rota de inspeção)
  unificador/
    modelo/
      EstadoEmpresa.java                    EM_USO | CADASTRADA_VAZIA | LIVRE
      EmpresaEncontrada.java                id, razão, cnpj, contagens de movimento
      LocalEstoqueEncontrado.java           id, idEmpresa, nome, ativo
      DumpInspecionado.java                 papel, schema, empresas, locais
      AlocacaoProposta.java                 filial -> idEmpresa, idLocalEstoque, flags
      ParDedup.java                         um par da amostra
      PreviaDedup.java                      contagens por chave + amostra
    Documentos.java                         PURO: normaliza e valida cpf/cnpj
    AlocadorEmpresa.java                    PURO: propõe e valida a alocação
    InspetorDump.java                       lê um schema restaurado
    PreviaDedupCalculador.java              contagens de casamento
    UnificadorInspecao.java                 orquestra e serializa em JSON

worker-java/test/br/com/lcsistemas/syspdv/unificador/   (espelha o acima)

portal/src/
  lib/sistemasCatalogados.ts                (modificar: lcsistemas ganha modos)
  app/_assistente/AssistenteMigracao.tsx    (modificar: ETAPAS_UNIFICAR + etapa Alocação)
  app/_assistente/assistente.css            (modificar: estilos da alocação)
```

---

### Task 1: Regras de documento

A regra que impediu o `CLIENTE FINAL` da filial de virar uma pessoa física da matriz.
Pura, sem banco.

**Files:**
- Create: `worker-java/src/br/com/lcsistemas/syspdv/unificador/Documentos.java`
- Test: `worker-java/test/br/com/lcsistemas/syspdv/unificador/DocumentosTest.java`

**Interfaces:**
- Consumes: nada
- Produces: `static String normalizar(String)` e `static boolean ehChaveValida(String)`

- [ ] **Step 1: Escrever os testes que falham**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/DocumentosTest.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentosTest {

    @Test
    void normalizar_remove_pontuacao_do_cnpj() {
        assertEquals("16595887000148", Documentos.normalizar("16.595.887/0001-48"));
    }

    @Test
    void normalizar_trata_nulo_como_vazio() {
        assertEquals("", Documentos.normalizar(null));
    }

    @Test
    void normalizar_remove_espacos() {
        assertEquals("00051010267", Documentos.normalizar(" 000.510.102-67 "));
    }

    @Test
    void cpf_com_onze_digitos_e_chave_valida() {
        assertTrue(Documentos.ehChaveValida("00051010267"));
    }

    @Test
    void cnpj_formatado_e_chave_valida() {
        assertTrue(Documentos.ehChaveValida("16.595.887/0001-48"));
    }

    @Test
    void cpf_zerado_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida("00000000000"));
    }

    @Test
    void cnpj_zerado_formatado_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida("00.000.000/0000-00"));
    }

    @Test
    void documento_curto_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida("123"));
    }

    @Test
    void documento_vazio_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida(""));
    }

    @Test
    void documento_nulo_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida(null));
    }

    @Test
    void documento_com_doze_digitos_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida("123456789012"));
    }
}
```

- [ ] **Step 2: Rodar e confirmar que FALHA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: erro de compilação — `cannot find symbol: class Documentos`.

- [ ] **Step 3: Implementar**

Criar `worker-java/src/br/com/lcsistemas/syspdv/unificador/Documentos.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

/**
 * Regras de documento (CPF/CNPJ) para deduplicação entre bancos LC.
 *
 * Documento zerado NUNCA pode ser chave de casamento. Na unificação de 2026-09-03 a
 * filial tinha CLIENTE FINAL e SAIDAS com CPF 00000000000, e a matriz tinha dois
 * clientes reais com o mesmo CPF zerado — casar pelo documento cru ligaria o balcão
 * da filial a uma pessoa física.
 */
public final class Documentos {

    private Documentos() {}

    /** Apenas os dígitos do documento. Nulo vira string vazia. */
    public static String normalizar(String bruto) {
        if (bruto == null) return "";
        StringBuilder sb = new StringBuilder(bruto.length());
        for (int i = 0; i < bruto.length(); i++) {
            char c = bruto.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    /** True só para CPF (11) ou CNPJ (14) que não seja sequência de zeros. */
    public static boolean ehChaveValida(String bruto) {
        String d = normalizar(bruto);
        if (d.length() != 11 && d.length() != 14) return false;
        for (int i = 0; i < d.length(); i++) {
            if (d.charAt(i) != '0') return true;
        }
        return false;
    }
}
```

- [ ] **Step 4: Rodar e confirmar que PASSA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: os 11 testes de `DocumentosTest` passam, junto dos testes que já existiam.

- [ ] **Step 5: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add worker-java/src/br/com/lcsistemas/syspdv/unificador worker-java/test/br/com/lcsistemas/syspdv/unificador
git commit -m "feat(unificador): regras de documento para chave de dedup"
```

---

### Task 2: Modelo da inspeção

**Files:**
- Create: `.../unificador/modelo/EstadoEmpresa.java`
- Create: `.../unificador/modelo/EmpresaEncontrada.java`
- Create: `.../unificador/modelo/LocalEstoqueEncontrado.java`
- Create: `.../unificador/modelo/DumpInspecionado.java`
- Test: `worker-java/test/br/com/lcsistemas/syspdv/unificador/modelo/EmpresaEncontradaTest.java`

(caminho completo do pacote: `worker-java/src/br/com/lcsistemas/syspdv/unificador/modelo/`)

**Interfaces:**
- Consumes: nada
- Produces:
  - `enum EstadoEmpresa { EM_USO, CADASTRADA_VAZIA, LIVRE }`
  - `EmpresaEncontrada(int id, String razaoSocial, String cnpj, long produtos, long saldos, long receber, long pagar, long vendas)`
    com `EstadoEmpresa getEstado()` e `long getTotalMovimento()`
  - `LocalEstoqueEncontrado(int id, int idEmpresa, String nome, boolean ativo)`
  - `DumpInspecionado(String papel, String schema, String arquivo, List<EmpresaEncontrada>, List<LocalEstoqueEncontrado>)`
    com `Optional<LocalEstoqueEncontrado> localAtivoDaEmpresa(int idEmpresa)`

- [ ] **Step 1: Escrever os testes que falham**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/modelo/EmpresaEncontradaTest.java`:

```java
package br.com.lcsistemas.syspdv.unificador.modelo;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmpresaEncontradaTest {

    @Test
    void empresa_sem_nenhum_movimento_e_cadastrada_vazia() {
        EmpresaEncontrada e = new EmpresaEncontrada(2, "MDV COMERCIAL LTDA",
                "16.595.887/0002-29", 0, 0, 0, 0, 0);
        assertEquals(EstadoEmpresa.CADASTRADA_VAZIA, e.getEstado());
        assertEquals(0, e.getTotalMovimento());
    }

    @Test
    void empresa_com_produto_esta_em_uso() {
        EmpresaEncontrada e = new EmpresaEncontrada(1, "MDV COMERCIAL LTDA",
                "16.595.887/0001-48", 47980, 0, 0, 0, 0);
        assertEquals(EstadoEmpresa.EM_USO, e.getEstado());
    }

    @Test
    void um_unico_titulo_a_receber_ja_coloca_a_empresa_em_uso() {
        EmpresaEncontrada e = new EmpresaEncontrada(3, "FILIAL", "", 0, 0, 1, 0, 0);
        assertEquals(EstadoEmpresa.EM_USO, e.getEstado());
        assertEquals(1, e.getTotalMovimento());
    }

    @Test
    void total_de_movimento_soma_todas_as_contagens() {
        EmpresaEncontrada e = new EmpresaEncontrada(1, "X", "", 10, 20, 30, 40, 50);
        assertEquals(150, e.getTotalMovimento());
    }

    @Test
    void dump_encontra_o_local_ativo_da_empresa() {
        // Armadilha real: o local da empresa 2 e o id 3; o id 2 e da empresa 1 e esta inativo.
        DumpInspecionado d = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Collections.<EmpresaEncontrada>emptyList(),
                Arrays.asList(
                        new LocalEstoqueEncontrado(1, 1, "LOJA", true),
                        new LocalEstoqueEncontrado(2, 1, "FILIAL", false),
                        new LocalEstoqueEncontrado(3, 2, "LOJA", true)));

        assertTrue(d.localAtivoDaEmpresa(2).isPresent());
        assertEquals(3, d.localAtivoDaEmpresa(2).get().getId());
    }

    @Test
    void dump_nao_devolve_local_inativo() {
        DumpInspecionado d = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Collections.<EmpresaEncontrada>emptyList(),
                Collections.singletonList(new LocalEstoqueEncontrado(2, 4, "DESATIVADO", false)));

        assertFalse(d.localAtivoDaEmpresa(4).isPresent());
    }

    @Test
    void dump_sem_local_da_empresa_devolve_vazio() {
        DumpInspecionado d = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Collections.<EmpresaEncontrada>emptyList(),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));

        assertFalse(d.localAtivoDaEmpresa(9).isPresent());
    }
}
```

- [ ] **Step 2: Rodar e confirmar que FALHA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: erro de compilação — `cannot find symbol: class EmpresaEncontrada`.

- [ ] **Step 3: Implementar os quatro tipos**

`.../unificador/modelo/EstadoEmpresa.java`:

```java
package br.com.lcsistemas.syspdv.unificador.modelo;

/** Situação de uma empresa encontrada num dump, do ponto de vista da alocação. */
public enum EstadoEmpresa {
    /** Tem movimento. Nunca pode receber uma filial. */
    EM_USO,
    /** Existe na tabela `empresa` sem nenhum movimento. Pode ser reaproveitada. */
    CADASTRADA_VAZIA,
    /** O id não existe. A empresa será criada. */
    LIVRE
}
```

`.../unificador/modelo/EmpresaEncontrada.java`:

```java
package br.com.lcsistemas.syspdv.unificador.modelo;

/** Uma empresa lida da tabela `empresa`, com suas contagens de movimento. */
public class EmpresaEncontrada {

    private final int    id;
    private final String razaoSocial;
    private final String cnpj;
    private final long   produtos;
    private final long   saldos;
    private final long   receber;
    private final long   pagar;
    private final long   vendas;

    public EmpresaEncontrada(int id, String razaoSocial, String cnpj,
                             long produtos, long saldos, long receber, long pagar, long vendas) {
        this.id          = id;
        this.razaoSocial = razaoSocial;
        this.cnpj        = cnpj;
        this.produtos    = produtos;
        this.saldos      = saldos;
        this.receber     = receber;
        this.pagar       = pagar;
        this.vendas      = vendas;
    }

    public int    getId()          { return id; }
    public String getRazaoSocial() { return razaoSocial; }
    public String getCnpj()        { return cnpj; }
    public long   getProdutos()    { return produtos; }
    public long   getSaldos()      { return saldos; }
    public long   getReceber()     { return receber; }
    public long   getPagar()       { return pagar; }
    public long   getVendas()      { return vendas; }

    public long getTotalMovimento() {
        return produtos + saldos + receber + pagar + vendas;
    }

    /** Só é reaproveitável quem não tem nenhum movimento. */
    public EstadoEmpresa getEstado() {
        return getTotalMovimento() > 0 ? EstadoEmpresa.EM_USO : EstadoEmpresa.CADASTRADA_VAZIA;
    }
}
```

`.../unificador/modelo/LocalEstoqueEncontrado.java`:

```java
package br.com.lcsistemas.syspdv.unificador.modelo;

/** Uma linha da tabela `localestoque`. */
public class LocalEstoqueEncontrado {

    private final int     id;
    private final int     idEmpresa;
    private final String  nome;
    private final boolean ativo;

    public LocalEstoqueEncontrado(int id, int idEmpresa, String nome, boolean ativo) {
        this.id        = id;
        this.idEmpresa = idEmpresa;
        this.nome      = nome;
        this.ativo     = ativo;
    }

    public int     getId()        { return id; }
    public int     getIdEmpresa() { return idEmpresa; }
    public String  getNome()      { return nome; }
    public boolean isAtivo()      { return ativo; }
}
```

`.../unificador/modelo/DumpInspecionado.java`:

```java
package br.com.lcsistemas.syspdv.unificador.modelo;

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

    public DumpInspecionado(String papel, String schema, String arquivo,
                            List<EmpresaEncontrada> empresas,
                            List<LocalEstoqueEncontrado> locais) {
        this.papel    = papel;
        this.schema   = schema;
        this.arquivo  = arquivo;
        this.empresas = Collections.unmodifiableList(empresas);
        this.locais   = Collections.unmodifiableList(locais);
    }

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
```

- [ ] **Step 4: Rodar e confirmar que PASSA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: os 7 testes novos passam.

- [ ] **Step 5: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add worker-java/src/br/com/lcsistemas/syspdv/unificador worker-java/test/br/com/lcsistemas/syspdv/unificador
git commit -m "feat(unificador): modelo da inspecao de dumps"
```

---

### Task 3: Alocador de empresas

Propõe o destino de cada filial e recusa mapas inválidos.

**Files:**
- Create: `.../unificador/modelo/AlocacaoProposta.java`
- Create: `.../unificador/AlocadorEmpresa.java`
- Test: `worker-java/test/br/com/lcsistemas/syspdv/unificador/AlocadorEmpresaTest.java`

**Interfaces:**
- Consumes: `DumpInspecionado`, `EmpresaEncontrada`, `EstadoEmpresa`, `LocalEstoqueEncontrado`
- Produces:
  - `AlocacaoProposta(String schemaFilial, int idEmpresa, Integer idLocalEstoque, boolean criarEmpresa, boolean criarLocal, String motivo)`
  - `static List<AlocacaoProposta> propor(DumpInspecionado matriz, List<DumpInspecionado> filiais)`
  - `static List<String> validar(DumpInspecionado matriz, List<AlocacaoProposta> escolhas)`

- [ ] **Step 1: Escrever os testes que falham**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/AlocadorEmpresaTest.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlocadorEmpresaTest {

    /** Matriz do caso real: empresa 1 em uso, empresa 2 cadastrada e vazia. */
    private static DumpInspecionado matrizDoCasoReal() {
        return new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Arrays.asList(
                        new EmpresaEncontrada(1, "MDV COMERCIAL LTDA", "16.595.887/0001-48",
                                47980, 23510, 509293, 4775, 100000),
                        new EmpresaEncontrada(2, "MDV COMERCIAL LTDA", "16.595.887/0002-29",
                                0, 0, 0, 0, 0)),
                Arrays.asList(
                        new LocalEstoqueEncontrado(1, 1, "LOJA", true),
                        new LocalEstoqueEncontrado(2, 1, "FILIAL", false),
                        new LocalEstoqueEncontrado(3, 2, "LOJA", true)));
    }

    private static DumpInspecionado filial(String schema) {
        return new DumpInspecionado("filial", schema, schema + ".sql",
                Collections.singletonList(
                        new EmpresaEncontrada(1, "FILIAL LTDA", "16.595.887/0003-00",
                                2681, 2670, 2045, 182, 5000)),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));
    }

    @Test
    void primeira_filial_reaproveita_a_empresa_cadastrada_e_vazia() {
        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matrizDoCasoReal(), Collections.singletonList(filial("f1")));

        assertEquals(1, p.size());
        assertEquals(2, p.get(0).getIdEmpresa());
        assertFalse(p.get(0).isCriarEmpresa());
    }

    @Test
    void filial_que_reaproveita_empresa_usa_o_local_ativo_dela() {
        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matrizDoCasoReal(), Collections.singletonList(filial("f1")));

        // O local da empresa 2 e o 3 - nao o 2, que e da empresa 1 e esta inativo.
        assertEquals(Integer.valueOf(3), p.get(0).getIdLocalEstoque());
        assertFalse(p.get(0).isCriarLocal());
    }

    @Test
    void tres_filiais_recebem_ids_sequenciais_apos_o_slot_vazio() {
        List<DumpInspecionado> filiais = Arrays.asList(filial("f1"), filial("f2"), filial("f3"));

        List<AlocacaoProposta> p = AlocadorEmpresa.propor(matrizDoCasoReal(), filiais);

        assertEquals(3, p.size());
        assertEquals(2, p.get(0).getIdEmpresa());
        assertEquals(3, p.get(1).getIdEmpresa());
        assertEquals(4, p.get(2).getIdEmpresa());
        assertFalse(p.get(0).isCriarEmpresa());
        assertTrue(p.get(1).isCriarEmpresa());
        assertTrue(p.get(2).isCriarEmpresa());
    }

    @Test
    void filial_em_empresa_nova_nao_tem_local_e_precisa_criar() {
        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matrizDoCasoReal(), Arrays.asList(filial("f1"), filial("f2")));

        assertNull(p.get(1).getIdLocalEstoque());
        assertTrue(p.get(1).isCriarLocal());
    }

    @Test
    void empresa_com_movimento_nunca_e_reaproveitada() {
        DumpInspecionado matriz = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Arrays.asList(
                        new EmpresaEncontrada(1, "A", "", 10, 0, 0, 0, 0),
                        new EmpresaEncontrada(2, "B", "", 0, 0, 5, 0, 0)),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));

        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matriz, Collections.singletonList(filial("f1")));

        assertEquals(3, p.get(0).getIdEmpresa());
        assertTrue(p.get(0).isCriarEmpresa());
    }

    @Test
    void validar_aceita_a_propria_proposta() {
        DumpInspecionado matriz = matrizDoCasoReal();
        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matriz, Arrays.asList(filial("f1"), filial("f2")));

        assertTrue(AlocadorEmpresa.validar(matriz, p).isEmpty());
    }

    @Test
    void validar_recusa_filial_apontada_para_empresa_em_uso() {
        // Empresa 3 ja tem movimento real: nao pode receber uma filial.
        DumpInspecionado matriz = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Arrays.asList(
                        new EmpresaEncontrada(1, "MATRIZ", "", 47980, 0, 0, 0, 0),
                        new EmpresaEncontrada(3, "LOJA CENTRO", "", 1200, 800, 300, 40, 900)),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));

        List<AlocacaoProposta> escolhas = new ArrayList<AlocacaoProposta>();
        escolhas.add(new AlocacaoProposta("f1", 3, null, false, true, "escolha manual"));

        List<String> erros = AlocadorEmpresa.validar(matriz, escolhas);

        assertEquals(1, erros.size());
        assertTrue(erros.get(0).contains("em uso"));
        assertTrue(erros.get(0).contains("LOJA CENTRO"));
    }

    @Test
    void validar_recusa_duas_filiais_na_mesma_empresa() {
        List<AlocacaoProposta> escolhas = new ArrayList<AlocacaoProposta>();
        escolhas.add(new AlocacaoProposta("f1", 3, null, true, true, "manual"));
        escolhas.add(new AlocacaoProposta("f2", 3, null, true, true, "manual"));

        List<String> erros = AlocadorEmpresa.validar(matrizDoCasoReal(), escolhas);

        assertEquals(1, erros.size());
        assertTrue(erros.get(0).contains("mais de uma filial"));
    }

    @Test
    void validar_recusa_a_empresa_um_que_e_a_matriz() {
        List<AlocacaoProposta> escolhas = new ArrayList<AlocacaoProposta>();
        escolhas.add(new AlocacaoProposta("f1", 1, 1, false, false, "manual"));

        List<String> erros = AlocadorEmpresa.validar(matrizDoCasoReal(), escolhas);

        assertEquals(1, erros.size());
        assertTrue(erros.get(0).contains("matriz"));
    }
}
```

- [ ] **Step 2: Rodar e confirmar que FALHA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: erro de compilação — `cannot find symbol: class AlocadorEmpresa`.

- [ ] **Step 3: Implementar `AlocacaoProposta`**

`.../unificador/modelo/AlocacaoProposta.java`:

```java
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
```

- [ ] **Step 4: Implementar `AlocadorEmpresa`**

`.../unificador/AlocadorEmpresa.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.EstadoEmpresa;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Propõe e valida o destino de cada filial.
 *
 * O sistema propõe; quem decide é o operador. A proposta reaproveita empresas
 * cadastradas e vazias e nunca toca em empresa com movimento.
 */
public final class AlocadorEmpresa {

    /** A empresa 1 é sempre a matriz e nunca recebe uma filial. */
    private static final int ID_EMPRESA_MATRIZ = 1;

    private AlocadorEmpresa() {}

    public static List<AlocacaoProposta> propor(DumpInspecionado matriz,
                                                List<DumpInspecionado> filiais) {
        List<AlocacaoProposta> propostas = new ArrayList<AlocacaoProposta>();
        Set<Integer> jaUsados = new HashSet<Integer>();

        for (DumpInspecionado filial : filiais) {
            EmpresaEncontrada vaga = proximaVaga(matriz, jaUsados);

            int     idEmpresa;
            boolean criarEmpresa;
            String  motivo;

            if (vaga != null) {
                idEmpresa    = vaga.getId();
                criarEmpresa = false;
                motivo       = "empresa " + idEmpresa + " esta cadastrada e sem movimento";
            } else {
                idEmpresa    = proximoIdLivre(matriz, jaUsados);
                criarEmpresa = true;
                motivo       = "nenhum slot vazio disponivel; empresa " + idEmpresa + " sera criada";
            }

            jaUsados.add(Integer.valueOf(idEmpresa));

            Optional<LocalEstoqueEncontrado> local = matriz.localAtivoDaEmpresa(idEmpresa);
            Integer idLocal    = local.isPresent() ? Integer.valueOf(local.get().getId()) : null;
            boolean criarLocal = !local.isPresent();

            propostas.add(new AlocacaoProposta(filial.getSchema(), idEmpresa, idLocal,
                    criarEmpresa, criarLocal, motivo));
        }
        return propostas;
    }

    /** Menor empresa cadastrada, sem movimento, ainda não prometida a outra filial. */
    private static EmpresaEncontrada proximaVaga(DumpInspecionado matriz, Set<Integer> jaUsados) {
        EmpresaEncontrada melhor = null;
        for (EmpresaEncontrada e : matriz.getEmpresas()) {
            if (e.getId() == ID_EMPRESA_MATRIZ) continue;
            if (e.getEstado() != EstadoEmpresa.CADASTRADA_VAZIA) continue;
            if (jaUsados.contains(Integer.valueOf(e.getId()))) continue;
            if (melhor == null || e.getId() < melhor.getId()) melhor = e;
        }
        return melhor;
    }

    /** Primeiro id que não existe na matriz nem foi prometido nesta rodada. */
    private static int proximoIdLivre(DumpInspecionado matriz, Set<Integer> jaUsados) {
        Set<Integer> ocupados = new HashSet<Integer>(jaUsados);
        for (EmpresaEncontrada e : matriz.getEmpresas()) {
            ocupados.add(Integer.valueOf(e.getId()));
        }
        int id = 2;
        while (ocupados.contains(Integer.valueOf(id))) id++;
        return id;
    }

    /**
     * Confere o mapa que o operador editou. Lista vazia significa aceitável.
     * O operador ajusta a proposta; não a contradiz.
     */
    public static List<String> validar(DumpInspecionado matriz, List<AlocacaoProposta> escolhas) {
        List<String> erros  = new ArrayList<String>();
        Set<Integer> vistos = new HashSet<Integer>();

        for (AlocacaoProposta a : escolhas) {
            Integer id = Integer.valueOf(a.getIdEmpresa());

            if (a.getIdEmpresa() == ID_EMPRESA_MATRIZ) {
                erros.add("A filial " + a.getSchemaFilial()
                        + " foi apontada para a empresa 1, que e a matriz.");
                continue;
            }

            if (!vistos.add(id)) {
                erros.add("A empresa " + a.getIdEmpresa()
                        + " foi escolhida por mais de uma filial.");
                continue;
            }

            for (EmpresaEncontrada e : matriz.getEmpresas()) {
                if (e.getId() == a.getIdEmpresa() && e.getEstado() == EstadoEmpresa.EM_USO) {
                    erros.add("A empresa " + e.getId() + " (" + e.getRazaoSocial()
                            + ") esta em uso: " + e.getTotalMovimento()
                            + " registros de movimento. Escolha outra empresa para "
                            + a.getSchemaFilial() + ".");
                }
            }
        }
        return erros;
    }
}
```

- [ ] **Step 5: Rodar e confirmar que PASSA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: os 9 testes de `AlocadorEmpresaTest` passam.

- [ ] **Step 6: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add worker-java/src/br/com/lcsistemas/syspdv/unificador worker-java/test/br/com/lcsistemas/syspdv/unificador
git commit -m "feat(unificador): alocador de empresas com proposta e validacao"
```

---

### Task 4: Registrar `lcsistemas` e restaurar N dumps

O `GerenciadorMysqlDump` hoje restaura **um** dump por container. O unificador precisa
de N schemas no mesmo container. A extensão é aditiva: o método atual continua intacto.

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/config/RegistroSistemas.java`
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/mysqldump/GerenciadorMysqlDump.java`
- Test: `worker-java/test/br/com/lcsistemas/syspdv/unificador/RegistroLcSistemasTest.java`

**Interfaces:**
- Consumes: `RegistroSistemas.Origem`
- Produces:
  - `RegistroSistemas.origem("lcsistemas")` devolve `Origem("mysqldump", "", "lc_sistemas")`
  - `GerenciadorMysqlDump.restaurarEm(String schema, File sqlFile, LogCallback log)` —
    cria o schema e importa o dump nele; a instância já deve estar iniciada

- [ ] **Step 1: Escrever o teste que falha**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/RegistroLcSistemasTest.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.config.RegistroSistemas;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegistroLcSistemasTest {

    @Test
    void lcsistemas_e_uma_origem_mysqldump() {
        RegistroSistemas.Origem o = RegistroSistemas.origem("lcsistemas");

        assertEquals("mysqldump",   o.tipo);
        assertEquals("",            o.schema);
        assertEquals("lc_sistemas", o.database);
    }
}
```

- [ ] **Step 2: Rodar e confirmar que FALHA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: `expected: <mysqldump> but was: <firebird>` — hoje o registro cai no
`FIREBIRD_DEFAULT`.

- [ ] **Step 3: Registrar o sistema**

Em `RegistroSistemas.java`, no bloco estático, junto das outras entradas `mysqldump`
(perto de `MAP.put("sti3", ...)` e `MAP.put("supermarket", ...)`), acrescentar:

```java
        // LC SISTEMAS: dump .sql do proprio LC. Usado pelo unificador de empresas —
        // a origem e o mesmo produto de destino, so que de outra loja.
        MAP.put("lcsistemas", new Origem("mysqldump", "", "lc_sistemas"));
```

- [ ] **Step 4: Rodar e confirmar que PASSA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: `RegistroLcSistemasTest` passa.

- [ ] **Step 5: Estender o gerenciador para N schemas**

Em `GerenciadorMysqlDump.java`, acrescentar o método público abaixo, sem alterar
`prepararInstancia`:

```java
    /**
     * Restaura um dump adicional num schema próprio, dentro do container já iniciado.
     *
     * O unificador usa isto para colocar matriz e filiais lado a lado no mesmo
     * container: `restaurarEm("matriz", ...)`, `restaurarEm("f1", ...)` e assim por
     * diante. O `prepararInstancia` continua servindo os sistemas de um dump só.
     *
     * @return true se o schema foi criado e o dump importado sem erro.
     */
    public boolean restaurarEm(String schema, java.io.File sqlFile, LogCallback log) {
        if (!iniciado) {
            log.log("[MysqlDump] restaurarEm chamado antes de prepararInstancia — abortando.");
            return false;
        }
        if (!schema.matches("[A-Za-z0-9_]{1,60}")) {
            log.log("[MysqlDump] Nome de schema invalido: " + schema);
            return false;
        }

        log.log("[MysqlDump] Criando schema " + schema + "...");
        DockerResult criar = exec(log, false, TIMEOUT_CURTO, null,
                "docker", "exec", containerName,
                "mysql", "-uroot", "-proot", "-e",
                "DROP DATABASE IF EXISTS `" + schema + "`; "
              + "CREATE DATABASE `" + schema + "` DEFAULT CHARACTER SET latin1;");
        if (criar.exit != 0) {
            log.log("[MysqlDump] Falha ao criar schema " + schema + ": " + criar.out);
            return false;
        }

        log.log("[MysqlDump] Importando " + sqlFile.getName() + " em " + schema + "...");
        DockerResult imp = exec(log, false, TIMEOUT_RESTORE, sqlFile,
                "docker", "exec", "-i", containerName,
                "mysql", "-uroot", "-proot", "--default-character-set=latin1", schema);
        if (imp.exit != 0) {
            log.log("[MysqlDump] Falha ao importar em " + schema + ": " + imp.out);
            return false;
        }

        log.log("[MysqlDump] Schema " + schema + " pronto.");
        return true;
    }
```

- [ ] **Step 6: Compilar e confirmar que nada quebrou**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: compila e toda a suíte segue verde. A assinatura usada é a real da classe:
`exec(LogCallback log, boolean streamToLog, long timeoutSec, File stdinFile, String... args)`
(linha 299), e `DockerResult` expõe os campos `exit` e `out` (linha 286).

- [ ] **Step 7: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add worker-java/src/br/com/lcsistemas/syspdv/config/RegistroSistemas.java worker-java/src/br/com/lcsistemas/syspdv/mysqldump/GerenciadorMysqlDump.java worker-java/test/br/com/lcsistemas/syspdv/unificador/RegistroLcSistemasTest.java
git commit -m "feat(unificador): registra lcsistemas e restaura N dumps no mesmo container"
```

---

### Task 5: Inspetor de dump

Lê um schema restaurado e monta o `DumpInspecionado`.

**Files:**
- Create: `.../unificador/InspetorDump.java`
- Test: `worker-java/test/br/com/lcsistemas/syspdv/unificador/InspetorDumpTest.java`
- Create: `worker-java/test/br/com/lcsistemas/syspdv/unificador/TestBanco.java`

**Interfaces:**
- Consumes: `DumpInspecionado`, `EmpresaEncontrada`, `LocalEstoqueEncontrado`
- Produces: `InspetorDump(Connection conn)` com
  `DumpInspecionado inspecionar(String schema, String papel, String arquivo)`
- `TestBanco.abrir()` / `TestBanco.disponivel()` para os testes de integração

- [ ] **Step 1: Criar o helper de banco de teste**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/TestBanco.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Conexão para os testes de integração do unificador.
 *
 * Aponta para um MySQL de teste, NUNCA para o MySQL que hospeda bases de cliente.
 * Sobrescreva com UNI_TEST_URL / UNI_TEST_USER / UNI_TEST_PASS. Todo schema criado
 * pelos testes tem prefixo `unitest_` e é destruído no fim.
 */
public final class TestBanco {

    private TestBanco() {}

    public static String url() {
        String v = System.getenv("UNI_TEST_URL");
        return v != null ? v
                : "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true";
    }

    public static String usuario() {
        String v = System.getenv("UNI_TEST_USER");
        return v != null ? v : "root";
    }

    public static String senha() {
        String v = System.getenv("UNI_TEST_PASS");
        return v != null ? v : "123456";
    }

    public static Connection abrir() throws Exception {
        return DriverManager.getConnection(url(), usuario(), senha());
    }

    /** Permite pular os testes de integração quando não há banco de teste. */
    public static boolean disponivel() {
        try (Connection c = abrir()) {
            return c != null;
        } catch (Exception e) {
            return false;
        }
    }
}
```

- [ ] **Step 2: Escrever os testes que falham**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/InspetorDumpTest.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.EstadoEmpresa;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIf("br.com.lcsistemas.syspdv.unificador.TestBanco#disponivel")
class InspetorDumpTest {

    private static final String SCHEMA = "unitest_insp";

    private Connection conn;

    @BeforeEach
    void montarSchema() throws Exception {
        conn = TestBanco.abrir();
        try (Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + SCHEMA);
            st.execute("CREATE DATABASE " + SCHEMA + " DEFAULT CHARACTER SET latin1");
            st.execute("USE " + SCHEMA);

            st.execute("CREATE TABLE empresa (id INT PRIMARY KEY, razao_social VARCHAR(100), cnpj VARCHAR(20))");
            st.execute("INSERT INTO empresa VALUES (1,'MDV COMERCIAL LTDA','16.595.887/0001-48')");
            st.execute("INSERT INTO empresa VALUES (2,'MDV COMERCIAL LTDA','16.595.887/0002-29')");

            st.execute("CREATE TABLE localestoque (id INT PRIMARY KEY, id_empresa INT, nome VARCHAR(50), ativo TINYINT)");
            st.execute("INSERT INTO localestoque VALUES (1,1,'LOJA',1)");
            st.execute("INSERT INTO localestoque VALUES (2,1,'FILIAL',0)");
            st.execute("INSERT INTO localestoque VALUES (3,2,'LOJA',1)");

            // empresa 1 com movimento; empresa 2 sem nada
            st.execute("CREATE TABLE produto (id INT PRIMARY KEY, id_empresa INT)");
            st.execute("INSERT INTO produto VALUES (1,1),(2,1),(3,1)");
            st.execute("CREATE TABLE estoquesaldo (id INT PRIMARY KEY, id_empresa INT)");
            st.execute("INSERT INTO estoquesaldo VALUES (1,1),(2,1)");
            st.execute("CREATE TABLE receber (id INT PRIMARY KEY, id_empresa INT)");
            st.execute("INSERT INTO receber VALUES (1,1)");
            st.execute("CREATE TABLE pagar (id INT PRIMARY KEY, id_empresa INT)");
            st.execute("CREATE TABLE venda (id INT PRIMARY KEY, id_empresa INT)");
        }
    }

    @AfterEach
    void limpar() throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + SCHEMA);
        }
        conn.close();
    }

    @Test
    void le_as_duas_empresas_do_schema() throws Exception {
        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        assertEquals(2, d.getEmpresas().size());
        assertEquals("matriz", d.getPapel());
        assertEquals(SCHEMA, d.getSchema());
    }

    @Test
    void empresa_com_movimento_sai_como_em_uso() throws Exception {
        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        EmpresaEncontrada um = d.getEmpresas().get(0);
        assertEquals(1, um.getId());
        assertEquals(EstadoEmpresa.EM_USO, um.getEstado());
        assertEquals(3, um.getProdutos());
        assertEquals(2, um.getSaldos());
        assertEquals(1, um.getReceber());
        assertEquals(6, um.getTotalMovimento());
    }

    @Test
    void empresa_sem_movimento_sai_como_cadastrada_vazia() throws Exception {
        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        EmpresaEncontrada dois = d.getEmpresas().get(1);
        assertEquals(2, dois.getId());
        assertEquals(EstadoEmpresa.CADASTRADA_VAZIA, dois.getEstado());
        assertEquals(0, dois.getTotalMovimento());
    }

    @Test
    void le_os_locais_com_o_flag_ativo() throws Exception {
        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        assertEquals(3, d.getLocais().size());
        assertTrue(d.localAtivoDaEmpresa(2).isPresent());
        assertEquals(3, d.localAtivoDaEmpresa(2).get().getId());
    }

    @Test
    void tabela_de_movimento_ausente_conta_como_zero() throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("DROP TABLE " + SCHEMA + ".venda");
        }

        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        assertEquals(0, d.getEmpresas().get(0).getVendas());
        assertEquals(6, d.getEmpresas().get(0).getTotalMovimento());
    }
}
```

- [ ] **Step 3: Rodar e confirmar que FALHA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: erro de compilação — `cannot find symbol: class InspetorDump`.

- [ ] **Step 4: Implementar**

`.../unificador/InspetorDump.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Lê um schema restaurado e descreve o que há nele. */
public class InspetorDump {

    private final Connection conn;

    public InspetorDump(Connection conn) {
        this.conn = conn;
    }

    public DumpInspecionado inspecionar(String schema, String papel, String arquivo)
            throws SQLException {
        List<EmpresaEncontrada>      empresas = new ArrayList<EmpresaEncontrada>();
        List<LocalEstoqueEncontrado> locais   = new ArrayList<LocalEstoqueEncontrado>();

        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, razao_social, cnpj FROM `" + schema + "`.empresa ORDER BY id")) {
            while (rs.next()) {
                int id = rs.getInt("id");
                empresas.add(new EmpresaEncontrada(
                        id,
                        rs.getString("razao_social"),
                        rs.getString("cnpj"),
                        contar(schema, "produto",      id),
                        contar(schema, "estoquesaldo", id),
                        contar(schema, "receber",      id),
                        contar(schema, "pagar",        id),
                        contar(schema, "venda",        id)));
            }
        }

        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, id_empresa, nome, ativo FROM `" + schema
                   + "`.localestoque ORDER BY id")) {
            while (rs.next()) {
                locais.add(new LocalEstoqueEncontrado(
                        rs.getInt("id"),
                        rs.getInt("id_empresa"),
                        rs.getString("nome"),
                        rs.getInt("ativo") == 1));
            }
        }

        return new DumpInspecionado(papel, schema, arquivo, empresas, locais);
    }

    /**
     * Conta o movimento de uma empresa numa tabela.
     * Tabela ausente conta zero: dump parcial é cenário legítimo e não deve derrubar
     * a inspeção inteira.
     */
    private long contar(String schema, String tabela, int idEmpresa) {
        String sql = "SELECT COUNT(*) FROM `" + schema + "`.`" + tabela + "` WHERE id_empresa = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEmpresa);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            return 0L;
        }
    }
}
```

- [ ] **Step 5: Rodar e confirmar que PASSA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: os 5 testes de `InspetorDumpTest` passam. Se aparecerem como `skipped`, não há
MySQL de teste acessível — suba um e rode de novo antes de commitar.

- [ ] **Step 6: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add worker-java/src/br/com/lcsistemas/syspdv/unificador worker-java/test/br/com/lcsistemas/syspdv/unificador
git commit -m "feat(unificador): inspetor de dump com classificacao de empresas"
```

---

### Task 6: Prévia de deduplicação

Os números que o operador vê antes de decidir se o fallback por nome fica ligado.

**Files:**
- Create: `.../unificador/modelo/ParDedup.java`
- Create: `.../unificador/modelo/PreviaDedup.java`
- Create: `.../unificador/PreviaDedupCalculador.java`
- Test: `worker-java/test/br/com/lcsistemas/syspdv/unificador/PreviaDedupCalculadorTest.java`

**Interfaces:**
- Consumes: `TestBanco`
- Produces:
  - `ParDedup(String chave, int idOrigem, String nomeOrigem, int idDestino)`
  - `PreviaDedup(long produtoPorBarras, long produtoSoPorNome, long produtoNovo, long clientePorDocumento, long clienteNovo, long fornecedorPorDocumento, long fornecedorNovo, List<ParDedup> amostraNome)`
  - `PreviaDedupCalculador(Connection conn)` com
    `PreviaDedup calcular(String schemaMatriz, String schemaFilial, int limiteAmostra)`

- [ ] **Step 1: Escrever os testes que falham**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/PreviaDedupCalculadorTest.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIf("br.com.lcsistemas.syspdv.unificador.TestBanco#disponivel")
class PreviaDedupCalculadorTest {

    private static final String MATRIZ = "unitest_prev_matriz";
    private static final String FILIAL = "unitest_prev_f1";

    private Connection conn;

    @BeforeEach
    void montar() throws Exception {
        conn = TestBanco.abrir();
        try (Statement st = conn.createStatement()) {
            for (String s : new String[]{MATRIZ, FILIAL}) {
                st.execute("DROP DATABASE IF EXISTS " + s);
                st.execute("CREATE DATABASE " + s + " DEFAULT CHARACTER SET latin1");
                st.execute("CREATE TABLE " + s + ".produto (id INT PRIMARY KEY, "
                        + "codigo_barras VARCHAR(20), nome VARCHAR(250))");
                st.execute("CREATE TABLE " + s + ".cliente (id INT PRIMARY KEY, "
                        + "cpf_cnpj VARCHAR(20), nome VARCHAR(100))");
                st.execute("CREATE TABLE " + s + ".fornecedor (id INT PRIMARY KEY, "
                        + "cnpj_cpf VARCHAR(20), nome VARCHAR(100))");
            }

            st.execute("INSERT INTO " + MATRIZ + ".produto VALUES "
                    + "(1,'7891','MARTELO'),(2,'','SERROTE'),(3,'7893','ALICATE')");
            st.execute("INSERT INTO " + MATRIZ + ".cliente VALUES "
                    + "(1,'00000000000','CLIENTE FINAL'),(2,'00051010267','JOAO')");
            st.execute("INSERT INTO " + MATRIZ + ".fornecedor VALUES "
                    + "(1,'00.000.000/0000-00','PADRAO'),(2,'16.595.887/0001-48','ACME')");

            // filial: 1 casa por barras, 1 casa so por nome, 1 e novo
            st.execute("INSERT INTO " + FILIAL + ".produto VALUES "
                    + "(10,'7891','MARTELO CABO MADEIRA'),(11,'','SERROTE'),(12,'','FURADEIRA')");
            st.execute("INSERT INTO " + FILIAL + ".cliente VALUES "
                    + "(10,'00000000000','SAIDAS'),(11,'00051010267','JOAO'),(12,'11144477735','MARIA')");
            st.execute("INSERT INTO " + FILIAL + ".fornecedor VALUES "
                    + "(10,'00.000.000/0000-00','PADRAO'),(11,'16.595.887/0001-48','ACME')");
        }
    }

    @AfterEach
    void limpar() throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + MATRIZ);
            st.execute("DROP DATABASE IF EXISTS " + FILIAL);
        }
        conn.close();
    }

    @Test
    void conta_produto_que_casa_por_barras() throws Exception {
        assertEquals(1, new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 10).getProdutoPorBarras());
    }

    @Test
    void conta_produto_que_casa_so_por_nome() throws Exception {
        assertEquals(1, new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 10).getProdutoSoPorNome());
    }

    @Test
    void conta_produto_novo() throws Exception {
        assertEquals(1, new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 10).getProdutoNovo());
    }

    @Test
    void amostra_mostra_o_par_que_casaria_so_por_nome() throws Exception {
        PreviaDedup p = new PreviaDedupCalculador(conn).calcular(MATRIZ, FILIAL, 10);

        assertEquals(1, p.getAmostraNome().size());
        assertEquals("SERROTE", p.getAmostraNome().get(0).getNomeOrigem());
        assertEquals(11, p.getAmostraNome().get(0).getIdOrigem());
        assertEquals(2,  p.getAmostraNome().get(0).getIdDestino());
    }

    @Test
    void cpf_zerado_nao_casa_cliente() throws Exception {
        PreviaDedup p = new PreviaDedupCalculador(conn).calcular(MATRIZ, FILIAL, 10);

        // So JOAO casa. SAIDAS (cpf zerado) e MARIA (novo) nao.
        assertEquals(1, p.getClientePorDocumento());
        assertEquals(2, p.getClienteNovo());
    }

    @Test
    void cnpj_zerado_nao_casa_fornecedor() throws Exception {
        // So ACME casa por CNPJ. PADRAO tem CNPJ zerado dos dois lados.
        assertEquals(1, new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 10).getFornecedorPorDocumento());
    }

    @Test
    void amostra_respeita_o_limite() throws Exception {
        assertTrue(new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 0).getAmostraNome().isEmpty());
    }
}
```

- [ ] **Step 2: Rodar e confirmar que FALHA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: erro de compilação — `cannot find symbol: class PreviaDedupCalculador`.

- [ ] **Step 3: Implementar `ParDedup`**

`.../unificador/modelo/ParDedup.java`:

```java
package br.com.lcsistemas.syspdv.unificador.modelo;

/** Um par que casaria pela chave indicada. Usado na amostra mostrada ao operador. */
public class ParDedup {

    private final String chave;
    private final int    idOrigem;
    private final String nomeOrigem;
    private final int    idDestino;

    public ParDedup(String chave, int idOrigem, String nomeOrigem, int idDestino) {
        this.chave      = chave;
        this.idOrigem   = idOrigem;
        this.nomeOrigem = nomeOrigem;
        this.idDestino  = idDestino;
    }

    public String getChave()      { return chave; }
    public int    getIdOrigem()   { return idOrigem; }
    public String getNomeOrigem() { return nomeOrigem; }
    public int    getIdDestino()  { return idDestino; }
}
```

- [ ] **Step 4: Implementar `PreviaDedup`**

`.../unificador/modelo/PreviaDedup.java`:

```java
package br.com.lcsistemas.syspdv.unificador.modelo;

import java.util.Collections;
import java.util.List;

/** Quantos registros de uma filial casariam com a matriz, por chave. */
public class PreviaDedup {

    private final long produtoPorBarras;
    private final long produtoSoPorNome;
    private final long produtoNovo;
    private final long clientePorDocumento;
    private final long clienteNovo;
    private final long fornecedorPorDocumento;
    private final long fornecedorNovo;
    private final List<ParDedup> amostraNome;

    public PreviaDedup(long produtoPorBarras, long produtoSoPorNome, long produtoNovo,
                       long clientePorDocumento, long clienteNovo,
                       long fornecedorPorDocumento, long fornecedorNovo,
                       List<ParDedup> amostraNome) {
        this.produtoPorBarras       = produtoPorBarras;
        this.produtoSoPorNome       = produtoSoPorNome;
        this.produtoNovo            = produtoNovo;
        this.clientePorDocumento    = clientePorDocumento;
        this.clienteNovo            = clienteNovo;
        this.fornecedorPorDocumento = fornecedorPorDocumento;
        this.fornecedorNovo         = fornecedorNovo;
        this.amostraNome            = Collections.unmodifiableList(amostraNome);
    }

    public long getProdutoPorBarras()       { return produtoPorBarras; }
    public long getProdutoSoPorNome()       { return produtoSoPorNome; }
    public long getProdutoNovo()            { return produtoNovo; }
    public long getClientePorDocumento()    { return clientePorDocumento; }
    public long getClienteNovo()            { return clienteNovo; }
    public long getFornecedorPorDocumento() { return fornecedorPorDocumento; }
    public long getFornecedorNovo()         { return fornecedorNovo; }
    public List<ParDedup> getAmostraNome()  { return amostraNome; }
}
```

- [ ] **Step 5: Implementar `PreviaDedupCalculador`**

`.../unificador/PreviaDedupCalculador.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.ParDedup;
import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Quantos registros da filial casariam com a matriz, por chave.
 *
 * Só leitura — serve para o operador ver antes de decidir. O SQL é o mesmo do de-para
 * real (Plano 2), para que a prévia não minta.
 */
public class PreviaDedupCalculador {

    /** Documento zerado nunca é chave. Espelha Documentos.ehChaveValida. */
    private static final String DOC_VALIDO =
            "LENGTH(REPLACE(REPLACE(REPLACE(IFNULL(%s,''),'.',''),'-',''),'/','')) IN (11,14) "
          + "AND REPLACE(REPLACE(REPLACE(IFNULL(%s,''),'.',''),'-',''),'/','') "
          + "NOT IN ('00000000000','00000000000000')";

    private final Connection conn;

    public PreviaDedupCalculador(Connection conn) {
        this.conn = conn;
    }

    public PreviaDedup calcular(String matriz, String filial, int limiteAmostra)
            throws SQLException {

        long porBarras = umNumero(
                "SELECT COUNT(DISTINCT e.id) FROM `" + filial + "`.produto e "
              + "JOIN `" + matriz + "`.produto l ON l.codigo_barras = e.codigo_barras "
              + "WHERE LENGTH(IFNULL(e.codigo_barras,'')) >= 1");

        long soPorNome = umNumero(
                "SELECT COUNT(DISTINCT e.id) FROM `" + filial + "`.produto e "
              + "JOIN `" + matriz + "`.produto l ON l.nome = e.nome "
              + "WHERE NOT EXISTS (SELECT 1 FROM `" + matriz + "`.produto l2 "
              + "                  WHERE l2.codigo_barras = e.codigo_barras "
              + "                    AND LENGTH(IFNULL(e.codigo_barras,'')) >= 1)");

        long totalProduto = umNumero("SELECT COUNT(*) FROM `" + filial + "`.produto");

        String docCliente = String.format(DOC_VALIDO, "e.cpf_cnpj", "e.cpf_cnpj");
        long clienteCasa = umNumero(
                "SELECT COUNT(DISTINCT e.id) FROM `" + filial + "`.cliente e "
              + "JOIN `" + matriz + "`.cliente l ON l.cpf_cnpj = e.cpf_cnpj "
              + "WHERE " + docCliente);
        long totalCliente = umNumero("SELECT COUNT(*) FROM `" + filial + "`.cliente");

        String docForn = String.format(DOC_VALIDO, "e.cnpj_cpf", "e.cnpj_cpf");
        long fornCasa = umNumero(
                "SELECT COUNT(DISTINCT e.id) FROM `" + filial + "`.fornecedor e "
              + "JOIN `" + matriz + "`.fornecedor l ON l.cnpj_cpf = e.cnpj_cpf "
              + "WHERE " + docForn);
        long totalForn = umNumero("SELECT COUNT(*) FROM `" + filial + "`.fornecedor");

        return new PreviaDedup(
                porBarras, soPorNome, totalProduto - porBarras - soPorNome,
                clienteCasa, totalCliente - clienteCasa,
                fornCasa,    totalForn    - fornCasa,
                amostraNome(matriz, filial, limiteAmostra));
    }

    /** Pares que casariam SÓ por nome — o que o operador precisa ver antes de aceitar. */
    private List<ParDedup> amostraNome(String matriz, String filial, int limite)
            throws SQLException {
        List<ParDedup> pares = new ArrayList<ParDedup>();
        if (limite <= 0) return pares;

        String sql =
                "SELECT e.id ide, e.nome nome_e, MIN(l.id) idl "
              + "FROM `" + filial + "`.produto e "
              + "JOIN `" + matriz + "`.produto l ON l.nome = e.nome "
              + "WHERE NOT EXISTS (SELECT 1 FROM `" + matriz + "`.produto l2 "
              + "                  WHERE l2.codigo_barras = e.codigo_barras "
              + "                    AND LENGTH(IFNULL(e.codigo_barras,'')) >= 1) "
              + "GROUP BY e.id, e.nome ORDER BY e.id LIMIT " + limite;

        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                pares.add(new ParDedup("nome", rs.getInt("ide"),
                        rs.getString("nome_e"), rs.getInt("idl")));
            }
        }
        return pares;
    }

    private long umNumero(String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }
}
```

- [ ] **Step 6: Rodar e confirmar que PASSA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: os 7 testes de `PreviaDedupCalculadorTest` passam.

- [ ] **Step 7: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add worker-java/src/br/com/lcsistemas/syspdv/unificador worker-java/test/br/com/lcsistemas/syspdv/unificador
git commit -m "feat(unificador): previa de dedup com amostra dos pares por nome"
```

---

### Task 7: Rota de inspeção

Amarra tudo: sobe o container, restaura os dumps, inspeciona, propõe e devolve JSON.

**Files:**
- Create: `.../unificador/UnificadorInspecao.java`
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java` (uma linha de rota)
- Test: `worker-java/test/br/com/lcsistemas/syspdv/unificador/UnificadorInspecaoTest.java`

**Interfaces:**
- Consumes: `GerenciadorMysqlDump`, `InspetorDump`, `AlocadorEmpresa`,
  `PreviaDedupCalculador`, `DumpInspecionado`, `AlocacaoProposta`, `PreviaDedup`, `ParDedup`
- Produces:
  - `static String montarJson(String jobId, DumpInspecionado matriz, List<DumpInspecionado> filiais, List<PreviaDedup> previas, List<AlocacaoProposta> alocacao)`
  - `UnificadorInspecao` como `HttpHandler` em `POST /api/unificar/inspecionar`

- [ ] **Step 1: Escrever o teste que falha**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/UnificadorInspecaoTest.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;
import br.com.lcsistemas.syspdv.unificador.modelo.ParDedup;
import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnificadorInspecaoTest {

    private static DumpInspecionado matriz() {
        return new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Arrays.asList(
                        new EmpresaEncontrada(1, "MDV COMERCIAL LTDA", "16.595.887/0001-48",
                                47980, 23510, 509293, 4775, 100000),
                        new EmpresaEncontrada(2, "MDV COMERCIAL LTDA", "16.595.887/0002-29",
                                0, 0, 0, 0, 0)),
                Arrays.asList(
                        new LocalEstoqueEncontrado(1, 1, "LOJA", true),
                        new LocalEstoqueEncontrado(2, 1, "FILIAL", false),
                        new LocalEstoqueEncontrado(3, 2, "LOJA", true)));
    }

    private static DumpInspecionado filial() {
        return new DumpInspecionado("filial", "f1", "loja2.sql",
                Collections.singletonList(
                        new EmpresaEncontrada(1, "LOJA 2", "16.595.887/0003-00",
                                2681, 2670, 2045, 182, 5000)),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));
    }

    private static PreviaDedup previa() {
        return new PreviaDedup(1663, 317, 701, 67, 15, 29, 28,
                Collections.singletonList(new ParDedup("nome", 11, "SERROTE", 2)));
    }

    private static JsonNode montar() throws Exception {
        List<DumpInspecionado> filiais  = Collections.singletonList(filial());
        List<AlocacaoProposta> alocacao = AlocadorEmpresa.propor(matriz(), filiais);
        String json = UnificadorInspecao.montarJson("abc12345", matriz(), filiais,
                Collections.singletonList(previa()), alocacao);
        return new ObjectMapper().readTree(json);
    }

    @Test
    void json_traz_job_e_status_aguardando() throws Exception {
        JsonNode raiz = montar();
        assertEquals("abc12345", raiz.get("jobId").asText());
        assertEquals("aguardando_confirmacao", raiz.get("status").asText());
    }

    @Test
    void json_classifica_as_empresas_da_matriz() throws Exception {
        JsonNode empresas = montar().get("matriz").get("empresas");

        assertEquals(2, empresas.size());
        assertEquals("EM_USO", empresas.get(0).get("estado").asText());
        assertEquals(685558, empresas.get(0).get("totalMovimento").asLong());
        assertEquals("CADASTRADA_VAZIA", empresas.get(1).get("estado").asText());
    }

    @Test
    void json_propoe_empresa_dois_com_o_local_tres() throws Exception {
        JsonNode a = montar().get("alocacao").get(0);

        assertEquals("f1", a.get("schemaFilial").asText());
        assertEquals(2, a.get("idEmpresa").asInt());
        assertEquals(3, a.get("idLocalEstoque").asInt());
        assertFalse(a.get("criarEmpresa").asBoolean());
        assertFalse(a.get("criarLocal").asBoolean());
    }

    @Test
    void json_traz_a_previa_de_dedup_da_filial() throws Exception {
        JsonNode p = montar().get("filiais").get(0).get("previaDedup");

        assertEquals(1663, p.get("produtoPorBarras").asLong());
        assertEquals(317,  p.get("produtoSoPorNome").asLong());
        assertEquals(701,  p.get("produtoNovo").asLong());
        assertEquals("SERROTE", p.get("amostraNome").get(0).get("nomeOrigem").asText());
    }

    @Test
    void json_lista_os_locais_de_estoque_com_ativo() throws Exception {
        JsonNode locais = montar().get("matriz").get("locaisEstoque");

        assertEquals(3, locais.size());
        assertTrue(locais.get(0).get("ativo").asBoolean());
        assertFalse(locais.get(1).get("ativo").asBoolean());
        assertEquals(2, locais.get(2).get("idEmpresa").asInt());
    }
}
```

- [ ] **Step 2: Rodar e confirmar que FALHA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: erro de compilação — `cannot find symbol: class UnificadorInspecao`.

- [ ] **Step 3: Implementar**

`.../unificador/UnificadorInspecao.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;
import br.com.lcsistemas.syspdv.unificador.modelo.ParDedup;
import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.List;

/**
 * Etapa 1 do unificador: descreve os dumps e propõe a alocação.
 *
 * A serialização fica separada do transporte para poder ser testada sem HTTP e sem
 * Docker — é o contrato que a tela consome.
 */
public final class UnificadorInspecao {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Quantos pares "casaria só por nome" mostrar ao operador. */
    public static final int LIMITE_AMOSTRA = 20;

    private UnificadorInspecao() {}

    public static String montarJson(String jobId, DumpInspecionado matriz,
                                    List<DumpInspecionado> filiais,
                                    List<PreviaDedup> previas,
                                    List<AlocacaoProposta> alocacao) throws IOException {
        ObjectNode raiz = JSON.createObjectNode();
        raiz.put("jobId", jobId);
        raiz.put("status", "aguardando_confirmacao");
        raiz.set("matriz", dumpParaJson(matriz));

        ArrayNode arrFiliais = raiz.putArray("filiais");
        for (int i = 0; i < filiais.size(); i++) {
            ObjectNode n = dumpParaJson(filiais.get(i));
            n.set("previaDedup", previaParaJson(previas.get(i)));
            arrFiliais.add(n);
        }

        ArrayNode arrAloc = raiz.putArray("alocacao");
        for (AlocacaoProposta a : alocacao) {
            ObjectNode n = arrAloc.addObject();
            n.put("schemaFilial", a.getSchemaFilial());
            n.put("idEmpresa",    a.getIdEmpresa());
            if (a.getIdLocalEstoque() == null) n.putNull("idLocalEstoque");
            else n.put("idLocalEstoque", a.getIdLocalEstoque().intValue());
            n.put("criarEmpresa", a.isCriarEmpresa());
            n.put("criarLocal",   a.isCriarLocal());
            n.put("motivo",       a.getMotivo());
        }
        return JSON.writerWithDefaultPrettyPrinter().writeValueAsString(raiz);
    }

    private static ObjectNode dumpParaJson(DumpInspecionado d) {
        ObjectNode n = JSON.createObjectNode();
        n.put("papel",   d.getPapel());
        n.put("schema",  d.getSchema());
        n.put("arquivo", d.getArquivo());

        ArrayNode emp = n.putArray("empresas");
        for (EmpresaEncontrada e : d.getEmpresas()) {
            ObjectNode x = emp.addObject();
            x.put("id",             e.getId());
            x.put("razaoSocial",    e.getRazaoSocial());
            x.put("cnpj",           e.getCnpj());
            x.put("estado",         e.getEstado().name());
            x.put("produtos",       e.getProdutos());
            x.put("saldos",         e.getSaldos());
            x.put("receber",        e.getReceber());
            x.put("pagar",          e.getPagar());
            x.put("vendas",         e.getVendas());
            x.put("totalMovimento", e.getTotalMovimento());
        }

        ArrayNode loc = n.putArray("locaisEstoque");
        for (LocalEstoqueEncontrado l : d.getLocais()) {
            ObjectNode x = loc.addObject();
            x.put("id",        l.getId());
            x.put("idEmpresa", l.getIdEmpresa());
            x.put("nome",      l.getNome());
            x.put("ativo",     l.isAtivo());
        }
        return n;
    }

    private static ObjectNode previaParaJson(PreviaDedup p) {
        ObjectNode n = JSON.createObjectNode();
        n.put("produtoPorBarras",       p.getProdutoPorBarras());
        n.put("produtoSoPorNome",       p.getProdutoSoPorNome());
        n.put("produtoNovo",            p.getProdutoNovo());
        n.put("clientePorDocumento",    p.getClientePorDocumento());
        n.put("clienteNovo",            p.getClienteNovo());
        n.put("fornecedorPorDocumento", p.getFornecedorPorDocumento());
        n.put("fornecedorNovo",         p.getFornecedorNovo());

        ArrayNode arr = n.putArray("amostraNome");
        for (ParDedup par : p.getAmostraNome()) {
            ObjectNode x = arr.addObject();
            x.put("idOrigem",   par.getIdOrigem());
            x.put("nomeOrigem", par.getNomeOrigem());
            x.put("idDestino",  par.getIdDestino());
        }
        return n;
    }
}
```

- [ ] **Step 4: Rodar e confirmar que PASSA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: os 5 testes de `UnificadorInspecaoTest` passam.

- [ ] **Step 5: Ligar a rota HTTP**

Em `AppWorker.java`, junto das outras chamadas `server.createContext(...)` (linhas 87-96),
acrescentar:

```java
        server.createContext("/api/unificar/inspecionar", new UnificarInspecionarHandler());
```

E acrescentar a classe interna, seguindo o padrão dos handlers existentes do arquivo.
O handler recebe os arquivos já enviados por `/api/chunk` + `/api/finalize`, sobe o
container, restaura os schemas e responde o JSON de `UnificadorInspecao.montarJson`:

```java
    /** POST /api/unificar/inspecionar — etapa 1 do unificador de empresas. */
    static class UnificarInspecionarHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 204, ""); return; }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod()))   { respond(ex, 405, err("Use POST")); return; }

            br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback log =
                    msg -> System.out.println("[Unificador] " + msg);

            if (!br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump.dockerDisponivel(log)) {
                respond(ex, 503, err("Docker indisponivel: o unificador precisa dele para "
                        + "restaurar os dumps num banco temporario."));
                return;
            }

            try {
                com.fasterxml.jackson.databind.JsonNode body = JSON.readTree(ex.getRequestBody());

                String jobId = body.path("jobId").asText("");
                if (jobId.isEmpty()) { respond(ex, 400, err("jobId obrigatorio")); return; }

                java.util.List<String> arquivos = new java.util.ArrayList<>();
                for (com.fasterxml.jackson.databind.JsonNode n : body.path("arquivos")) {
                    arquivos.add(n.asText());
                }
                if (arquivos.size() < 2) {
                    respond(ex, 400, err("Envie a matriz e ao menos uma filial."));
                    return;
                }

                respond(ex, 200, br.com.lcsistemas.syspdv.unificador.UnificadorRunner
                        .inspecionar(jobId, arquivos, log));
            } catch (Exception e) {
                respond(ex, 500, err("Falha na inspecao: " + e.getMessage()));
            }
        }
    }
```

Os helpers usados já existem em `AppWorker.java`: `JSON` (linha 47),
`addCors(HttpExchange)` (1875), `respond(HttpExchange, int, String)` (1881) e
`err(String)` (1893). O padrão de leitura do corpo JSON é
`JSON.readTree(ex.getRequestBody())`, como nos handlers das linhas 595 e 978.
`UnificadorRunner.inspecionar` é a classe da Task 8.

- [ ] **Step 6: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add worker-java/src/br/com/lcsistemas/syspdv/unificador worker-java/test/br/com/lcsistemas/syspdv/unificador worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java
git commit -m "feat(unificador): contrato JSON da inspecao e rota HTTP"
```

---

### Task 8: Orquestrador da inspeção

O que liga container, restauração, inspeção e proposta.

**Files:**
- Create: `.../unificador/UnificadorRunner.java`
- Test: `worker-java/test/br/com/lcsistemas/syspdv/unificador/UnificadorRunnerTest.java`

**Interfaces:**
- Consumes: `GerenciadorMysqlDump`, `InspetorDump`, `PreviaDedupCalculador`,
  `AlocadorEmpresa`, `UnificadorInspecao`
- Produces:
  - `static String nomeSchema(int indice)` — `"matriz"` para 0, `"f1"`, `"f2"`… acima
  - `static String inspecionar(String jobId, List<String> caminhosArquivos, LogCallback log)`
    — o primeiro caminho é a matriz; os demais são filiais, na ordem

- [ ] **Step 1: Escrever o teste que falha**

Criar `worker-java/test/br/com/lcsistemas/syspdv/unificador/UnificadorRunnerTest.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnificadorRunnerTest {

    @Test
    void o_primeiro_arquivo_e_sempre_a_matriz() {
        assertEquals("matriz", UnificadorRunner.nomeSchema(0));
    }

    @Test
    void as_filiais_sao_numeradas_a_partir_de_um() {
        assertEquals("f1", UnificadorRunner.nomeSchema(1));
        assertEquals("f2", UnificadorRunner.nomeSchema(2));
        assertEquals("f5", UnificadorRunner.nomeSchema(5));
    }
}
```

- [ ] **Step 2: Rodar e confirmar que FALHA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: erro de compilação — `cannot find symbol: class UnificadorRunner`.

- [ ] **Step 3: Implementar**

`.../unificador/UnificadorRunner.java`:

```java
package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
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

            try (Connection conn = DriverManager.getConnection(url, "root", "root")) {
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
```

- [ ] **Step 4: Rodar e confirmar que PASSA**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: toda a suíte verde. Os getters usados são os reais de `MigracaoConfig.java`:
`getMysqlOrigemHost()` (linha 177) e `getMysqlOrigemPorta()` (linha 180) — os mesmos
campos que `prepararInstancia` preenche ao subir o container.

- [ ] **Step 5: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add worker-java/src/br/com/lcsistemas/syspdv/unificador worker-java/test/br/com/lcsistemas/syspdv/unificador
git commit -m "feat(unificador): orquestrador da inspecao com container por job"
```

---

### Task 9: Modo "Unificar empresas" no assistente

O que torna a função visível e testável no site.

**Files:**
- Modify: `portal/src/lib/sistemasCatalogados.ts:379` (entrada `lcsistemas`)
- Modify: `portal/src/app/_assistente/AssistenteMigracao.tsx`
- Modify: `portal/src/app/_assistente/assistente.css`

**Interfaces:**
- Consumes: o JSON de `/api/unificar/inspecionar`
- Produces: fluxo `ETAPAS_UNIFICAR` no assistente, seguindo o padrão de `ETAPAS_EXCEL`

- [ ] **Step 1: Declarar o terceiro fluxo de etapas**

Em `AssistenteMigracao.tsx`, junto das linhas 35-36:

```ts
const ETAPAS_BANCO = ["Sistema", "Empresa", "Arquivo", "Tabelas", "Revisão", "Migração"];
const ETAPAS_EXCEL = ["Sistema", "Empresa", "Planilhas", "Mapeamento", "Revisão", "Importação"];
const ETAPAS_UNIFICAR = ["Sistema", "Bancos", "Alocação", "Tabelas", "Revisão", "Unificação"];
```

**Por que a ordem muda:** a alocação só existe depois de inspecionar os dumps, então
ela vem *depois* do upload, e não na posição da etapa "Empresa".

- [ ] **Step 2: Selecionar o fluxo pelo modo**

Em `AssistenteMigracao.tsx`, junto das linhas 105-106, trocar:

```ts
  const isExcel = sistema === "excel";
  const etapas = isExcel ? ETAPAS_EXCEL : ETAPAS_BANCO;
```

por:

```ts
  const isExcel = sistema === "excel";
  const [modoLc, setModoLc] = useState<"migrar" | "unificar">("migrar");
  const isUnificar = sistema === "lcsistemas" && modoLc === "unificar";
  const etapas = isUnificar ? ETAPAS_UNIFICAR : isExcel ? ETAPAS_EXCEL : ETAPAS_BANCO;
```

- [ ] **Step 3: Oferecer o modo ao escolher LC Sistemas**

Em `AssistenteMigracao.tsx`, dentro da ETAPA 1 (por volta da linha 619, onde hoje
aparece o aviso "Mapeado — … ainda não está no migrador automático"), acrescentar
**abaixo** desse aviso:

```tsx
{sistema === "lcsistemas" && (
  <div className="lcw-modos">
    <h3>O que você quer fazer com este banco?</h3>
    <label className={modoLc === "migrar" ? "lcw-modo lcw-modo-on" : "lcw-modo"}>
      <input type="radio" name="modoLc" value="migrar"
             checked={modoLc === "migrar"}
             onChange={() => setModoLc("migrar")} />
      <span><b>Migração simples</b> — trazer este banco para um LC novo.</span>
    </label>
    <label className={modoLc === "unificar" ? "lcw-modo lcw-modo-on" : "lcw-modo"}>
      <input type="radio" name="modoLc" value="unificar"
             checked={modoLc === "unificar"}
             onChange={() => setModoLc("unificar")} />
      <span><b>Unificar empresas</b> — juntar a matriz e as filiais num banco só,
            com cadastro unificado e estoque e financeiro separados por empresa.</span>
    </label>
  </div>
)}
```

- [ ] **Step 4: Estilizar os modos**

Em `assistente.css`, no fim do arquivo:

```css
/* ─── Modos de operação do LC Sistemas (migrar / unificar) ─────────────── */
.lcw .lcw-modos          { margin-top: 14px; display: grid; gap: 8px; }
.lcw .lcw-modos h3       { font-size: 14px; margin: 0 0 4px; font-weight: 600; }
.lcw .lcw-modo           { display: flex; gap: 10px; align-items: flex-start;
                           padding: 12px; border: 1px solid var(--border);
                           border-radius: 10px; cursor: pointer; }
.lcw .lcw-modo:hover     { border-color: var(--lc-purple); }
.lcw .lcw-modo-on        { border-color: var(--lc-purple);
                           background: var(--lc-purple-100); }
.lcw .lcw-modo span      { font-size: 13px; line-height: 1.45; }
```

As variáveis usadas são as que já existem no topo de `assistente.css`:
`--lc-purple` (#6e3fa6), `--lc-purple-100` (#f1eafa) e `--border` (#e7e8ee).

- [ ] **Step 5: Marcar o LC Sistemas como implementado**

Em `portal/src/lib/sistemasCatalogados.ts:379`, trocar `status: "mapeado"` por
`status: "ok"` **somente quando o Plano 2 estiver pronto**. Neste plano, mantenha
`"mapeado"` — a inspeção existe, mas a unificação ainda não roda de ponta a ponta.

Deixe registrado no arquivo, junto da entrada:

```ts
  // lcsistemas: vira status "ok" quando o Plano 2 (execução da unificação) entrar.
```

- [ ] **Step 6: Verificar no site**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
cmd //c START_ALL.bat
```

Abrir o assistente, buscar "lc", escolher **LC Sistemas** e confirmar:
1. os dois modos aparecem abaixo do aviso "Mapeado";
2. ao marcar **Unificar empresas**, a trilha de etapas muda para
   `Sistema · Bancos · Alocação · Tabelas · Revisão · Unificação`;
3. ao voltar para **Migração simples**, a trilha volta ao normal.

**Não faça `next build` com o dev server no ar** — isso corrompe o `.next` e a página
fica sem estilo.

- [ ] **Step 7: Commit**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git add portal/src/app/_assistente/AssistenteMigracao.tsx portal/src/app/_assistente/assistente.css portal/src/lib/sistemasCatalogados.ts
git commit -m "feat(portal): modo Unificar empresas na selecao do LC Sistemas"
```

---

## Verificação final

- [ ] **Suíte completa verde**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java" && cmd //c run-tests.bat
```

Esperado: 0 falhas, 0 pulados. Testes pulados significam que faltou o MySQL de teste.

- [ ] **Isolamento preservado**

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local"
git diff --stat HEAD~9 -- worker-java/src/br/com/lcsistemas/gdoor worker-java/src/br/com/lcsistemas/host_hotline
```

Esperado: nenhuma linha. Os únicos arquivos tocados fora de `unificador/` são
`RegistroSistemas.java`, `GerenciadorMysqlDump.java` e `AppWorker.java`.

- [ ] **Nenhum schema sobrou no MySQL da máquina**

```bash
"C:/Program Files/MySQL/MySQL Server 5.5/bin/mysql.exe" -uroot -p123456 -N -e \
  "SELECT schema_name FROM information_schema.schemata WHERE schema_name LIKE 'unitest%' OR schema_name LIKE 'uni_%';"
```

Esperado: nenhuma linha. Os testes limpam o que criam, e a inspeção roda no container.

- [ ] **Nenhum container órfão**

```bash
docker ps -a --filter "label=migrador-job" --format "{{.Names}}"
```

Esperado: nenhuma linha após um job concluído.

- [ ] **Não fazer push.** O deploy é por push; a entrega deste plano são os commits locais.
