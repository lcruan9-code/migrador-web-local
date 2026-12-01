-- =====================================================================
--  CORREÇÃO — reconstruir `ajusteestoque` e `estoque` num cliente EM USO
--  Parte 2 de 2. ESTE ARQUIVO ESCREVE NO BANCO.
-- =====================================================================
--
--  >>> FAÇA BACKUP DO BANCO ANTES DE RODAR. <<<
--  >>> RODE A PARTE 1 (diagnóstico) ANTES E CONFIRA OS NÚMEROS. <<<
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
-- Troque pela data/hora do job no portal. No dump do próprio cliente ela
-- aparece no `datahora_alteracao` do estoquesaldo (a parte 1, bloco 7,
-- mostra). Exemplo real: o FARMA CENTER foi migrado em 2026-11-19 08:40:57.
--
-- Usar a data da migração (e não NOW()) põe a entrada inicial ANTES das
-- vendas do cliente no extrato, que é a ordem que faz sentido ler.
SET @DATA_MIGRACAO = '2026-11-19 08:40:57';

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
-- e herda data e quantidade de lá. O NOT EXISTS garante que só entra uma
-- vez: se já houver movimento de migração, não repete.
INSERT INTO lc_sistemas.estoque
       (id_empresa, id_localestoque, id_naturezaoperacao, id_controle,
        id_produto, id_lote, quantidade, data_hora, operacao, tipo,
        descricao_tipo, descricao)
SELECT a.id_empresa, a.id_localestoque, 13, a.id,
       a.id_produto, 0, a.diferenca, a.data_hora, 'E', 'AE',
       'AJUSTE DE ESTOQUE RAPIDO', 'AJUSTE DE ESTOQUE RAPIDO'
  FROM lc_sistemas.ajusteestoque a
 WHERE a.obs = 'MIGRACAO'
   AND NOT EXISTS (
        SELECT 1 FROM (SELECT 1 FROM lc_sistemas.estoque
                        WHERE tipo = 'AE' AND id_controle = a.id LIMIT 1) ja);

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
