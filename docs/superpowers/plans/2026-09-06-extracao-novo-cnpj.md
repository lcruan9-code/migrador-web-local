# Extração para novo CNPJ — plano de implementação

> **Para quem executa:** use `superpowers:subagent-driven-development` ou
> `superpowers:executing-plans`, tarefa a tarefa. Os passos usam `- [ ]` para acompanhar.

**Objetivo:** terceira opção do LC Sistemas que sanea um banco LC — cadastro, estoque
e financeiro em aberto — e entrega um `.zip` pronto para começar noutro CNPJ.

**Arquitetura:** pacote `syspdv/extracao/`, espelhando o desenho do unificador (steps
em transação própria, conferência antes do commit, executor que orquestra container →
steps → exportação → zip). Reusa `GerenciadorMysqlDump`, `Compactador` e o par de
endpoints assíncronos. **Não altera nada do unificador.**

**Stack:** Java 17 sem framework, JUnit 5, MySQL 5.7 em Docker, portal Next.js.

## Restrições globais

- Spec: `docs/superpowers/specs/2026-09-06-extracao-novo-cnpj-design.md`. Gabarito do
  processo manual: `docs/gabaritos/` (o guia de extração e o da unificação).
- **Build:** `cd worker-java && rm -rf bin && cmd //c ".\build.bat"`.
- **Testes:** `cmd //c ".\run-tests.bat"`. O script **sempre** retorna exit 1 — julgue
  pela linha do JUnit. Hoje: **157 successful, 0 failed**. Se o total cair, houve erro
  de compilação nos testes mascarado.
- Antes de commitar: `git checkout -- worker-java/test-sources.txt`.
- Portal: `cd portal && npx tsc --noEmit`. **Nunca** rodar `next build` com o dev no ar.
- **Proibido** apontar teste para o MySQL da porta 3306 desta máquina: é produção com
  bases de clientes reais.
- Todo VARCHAR passa por `fit(...)`; erro por linha com `ctx.guardarAmostraErro(...)`;
  contadores via `ctx.contagem(nome)`.
- 18 tabelas de entrega, nesta ordem: `produto, unidade, categoria, subcategoria,
  fabricante, cst, ncm, cest, grupotributacao, fornecedor, cliente, ajusteestoque,
  estoquesaldo, estoque, receber, pagar, usuario, funcao`.

---

### Task 1: Contexto e descoberta de empresas

**Arquivos:**
- Criar: `worker-java/src/br/com/lcsistemas/syspdv/extracao/ExtracaoContexto.java`
- Criar: `worker-java/src/br/com/lcsistemas/syspdv/extracao/modelo/EmpresaAlvo.java`
- Criar: `worker-java/src/br/com/lcsistemas/syspdv/extracao/PlanoEmpresas.java`
- Criar: `worker-java/test/br/com/lcsistemas/syspdv/extracao/PlanoEmpresasTest.java`

**Interfaces:**
- Consome: nada.
- Produz: `ExtracaoContexto` (mesmos utilitários do `UnificadorContexto`, porém com um
  schema só); `EmpresaAlvo(int idEmpresa, int idLocalEstoque, String colunaEstoque)`;
  `PlanoEmpresas.montar(List<Integer> idsEmpresa) -> List<EmpresaAlvo>`.

`PlanoEmpresas` é lógica pura, por isso testável sem banco. Regra: empresa N usa local
N; a empresa 1 usa a coluna `estoque`, as demais usam `estoque{N}`.

- [ ] **Passo 1: escrever o teste que falha**

```java
package br.com.lcsistemas.syspdv.extracao;

import org.junit.jupiter.api.Test;
import br.com.lcsistemas.syspdv.extracao.modelo.EmpresaAlvo;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PlanoEmpresasTest {

    @Test
    void empresa_1_usa_a_coluna_estoque_e_o_local_1() {
        List<EmpresaAlvo> plano = PlanoEmpresas.montar(Arrays.asList(1));
        assertEquals(1, plano.size());
        assertEquals(1, plano.get(0).getIdEmpresa());
        assertEquals(1, plano.get(0).getIdLocalEstoque());
        assertEquals("estoque", plano.get(0).getColunaEstoque());
    }

    @Test
    void empresas_seguintes_ganham_coluna_propria_e_local_de_mesmo_numero() {
        List<EmpresaAlvo> plano = PlanoEmpresas.montar(Arrays.asList(1, 2, 3));
        assertEquals("estoque2", plano.get(1).getColunaEstoque());
        assertEquals(2, plano.get(1).getIdLocalEstoque());
        assertEquals("estoque3", plano.get(2).getColunaEstoque());
        assertEquals(3, plano.get(2).getIdLocalEstoque());
    }

    @Test
    void a_ordem_segue_o_id_da_empresa_mesmo_fora_de_ordem_na_entrada() {
        List<EmpresaAlvo> plano = PlanoEmpresas.montar(Arrays.asList(3, 1, 2));
        assertEquals(1, plano.get(0).getIdEmpresa());
        assertEquals(3, plano.get(2).getIdEmpresa());
    }

    @Test
    void banco_sem_empresa_nenhuma_devolve_plano_vazio() {
        assertTrue(PlanoEmpresas.montar(java.util.Collections.<Integer>emptyList()).isEmpty());
    }
}
```

