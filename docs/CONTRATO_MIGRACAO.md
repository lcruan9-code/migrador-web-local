# Contrato de migração — regras invariáveis do destino

> **Fonte de verdade.** Isto não é histórico de conversa nem lição de um sistema: são as
> regras que valem para **toda** migração. Se o código divergir daqui, investigue a
> divergência antes de mudar qualquer lado — não presuma qual está certo.
>
> Lições específicas de um sistema vão para `MEMORIA_MIGRACAO.md`. Inventário por sistema
> vai para `docs/gabaritos/`. Arquitetura dos steps vai para `CATALOGO_STEPS.md`.
>
> Confirmado contra o código em 2026-10-23.

---

## 1. O destino é H2, não MySQL

O worker escreve num **H2 em modo MySQL** e exporta um `.sql` que o cliente importa depois
num **MySQL 5.5.38**. Consequência prática: SQL que só o MySQL entende **passa no build e
quebra em produção**. Escreva o que os dois aceitam.

O schema de destino é `lc_sistemas`, espelhado em
`worker-java/bin/br/com/lcsistemas/syspdv/resource/banco_novo.sql` (235 tabelas). É ele que
o `validar_colunas.ps1` usa como gabarito.

## 2. Linhas que o LC já traz de fábrica

Todo step de cadastro apaga só o que está **acima** desses ids, e reinicia o
`AUTO_INCREMENT` a partir do próximo:

| tabela | linhas fixas |
|---|---|
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| `ncm` | 1 |
| `cest` | 1 |
| `unidade` | **36** |
| `cliente` | 2 |
| `fornecedor` | 2 |
| `produto` | 0 (apaga tudo; `AUTO_INCREMENT = 100000`) |
| `receber` / `pagar` | 0 (apaga tudo) |

A `unidade` é a exceção que mais engana: são 36, e o step deve **reaproveitar** as que já
existem em vez de duplicar (`reaproveitaExistentes()` no padrão de `*CadastroStep`).

## 3. Constantes do destino (`StepBase`)

Não redefina, não invente valor novo: herde.

```
ID_EMPRESA = 1   ID_USUARIO = 1   ID_PAIS = 34
ID_COBRADOR = 1  ID_VENDEDOR = 1  ID_OPERADOR = 1
PAGAR:   ID_PAGAMENTO_PAGAR = 46  ID_PLANOCONTAS_PAGAR = 108  ID_CONTAMOV_PAGAR = 1
RECEBER: ID_PAGAMENTO_REC   = 6   ID_PLANOCONTAS_REC   = 29   ID_CONTAMOV_REC   = 1
         ID_CONVENIO = 1
```

## 4. Regras obrigatórias em todo step

- `fit(valor, N)` em **todo** VARCHAR, com o N do `banco_novo.sql`.
- `limparTelefone(x, 14)` em telefone/celular/fax.
- Nunca `getInt`/`getDouble` direto da origem: `toIntOrNull` (código, barras) e `numBR`
  (valor pt-BR) do `StepBase`.
- `try/catch` **por linha**, com `guardarAmostraErro(ctx, msg)` — uma linha ruim não pode
  matar o step.
- Sempre `contarInseridos` / `contarIgnorados` / `contarErros`.
- FKs por mapas no contexto (`ctx.put` com chave única por sistema, ex. `mapaClienteTek`).
- `LOG.info` com a distribuição da coluna usada em `WHERE` que possa zerar o step.

## 5. Regras de negócio que valem para todos

**Telefone em campo próprio.** `telefone` / `tel_comercial` / `fax` no cliente, `fone` /
`fax` no fornecedor. Vale **mesmo que o `.txt` do setor jogue tudo na observação** — muitos
jogam. A `obs` é complementar, nunca substituta.

> **Rede de segurança (17/12/2026).** O step continua sendo o lugar certo de preencher,
> mas quem esquecer não entrega mais fornecedor sem telefone: `StepBase.resgatarTelefoneMem`
> / `resgatarTelefoneSql` varrem a `obs` por rótulo (FONE, TEL, CONTATO, CELULAR, FAX…),
> aceitam só 8–11 dígitos (um nome ou um CNPJ não passa) e preenchem **o campo que estiver
> vazio**, sem tocar na obs. Rodam dentro do `AjusteGeralStep` e dos ajustes por entidade.

