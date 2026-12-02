-- =====================================================================
--  DIAGNÓSTICO — estoque migrado só com `estoquesaldo`
--  Parte 1 de 2. ESTE ARQUIVO SÓ LÊ. Nenhum comando altera dado.
--
--  CONFERIDO contra base real em 02/12/2026 (cliente migrado em 17/09/2026,
--  18.679 produtos): os 8 blocos rodaram sem alteracao e os numeros deram o
--  mesmo que a conferencia independente. Ver a nota da parte 2.
-- =====================================================================
--
--  QUANDO USAR
--  Cliente migrado ANTES de 01/12/2026 (commit dfdfe31). Até ali, o INSERT
--  da `ajusteestoque` usava CONCAT(DATE(NOW()),' ',TIME(NOW())); `TIME` não
--  existe no H2, o comando morria em silêncio no execIgnore, e o efeito era
--  em cadeia:
--
--    ajusteestoque -> vazia (o INSERT falhou)
--    estoque       -> vazia também: ela é populada FROM ajusteestoque
--    estoquesaldo  -> CHEIA: vem FROM produto e não depende das outras
--
--  Resultado: o cliente recebeu o saldo, mas sem o lançamento que o explica.
--  O extrato de estoque não fecha com o saldo.
--
--  COMO RODAR
--  No banco do cliente (MySQL), com o nome do banco no lugar de `lc_sistemas`
--  se for diferente. Rode bloco a bloco e guarde o resultado.
--
--  >>> FAÇA BACKUP DO BANCO ANTES DE RODAR A PARTE 2. <<<
--      Este arquivo não precisa de backup — ele só lê.
--
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1. O quadro geral: confirma que é este o problema
-- ---------------------------------------------------------------------
-- Esperado num cliente afetado: estoquesaldo com milhares de linhas,
-- ajusteestoque em 0 (ou só com ajustes que o PRÓPRIO cliente fez depois).
SELECT 'produto'       AS tabela, COUNT(*) AS linhas FROM lc_sistemas.produto
UNION ALL SELECT 'estoquesaldo',  COUNT(*) FROM lc_sistemas.estoquesaldo
UNION ALL SELECT 'ajusteestoque', COUNT(*) FROM lc_sistemas.ajusteestoque
UNION ALL SELECT 'estoque',       COUNT(*) FROM lc_sistemas.estoque;


-- ---------------------------------------------------------------------
-- 2. Já existe o lançamento da migração?  (trava anti-rodar-duas-vezes)
-- ---------------------------------------------------------------------
-- Se vier QUALQUER linha aqui, a correção JÁ FOI APLICADA. Não rode a
-- parte 2 de novo — ela duplicaria o ajuste.
SELECT COUNT(*) AS ja_corrigido_nao_rodar_parte2
  FROM lc_sistemas.ajusteestoque
 WHERE obs = 'MIGRACAO';


-- ---------------------------------------------------------------------
-- 3. Como o LC grava os movimentos NESTA base
-- ---------------------------------------------------------------------
-- O cálculo da parte 2 soma entrada e subtrai saída pela coluna `operacao`.
-- Confira aqui se a convenção é mesmo 'E' / 'S' e veja que tipos de
-- movimento o cliente gerou desde a migração. Se aparecer alguma operação
-- fora de 'E'/'S', ME MANDE ESTE RESULTADO antes de seguir.
SELECT operacao, tipo, descricao_tipo,
       COUNT(*)                AS movimentos,
       ROUND(SUM(quantidade),3) AS soma_qtd,
       MIN(data_hora)          AS primeiro,
       MAX(data_hora)          AS ultimo
  FROM lc_sistemas.estoque
 GROUP BY operacao, tipo, descricao_tipo
 ORDER BY movimentos DESC;


-- ---------------------------------------------------------------------
-- 4. Empresas e locais de estoque em uso
-- ---------------------------------------------------------------------
-- A correção respeita a empresa e o local de cada linha do estoquesaldo —
-- não assume 1/1. Este bloco mostra o que existe.
SELECT s.id_empresa, s.id_localestoque,
       COUNT(*)                  AS produtos,
       ROUND(SUM(s.quantidade),3) AS saldo_total
  FROM lc_sistemas.estoquesaldo s
 GROUP BY s.id_empresa, s.id_localestoque
 ORDER BY 1, 2;