- [ ] **Passo 2: rodar e confirmar que falha**

Rodar: `cd worker-java && cmd //c ".\run-tests.bat"`
Esperado: erro de compilação — `PlanoEmpresas` não existe.

- [ ] **Passo 3: criar `EmpresaAlvo`**

```java
package br.com.lcsistemas.syspdv.extracao.modelo;

/** Uma empresa do banco e para onde o estoque dela vai. */
public class EmpresaAlvo {

    private final int    idEmpresa;
    private final int    idLocalEstoque;
    private final String colunaEstoque;

    public EmpresaAlvo(int idEmpresa, int idLocalEstoque, String colunaEstoque) {
        this.idEmpresa      = idEmpresa;
        this.idLocalEstoque = idLocalEstoque;
        this.colunaEstoque  = colunaEstoque;
    }

    public int    getIdEmpresa()      { return idEmpresa; }
    public int    getIdLocalEstoque() { return idLocalEstoque; }

    /**
     * Coluna de produto que guarda o saldo desta empresa durante a extração.
     * A empresa 1 usa a coluna real {@code estoque}; as demais usam uma coluna de
     * trabalho ({@code estoque2}, {@code estoque3}…) que é criada e removida dentro
     * do EstoqueStep — não sai no arquivo entregue.
     */
    public String getColunaEstoque()  { return colunaEstoque; }

    @Override public String toString() {
        return "empresa " + idEmpresa + " -> local " + idLocalEstoque + " (" + colunaEstoque + ")";
    }
}
```

- [ ] **Passo 4: criar `PlanoEmpresas`**

```java
package br.com.lcsistemas.syspdv.extracao;

import br.com.lcsistemas.syspdv.extracao.modelo.EmpresaAlvo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Decide, para cada empresa do banco, qual local de estoque e qual coluna usar.
 *
 * O banco de saída é NORMALIZADO: empresa N passa a usar o local N. Isto difere do
 * unificador de propósito — lá o destino é um banco vivo cuja numeração precisa ser
 * respeitada (na MDV a empresa 2 usava o local 3), enquanto aqui o destino é um banco
 * novo, onde normalizar é o resultado desejado.
 *
 * Lógica pura: sem banco, para poder ser testada sozinha.
 */
public final class PlanoEmpresas {

    private PlanoEmpresas() {}

    public static List<EmpresaAlvo> montar(List<Integer> idsEmpresa) {
        List<EmpresaAlvo> plano = new ArrayList<EmpresaAlvo>();
        if (idsEmpresa == null || idsEmpresa.isEmpty()) return plano;

        List<Integer> ordenados = new ArrayList<Integer>(idsEmpresa);
        Collections.sort(ordenados);

        for (Integer id : ordenados) {
            int n = id.intValue();
            plano.add(new EmpresaAlvo(n, n, n == 1 ? "estoque" : "estoque" + n));
        }
        return plano;
    }
}
```

- [ ] **Passo 5: criar `ExtracaoContexto`**

Copie `unificador/step/UnificadorContexto.java` e adapte: um único `schema` (sem
matriz/filial), sem `idEmpresaDestino`/`idLocalEstoque` (quem manda é o `EmpresaAlvo`
de cada volta), mantendo `getConn()`, `quer(String)`, `log(String)`, `contagem(String)`
e `guardarAmostraErro(String, String)` com as mesmas assinaturas.

- [ ] **Passo 6: rodar os testes**

Rodar: `cd worker-java && rm -rf bin && cmd //c ".\build.bat" && cmd //c ".\run-tests.bat"`
Esperado: **161 successful, 0 failed** (157 + 4 novos).

- [ ] **Passo 7: commitar**

```bash
git checkout -- worker-java/test-sources.txt
git add worker-java/src/br/com/lcsistemas/syspdv/extracao worker-java/test/br/com/lcsistemas/syspdv/extracao
git commit -m "feat(extracao): contexto e plano de empresas"
```

