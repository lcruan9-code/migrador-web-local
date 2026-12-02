-- =====================================================================
--  CORREÇÃO — reconstruir `ajusteestoque` e `estoque` num cliente EM USO
--  Parte 2 de 2. ESTE ARQUIVO ESCREVE NO BANCO.
-- =====================================================================
--
--  >>> FAÇA BACKUP DO BANCO ANTES DE RODAR. <<<
--  >>> RODE A PARTE 1 (diagnóstico) ANTES E CONFIRA OS NÚMEROS. <<<
--
--  TESTADO em MySQL 5.7, num cenário que imita o cliente: três produtos
--  com saldo migrado 10 cada, em situações diferentes — um sem movimento,
--  um que vendeu 3, e um que comprou 5 e vendeu 2. O ajuste recuperou
--  10,000 nos três, o extrato passou a bater com o saldo nos três, e o
--  produto de tipo SERVICO ficou de fora. Rodar duas vezes não duplica.
--
--  TESTADO TAMBEM CONTRA BASE REAL em 02/12/2026 (MySQL 5.7 descartavel,
--  copia do dump do cliente: 18.679 produtos, 14.442 saldos, migrado em
--  17/09/2026 11:46). Reconstruiu 13.944 linhas em cada tabela; o
--  `estoquesaldo` nao mudou (398.765,354 antes e depois), o movimento que o
--  cliente gerou ficou intacto (checksum linha a linha igual) e nao sobrou
--  nenhum orfao. A prova de que a conta esta certa: a `produto.estoque`
--  guarda ainda hoje o saldo que a migracao gravou (o LC nao a reescreve nas
--  vendas), e a diferenca calculada bateu com ela em TODOS os 13.944
--  produtos, com erro absoluto 0,000. Rodado duas vezes: zero duplicacao.
--
--  O QUE ELE FAZ
--  Insere o lançamento de estoque que a migração deixou de gravar. Não
--  apaga NADA: todo movimento que o cliente gerou depois da migração fica
--  intacto. Só acrescenta as linhas que faltam.
--
--  POR QUE NÃO LANÇAR O SALDO ATUAL
--  O cliente já vendeu e comprou. Esses movimentos JÁ ESTÃO em `estoque`.
--  Lançar o saldo atual como entrada inicial faria o extrato mostrar o
--  dobro. O que falta é a DIFERENÇA — e ela é, por construção, o próprio
--  saldo que foi migrado:
--
--     saldo_atual  = saldo_migrado + entradas - saidas
--     extrato_hoje =                 entradas - saidas
--     ---------------------------------------------------
--     diferenca    = saldo_migrado
--
--  Depois disto, extrato e saldo passam a fechar.
--
--  O QUE ELE NÃO FAZ
--  * Não mexe em `estoquesaldo` — o saldo que o cliente vê hoje continua
--    exatamente o mesmo. Esta correção é só do histórico.
--  * Não toca em produto com diferença NEGATIVA. Negativo significa que
--    houve algo além do buraco da migração (inventário, ajuste manual).
--    O bloco 5 lista esses casos para você decidir um a um.
--  * Não toca em produto sem linha em `estoquesaldo`.
--
-- =====================================================================


-- ---------------------------------------------------------------------
-- 0. PARÂMETRO: a data da migração
-- ---------------------------------------------------------------------
-- NAO precisa digitar nada aqui: a data sai da propria base. A migracao
-- carimbou a `estoquesaldo` no momento em que rodou, entao a MENOR
-- `datahora_alteracao` dessa tabela E a hora da migracao. A parte 4 usa a
-- mesma fonte.
--
-- Por que a data importa: o saldo final nao depende dela, mas a CRONOLOGIA
-- sim. A entrada inicial tem de vir ANTES das vendas do cliente, senao
-- qualquer extrato/kardex por periodo le venda sem entrada e mostra saldo
-- negativo na janela. Medido em 02/12/2026: rodando com a data de exemplo
-- (19/11) num cliente migrado em 17/09, um kardex fechando em 15/10 dava
-- 731 produtos negativos; com a data certa, 3.
--
-- Esta linha era um `SET` fixo com uma data de exemplo, e numa rodada real
-- ela passou direto sem ninguem trocar. Por isso virou consulta.
SET @DATA_MIGRACAO = (SELECT MIN(datahora_alteracao) FROM lc_sistemas.estoquesaldo);

-- Confira o que ele pegou ANTES de seguir. Se vier NULL ou uma data que nao
-- bate com o job no portal, pare e ponha a data a mao no lugar da consulta.
SELECT @DATA_MIGRACAO AS data_da_migracao_que_sera_usada;

-- Usuário a quem o lançamento fica atribuído. 1 = o usuário padrão do LC.
SET @ID_USUARIO = 1;


