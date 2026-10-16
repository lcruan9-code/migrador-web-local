---
name: reference-mia-gera-java
description: "MIA cria pacote Java de sistema novo sozinha: ferramentas criar_pacote_sistema_novo + ensinar_mapeamento, pasta isolada syspdv/gerado, dicionario vivo no caderno"
metadata:
  type: reference
---

Em 2026-08-26 a MIA ganhou o poder de mapear um sistema de origem novo e
ESCREVER os steps Java do worker sozinha. Duas ferramentas novas no registry
(agora 15 no total).

## A distincao que motivou tudo

Pergunta do Ruan: *"ela mapeou essa coluna ou voce mapeou pra ela?"*

Era eu. O algoritmo (casamento por token, escolha da melhor tabela, inversao
das perguntas) rodava sozinho — isso era dela. Mas os sinonimos (`especi`,
`entidade`, `cnpf`) estavam **escritos no .py**. Quem aprendia era o arquivo:
banco novo com nome diferente exigiria editar codigo de novo.

**Regra que ficou**: conhecimento que a MIA "aprende" tem que morar em DADO
que ela le e escreve em runtime. Se esta em `.py`, quem aprendeu foi o
programador.

## Ferramentas

### `criar_pacote_sistema_novo(job_id, sistema, entidades?, permitir_apostas?)`

Le schema -> mapeia -> gera Java -> **compila** -> devolve o que fez.

- **Pasta isolada**: `br/com/lcsistemas/syspdv/gerado/<sistema>/step`. Os 32
  pacotes validados em producao nunca sao tocados. Apagar `gerado/` desfaz tudo.
- **Compila antes de devolver** (`javac` com o sourcepath do worker). Gerar Java
  que nao compila e' pior que nao gerar: o usuario so' descobriria na migracao.
- **`entidades`**: regerar so' a pedida. Atende "nao precisa de cliente" e
  "agora quero fornecedor" sem encostar nos steps ja prontos.
- **`apostas`**: palpite com justificativa, **nunca aplicado sozinho**. So' entra
  com `permitir_apostas=true` depois do usuario autorizar.

### `ensinar_mapeamento(entidade, campo_do_lc, coluna_da_origem)`

Grava a resposta do usuario em `caderno/aprendido/dicionario.json`. E' o que
faz o proximo banco parecido passar sozinho.

## Arquivos

- `agent/app/dicionario.py` — dicionario vivo (carregar / aprender_sinonimo /
  aprender_pista_tabela). Merge com a BASE do codigo: chave nova entra sem
  apagar o aprendido.
- `agent/app/tools/gerador_java.py` — o gerador.
- `caderno/aprendido/dicionario.json` — o conhecimento propriamente dito.

## Resultado no PAIVA (Firebird 3.0, 107 tabelas, nao implementado)

3 steps gerados (Cliente, Fornecedor, Produto), **compilou: True**,
3 duvidas e 3 apostas. As apostas sairam ERRADAS de proposito visivel —
`CODIGOGRUP` para `codigo`, `CODIGOIFOOD` para `codigo_barras` — e e'
exatamente por isso que nao sao aplicadas sozinhas.

## Achados que viraram codigo

- **Uma tabela pode servir MAIS DE UMA entidade.** `ENTIDADE` no PAIVA guarda
  cliente e fornecedor (igual MODERNIZA). Retornar so' a primeira fazia
  `cliente` reivindicar a tabela e `fornecedor` cair numa auxiliar de 2 campos.
  `_entidades_da_tabela` devolve lista.
- **Perguntar por CAMPO DO LC sem origem, nunca por coluna sem destino.**
  Tabela legada tem 95-100 colunas: a direcao errada gerou 176 perguntas, a
  certa gerou 6.
- **Token que so' repete a entidade da tabela nao mapeia.** `LOCAL_PRODUTO` e'
  prateleira, nao nome do produto.
- **Varias tabelas batem na mesma pista.** Fica a que mapeia mais campos;
  auxiliares (`COMPOSIPROD`, `GRUPO_PROD`, `ITENS_*`) sao descartadas por nome.

## O que continua NAO sendo dela

- **O molde Java.** A estrutura do step (octets/close/contarInseridos/rollback)
  e' template fixo. Ela preenche, nao inventa. Sistema com grade, multiempresa
  ou moeda com fator ainda precisa de Java escrito a mao.
- **A base inicial do dicionario.** O ponto de partida veio de mim; o que ela
  acrescenta a partir dai e' aprendizado real.
- **Regra de negocio.** `INATIVO`, `MOEDA`, `ENTIDADE` na tabela de produtos
  seguem sem tratamento. Por isso todo step gerado sai marcado
  `REVISE ANTES DE PRODUCAO`.

## Print de tela: a prova que o schema nao da (2026-08-26)

`interpretar_print_de_cadastro(caminho_da_imagem, entidade)` — implementa o
contrato `VisionAdapter` que existia em `domain/contratos/` e nunca tinha sido
implementado (era a "Fase 3" do roadmap).

**Por que resolve**: o schema diz que existe `ESPECI` e `LOCAL_PRODUTO`, mas nao
diz qual o operador enxerga como "Descricao do produto". O print diz — o rotulo
esta escrito ao lado do campo.

- Manda a imagem no formato OpenAI (`image_url` + base64) para o MESMO endpoint
  do chat. Se o modelo configurado nao aceitar imagem, devolve erro claro
  pedindo para trocar `MIA_LLM_MODEL` ou informar os campos por escrito.
- Casa o rotulo lido com campo do LC pelo **mesmo dicionario** do mapeamento.
- **O print traz o ROTULO; so' o usuario sabe a COLUNA por tras.** Por isso o
  `proximo_passo` manda confirmar com o usuario e gravar via
  `ensinar_mapeamento`.
- Limite 6 MB, PNG/JPG/WEBP.

## Autocorrecao: o erro de desenho que o teste pegou

Primeira versao procurava o NOME DA COLUNA no erro do `javac` para remover a
coluna culpada e regerar. **Cenario impossivel**: nome de coluna vive dentro de
string Java, o compilador nunca a ve. Plantei uma coluna inexistente no
dicionario e nada falhou — porque o mapeador so' mapeia coluna que existe na
tabela, e mesmo se mapeasse, o erro sairia em RUNTIME (SQLException), nunca no
javac.

**Corrigido para o que de fato acontece**: o javac reporta o ARQUIVO. Entao a
correcao de rota e' isolar o step quebrado e entregar os que prestam — um step
ruim nao pode impedir a entrega dos outros. Testado sabotando
`PaivaProdutoStep.java` de proposito: ela isolou o quebrado e entregou Cliente
e Fornecedor compilando.

**Licao**: guarda contra falha que nao pode acontecer e' pior que nenhuma —
passa sensacao de seguranca e nao cobre o caso real. Testar a falha de verdade,
nao a imaginada.

## Instrucoes de rota no prompt

Secao `AJUSTE DE ROTA: VOLTE E TENTE DE NOVO` — falhou, nao devolve o erro e
para: le o retorno, muda UMA coisa e tenta outra vez, contando ao usuario o que
mudou. Casos cobertos: banco nao abriu, nenhuma entidade mapeada, step nao
compilou, campo obrigatorio sem origem.

Tambem no prompt: contar ao usuario que esta gerando Java (ele nao sabe que a
MIA escreve codigo), perguntar UMA duvida por vez com cartoes, e nunca aplicar
aposta sem autorizacao.

Ver [[reference_mia_caderno_treinado]] e [[reference_mia_chat_v2]].