---

### Task 2: Base dos steps e PreparoStep

**Arquivos:**
- Criar: `extracao/step/ExtracaoStep.java`, `extracao/step/StepExtracaoBase.java`
- Criar: `extracao/step/PreparoStep.java`
- Criar: `test/.../extracao/step/StepExtracaoBaseTest.java`

**Interfaces:**
- Consome: `ExtracaoContexto` (Task 1).
- Produz: `interface ExtracaoStep { String nome(); void executar(ExtracaoContexto ctx) throws Exception; }`;
  `StepExtracaoBase` com os mesmos utilitários protegidos do `StepUnificacaoBase`
  (`tabela`, `executar`, `umNumero`, `umValor`, `temColuna`, `exigir`, `exigirIgual`,
  `exigirValorIgual`, `exigirDinheiroIgual`) e mais `carimbo()`.

`PreparoStep` remove os dois triggers e carimba o produto.

- [ ] **Passo 1: escrever o teste que falha**

```java
package br.com.lcsistemas.syspdv.extracao.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StepExtracaoBaseTest {

    @Test
    void o_carimbo_diz_o_que_foi_feito_e_quando() {
        String c = StepExtracaoBase.carimbo();
        assertTrue(c.startsWith("Extracao de Tabelas: "), "veio: " + c);
        assertTrue(c.length() > "Extracao de Tabelas: ".length(), "sem a data");
    }

    @Test
    void nome_de_tabela_vem_sempre_com_crase_para_nao_colidir_com_palavra_reservada() {
        assertEquals("`lc`.`produto`", StepExtracaoBase.tabela("lc", "produto"));
    }
}
```

- [ ] **Passo 2: rodar e confirmar que falha**

Rodar: `cd worker-java && cmd //c ".\run-tests.bat"` — erro de compilação.

- [ ] **Passo 3: criar `ExtracaoStep` e `StepExtracaoBase`**

```java
package br.com.lcsistemas.syspdv.extracao.step;

public interface ExtracaoStep {
    String nome();
    void executar(br.com.lcsistemas.syspdv.extracao.ExtracaoContexto ctx) throws Exception;
}
```

`StepExtracaoBase`: copie os utilitários de `unificador/step/StepUnificacaoBase.java`
(trocando `UnificadorContexto` por `ExtracaoContexto`) e acrescente:

```java
    /** Marca gravada na obs do produto e dos títulos, para saber de onde vieram. */
    protected static String carimbo() {
        return "Extracao de Tabelas: "
             + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }
```

- [ ] **Passo 4: criar `PreparoStep`**

```java
package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

/**
 * Remove os gatilhos de preço e carimba o produto.
 *
 * Os dois triggers reagem a INSERT/UPDATE em produto para manter a tabela de busca
 * de preço. Durante a extração o produto é reescrito em massa: com eles ligados,
 * cada linha dispara trabalho extra e a operação passa de minutos a horas — e a
 * tabela de busca é reconstruída pelo próprio LC no destino.
 */
public class PreparoStep extends StepExtracaoBase implements ExtracaoStep {

    @Override public String nome() { return "Preparo"; }

    @Override public void executar(ExtracaoContexto ctx) throws Exception {
        String schema = ctx.getSchema();

        for (String trigger : new String[]{ "AtualizaProdutoBuscaPreco", "AdicionaProdutoBuscaPreco" }) {
            executar(ctx, "DROP TRIGGER IF EXISTS " + tabela(schema, trigger));
        }

        int marcados = executar(ctx,
                "UPDATE " + tabela(schema, "produto") + " SET datahora_alteracao = NOW(), "
              + "observacoes = CONCAT(IFNULL(observacoes,''), '\\n', '" + carimbo() + "')");

        ctx.contagem(nome()).somarInseridos(marcados);
        ctx.log("[Preparo] Gatilhos de preco removidos; " + marcados + " produto(s) carimbado(s).");
    }
}
```

- [ ] **Passo 5: rodar os testes**

Esperado: **163 successful, 0 failed**.

- [ ] **Passo 6: commitar**

```bash
git checkout -- worker-java/test-sources.txt
git add worker-java/src/br/com/lcsistemas/syspdv/extracao worker-java/test/br/com/lcsistemas/syspdv/extracao
git commit -m "feat(extracao): base dos steps e preparo"
```

---

### Task 3: EstoqueStep

**Arquivos:**
- Criar: `extracao/step/EstoqueStep.java`
- Criar: `extracao/SaldoPorEmpresa.java` (lógica pura de agregação)
- Criar: `test/.../extracao/SaldoPorEmpresaTest.java`

