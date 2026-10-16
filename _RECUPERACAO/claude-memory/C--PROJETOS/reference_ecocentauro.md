---
name: reference_ecocentauro
description: Sistema ECO CENTAURO (.ECO = Firebird 2.5 ODS 11.2): estoque é ESTDISPONIVEL (a tela soma o reservado), extrato TESTEXTRATOESTOQUE prova a data do backup, e id do LC colide com o código do produto
metadata:
  type: reference
---

# ECO CENTAURO — Firebird 2.5 (arquivo `.ECO`)

**Abrir o banco:** o `.ECO` é um Firebird comum com outro nome. ODS 11.2 (bytes 18-19 da página 0 = `0x800B`) → **Firebird 2.5**. Abrir sempre numa **cópia** e num `fbserver.exe` em **porta própria** (ex. 3055, `fbserver -a -p 3055`), nunca no serviço que o worker usa — o engine 2.5 do repo está em `worker-java/FIREBIRD/Firebird-2.5.9.manual/bin`.

**Estoque: migra o FÍSICO (decidido em 06/10/2026).** `EcoProdutoStep.estoqueFisico()` = `ESTDISPONIVEL + ESTRESERVADO`. Antes migrava só o disponível, e o cliente viu 13 na tela do ECO contra 11 no LC.

**Estoque: disponível ≠ o que a tela mostra.** `TESTPRODUTO` (por empresa) tem `ESTDISPONIVEL`, `ESTRESERVADO`, `ESTARETIRAR`, `ESTCONDICIONAL`, `ESTPEDIDO`. O **"estoque atual" da tela do ECO é o físico = `ESTDISPONIVEL + ESTRESERVADO`**; o `EcoProdutoStep` migrava só o `ESTDISPONIVEL` até 06/10/2026. Provado pelo extrato: ao inserir um pedido, o gatilho tira do disponível e põe no reservado no mesmo instante, com o total constante. No banco de referência (out/2026) só **31 de 4.625** produtos tinham reserva, somando **60 unidades** — por isso a diferença quase nunca aparece numa amostra de 10 produtos. Somar é obrigatório porque **pedido não migra**: nada no LC devolveria essas unidades depois, e dois produtos chegavam zerados existindo na prateleira. `ESTPEDIDO` fica de fora — é pedido de compra ao fornecedor, mercadoria que ainda não chegou.

**`TESTEXTRATOESTOQUE` é o kardex e resolve "vendeu antes ou depois da migração".** Uma linha por gatilho, com `DATAHORA`, `TIPO`, `ESTDISPONIVEL`/`ESTRESERVADO` resultantes, `QTDEINS`/`QTDEDEL` e `TRIGGERCHAMADA` (`VENPRODUTOINS_1` = venda, `VENPEDIDOUPD_2` = pedido/reserva, `ESTNFEUPD_2` = entrada por NF-e). Dá para reconstruir o saldo em qualquer data e descobrir **de quando é o backup** que foi migrado.

**Armadilha: o `id` do LC parece o código do produto.** O `EcoProdutoStep` usa `auto_increment = 100000` e o cliente de referência tem 4.625 produtos com código de **100000 a 104630** — as duas faixas praticamente coincidem, com uns 4 de diferença. Conferir migração por `produto.id` leva a comparar produtos diferentes. A chave certa é **`produto.codigo`**, que recebe o `TESTPRODUTOGERAL.CODIGO`.

**Mapeamento:** cadastro em `TESTPRODUTOGERAL`, o que é por empresa em `TESTPRODUTO` (`WHERE EMPRESA = 1`; o banco de referência tem uma empresa só). CST pela cascata do `TESTGRUPOICMS.CSF`.

Relacionado: [[reference_tributacao_regime]] [[feedback_leitura_numerica]] [[project_migrador_fila_testes]]
