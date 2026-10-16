---
name: reference-lc-receber-venda
description: Como o financeiro (receber) do LC liga na venda e nos itens — e a pegadinha do tipo FD
metadata: 
  node_type: memory
  type: reference
  originSessionId: 7782abb8-6563-4884-81fa-65996ffc8bcb
  modified: 2026-09-22T19:42:09.371Z
---

No schema do LC (`lc_relatorio`), para ir de um título do contas a receber até os produtos vendidos:

- `receber.documento` (varchar) guarda o **`venda.id`** — mas **só quando `receber.tipo = 'FV'`**.
- `receber.tipo = 'FD'` é lançamento manual do financeiro (histórico "NOVO:", "DUPLICADO:"): não tem venda nem produto. Na base de amostra são 9.072 de 9.309 com `documento` vazio, e os poucos preenchidos trazem `'00'` (ver [[feedback-documento-empresa-multipla]]). Qualquer regra que dependa de produto não se aplica a FD.
- `receber.tipo = 'CC'` é crédito de cliente.
- `recebimento.id_controle` aponta pra `receber.id` quando `recebimento.tipo='FV'`, e pra `venda.id` quando `tipo in ('VN','VF')`.

**`sum(vendadet.total)` com `vendadet.status = 'OK'` bate exatamente com `venda.total`** — conferido em 100% das vendas da amostra. Ou seja, dá pra usar `venda.total` como denominador sem precisar reagregar o detalhe. `vendadet.status` também tem `'CT'` e `'CL'` (cancelados), que ficam de fora.

As parcelas **não** somam necessariamente `venda.total`: venda paga em parte à vista no balcão gera título só do saldo (ex.: venda 2102 de R$ 180 → título FV de R$ 150).

**Cuidado de performance:** `vendadet` só tem índice na PK — **não tem índice em `id_venda` nem em `id_produto`**. Subconsulta correlacionada varre a tabela inteira por linha. Use tabela derivada (`group by id_venda`) com o filtro mais seletivo possível dentro dela, ou proponha `create index idx_vendadet_id_venda`. Há precedente: `recebimento` já tem `idx_recebimento_id_controle` criado à mão pela LC.

Ao comparar `venda.id` (int) com `receber.documento` (varchar), escreva `v.id = cast(nullif(r.documento,'') as unsigned)` — a comparação direta converte os dois lados pra double e mata o uso do índice da PK; o `nullif` evita o warning de truncamento no documento vazio.

**O lado a pagar é assimétrico.** Não existe tabela de evento de pagamento equivalente a `recebimento`: em `pagar` a baixa fica na própria linha (`data_pag`, `valor_pag`). Consequências práticas:

- **sem vínculo de caixa** — `pagar` não tem `id_caixa`, então não dá para amarrar a uma sessão de PDV;
- **`data_pag` é `date`, não `datetime`** — impossível recortar por janela de hora de sessão;
- **`pagar.id_usuario` é quem LANÇOU o título**, não quem deu a baixa. A linha `NOVO: ... Por 9-DANI` do `historico` é a que define esse campo; a baixa (`BAIXA: ... Por ...`) só existe como texto livre, sem coluna.

**A hora da baixa e o autor existem — em texto livre, na coluna `historico`.** Quatro formatos, nesta ordem de tentativa: última ocorrência de `BAIXA: ... Data dd/mm/aaaa hh:mm:ss Por N-NOME`; `Conta paga por NOME as dd/mm/aaaa hh:mm:ss`; primeira linha (`NOVO:`) com ` Data `; primeira linha com ` as `. Cobre 100% dos títulos pagos. Com isso dá para amarrar um pagamento à sessão de caixa (operador + janela com hora), o que elimina a duplicidade que `data_pag` sozinha causaria.

Duas armadilhas ao extrair: `substring_index` é **sensível a maiúsculas** e o formato antigo usa ` por ` minúsculo — passe o trecho por `lower()`; e valide com `regexp '^[0-9]+$'` antes do `cast`, senão um texto não-numérico vira **0 em silêncio** e o título nunca casa com operador nenhum.

**`data_pag` ≠ data da baixa**: `data_pag` é o que o operador informou, o histórico é quando ele digitou. Divergem em 27% dos títulos (até meses). Em relatório de caixa, mostre as duas.

Ver também [[reference-lc-jasper-relatorios]].

---

**Extração para um novo CNPJ apaga esse vínculo — por isso a lista vai para a `obs`.** O `AjusteStep` da extração zera `receber.documento` (guardando o número em `n_documento`) porque as vendas não são levadas. Depois disso não existe mais caminho do título até o produto. O `ReceberStep` da extração, **antes** desse ajuste, copia para a `obs` de cada título FV com documento numérico a linha `VALORES E ITENS DESCRITOS COMO NA ABERTURA DO TITULO` seguida de `produto.nome` + `vendadet.sub_total` por item (cancelados `CT`/`CL` fora; produto sumido vira `(produto fora do cadastro)`), preservando o que já estava na observação.

Duas coisas que quebram se forem feitas do jeito óbvio:

- **collation.** O JDBC conecta em UTF-8 e as colunas do LC são `latin1`; qualquer `CONCAT` com literal explode em *Illegal mix of collations*. Leia o charset real da coluna no `information_schema` e envolva cada literal em `CONVERT(... USING <charset>)`.
- **`group_concat_max_len`** (1024 por padrão) corta a lista em silêncio — suba antes de agregar.

A agregação roda numa tabela temporária com `PRIMARY KEY (id_venda)`, restrita às vendas que aparecem em algum título FV; sem isso a `vendadet` sem índice (acima) é varrida por título.

**A conexão da extração não tem banco padrão.** O `ExtracaoExecutor` abre `jdbc:mysql://host:porta/` — sem database — e cada statement se qualifica pelo schema do contexto (`lc`). Qualquer tabela escrita crua, inclusive `CREATE TEMPORARY TABLE`, morre com *No database selected* (erro 1046) e derruba a extração inteira antes de entregar arquivo. Foi o que aconteceu com a temporária `itens_do_titulo` (consertado em `813446f`): passe tudo por `tabela(schema, ...)`.

Lição do harness: prova feita com `jdbc:.../lc_sistemas` não prova a extração. O harness precisa conectar **sem banco na URL**, igual ao executor.
