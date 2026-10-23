# RAIOL SISTEMAS — estado

> **Atenção:** este sistema **já está em produção** (commit `1c6b6fa`, 23/10/2026). Este
> arquivo não é de uma implementação nova — é do **teste do modelo de delegação**:
> o executor Haiku mede a base às cegas e o resultado é comparado com o que já está no
> código. Se bater, o processo está validado e o RAIOL sai auditado.
> **Nada em `syspdv/raiol` deve ser alterado por causa deste teste.**

- **Objetivo:** validar o fluxo Opus-orquestra / Haiku-executa numa origem real.
- **Origem:** `DADOS.FDB` (Fruteira Regis), Firebird ODS 12, 1,2 GB.
- **Escopo:** medição + mapeamento. **Sem implementar.**
- **Etapa atual:** teste concluído — modelo validado; defeito do balcão aberto
- **Atualizado:** 2026-10-23

## Gabarito (o que o código em produção já faz)

> Escrito ANTES de ver a medição do executor, para a comparação valer.
> Fonte: `syspdv/raiol/` e `RsRegrasTest`, commit `1c6b6fa`.

| ponto | o que está implementado |
|---|---|
| `produto.codigo` | sai do `PREFIXO_BALANCA`; tira o `2` inicial, completa com zeros à esquerda até 6 |
| balança | código com 6 dígitos → `pode_balanca`, `pode_fracionado` e `pode_lerpeso` |
| CST NORMAL | `SUBSTRING(CSTICMS, 2)`; o 1º dígito é a **origem da mercadoria**, não o CST |
| CST SIMPLES | `CSOSN`, com de-para próprio; quem escolhe é o regime do portal |
| valor do título | `VL_RESTANTE`, não `VALOR` |
| telefone | DDD **91** de reserva; `fone1` principal, `fone2` comercial/fax |
| cidade | `CODMUN` (IBGE) primeiro, nome como reserva |
| genéricos | `DIVERSOS` em maiúscula nas duas tabelas; comparação sem caixa e sem acento |
| barras | 8 a 14 dígitos (regra da casa; o script manda cru) |

### Números esperados (medidos em 23/10)

| entidade | origem | destino |
|---|---|---|
| produto | 1.442 | 1.442 (878 de balança, 1.173 com barras, 59 inativos) |
| categoria / fabricante | 39 grupos / 77 marcas | 36 / 71 |
| NCM / CEST | — | 245 / 45 |
| cliente / fornecedor | 15 / 16 | 15 / 16 |
| receber | `CRECEBER` **vazia** | 0 |
| pagar | 83 títulos | **33 em aberto, R$ 24.194,52** |

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `migracao-executor` carregou na sessão | **sim** (não carregava na sessão anterior) | 23/10 |
| medição cega pelo executor | **feita**: ODS, 7 blocos, 5 respostas de mapeamento | 23/10 |
| medição × gabarito | **bateu em tudo** — ver abaixo | 23/10 |
| executor respeitou os limites | copiou o banco, porta conferida antes, servidor morto e cópia apagada no fim; original intacto (1.274.626.048 bytes) | 23/10 |

## Veredito do teste

**O executor chegou às mesmas regras sem ver o código.** Todas as 5 respostas de
mapeamento (A-E) batem com o implementado: código vindo do `PREFIXO_BALANCA` com o `2`
removido e `lpad` a 6; balança pelo tamanho 6; `SUBSTRING(CSTICMS,2)` com o 1º dígito sendo
a origem da mercadoria; `VL_RESTANTE` e não `VALOR`; e as linhas de fábrica do destino.

Os números também: 1.442 produtos · 39 grupos · 77 marcas · 20 pessoas (15 cli, 16 forn,
11 ambos) · `CRECEBER` vazia · 33 títulos a pagar em aberto, R$ 24.194,52 · 36 categorias e
71 fabricantes após excluir `DIVERSOS` · 245 NCMs · 45 CESTs · 878 produtos de balança,
todos com prefixo começando em 2.

E foi **além do gabarito** — achados que a implementação de hoje não tinha:

| achado | gravidade |
|---|---|
| **A origem tem CONSUMIDOR FINAL (pessoa código 1) e o step migra** — contrato §5 manda não migrar. Vale para `raiol` **e** `exata`; o `teksistemas` filtra | **defeito em produção** |
| 15 colisões de código de balança (produtos distintos com o mesmo código final) | a confirmar |
| 564 produtos sem prefixo ficam sem `codigo` (o script não trata) | conhecido, mas não registrado |
| `CX` e `PC` existem no LC em mais de uma linha (CAIXA; PACOTE e PECA) — o casamento por descrição pode pegar id arbitrário | a confirmar |
| 40 dos 878 produtos de balança estão inativos e entram marcados | a confirmar |
| `PRODUTO_PESADO` existe na origem e não foi medido — pode ser sinal melhor que o prefixo | a investigar |
| O script do setor tem o **mesmo defeito de CST do LC WEB** (o UPDATE da tabela B sobrescreve o da A) — o step **não** copiou isso | confirmado: o step ramifica pelo regime |

## Pendências e bloqueios

- Nesta sessão o Opus **já tinha o RAIOL em contexto** (foi implementado hoje), então o
  sinal "o Opus não varre o worker" vale pouco aqui. O que este teste mede de verdade é a
  **delegação** e a obediência do executor ao contrato.
- **Atrito de configuração:** o executor não conseguiu gravar o relatório em
  `docs/estado/raiol-medicao.md` — disse que "as regras do ambiente proíbem criar relatório
  em .md". Devolveu tudo no corpo da resposta. Funcionou, mas custa contexto do
  orquestrador, que é o oposto do objetivo. **Investigar o hook/instrução que bloqueia** e
  dar ao agente um caminho de escrita explicitamente permitido.
- **O balcão não é filtrado em `raiol` nem em `exata`.** Os dois têm o `ehBalcao` removido
  do util e nunca chamado no `*PessoaStep`. Correção não feita: o escopo desta tarefa era
  testar o processo, não mexer em produção. Decisão do operador.

## PRÓXIMA AÇÃO EXATA

Decidir com o operador se corrige o filtro de balcão em `raiol` e `exata` (contrato §5).
É mudança em dois sistemas que já rodaram em produção — reexecutar a migração do cliente
depois da correção, senão o cadastro duplicado continua lá.

## Último ponto seguro

Commit `9876215`. O pacote `syspdv/raiol` está em produção desde `1c6b6fa` e **não** deve
ser tocado por este teste.

---

## Custo medido: RAIOL direto × RAIOL orquestrado

> Extraído do transcript da sessão (`402a1d55-….jsonl`), somando o `usage` real de cada
> turno do assistente. **Não é maçã com maçã** — ver a ressalva no fim.

| | RAIOL direto (23/10, manhã) | Teste orquestrado (23/10, tarde) |
|---|---|---|
| turnos do Opus | 64 | **35** |
| output do Opus | 89.804 | **44.372** |
| cache criado | 1.258.572 | **50.551** |
| cache lido | 40.654.414 | **27.843.811** |
| **total Opus** | **42.002.918** | **27.938.804** |
| tokens no Haiku | 0 | 143.519 |

Opus: **−33%** no total, **−45%** em turnos, **−51%** em output (o token mais caro).
O trabalho que saiu do Opus foram 143.519 tokens de Haiku — modelo de preço bem menor.

**A ressalva, que importa:** os dois blocos não fizeram o mesmo trabalho. O da manhã mediu
a base, escreveu 13 arquivos, criou os testes, rodou o portão, commitou e publicou. O da
tarde mediu a base (mais a fundo), auditou contra o implementado e corrigiu dois arquivos.
A economia real por migração completa só aparece numa origem nova feita inteira no modelo
novo.

O que é comparável de verdade é a **medição**: na manhã foram ~8 consultas dentro do meu
contexto; na tarde, 25 consultas fora dele, cobrindo mais chão (7 blocos + 5 perguntas de
mapeamento) e achando 6 coisas que a implementação da manhã não tinha achado.