**Interfaces:**
- Consome: `EmpresaAlvo`, `ExtracaoContexto`, `StepExtracaoBase`.
- Produz: `SaldoPorEmpresa.agregar(List<long[]>) -> Map<Integer,BigDecimal>` — soma por
  produto, descartando quantidade ≤ 0.

O step, por empresa: cria a coluna de trabalho quando não é a 1; preenche do
`estoquesaldo` do local **de origem** daquela empresa; apaga e recria
`ajusteestoque` → `estoque` → `estoquesaldo` com empresa N / local N; normaliza
`localestoque`; **dropa as colunas de trabalho ao final**.

- [ ] **Passo 1: escrever o teste que falha**

```java
package br.com.lcsistemas.syspdv.extracao;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SaldoPorEmpresaTest {

    private static List<Object[]> linhas(Object[]... l) {
        List<Object[]> r = new ArrayList<Object[]>();
        for (Object[] x : l) r.add(x);
        return r;
    }

    @Test
    void soma_quando_o_mesmo_produto_aparece_em_mais_de_um_local() {
        Map<Integer, BigDecimal> m = SaldoPorEmpresa.agregar(linhas(
                new Object[]{ 7, new BigDecimal("10.5000") },
                new Object[]{ 7, new BigDecimal("4.5000") }));
        assertEquals(0, m.get(7).compareTo(new BigDecimal("15.0000")));
    }

    @Test
    void saldo_zero_ou_negativo_fica_de_fora() {
        Map<Integer, BigDecimal> m = SaldoPorEmpresa.agregar(linhas(
                new Object[]{ 1, new BigDecimal("0.0000") },
                new Object[]{ 2, new BigDecimal("-3.0000") },
                new Object[]{ 3, new BigDecimal("1.0000") }));
        assertFalse(m.containsKey(1));
        assertFalse(m.containsKey(2));
        assertTrue(m.containsKey(3));
    }

    @Test
    void soma_em_BigDecimal_nao_perde_centesimo_em_volume() {
        List<Object[]> muitas = new ArrayList<Object[]>();
        for (int i = 0; i < 10000; i++) muitas.add(new Object[]{ 1, new BigDecimal("0.0001") });
        assertEquals(0, SaldoPorEmpresa.agregar(muitas).get(1).compareTo(new BigDecimal("1.0000")));
    }
}
```

- [ ] **Passo 2: rodar e confirmar que falha**

- [ ] **Passo 3: criar `SaldoPorEmpresa`**

```java
package br.com.lcsistemas.syspdv.extracao;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Soma o saldo por produto.
 *
 * Em BigDecimal, não double: somar milhares de quantidades em double acumula erro
 * além da tolerância de 0,0001 que a própria conferência usa — o step passaria a
 * reprovar a si mesmo em bancos grandes.
 */
public final class SaldoPorEmpresa {

    private SaldoPorEmpresa() {}

    /** @param linhas cada item é {@code {idProduto (Integer), quantidade (BigDecimal)}} */
    public static Map<Integer, BigDecimal> agregar(List<Object[]> linhas) {
        Map<Integer, BigDecimal> total = new LinkedHashMap<Integer, BigDecimal>();
        if (linhas == null) return total;

        for (Object[] linha : linhas) {
            Integer id = (Integer) linha[0];
            BigDecimal q = (BigDecimal) linha[1];
            if (id == null || q == null || q.compareTo(BigDecimal.ZERO) <= 0) continue;
            BigDecimal atual = total.get(id);
            total.put(id, atual == null ? q : atual.add(q));
        }
        return total;
    }
}
```

- [ ] **Passo 4: criar `EstoqueStep`**

Estrutura (uma volta por `EmpresaAlvo`, tudo dentro da transação do step):

1. Se `getColunaEstoque()` != `"estoque"`: `ALTER TABLE produto ADD COLUMN <col> DECIMAL(18,4) NULL`.
2. `UPDATE produto SET <col> = 0`.
3. Preencher `<col>` a partir do `estoquesaldo` daquela empresa, somando por produto
   (use `SaldoPorEmpresa.agregar` sobre o `ResultSet`, e grave com `PreparedStatement`
   em lote de 1000).
