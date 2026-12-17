# GTIN inválido e telefone na obs — regra global (17/12/2026)

**Pedido:** uma migração SYSPDV entregue ao cliente saiu com GTIN inválido no cadastro de
código de barras e com telefones de fornecedor só na observação. Os dois pontos tinham de
virar regra, valendo para **todos os sistemas com OK e todos os futuros**.

## Diagnóstico (medido nos 103 adaptadores)

| defeito | causa |
|---|---|
| **GTIN inválido** | a correção entrou em 16/12 dentro do `AjusteGeralStep`, que **86 adaptadores** rodam. SYSPDV e HOST-HOTLINE usam ajustes **por entidade** (`AjusteProdutoStep`/`AjusteFornecedorStep`/`AjusteClienteStep`) e ficaram de fora em silêncio. |
| **Telefone na obs** | **17 steps de fornecedor e 5 de cliente** liam o telefone da origem e gravavam só na `obs` (o `.txt` do setor faz isso; o step copiou). O INSERT do `FornecedorStep` do SYSPDV não tem sequer a coluna `fone`. |

Rótulos usados nas obs, por ocorrência no código: `FONE:` 33 · `CONTATO:` 23 ·
`TELEFONE:` 14 · `FONE-1:` 9 · `TEL:` 7 · `TEL-1:` 3 · `FONE-1 :` 3 · `CELULAR:` 3 ·
`TELEFONE :` 2 · `TEL3:` 2 · `FONE1 :` 2 · `FONE-2:` 2 · `FONE :` 2 · `CEL:` 2.

Colunas do destino: `fornecedor.fone` varchar(14), `fornecedor.fax` varchar(14),
`fornecedor.obs` longtext; `cliente.telefone` varchar(14), `cliente.tel_comercial`
varchar(25), `cliente.obs` varchar(100).

## O que foi feito

**A regra mora no `StepBase`**, não em cada step — corrigir os 22 INSERTs significaria
renumerar binds à mão (armadilha já documentada) e não cobriria sistema futuro:

- `telefonesDaObs(obs)` → `[fixo, celular, fax]`. Aceita só **8–11 dígitos contados no
  valor cru** (um nome não passa; um CNPJ de 14 também não). Corta no próximo rótulo, para
  `FONE: x CEL: y` na mesma linha não se engolir. Sem fixo, o celular sobe para o campo
  principal — deixar "Fone" vazio com o celular atrás repetiria o defeito.
- `resgatarTelefoneMem` / `resgatarTelefoneSql` → preenchem **só campo vazio**, **nunca
  apagam a obs** (é histórico), são idempotentes. O SQL usa `PreparedStatement`.
- `corrigirGtinMem` / `corrigirGtinSql` saíram do `AjusteGeralStep` para o `StepBase`, pelo
  mesmo motivo. A cópia do `ExcelAjusteGeralStep` foi apagada (84 linhas) — agora herda.
- O pacote isolado `host_hotline` recebeu a **cópia** das duas regras no seu próprio
  `StepBase`, com teste de paridade que impede as versões de divergirem.

**Ligado em:** `AjusteGeralStep` (fornecedor e cliente, memória e SQL),
`ExcelAjusteGeralStep` (idem) e os 6 ajustes por entidade de SYSPDV e HOST-HOTLINE
(produto → GTIN; fornecedor e cliente → telefone, **antes** da máscara `"(  )     -    "`,
que senão tiraria o campo do estado "vazio").

**Guarda para os futuros** (`AjusteCoberturaTest`, 3 testes): reprova o adaptador que não
rodar nenhum ajuste (regex que exige instanciação de verdade, não menção em comentário),
reprova o step de ajuste que parar de chamar a regra, e exige as duas regras nos dois
`StepBase`.

## Falsos positivos corrigidos durante a investigação

- `MigracaoGdoor6/7` — stubs que lançam `UnsupportedOperationException`, não migram nada.
- `MigracaoCplus/Interage/Smallstart/Whitelabel/Mercadinho/Sief` — **já** rodavam o
  `AjusteGeralStep`, pelo nome totalmente qualificado, que o primeiro grep não pegava.
  Cheguei a criar um `AjusteGtinFoneStep` para eles e o removi ao medir direito.

## Prova

| verificação | resultado |
|---|---|
| `build.bat` | sucesso |
| `run-tests.bat` | **1.192 testes, 0 falhas** (eram 1.173) |
| `validar_colunas.ps1` | OK — nenhum problema NOVO |
| 4 smokes sem argumento | exit 0 |
| mutação | **9 de 11 mordem**; as 2 sobreviventes são defesa redundante (escape de aspas num valor que já é só dígito) e o `WHERE` que é filtro de desempenho — a regra está no Java |
| caminho SQL | `AjusteTelefoneH2Test`: H2 em modo MySQL, conferência **por valor lido de volta** |

**Não provado:** não havia base real de SYSPDV nem de HOST-HOTLINE no disco, então o efeito
foi provado contra H2 e teste, não contra a base do cliente. A próxima migração desses dois
sistemas é a conferência que falta: olhar `fornecedor.fone` e `produto.codigo_barras` no
`.sql`.
