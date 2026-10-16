---
name: reference_datacaixa
description: Sistema DATACAIXA TOP MASTER (Firebird 2.5): o fiado é conta corrente (CREDITOS), não título; CONTAS vem toda baixada e ITENS não tem CST
metadata:
  type: reference
---

# DATACAIXA TOP MASTER — Firebird 2.5 (ODS 11.2)

Chave no portal e no worker: **`datacaixatopmaster`**. Entrou no worker em 08/10/2026 (commit `69fd0db`); antes era "incompleto" no catálogo, com 12 migrações feitas à mão.

**O fiado é CONTA CORRENTE, não título.** A `CONTAS` guarda o contas a receber/pagar do caixa, mas no banco de referência **todas** as 1.963 linhas já têm `DATA_PGTO` — nenhum título em aberto. O que o cliente deve está em **`CREDITOS`**: uma conta corrente por pessoa, venda a prazo como débito e pagamento como crédito, com **`VALOR_REAL` já assinado**.

- saldo = `SUM(VALOR_REAL) WHERE EXCLUIDO = 'N'`; negativo = deve, positivo = crédito do cliente (não vira título);
- **um título por cliente**, com o saldo. Repartir em parcelas seria invenção: os pagamentos não apontam quais débitos quitaram;
- emissão/vencimento = data do último movimento; a obs registra quantos movimentos e desde quando.

**Gabarito:** o relatório "Saldo da Conta Corrente - Clientes" (.xls) que o sistema exporta. Dos 22 devedores, 21 batem ao centavo. O 22º (`nayra eduarda`, R$ 150,00) tem o **único pagamento marcado `EXCLUIDO='S'`** — o relatório não o lista, a conta da tabela diz que ainda deve. Caso de dado, não de regra.

**`ITENS` não tem tributação.** Tem NCM e CEST, mas **nenhuma** coluna de CST, CFOP ou origem, e a `CONVERSAO_FISCAL` chega vazia. Todo produto entra com o **padrão do regime** (CSOSN 102 / CST 00 + CFOP de venda) — mesma exceção do [[reference_moderniza]]. Sem isso o bloco de tributação do script (`INNER JOIN cst ON cst.id = p.id_cst`) não casa com nada.

**Schema:** `ITENS` (produto, com NCM/CEST dentro e `UNIDADE` como texto), `GRUPOS` (categoria), `EMPRESAS` (cliente **e** fornecedor na mesma tabela, separados pelas colunas `CLIENTE`/`FORNECEDOR` 'S'/'N'), `CREDITOS`. Quase toda tabela tem **`EXCLUIDO` 'S'/'N'** — é como o sistema apaga sem apagar — e `ID_FILIAL` (sempre 1 na referência). Cidade por `CODIGO_CIDADE` (IBGE). O script do setor cita colunas que **não existem** no FDB (`descricao_detalhada`, `controla_lote`): ele foi escrito contra uma cópia MySQL de staging.

**Telefones**: o script concatena `TELEFONE`/`TELEFONE2`/`CELULAR` na obs; as três são colunas separadas na origem e vão para os campos próprios ([[feedback_telefones_campos_proprios]]).

**Banco de referência (loja de confecção, Gov. Nunes Freire/MA, out/2026):** 408 itens ativos (todos com NCM, CST, categoria e unidade; **nenhum com código de barras** — a coluna veio nula na origem inteira, é confecção), 64 clientes, 6 fornecedores, 12 categorias, 1 unidade, 22 saldos devedores somando R$ 5.452,50.

Relacionado: [[skill_migrador]] [[reference_moderniza]] [[reference_gestao_loja_gc]] [[reference_firebird_server_privado]]