4. `UPDATE produto SET <col> = 0 WHERE <col> < 0`.
5. `DELETE FROM ajusteestoque WHERE id_empresa = N`, idem `estoque` e `estoquesaldo`.
6. `INSERT INTO ajusteestoque (...) SELECT N, 13, <local>, 1, id, 0, <col>, 0.000, <col>, NOW(), '<carimbo>', 'AEC' FROM produto WHERE <col> > 0 AND tipo_produto = 'PRODUTO'`.
7. `INSERT INTO estoque (...) SELECT a.id_empresa, a.id_naturezaoperacao, a.id_localestoque, a.id, a.id_produto, 0, a.diferenca, a.data_hora, 'E', 'AE', 'AJUSTE DE ESTOQUE RAPIDO', 'AJUSTE DE ESTOQUE RAPIDO' FROM ajusteestoque a WHERE a.id_empresa = N AND a.obs = '<carimbo>'`.
8. `INSERT INTO estoquesaldo (...) SELECT N, id, <local>, <col>, NOW() FROM produto WHERE <col> > 0 AND tipo_produto = 'PRODUTO'`.
9. Conferir: `exigirIgual` entre a contagem do passo 3 e as linhas gravadas em
   `estoquesaldo`; `exigirValorIgual` entre a soma de `<col>` e a soma gravada.
10. Normalizar `localestoque`: garantir que existe o local N com `id_empresa = N`
    (`INSERT ... ON DUPLICATE KEY UPDATE id_empresa = N`).
11. Ao final de todas as empresas: `ALTER TABLE produto DROP COLUMN <col>` para cada
    coluna de trabalho criada — **exceto `estoque`**, que é coluna real.

- [ ] **Passo 5: rodar os testes**

Esperado: **166 successful, 0 failed**.

- [ ] **Passo 6: commitar**

```bash
git checkout -- worker-java/test-sources.txt
git add worker-java/src/br/com/lcsistemas/syspdv/extracao worker-java/test/br/com/lcsistemas/syspdv/extracao
git commit -m "feat(extracao): estoque por empresa, coluna de trabalho removida ao fim"
```

---

### Task 4: ReceberStep e PagarStep

**Arquivos:**
- Criar: `extracao/step/ReceberStep.java`, `extracao/step/PagarStep.java`
- Criar: `test/.../extracao/step/TitulosSqlTest.java`

**Interfaces:**
- Consome: `ExtracaoContexto`, `StepExtracaoBase`.
- Produz: `ReceberStep`/`PagarStep` implementando `ExtracaoStep`; e, em
  `StepExtracaoBase`, `protected static final int ID_PLANOCONTAS_RECEBER = 29;` e
  `ID_PLANOCONTAS_PAGAR = 109;`.

**A ordem dentro do UPDATE importa:** o `documento` original é copiado para
`n_documento` (receber) ou para a obs (pagar) **antes** de virar `'00'`. Um único
UPDATE com as duas atribuições resolve, porque o MySQL avalia o lado direito com os
valores anteriores — mas o teste abaixo trava isso.

- [ ] **Passo 1: escrever o teste que falha**

```java
package br.com.lcsistemas.syspdv.extracao.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TitulosSqlTest {

    @Test
    void receber_salva_o_documento_original_antes_de_zera_lo() {
        String sql = ReceberStep.sqlAjuste("lc", "CARIMBO");
        int posNDoc = sql.indexOf("n_documento");
        int posZera = sql.indexOf("documento = '00'");
        assertTrue(posNDoc >= 0 && posZera >= 0, "SQL incompleto: " + sql);
        assertTrue(posNDoc < posZera,
                "n_documento tem que receber o documento ANTES de ele virar '00'");
    }

    @Test
    void receber_usa_o_plano_de_contas_de_vendas() {
        assertTrue(ReceberStep.sqlAjuste("lc", "C").contains("id_planocontas = 29"));
    }

    @Test
    void pagar_usa_o_plano_de_contas_de_compras_e_guarda_documento_na_obs() {
        String sql = PagarStep.sqlAjuste("lc", "C");
        assertTrue(sql.contains("id_planocontas = 109"));
        assertTrue(sql.indexOf("Documento: ") < sql.indexOf("documento = '00'"),
                "o documento tem que ir para a obs antes de ser zerado");
    }
}
```

- [ ] **Passo 2: rodar e confirmar que falha**

- [ ] **Passo 3: implementar os dois steps**

Cada um expõe `static String sqlAjuste(String schema, String carimbo)` (para o teste
acima) e, no `executar`:

1. `DELETE FROM receber WHERE status <> 'CA'` e `DELETE FROM receber WHERE tipo = 'CC'`
   (no pagar: `tipo = 'PC'`). **Não** existe `DELETE ... WHERE id_empresa = 2`: todas as
   empresas são preservadas.
2. Rodar `sqlAjuste(...)`.
3. Renumerar: `SET @c = 0; UPDATE receber SET id = @c := @c + 1 ORDER BY id;` e
   `ALTER TABLE receber AUTO_INCREMENT = 1;`.
