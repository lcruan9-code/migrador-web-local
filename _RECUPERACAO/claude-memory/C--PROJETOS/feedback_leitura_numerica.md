---
name: feedback_leitura_numerica
description: "Padrão worker: nunca ler código/valor da origem com rs.getInt/getDouble direto — usar helpers do StepBase (toIntOrNull / numBR)"
metadata:
  type: feedback
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-07-28T11:48:48.678Z
---

**Bug recorrente nas migrações (SQL Server e Firebird):** ler coluna da ORIGEM com `rs.getInt(...)` ou `rs.getDouble(...)` direto estoura quando o dado real é diferente do esperado:
- **Código como barcode:** `PROCOD`/`CLICOD`/`FORCOD` etc. podem conter código de barras de 14-15 dígitos (ex.: "007898577231114") → `rs.getInt()` → `TypeConversionException: Error converting to int`.
- **Número como texto pt-BR:** colunas nvarchar com vírgula decimal ("1,000"=1.0) → `rs.getDouble()` → `NumberFormatException: For input string "1,000"` (ver [[reference_rm]]).

**Regra / Como aplicar:**
- **Nunca** `rs.getInt`/`getDouble` sobre coluna de código ou valor vinda da origem. 
- Código → `rs.getString` + `.trim().replaceFirst("^0+","")` (tira zero à esquerda); vai pro campo destino como texto (numero_cartao/codigo são varchar). Para popular mapa Integer-keyed (compat `ctx.getMapaCliente/Fornecedor`, que são `Map<Integer,Integer>` compartilhados — NÃO mudar a assinatura), usar **`StepBase.toIntOrNull(s)`** (retorna null se não couber em int → barcode fica de fora do mapa, sem quebrar).
- Valor decimal → **`StepBase.numBR(rs, col)`** (parse pt-BR seguro, nunca lança).
- Ambos helpers no `StepBase` (núcleo compartilhado), adicionados jul/2026.

**Aplicado em (jul/2026):** RM (RmProduto/Cliente/Receber/Pagar → numBR), SYSPDV (`step/` ProdutoStep já lia PROCOD como String; ClienteStep/FornecedorStep/ReceberStep/PagarStep → CLICOD/FORCOD/TRNSEQ como String + toIntOrNull). Ver [[skill_migrador]], [[feedback_workflow]]. **Ao criar/revisar qualquer step novo, checar todo getInt/getDouble sobre origem.**

## Vale tambem para numero que vem de MAPA, nao so' de ResultSet (2026-09-01)

Job 944947c0 (syspdv): **42 de 42 produtos recusados**, e o worker fechou como
"Migracao concluida com sucesso". Causa: `ProdutoStep` tinha
`String aliqIcms = ""` e mandava para `pst.setString(26, ...)` numa coluna
`trib_icmsaliqsaida DOUBLE PRECISION`. Quando o produto nao casava na tabela de
tributacao, o `""` derrubava o INSERT inteiro ("Data conversion error"). Todos os
outros sistemas usam `setDouble` nessa coluna — so' o syspdv base destoava.

`StepBase.numBR` agora tem sobrecarga que aceita **String**, para o caso comum de
o numero vir de mapa auxiliar montado antes do laco. A regra nao e' "cuidado com
ResultSet", e' **numero nunca entra cru, venha de onde vier**.

No mesmo job, segundo defeito da mesma familia: `ClienteStep` consultava
`lc_sistemas.cidade` — tabela **inexistente** (o schema tem `cidades` e
`estados`, plural, com outros nomes de coluna). O SELECT falhava, o `catch` so'
logava WARNING, e os 67 clientes entraram com a **cidade padrao do portal**.
Corrigido para reusar `StepBase.carregarMapaCidade`, o mesmo que o
`FornecedorStep` ja' usava com sucesso.

### A causa agora sobe para o log do JOB (nao morre no console)

`CaptorDeCausas` (novo, em `syspdv/engine/`) e' um `java.util.logging.Handler`
ligado em `br.com.lcsistemas` durante a migracao: captura WARNING dos steps,
**deduplica pela causa normalizada** (`\d+` -> `N`, senao 42 falhas iguais viram
42 linhas), corta o rabo do SQL e publica como `[Causa] ...` via
`listener.onLog`. Vale para todo sistema, presente e futuro.

Do lado da MIA, `resumo_migracao` le essas linhas em `causas_dos_erros`, e o
veredito `com_erros` deixou de ser so' "nao apresente como concluida": agora
manda **explicar qual campo falhou e oferecer saida, perguntando ao usuario**
(repetir sem a entidade, seguir com o que entrou, ou parar e corrigir a origem).
Motivo do Ruan: "a migracao seguiu sem que a mia tentasse corrigir ou solicitar
uma saida para o usuario".