-- ---------------------------------------------------------------------
-- 1. CONFERÊNCIA ANTES  (guarde este resultado)
-- ---------------------------------------------------------------------
SELECT 'ANTES' AS momento,
       (SELECT COUNT(*) FROM lc_sistemas.estoquesaldo)  AS estoquesaldo,
       (SELECT COUNT(*) FROM lc_sistemas.ajusteestoque) AS ajusteestoque,
       (SELECT COUNT(*) FROM lc_sistemas.estoque)       AS estoque,
       (SELECT ROUND(SUM(quantidade),3) FROM lc_sistemas.estoquesaldo) AS saldo_total;


-- ---------------------------------------------------------------------
-- 2. A correção, dentro de uma transação
-- ---------------------------------------------------------------------
START TRANSACTION;

-- 2.1 — ajusteestoque: o cabeçalho do lançamento.
--
-- O NOT EXISTS no fim é a trava anti-rodar-duas-vezes: se já houver
-- qualquer linha com obs = 'MIGRACAO', este INSERT não insere nada.
-- Rodar o script de novo por engano não duplica.
INSERT INTO lc_sistemas.ajusteestoque
       (id_empresa, id_localestoque, id_naturezaoperacao, id_usuario,
        id_produto, id_lote, estoque_desejado, estoque_antigo, diferenca,
        data_hora, obs, status)
SELECT d.id_empresa, d.id_localestoque, 13, @ID_USUARIO,
       d.id_produto, 0,
       d.diferenca,          -- estoque_desejado: o saldo que a migração trouxe
       0.000,                -- estoque_antigo: antes da migração não havia nada
       d.diferenca,
       @DATA_MIGRACAO, 'MIGRACAO', 'AEC'
  FROM (
        SELECT s.id_produto, s.id_empresa, s.id_localestoque,
               ROUND(s.quantidade - COALESCE(m.extrato, 0), 4) AS diferenca
          FROM lc_sistemas.estoquesaldo s
          JOIN lc_sistemas.produto p ON p.id = s.id_produto
          LEFT JOIN (
                SELECT id_produto, id_empresa, id_localestoque,
                       SUM(CASE WHEN operacao = 'E' THEN quantidade ELSE -quantidade END) AS extrato
                  FROM lc_sistemas.estoque
                 GROUP BY id_produto, id_empresa, id_localestoque
               ) m
            ON  m.id_produto      = s.id_produto
            AND m.id_empresa      = s.id_empresa
            AND m.id_localestoque = s.id_localestoque
         WHERE p.tipo_produto = 'PRODUTO'
       ) d
 WHERE d.diferenca > 0
   AND NOT EXISTS (
        SELECT 1 FROM (SELECT 1 FROM lc_sistemas.ajusteestoque
                        WHERE obs = 'MIGRACAO' LIMIT 1) ja);

-- 2.2 — estoque: o movimento, apontando para o cabeçalho acima.
--
-- Sai de `ajusteestoque WHERE obs = 'MIGRACAO'`, como no script do setor,
-- e herda data e quantidade de lá.
--
-- A trava anti-duplicação é um LEFT JOIN ... IS NULL, e NÃO um NOT EXISTS
-- correlacionado: no MySQL a derived table não enxerga a query externa, e
-- `... FROM (SELECT ... WHERE id_controle = a.id) ja` dava
-- "Unknown column 'a.id' in 'where clause'". A derived table precisa ser
-- fechada em si mesma — por isso o LEFT JOIN acontece DENTRO dela e o
-- INSERT só lê o resultado. Testado em MySQL 5.7, inclusive rodando duas
-- vezes (não duplica).
-- O tipo do movimento e AEC, nao AE. Medido em 02/12/2026: os ajustes que o
-- proprio LC grava usam AEC, e AE nao aparece em base nenhuma dele. O worker
-- gravava AE desde sempre; corrigido junto com este script. O saldo fecha igual
-- dos dois jeitos - o tipo so muda como o LC rotula o lancamento nas telas e no
-- kardex. A `ajusteestoque.status` ja era AEC e continua.
INSERT INTO lc_sistemas.estoque
       (id_empresa, id_localestoque, id_naturezaoperacao, id_controle,
        id_produto, id_lote, quantidade, data_hora, operacao, tipo,
        descricao_tipo, descricao)
SELECT x.id_empresa, x.id_localestoque, 13, x.id,
       x.id_produto, 0, x.diferenca, x.data_hora, 'E', 'AEC',
       'AJUSTE DE ESTOQUE RAPIDO', 'AJUSTE DE ESTOQUE RAPIDO'
  FROM (
        SELECT a.id, a.id_empresa, a.id_localestoque, a.id_produto,
               a.diferenca, a.data_hora
          FROM lc_sistemas.ajusteestoque a
          LEFT JOIN lc_sistemas.estoque e
            -- A ancora e' a `descricao_tipo`, NAO o `tipo`. Medido em
            -- 02/12/2026 numa base real: as linhas do ajuste ficaram com
            -- `tipo = 'AEC'` enquanto o INSERT ainda gravava 'AE'. Hoje os
            -- dois gravam AEC (o worker tambem), mas a ancora continua na
            -- `descricao_tipo` porque as duas variantes ja estao no mundo.
            -- Com a trava olhando `tipo = 'AE'`, rodar o script uma
            -- segunda vez DUPLICAVA as 13.944 linhas de movimento (medido:
            -- estoque 23.980 -> 37.924) enquanto o cabecalho, protegido por
            -- outra trava, nao duplicava. A `descricao_tipo` e' igual nas
            -- duas variantes e o ajuste proprio do cliente usa outra.
            ON e.id_controle = a.id
           AND e.descricao_tipo = 'AJUSTE DE ESTOQUE RAPIDO'
         WHERE a.obs = 'MIGRACAO'
           AND e.id IS NULL
       ) x;