4. Conferir: nenhum título fora de `'CA'`; nenhum `documento <> '00'`; nenhum órfão
   (`id_cliente` sem cliente / `id_fornecedor` sem fornecedor).

`ReceberStep.sqlAjuste` devolve:

```sql
UPDATE `<schema>`.`receber` SET
  tipo = 'FD',
  n_documento = documento,
  documento = '00',
  id_cobrador = 0, id_vendedor = 0, id_operador = 0,
  id_planocontas = 29, id_contamovimento = 1,
  obs = CONCAT(IFNULL(obs,''), '\n', '<carimbo>')
```

`PagarStep.sqlAjuste`:

```sql
UPDATE `<schema>`.`pagar` SET
  tipo = 'FP',
  id_planocontas = 109, id_contamovimento = 1,
  obs = CONCAT(IFNULL(obs,''), '\nDocumento: ', IFNULL(documento,''),
               '\nNF-e: ', IFNULL(numero_nf,''), '\n', '<carimbo>'),
  documento = '00'
```

- [ ] **Passo 4: rodar os testes**

Esperado: **169 successful, 0 failed**.

- [ ] **Passo 5: commitar**

```bash
git checkout -- worker-java/test-sources.txt
git add worker-java/src/br/com/lcsistemas/syspdv/extracao worker-java/test/br/com/lcsistemas/syspdv/extracao
git commit -m "feat(extracao): receber e pagar em aberto, documento preservado antes de zerar"
```

---

### Task 5: TributacaoStep e ConferenciaStep

**Arquivos:**
- Criar: `extracao/step/TributacaoStep.java`, `extracao/step/ConferenciaStep.java`
- Criar: `test/.../extracao/step/CfopPorCstTest.java`

**Interfaces:**
- Consome: `ExtracaoContexto`, `StepExtracaoBase`.
- Produz: `TributacaoStep.cfopDe(int idCst) -> int`; `ConferenciaStep` implementando
  `ExtracaoStep`.

- [ ] **Passo 1: escrever o teste que falha**

```java
package br.com.lcsistemas.syspdv.extracao.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CfopPorCstTest {

    @Test
    void cst_de_substituicao_tributaria_usa_cfop_355() {
        assertEquals(355, TributacaoStep.cfopDe(10));
        assertEquals(355, TributacaoStep.cfopDe(21));
    }

    @Test
    void qualquer_outro_cst_cai_no_cfop_padrao_289() {
        assertEquals(289, TributacaoStep.cfopDe(0));
        assertEquals(289, TributacaoStep.cfopDe(14));
        assertEquals(289, TributacaoStep.cfopDe(999));
    }
}
```

- [ ] **Passo 2: rodar e confirmar que falha**

- [ ] **Passo 3: implementar `TributacaoStep`**

```java
    /**
     * CFOP a partir do CST. Os CSTs 10 e 21 são de substituição tributária e pedem
     * o CFOP 355; o resto usa o padrão 289 (CFOP 5102).
     */
    public static int cfopDe(int idCst) {
        return (idCst == 10 || idCst == 21) ? 355 : 289;
    }
```

E no `executar`, na ordem do guia:

1. `UPDATE produto p INNER JOIN grupotributacao g ON p.id_grupotributacao = g.id SET`
   os campos de tributação, cada um com `IFNULL(g.<campo>, '<padrão>')` — CFOP 289,
   CST 15, NCM 1, CEST 1, PIS/COFINS `'07'`, IPI `'53'`, gênero `'00'`, origem `'0'`,
   alíquotas `'0.0000'`.
2. `UPDATE produto SET trib_pissaida = '07' WHERE trib_pissaida = ''`.
3. `UPDATE produto SET trib_cofinssaida = trib_pissaida`.
4. `UPDATE produto SET id_cst = 14 WHERE id_cst = 1`.
5. `UPDATE produto SET id_cfop = CASE id_cst WHEN 10 THEN 355 WHEN 21 THEN 355 ELSE 289 END WHERE id_cst IS NOT NULL`.
6. Conferir: `exigirIgual(0, ...)` para produto cujo `id_grupotributacao` não existe
   em `grupotributacao`.

- [ ] **Passo 4: implementar `ConferenciaStep`**

Só leitura, com as travas da spec: soma de `estoquesaldo` por empresa igual à apurada
no EstoqueStep; nenhum título fora de `'CA'`; nenhum `documento <> '00'`; nenhum
produto com grupo inexistente; nenhum órfão; e **nenhuma coluna `estoque2`…** restante
(`temColuna(ctx, schema, "produto", "estoque2")` deve ser `false`).