**GTIN que o LC recusa sai do campo.** `StepBase.corrigirGtinMem` / `corrigirGtinSql`:
código de barras que o `GtinValidator` reprova vai para `referencia`, senão `codigo`, senão
anexado em `observacoes` como `CODIGO MIGRADO: (…)`, e `codigo_barras` fica vazio. Nunca se
perde o código; o que não pode é o LC recusar o cadastro na hora de salvar.

> **Os dois ajustes acima são cobrados por teste.** `AjusteCoberturaTest` reprova o
> adaptador que não rodar nenhum ajuste e o step de ajuste que não chamar a regra. Foi essa
> lacuna que entregou GTIN inválido e fornecedor sem telefone numa migração do SYSPDV.

**Balcão não é cliente.** Não migre "CONSUMIDOR FINAL" / "BALCÃO" / "A VISTA": o LC já tem o
seu. E o título a receber dele some junto.

**`cliente.id_clientecanal` é sempre `0`.** Em todos os clientes, de todos os sistemas. A
coluna é `int(11) NOT NULL` **sem default** no destino, então ela tem de ir no INSERT — mas
o valor é `0`, nunca `1`: o canal 1 não existe na base nova, e o cliente entra apontando
para um canal inexistente. MEDIDO em 14/12/2026: 92 dos 97 steps de cliente já usavam `0`;
os 5 que usavam `1` (RCA Farma, Controla Estoque, Pallas, Supermarket, Digisat) foram
corrigidos no mesmo dia. Ao escrever um step novo, copie a **estrutura** de um dos 92 — e
confira este campo, porque é o tipo de constante que passa despercebida na revisão.

**Tributação pelo regime do portal, nunca por heurística.** `SIMPLES` → tabela `B` (CSOSN),
`NORMAL` → tabela `A` (CST), cada uma com o seu de-para. O portal manda exatamente
`SIMPLES` ou `NORMAL`. **Nunca resolva as duas tabelas em sequência deixando a segunda
sobrescrever** — foi o defeito do LC WEB corrigido em 23/10/2026 (`LcWebRegimeTest`).

**CFOP acompanha o CST:** `355` quando há substituição tributária (CSOSN 500 / CST 60),
`289` no resto.

**Campo maior que a coluna: ajuste, não rejeite.** O `prepararInsert`/`SaneadorTamanho`
corta e mantém o registro ("valor ajustado, registro mantido").

**`ie_indicador` vazio não é NULL.** Use sempre `StepBase.indicadorIe`.

**Financeiro: só o que está em aberto.** Nunca migre título já baixado — vira cobrança
inventada. Em geral o teste é a data de baixa nula, mas **confira o que a origem chama de
"aberto"**: já houve sistema em que a coluna `STATUS` significava outra coisa (no TEK,
`'C'` era *venda cancelada*, não "em aberto").

**O saldo devido mora no `valor_original`, não no `valor_arec`.** No título migrado nada foi
recebido ainda: o bloco da baixa (`valor_rec`, `juros_rec`, `multa_rec`, `retencao_rec`), o
`valor_arec` e o `valor_desconto` vão **0.000**, e só `data_rec` fica NULL — data não tem
zero. Medido em 11/11/2026 numa base LC em uso diário (gabarito `lcsistemas`, 216.124
títulos): o `valor_arec` está preenchido em **203 linhas (0%)**, enquanto `valor_rec` aparece
em 96% — ou seja, o LC não usa o `valor_arec` como saldo em aberto. **Não copie o valor do
título para lá** (o `GigatronReceberStep` ainda faz isso; pendente de conferência com o setor).

**Estoque negativo** é zerado pelo `AjusteGeralStep`, no fim, para todos os sistemas — não
zere no step.

**`trib_unidadetributavel` e `trib_fatorunidade` são um PAR — nunca grave uma sem a outra.**
Na NF-e o `qTrib` sai de `qCom × trib_fatorunidade`. Unidade preenchida com fator **0** gera
`qTrib = 0`, e a SEFAZ rejeita a nota. A regra é: **sem quantidade, sem unidade** — a unidade
fica `''` e o LC usa a unidade comercial do produto na emissão.

Nunca invente a unidade. Não existe default `'UN'`: adivinhar a unidade fiscal de um produto
que pode ser vendido em KG é o tipo de palpite que vira rejeição.