-- ---------------------------------------------------------------------
-- 3. CONFERÊNCIA DEPOIS — ainda DENTRO da transação
-- ---------------------------------------------------------------------
-- Leia antes de confirmar. O esperado:
--   * ajusteestoque e estoque com o MESMO número de linhas;
--   * `extrato_bate_com_saldo` = 0 (nenhum produto sobrando com diferença);
--   * saldo_total IDÊNTICO ao do bloco 1 — a correção não mexe no saldo.
SELECT 'DEPOIS' AS momento,
       (SELECT COUNT(*) FROM lc_sistemas.estoquesaldo)  AS estoquesaldo,
       (SELECT COUNT(*) FROM lc_sistemas.ajusteestoque) AS ajusteestoque,
       (SELECT COUNT(*) FROM lc_sistemas.estoque)       AS estoque,
       (SELECT ROUND(SUM(quantidade),3) FROM lc_sistemas.estoquesaldo) AS saldo_total,
       (SELECT COUNT(*) FROM lc_sistemas.ajusteestoque WHERE obs = 'MIGRACAO') AS lancados_agora;

SELECT COUNT(*) AS extrato_bate_com_saldo_quando_zero
  FROM lc_sistemas.estoquesaldo s
  JOIN lc_sistemas.produto p ON p.id = s.id_produto
  LEFT JOIN (
        SELECT id_produto, id_empresa, id_localestoque,
               SUM(CASE WHEN operacao = 'E' THEN quantidade ELSE -quantidade END) AS extrato
          FROM lc_sistemas.estoque
         GROUP BY id_produto, id_empresa, id_localestoque
       ) m
    ON  m.id_produto      = s.id_produto
    AND m.id_empresa      = s.id_empresa
    AND m.id_localestoque = s.id_localestoque
 WHERE p.tipo_produto = 'PRODUTO'
   AND ROUND(s.quantidade - COALESCE(m.extrato, 0), 4) > 0;

-- ---------------------------------------------------------------------
-- 4. CONFIRMAR OU DESFAZER  — escolha UMA das duas linhas
-- ---------------------------------------------------------------------
-- Se os números do bloco 3 estiverem certos:
COMMIT;

-- Se algo estiver errado, rode ISTO em vez do COMMIT (nada fica gravado):
-- ROLLBACK;


-- ---------------------------------------------------------------------
-- 5. CASOS QUE O SCRIPT NÃO TOCOU — para você decidir um a um
-- ---------------------------------------------------------------------
-- 5.1 Diferença NEGATIVA: o extrato tem mais mercadoria que o saldo.
--     Não é o buraco da migração; é inventário, ajuste manual ou
--     importação. Rode e me mande se aparecer alguma coisa.
SELECT p.codigo, LEFT(p.nome, 40) AS nome, s.id_empresa, s.id_localestoque,
       ROUND(s.quantidade, 3) AS saldo_atual,
       ROUND(COALESCE(m.extrato, 0), 3) AS extrato,
       ROUND(s.quantidade - COALESCE(m.extrato, 0), 3) AS diferenca
  FROM lc_sistemas.estoquesaldo s
  JOIN lc_sistemas.produto p ON p.id = s.id_produto
  LEFT JOIN (
        SELECT id_produto, id_empresa, id_localestoque,
               SUM(CASE WHEN operacao = 'E' THEN quantidade ELSE -quantidade END) AS extrato
          FROM lc_sistemas.estoque
         GROUP BY id_produto, id_empresa, id_localestoque
       ) m
    ON  m.id_produto      = s.id_produto
    AND m.id_empresa      = s.id_empresa
    AND m.id_localestoque = s.id_localestoque
 WHERE ROUND(s.quantidade - COALESCE(m.extrato, 0), 4) < 0
 ORDER BY (s.quantidade - COALESCE(m.extrato, 0))
 LIMIT 50;

-- 5.2 Produto que não é 'PRODUTO' (serviço, por exemplo) e ficou de fora.
SELECT p.tipo_produto, COUNT(*) AS produtos_fora_do_ajuste
  FROM lc_sistemas.estoquesaldo s
  JOIN lc_sistemas.produto p ON p.id = s.id_produto
 WHERE p.tipo_produto <> 'PRODUTO' OR p.tipo_produto IS NULL
 GROUP BY p.tipo_produto;