- [ ] **Passo 5: rodar os testes**

Esperado: **171 successful, 0 failed**.

- [ ] **Passo 6: commitar**

```bash
git checkout -- worker-java/test-sources.txt
git add worker-java/src/br/com/lcsistemas/syspdv/extracao worker-java/test/br/com/lcsistemas/syspdv/extracao
git commit -m "feat(extracao): tributacao e conferencia final"
```

---

### Task 6: Executor

**Arquivos:**
- Criar: `extracao/ExtracaoExecutor.java`, `extracao/modelo/ResultadoExtracao.java`
- Criar: `test/.../extracao/ExtracaoExecutorTest.java`

**Interfaces:**
- Consome: todos os steps, `GerenciadorMysqlDump`, `Compactador`.
- Produz:
  `ExtracaoExecutor.executar(String jobId, String caminhoSql, Set<String> tabelas, File saida, LogCallback log) -> ResultadoExtracao`;
  `ExtracaoExecutor.TABELAS_ENTREGA` (as 18);
  `ResultadoExtracao` com `getJobId()`, `getCaminhoArquivo()`, `getTamanhoBytes()`,
  `getSteps()`.

- [ ] **Passo 1: escrever o teste que falha**

```java
package br.com.lcsistemas.syspdv.extracao;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ExtracaoExecutorTest {

    @Test
    void entrega_as_dezoito_tabelas_combinadas_com_o_setor() {
        List<String> t = ExtracaoExecutor.TABELAS_ENTREGA;
        assertEquals(18, t.size());
        for (String esperada : new String[]{
                "produto","unidade","categoria","subcategoria","fabricante",
                "cst","ncm","cest","grupotributacao","fornecedor","cliente",
                "ajusteestoque","estoquesaldo","estoque","receber","pagar",
                "usuario","funcao" }) {
            assertTrue(t.contains(esperada), "faltou " + esperada);
        }
    }

    @Test
    void os_steps_rodam_na_ordem_do_gabarito() {
        List<String> nomes = ExtracaoExecutor.nomesDosSteps();
        assertEquals(java.util.Arrays.asList(
                "Preparo", "Estoque", "Receber", "Pagar", "Tributacao", "Conferencia"), nomes);
    }
}
```

- [ ] **Passo 2: rodar e confirmar que falha**

- [ ] **Passo 3: implementar**

`executar(...)` faz, nesta ordem: sobe o container com
`prepararInstancia(config, null, log)`; `restaurarEm("lc", new File(caminhoSql), log)`;
descobre as empresas (`SELECT id FROM lc.empresa ORDER BY id`) e monta o plano com
`PlanoEmpresas.montar(...)`; roda os steps em transação por step (rollback e parada na
primeira falha); exporta com
`exportarSchema("lc", saida, TABELAS_ENTREGA, log)`; compacta com
`Compactador.zipar(saida, "TabelasParaImportacao.sql", zip, log::log)`; apaga o `.sql`
cru e o `.sql` extraído da origem; devolve `ResultadoExtracao` com o caminho do **zip**.

- [ ] **Passo 4: rodar os testes**

Esperado: **173 successful, 0 failed**.

- [ ] **Passo 5: commitar**

```bash
git checkout -- worker-java/test-sources.txt
git add worker-java/src/br/com/lcsistemas/syspdv/extracao worker-java/test/br/com/lcsistemas/syspdv/extracao
git commit -m "feat(extracao): executor com as 18 tabelas e entrega compactada"
```

---

### Task 7: Endpoints

**Arquivos:**
- Modificar: `worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java`

**Interfaces:**
- Consome: `ExtracaoExecutor`, `UNIFICACAO_ARQUIVO`, `pastaEntrega(String)`.
- Produz: `POST /api/extrair/executar` e `GET /api/extrair/execucao/{jobId}`.

Copie o par `UnificarExecutarHandler` / `UnificarExecucaoStatusHandler`, trocando o
executor. Mantenha **exatamente** o mesmo comportamento: `POST` responde 202 na hora e
trabalha em background; `GET` devolve `{"status":"processando"}` enquanto roda e **404
para jobId desconhecido** — nunca "processando", que prende o portal em polling eterno.
Reuse `pastaEntrega(jobId)` e registre em `UNIFICACAO_ARQUIVO` o caminho **devolvido
pelo executor** (é o `.zip`), nunca o planejado.

- [ ] **Passo 1: registrar as rotas**

```java
        server.createContext("/api/extrair/executar",  new ExtrairExecutarHandler());
        server.createContext("/api/extrair/execucao",  new ExtrairExecucaoStatusHandler());
```

