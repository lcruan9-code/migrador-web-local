---
name: reference-torge
description: Sistema TORGE — ZIP com SQLite + relatórios (CSV e PDF) que se completam; nenhuma fonte sozinha tem o cadastro inteiro
metadata:
  type: reference
---

**TORGE** (14/10/2026, commit `541841a`) — metade sistema online, metade PDV local, e **nenhuma metade tem tudo**. O operador envia **um ZIP com quatro arquivos**, e o worker lê os quatro:

| o que | de onde | porque |
|---|---|---|
| produto, cliente | `TorgeDB.db` (SQLite do PDV) | |
| **preço de custo** | `ListagemProdutos.csv` | o SQLite **não tem** custo, só preço e atacado |
| **contas a receber** | `ContasReceber.csv` | não existe no SQLite |
| **fornecedor** | relatório `.pdf` | no SQLite não existe **nem a tabela** |

Origem registrada como `sqlite` — o engine abre o `.db` pelo caminho normal e os companheiros ficam na mesma pasta extraída, achados pela `PastaTorge` **por conteúdo** (as primeiras linhas do CSV), não por nome: o relatório sai com o nome que o operador deu ao salvar.

**O descompactador agora aceita lista de extensões POR SISTEMA** (`Descompactador.extensoesDoSistema`). Ele devolve o **maior** arquivo aceito, e o `ListagemProdutos.csv` (1,5 MB) chega perto do banco (2,5 MB): num cliente de banco menor o worker tentaria abrir uma planilha como SQLite. Para o TORGE a lista é só `.db/.sqlite/.sqlite3`.

**O título acha o cliente pelo NOME.** O relatório de receber não traz código nem CPF. O `TorgeClienteStep` indexa o cadastro por nome normalizado (sem acento, caixa ou espaço repetido) — os 795 títulos casaram com os 18 nomes, sem sobra. Vai para o LC o **principal** (R$ 10.042,23), não o "A RECEBER" do relatório (R$ 10.352,86), que já traz multa e juro calculados até a emissão — juro o LC recalcula.

**Leitor de PDF próprio** (`RelatorioPdf`), sem dependência nova: descomprime os streams Flate e junta os literais entre parênteses dos operadores `Tj`/`TJ`. Não resolve fonte nem posição — e não precisa: cada fornecedor termina num `Sim`/`Não` que serve de marco. Sem reconhecer nada, devolve lista vazia com aviso, **nunca lixo**. O `&` vem escapado como `&AMP;`. 33 fornecedores, sem endereço (cidade/estado caem no padrão da tela).

**Tributação**: `CSTCSOSN` vem preenchido ('400' em 7.596, '102' em 8), usado dentro da tabela do regime; `ORIGEM` vem **vazia** nos 7.604 e cai para 0 — ver [[reference-tributacao-regime]].

**O TORGE não entrega**: categoria (o filtro do relatório mostra que o dado existe no online, mas nada exportado o traz) e contas a pagar — `pagar` fica em `SISTEMA_GRUPOS_INDISPONIVEIS`.

**Estoque é lixo**: 6.148 dos 7.604 produtos **negativos**, soma −1,43 milhão (PAO UNIDADE: −523.371) — loja que nunca deu entrada. As duas fontes concordam. O ajuste geral zera negativo, então 81% do catálogo entra zerado.

As vendas do SQLite (`DNF`, 184 linhas, todas do mesmo dia) **não servem** para ligar os títulos: eles referenciam documentos muito além disso.

Resultado provado com o ZIP montado como o operador envia: 7.604 produtos (zero sem NCM/CST/unidade), 4.851 com custo, 6.701 com código de barras, 33 fornecedores, 24 clientes, **786 títulos de R$ 9.970,53** (9 do balcão fora), 564 grupos de tributação.