-- ---------------------------------------------------------------------
-- 5. O NÚMERO QUE DECIDE TUDO: saldo x extrato, por produto
-- ---------------------------------------------------------------------
--   saldo_atual  = o que o LC mostra hoje (estoquesaldo)
--   extrato_hoje = soma dos movimentos já lançados (entradas − saídas)
--   diferenca    = o lançamento que falta
--
-- A diferença é, por construção, o SALDO QUE FOI MIGRADO:
--   saldo_atual  = saldo_migrado + entradas − saidas
--   extrato_hoje =                 entradas − saidas
--   diferenca    = saldo_migrado
--
-- Por isso dá para corrigir sem ter o arquivo original da migração.
SELECT COUNT(*)                                             AS produtos_a_ajustar,
       ROUND(SUM(x.diferenca),3)                            AS soma_das_diferencas,
       SUM(CASE WHEN x.diferenca < 0 THEN 1 ELSE 0 END)     AS com_diferenca_NEGATIVA,
       ROUND(MIN(x.diferenca),3)                            AS menor,
       ROUND(MAX(x.diferenca),3)                            AS maior
  FROM (
    SELECT s.id_produto, s.id_empresa, s.id_localestoque,
           s.quantidade - COALESCE(m.extrato, 0) AS diferenca
      FROM lc_sistemas.estoquesaldo s
      LEFT JOIN (
            SELECT id_produto, id_empresa, id_localestoque,
                   SUM(CASE WHEN operacao = 'E' THEN quantidade ELSE -quantidade END) AS extrato
              FROM lc_sistemas.estoque
             GROUP BY id_produto, id_empresa, id_localestoque
           ) m
        ON  m.id_produto      = s.id_produto
        AND m.id_empresa      = s.id_empresa
        AND m.id_localestoque = s.id_localestoque
  ) x
 WHERE x.diferenca <> 0;

-- ATENÇÃO à coluna `com_diferenca_NEGATIVA`.
-- Diferença negativa quer dizer que o extrato tem MAIS mercadoria do que o
-- saldo — ou seja, aconteceu alguma coisa além da migração (inventário,
-- ajuste manual do cliente, importação). A parte 2 lança isso como SAÍDA,
-- o que é o correto para o extrato fechar, mas se este número for alto,
-- ME MANDE antes de rodar: pode não ser só o buraco da migração.


-- ---------------------------------------------------------------------
-- 6. Os 30 maiores, para o olho humano conferir
-- ---------------------------------------------------------------------
SELECT p.codigo, LEFT(p.nome, 40) AS nome,
       s.id_empresa, s.id_localestoque,
       ROUND(s.quantidade, 3)                  AS saldo_atual,
       ROUND(COALESCE(m.extrato, 0), 3)        AS extrato_hoje,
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
 WHERE s.quantidade - COALESCE(m.extrato, 0) <> 0
 ORDER BY ABS(s.quantidade - COALESCE(m.extrato, 0)) DESC
 LIMIT 30;


-- ---------------------------------------------------------------------
-- 7. Pista da data da migração
-- ---------------------------------------------------------------------
-- O `datahora_alteracao` do estoquesaldo foi gravado pela migração e o LC
-- normalmente não o reescreve. Serve de conferência para a data que você
-- vai informar na parte 2 — não confie só nele, confirme com o registro
-- do job no portal.
SELECT MIN(datahora_alteracao) AS mais_antiga,
       MAX(datahora_alteracao) AS mais_recente,
       COUNT(*)                AS linhas
  FROM lc_sistemas.estoquesaldo;


-- ---------------------------------------------------------------------
-- 8. Produtos COM movimento e SEM saldo registrado
-- ---------------------------------------------------------------------
-- Produto que o cliente movimentou mas que não tem linha no estoquesaldo.
-- A parte 2 NÃO toca nestes (não houve saldo migrado para explicar).
-- Se o número for grande, vale olhar antes.
SELECT COUNT(DISTINCT e.id_produto) AS com_movimento_sem_saldo
  FROM lc_sistemas.estoque e
  LEFT JOIN lc_sistemas.estoquesaldo s
    ON  s.id_produto      = e.id_produto
    AND s.id_empresa      = e.id_empresa
    AND s.id_localestoque = e.id_localestoque
 WHERE s.id_produto IS NULL;