- [ ] **Passo 2: implementar os dois handlers** (espelhando os do unificador)

- [ ] **Passo 3: compilar e testar à mão**

```bash
cd worker-java && rm -rf bin && cmd //c ".\build.bat"
# suba o worker e confira o 404 de job desconhecido:
curl -s -o /dev/null -w "%{http_code}\n" http://127.0.0.1:8080/api/extrair/execucao/nao-existe
```
Esperado: `404`.

- [ ] **Passo 4: commitar**

```bash
git add worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java
git commit -m "feat(extracao): endpoints assincronos"
```

---

### Task 8: Portal

**Arquivos:**
- Modificar: `portal/src/lib/migracaoApi.ts`
- Modificar: `portal/src/app/_assistente/AssistenteMigracao.tsx`

**Interfaces:**
- Consome: os endpoints da Task 7.
- Produz: `executarExtracao({ jobId, tabelas, onLog, signal }) -> Promise<ResultadoExtracao>`.

- [ ] **Passo 1: `executarExtracao` em `migracaoApi.ts`**

Espelhe `executarUnificacao`: `POST` e depois polling em
`/api/extrair/execucao/{jobId}` a cada 5 s, tratando **404 como erro final** (o worker
não conhece o job — esperar não traz resultado).

- [ ] **Passo 2: ligar no assistente**

Em `AssistenteMigracao.tsx`, trocar o bloqueio atual

```tsx
      } else if (isExtrair) {
        throw new Error("A extração para novo CNPJ ainda está em construção. "
          + "Use 'Unificar empresas' ou avise o suporte.");
```

pelo envio do banco (o mesmo `enviarUnificacao` sem filiais, ou o upload em partes já
existente) seguido de `executarExtracao`, com `resumoExtracao(r)` no log — formato
`[Etapa] frase`, **nunca** JSON cru.

- [ ] **Passo 3: conferir tipos**

```bash
cd portal && npx tsc --noEmit
```
Esperado: sem saída.

- [ ] **Passo 4: commitar**

```bash
git add portal/src
git commit -m "feat(extracao): tela e acompanhamento no portal"
```

---

### Task 9: Validação com banco real

**Arquivos:** nenhum (é execução).

Pré-requisito: um dump LC de cliente. Sem ele, a extração fica marcada como **não
validada** — do mesmo jeito que PROSYSTEM e INTERAGE hoje.

- [ ] **Passo 1: rodar ponta a ponta** pelo site, com `Ctrl+Shift+R` antes.

- [ ] **Passo 2: conferir no arquivo entregue**

```bash
python -c "
import zipfile,re
z=zipfile.ZipFile(r'<caminho do zip>'); n=z.namelist()[0]
tabs=[]
with z.open(n) as f:
    for l in f:
        m=re.match(rb'DROP TABLE IF EXISTS \`(\w+)\`', l)
        if m: tabs.append(m.group(1).decode())
print(len(tabs),'tabelas:',sorted(tabs))
"
```
Esperado: 18 tabelas, e **nenhuma** coluna `estoque2` no `CREATE TABLE produto`.

- [ ] **Passo 3: conferir o cabeçalho** — tem que começar em
`-- MySQL Administrator dump 1.4` e trazer `CREATE DATABASE IF NOT EXISTS lc_sistemas`.

- [ ] **Passo 4: conferir os números** contra o banco de origem: soma de
`estoquesaldo` por empresa, contagem de `receber`/`pagar` em aberto.

- [ ] **Passo 5: só então** mudar o status no catálogo e anunciar como pronta.

---

## Autorrevisão

**Cobertura da spec:** os 6 steps → Tasks 2 a 5; saída em 18 tabelas e zip → Task 6;
endpoints → Task 7; tela → Task 8; conferências → Tasks 3, 5 e 9. Decisões
(empresas preservadas, sem troca de CNPJ, local = empresa, `estoque2` como andaime)
→ Tasks 1 e 3.

**Placeholders:** nenhum "TBD"/"TODO". Os SQLs longos do EstoqueStep estão descritos
passo a passo em vez de transcritos — é a única parte sem código literal, porque o
comando depende do nome da coluna de trabalho, que varia por empresa.

**Consistência de tipos:** `EmpresaAlvo.getColunaEstoque()` (Task 1) é o que a Task 3
usa; `ExtracaoExecutor.TABELAS_ENTREGA` (Task 6) é o que a Task 7 passa ao
`exportarSchema`; `sqlAjuste(String, String)` tem a mesma assinatura nos dois steps de
título (Task 4).