Os steps de ajuste (`AjusteGeralStep`, `AjusteProdutoStep`, e os do Excel e do host_hotline)
são a rede de segurança e limpam o que escapou, logo depois de zerarem o fator:

```sql
UPDATE produto SET trib_unidadetributavel = ''
WHERE (trib_fatorunidade IS NULL OR trib_fatorunidade = 0)
  AND trib_unidadetributavel IS NOT NULL AND TRIM(trib_unidadetributavel) <> ''
```

Isso **não** dispensa o step de fazer a coisa certa — a rede existe porque são dezenas de
sistemas e qualquer um que grave a unidade sem o fator cai no mesmo erro. Histórico: até
08/12/2026 a importação por planilha gravava `'UN'` fixo e **nunca** gravava o fator, que
nem estava na lista do INSERT; todo produto migrado por Excel saía quebrado. Reportado pelo
operador a partir do campo (commits `e5015a2` e `d8b9737`).

## 6. Isolamento por sistema

Cada sistema tem **pasta própria** (`syspdv/<sistema>/`), steps próprios com prefixo próprio
e adapter `Migracao<Sistema>`. Reusa-se **só** o núcleo de `syspdv/step/`.

> **Nunca copie o SQL de outro sistema.** Copie a *estrutura* (try/catch por linha, `fit`,
> helpers). Tabelas, colunas e listas de INSERT/SELECT vêm do `.txt` do setor e do banco
> medido, conferidos no `banco_novo.sql`. Copiar SQL de outro sistema injeta coluna que não
> existe — e já derrubou migração (`ncm.datahora_alteracao`, `cest.cod_cest`).

Ao derivar um pacote de outro por `sed`, confira três armadilhas já vividas:
`Exception` virando `Rsception`; as chaves de mapa no contexto continuando com o sufixo do
sistema antigo (colisão silenciosa); e o `DELETE FROM lc_sistemas.<tabela>` do step copiado
continuar apontando para a tabela errada (o `PagarStep` do EXATA apagava o `receber`).

## 7. Portão de aceite

Nada é "pronto" sem isto, nesta ordem:

```bash
cd worker-java && ./build.bat
cd worker-java && ./run-tests.bat                       # JUnit
powershell -File worker-java/tools/validar_colunas.ps1  # toda coluna existe no destino
# os 21 *Smoke.java (o deploy-worker.yml os descobre sozinho pelos fontes)
cd portal && npx tsc --noEmit && npx next build
cd portal && node scripts/teste-planilha.mjs
cd portal && node scripts/teste-sistemas-registrados.mjs
cd portal && node scripts/teste-velo-grade.mjs
```

A baseline do `validar_colunas.ps1` é **zero**: desde 04/12/2026 ele sai limpo
("nenhum problema NOVO"), porque os pacotes `syspdv/gerado/` da MIA — que nunca foram
ligados e somavam 39 colunas inexistentes — passaram a ser ignorados explicitamente.
**Qualquer linha que ele reportar é problema de verdade, seu.** Se você LIGAR um sistema de
`syspdv/gerado/`, tire-o da lista `$IGNORAR` antes, senão ele entra em produção sem nunca
ter passado pelo pente fino.

**Nenhum teste é "aprovado" sem ter rodado.** Se não deu para rodar, registre a limitação.

## 8. Prova contra a base real

Build verde e teste unitário **não provam** a migração. O que prova é rodar os steps de
verdade, pelo caminho de produção (Firebird/Postgres do cliente → H2 em modo MySQL), e
comparar as contagens do destino com o que foi medido na origem **antes** de escrever
código.

Dois defeitos desta semana só apareceram aí: o `receber` que gravava 180 linhas e terminava
com zero (outro step apagava a tabela), e o `INSERT` com 11 `?` e 10 parâmetros.

## 9. Limites que não se negociam

- **Porta 3306 é o MySQL de produção.** Nunca teste nela.
- Confira que a porta está livre antes de subir container ou servidor.
- Não mate o worker nem o túnel do Cloudflare sem pedir.
- Trabalhe sobre **cópia** do banco do cliente, nunca o original.
- `migrador-web-local` é deploy-por-push: o que vai para `main` vai para o worker de
  produção pelo runner. O **portal não sobe no push** — ver `CLAUDE.md`.
