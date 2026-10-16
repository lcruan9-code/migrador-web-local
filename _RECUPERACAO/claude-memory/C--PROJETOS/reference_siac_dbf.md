---
name: reference-siac-dbf
description: Origem DBF (FoxPro/dBase) no worker + sistema SIAC — texto é WIN-1252, número vira Double no leitor, e os zeros à esquerda do código de barras não se tiram
metadata:
  type: reference
---

**Origem `dbf`** (14/10/2026, commit `62516f6`) — primeiro sistema do worker em FoxPro/dBase. Cada tabela é um arquivo solto numa pasta: sem servidor, sem catálogo, sem driver. Leitor em `syspdv/dbf/` (`TabelaDbf` + `BancoDbf`), no mesmo desenho do `BancoNex` ([[reference-nex-nexusdb]]); o engine abre a pasta e entrega aos steps por `ctx["bancoDbf"]`. Cobre dBase III (0x03), dBase III com memo (0x83), FoxPro 2 (0xF5) e Visual FoxPro (0x30/0x31/0x32), com `.FPT`/`.DBT` quando existe.

**O texto é Windows-1252, não CP850.** É contraintuitivo para arquivo DOS, mas o "Ç" de CALÇA vem como `0xC7` — em CP850 isso seria caractere de moldura (`╟`). O byte de *language driver* do cabeçalho não ajuda: vem `0x00` na maioria das tabelas. Confira sempre pelo byte, não pela expectativa.

**Número vira `Double` dentro do leitor, nunca no step.** O DBF grava número como texto ASCII com **ponto decimal sempre** (`"   60.0000"`); passar isso por conversor de pt-BR faz o ponto virar separador de milhar e 60 vira 600000. Exceção consciente a [[feedback-leitura-numerica]], que vale para ResultSet de JDBC.

Registro apagado é marcado com `*` no primeiro byte e não é devolvido (no SACMERC são 22 de 1.554). O cabeçalho é honesto — dá para conferir: `inicio + n*tamanho_registro + 1` tem de bater com o tamanho do arquivo.

---

**SIAC** — pacote isolado `syspdv/siac`. Tabelas: `SACMERC` (produto), `SACGRUPO` (categoria), `SACCLI` (cliente), `SACFORN` (fornecedor), `SACDUPR` (receber), `SACDUPP` (pagar), `SACCID` (município por IBGE).

- **Um produto do LC por código de barras**: o `SACMERC` guarda até **quatro** no mesmo registro (`COD_BARR` + `COD_BARR1..3`). Estoque só na primeira linha.
- **Os zeros à esquerda do código de barras FICAM.** Tirar parece limpeza e destrói GTIN: `073952422091` é UPC-A de 12 dígitos; sem o zero vira 11, que não é comprimento de GTIN, e o corretor do `AjusteGeralStep` tira do campo e joga na observação. Custou 98 códigos na primeira versão. Quem sabe distinguir zero de enchimento é o `GtinValidator.normalizar`, que roda depois.
- **Estoque é `SALDO_FIS`.** Das seis colunas de saldo, `SALDO_MER` soma 1.072.392 contra 9.228 da `SALDO_FIS` — a primeira é valor em reais. As outras quatro vieram zeradas.
- **Grupo = 3 primeiros dígitos do `GRU_SUB`**, que junta grupo e subgrupo (`00101` = grupo `001` CALCAS FEMININAS). A `SACGRUPO` cadastra só os 3.
- **Tributação: a origem tem.** `SITTRIB`/`CST_NFCE` junta origem e código num campo de 4: `0102` é origem 0 + CSOSN 102 (886 dos 1.532; 642 em branco). Usa-se o código da origem quando ele existe na tabela do regime do portal; senão, o padrão do regime — ver [[reference-tributacao-regime]].
- NCM fica no produto (`NBM`); `NCMNOVO`/`rt_ncm` são as tabelas oficiais que o SIAC distribui e só servem para a descrição.
- Cliente tem `COD_MUN` (IBGE); fornecedor **não tem** — para ele o caminho é `SACCID` ligando nome+UF ao IBGE.

**O dump de 13/10/2026 é de estrutura, não de dados**: `SACCLI` tem 1 registro (o balcão, `CONSFIM='S'`), `SACFORN` está vazia, `SACDUPP` está toda baixada, e os 3.386 títulos abertos do `SACDUPR` (R$ 332.293,78 de 141.841 linhas) são **todos do balcão**. Produto e categoria têm dado real (1.532 e 38). Por isso `pagar` entra em `SISTEMA_GRUPOS_INDISPONIVEIS` até alguém conferir contra relatório.

No `SACDUPR` o campo do cliente chama-se **`FORNEC`** — nome enganoso, é o `COD_CLI`. Em aberto = `DATPAG` vazia e `PAGO` fora de B/S. A parcela sai do `DUPLICATA`, gravado como `000014/01`.
