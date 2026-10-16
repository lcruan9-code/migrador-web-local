---
name: reference_paradox_sic
description: Origem Paradox (.DB/.MB) no worker e o sistema SIC/WinSIC; destrava mais 6 sistemas do catálogo
metadata:
  type: reference
---

**Paradox (Borland/BDE)** virou tipo de origem do worker em 15/10/2026, para o **SIC (WinSIC)**
— que estava "mapeado" no catálogo com **30 migrações feitas a mão**. O mesmo leitor atende
**Milenium, BYTE, SC Supreme, Superpharma, Tagsoft e EASY Store**, todos `.DB` no catálogo.

**Por que leitor próprio e não biblioteca:** o único driver JDBC mantido é
`com.googlecode.paradoxdriver:paradoxdriver:1.6.3` (Java 8, zero dependências, funciona) — mas a
licença é contraditória: o arquivo `LICENSE` diz LGPL-3.0 enquanto o **POM publicado e o cabeçalho
de todo .java dizem GPL v3**. Produto fechado que vai ao cliente não comporta isso. Não retentar
sem o autor esclarecer.

**O formato, decifrado** (`syspdv/paradox/TabelaParadox.java`):
- Cabeçalho: recordSize@0, headerSize@2, maxTableSize@5 (bloco = ×1024), numRecords@6,
  firstBlock@0x0E, numFields@0x21. Descritores (tipo,tamanho) em **0x78**; a soma tem que fechar
  com o recordSize — se não fechar, falhar em vez de devolver lixo.
- Nomes de campo: últimas `numFields` strings ASCII do cabeçalho, antes do nome da ordenação.
- **Percorrer a CADEIA de blocos** a partir do firstBlock, nunca a ordem física: bloco fora da
  cadeia é espaço livre e traz registro apagado como linha fantasma.
- **Número é big-endian com o bit de sinal invertido** (inteiro) ou, sendo double, bit alto ligado
  quando positivo e **todos** os bits invertidos quando negativo. Lido como double comum devolve
  número qualquer, sem erro nenhum.
- Campo todo zerado é **nulo**, não zero.
- Data = dias com 0001-01-01 valendo 1. Fora de 1900..2199 → vazio (o `plusDays` não estoura com
  lixo, devolve ano -273790).
- Memo no `.MB` ao lado: descritor de 10 bytes no fim do campo; blob curto fica inline. Bloco
  tipo 2 = blob inteiro (cabeçalho 9 bytes); tipo 3 = diretório em 12, entradas de 5 bytes, e o
  **deslocamento é `entrada[0]*16`** — o tamanho verdadeiro vem do descritor do registro.
- **Texto é WIN-1252.** O cabeçalho diz `ANSII850`, que é conjunto ANSI com colação 850 e **não**
  CP850 (conferido no byte cru: "Ó" = 0xD3, "ª" = 0xAA).

**SIC** (`syspdv/sic/`): TabEst1 produto, TabEst8 categoria, TabCli cliente, TabFor fornecedor,
TabCr1 receber, TabCp1 pagar. Cidade por **nome + UF** sem acento (a origem é digitada à mão).
Armadilhas:
- **O esquema muda com a versão instalada no cliente**, como no JC Sistemas: a base de referência
  não tem `CEAN`, `CEANTRIB` nem `CEST`, que o script manual usa. O leitor devolve a linha como
  mapa, então coluna ausente simplesmente não vem.
- `Codigo` é sequencial de 6 dígitos (`000001`), **não** código de barras.
- **Não marcar balança**: o script manual marca para código de 6 dígitos e no SIC *todo* código
  tem 6 — a regra era de um cliente de mercearia. Decisão do Ruan.
- `cliente.obs` do LC é **varchar(100)** e o histórico do SIC tem ~2.600 caracteres (5.615 de
  5.649 clientes, 14 MB no .MB). Ruan decidiu **não mexer no schema**: a observação entra sem selo
  de migração na frente, para os 100 caracteres valerem.
- `fornecedor` usa a coluna **`fone`**, não `telefone`, e não tem `contato` nem `ie_indicador`.

Números da base de referência: 602 produtos, 16 categorias, 35 fabricantes, 62 fornecedores,
5.649 clientes, 1.591 títulos a receber (R$ 571.303,73), 599 linhas de estoquesaldo.

Ver [[reference_siac_dbf]], [[reference_jc_sistemas]], [[reference_tributacao_regime]].
