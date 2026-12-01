-- =====================================================================
--  DESFAZER — remove só o que a parte 2 inseriu
-- =====================================================================
--
--  Use se a correção foi aplicada (COMMIT já dado) e você precisa voltar
--  atrás. Remove APENAS as linhas marcadas como da migração; todo
--  movimento que o cliente gerou fica intacto.
--
--  A âncora é `ajusteestoque.obs = 'MIGRACAO'` e, na `estoque`, o
--  `id_controle` que aponta para esses cabeçalhos com `tipo = 'AE'`.
--
--  Faça backup antes, como sempre.
--
-- =====================================================================

-- 1. O que vai sair (confira ANTES de apagar)
SELECT 'estoque a remover' AS o_que, COUNT(*) AS linhas
  FROM lc_sistemas.estoque e
  JOIN lc_sistemas.ajusteestoque a ON a.id = e.id_controle
 WHERE a.obs = 'MIGRACAO' AND e.tipo = 'AE'
UNION ALL
SELECT 'ajusteestoque a remover', COUNT(*)
  FROM lc_sistemas.ajusteestoque
 WHERE obs = 'MIGRACAO';

-- 2. Remoção, na ordem certa: o movimento antes do cabeçalho.
START TRANSACTION;

DELETE e
  FROM lc_sistemas.estoque e
  JOIN lc_sistemas.ajusteestoque a ON a.id = e.id_controle
 WHERE a.obs = 'MIGRACAO' AND e.tipo = 'AE';

DELETE FROM lc_sistemas.ajusteestoque
 WHERE obs = 'MIGRACAO';

-- 3. Conferência: as duas contagens abaixo têm de dar 0, e o saldo_total
--    tem de continuar o mesmo de antes (o desfazer não mexe no saldo).
SELECT (SELECT COUNT(*) FROM lc_sistemas.ajusteestoque WHERE obs = 'MIGRACAO') AS sobrou_ajuste,
       (SELECT COUNT(*) FROM lc_sistemas.estoque e
          JOIN lc_sistemas.ajusteestoque a ON a.id = e.id_controle
         WHERE a.obs = 'MIGRACAO')                                              AS sobrou_estoque,
       (SELECT ROUND(SUM(quantidade),3) FROM lc_sistemas.estoquesaldo)          AS saldo_total;

COMMIT;
-- ROLLBACK;   -- use esta no lugar do COMMIT se algo estiver errado
