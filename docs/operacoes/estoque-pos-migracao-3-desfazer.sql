-- =====================================================================
--  DESFAZER — remove só o que a parte 2 inseriu
-- =====================================================================
--
--  Use se a correção foi aplicada (COMMIT já dado) e você precisa voltar
--  atrás. Remove APENAS as linhas marcadas como da migração; todo
--  movimento que o cliente gerou fica intacto.
--
--  A âncora é `ajusteestoque.obs = 'MIGRACAO'` e, na `estoque`, o
--  `id_controle` que aponta para esses cabeçalhos COM
--  `descricao_tipo = 'AJUSTE DE ESTOQUE RAPIDO'`.
--
--  Faça backup antes, como sempre.
--
--  TESTADO em 02/12/2026 contra a base real de um cliente (18.679
--  produtos, 14.442 saldos), depois de aplicar a parte 2: removeu as
--  13.944 linhas de cada tabela e devolveu a base ao estado EXATO de
--  antes — contagens e checksum linha a linha iguais.
--
-- =====================================================================

-- ---------------------------------------------------------------------
-- 0. O banco em que tudo acontece
-- ---------------------------------------------------------------------
-- NÃO APAGUE ESTA LINHA. O `DELETE` de duas tabelas da versão antiga
-- precisava de um banco selecionado mesmo com todos os nomes escritos por
-- extenso: sem ela o MySQL responde "ERROR 1046 (3D000): No database
-- selected", para no meio e NÃO APAGA NADA — o bloco 1 já terá impresso os
-- números, o que faz parecer que funcionou. Medido em 02/12/2026.
-- Troque o nome aqui se o banco do cliente for outro.
USE lc_sistemas;

-- 1. O que vai sair (confira ANTES de apagar)
--
-- A âncora na `estoque` é a `descricao_tipo`, e NÃO o `tipo`. Motivo
-- medido em 02/12/2026: numa base real corrigida, as linhas do ajuste
-- estavam com `tipo = 'AEC'` (o tipo que o LC usa para ajuste nessa base),
-- não com o `'AE'` que este conjunto de scripts grava. Filtrando por
-- `tipo = 'AE'` o desfazer removia 0 linhas da `estoque` e, mesmo assim,
-- apagava os 13.944 cabeçalhos — deixando o movimento órfão e o estoque
-- inflado. A `descricao_tipo` é igual nas duas variantes, e o ajuste
-- próprio do cliente usa outra ('AJUSTE DE ESTOQUE POR CORRECAO'), então
-- ela separa sem ambiguidade.
SELECT 'estoque a remover' AS o_que, COUNT(*) AS linhas
  FROM lc_sistemas.estoque e
  JOIN lc_sistemas.ajusteestoque a ON a.id = e.id_controle
 WHERE a.obs = 'MIGRACAO'
   AND e.descricao_tipo = 'AJUSTE DE ESTOQUE RAPIDO'
UNION ALL
SELECT 'ajusteestoque a remover', COUNT(*)
  FROM lc_sistemas.ajusteestoque
 WHERE obs = 'MIGRACAO';

-- As duas linhas acima TÊM de dar o mesmo número. Se a primeira vier 0 e a
-- segunda não, PARE: a âncora não está achando o movimento e apagar só o
-- cabeçalho deixaria a base pior do que está.

-- 2. Remoção, na ordem certa: o movimento antes do cabeçalho.
START TRANSACTION;

-- Subconsulta em vez de `DELETE e FROM ... JOIN ...`: faz o mesmo, não
-- depende do banco selecionado e aponta só para a tabela que vai perder
-- linhas. A `estoque` e a `ajusteestoque` são tabelas diferentes, então o
-- MySQL aceita a subconsulta sem reclamar de ler e apagar ao mesmo tempo.
DELETE FROM lc_sistemas.estoque
 WHERE descricao_tipo = 'AJUSTE DE ESTOQUE RAPIDO'
   AND id_controle IN (SELECT id FROM lc_sistemas.ajusteestoque
                        WHERE obs = 'MIGRACAO');

DELETE FROM lc_sistemas.ajusteestoque
 WHERE obs = 'MIGRACAO';

-- 3. Conferência: as três contagens abaixo têm de dar 0, e o saldo_total
--    tem de continuar o mesmo de antes (o desfazer não mexe no saldo).
SELECT (SELECT COUNT(*) FROM lc_sistemas.ajusteestoque WHERE obs = 'MIGRACAO') AS sobrou_ajuste,
       (SELECT COUNT(*) FROM lc_sistemas.estoque e
          JOIN lc_sistemas.ajusteestoque a ON a.id = e.id_controle
         WHERE a.obs = 'MIGRACAO')                                              AS sobrou_estoque,
       (SELECT COUNT(*) FROM lc_sistemas.estoque
         WHERE descricao_tipo = 'AJUSTE DE ESTOQUE RAPIDO')                     AS sobrou_movimento,
       (SELECT ROUND(SUM(quantidade),3) FROM lc_sistemas.estoquesaldo)          AS saldo_total;

COMMIT;
-- ROLLBACK;   -- use esta no lugar do COMMIT se algo estiver errado
