-- =====================================================================
--  CORRIGIR A DATA do ajuste já aplicado
--  Opcional. Só precisa rodar se o `@DATA_MIGRACAO` da parte 2 foi
--  deixado no valor de exemplo em vez da data daquele cliente.
-- =====================================================================
--
--  POR QUE ISSO IMPORTA
--  O saldo final fica certo de qualquer jeito — a soma não depende da
--  data. O que quebra é a CRONOLOGIA: o lançamento de abertura precisa
--  vir ANTES das vendas, senão qualquer extrato/kardez por período lê
--  venda sem entrada e mostra saldo negativo na janela.
--
--  Medido em 02/12/2026 numa base real: o ajuste ficou carimbado em
--  19/11/2026 08:40:57 enquanto a migração foi em 17/09/2026 11:46:06 e
--  a primeira venda em 17/09/2026 12:48:17. Resultado: 7.823 movimentos
--  do cliente ficaram antes da abertura e 1.648 produtos apareciam com
--  saldo negativo nessa janela (o pior, -26.651).
--
--  >>> FAÇA BACKUP ANTES. <<<
--
-- =====================================================================

USE lc_sistemas;

-- ---------------------------------------------------------------------
-- 1. Qual é a data certa
-- ---------------------------------------------------------------------
-- A migração carimbou a `estoquesaldo` no momento em que rodou, então a
-- menor `datahora_alteracao` dessa tabela É a hora da migração. Rode e
-- copie o valor para o SET lá embaixo.
SELECT MIN(datahora_alteracao) AS data_da_migracao,
       (SELECT MIN(data_hora) FROM lc_sistemas.ajusteestoque WHERE obs = 'MIGRACAO') AS carimbo_atual,
       (SELECT MIN(data_hora) FROM lc_sistemas.estoque WHERE tipo <> 'AE'
         AND descricao_tipo <> 'AJUSTE DE ESTOQUE RAPIDO')                           AS primeiro_movimento
  FROM lc_sistemas.estoquesaldo;

-- ---------------------------------------------------------------------
-- 2. Troque aqui pela data que o bloco 1 mostrou em `data_da_migracao`
-- ---------------------------------------------------------------------
SET @DATA_CERTA = '2026-09-17 11:46:06';

-- ---------------------------------------------------------------------
-- 3. A troca
-- ---------------------------------------------------------------------
START TRANSACTION;

UPDATE lc_sistemas.estoque
   SET data_hora = @DATA_CERTA
 WHERE descricao_tipo = 'AJUSTE DE ESTOQUE RAPIDO'
   AND id_controle IN (SELECT id FROM lc_sistemas.ajusteestoque
                        WHERE obs = 'MIGRACAO');

UPDATE lc_sistemas.ajusteestoque
   SET data_hora = @DATA_CERTA
 WHERE obs = 'MIGRACAO';

-- ---------------------------------------------------------------------
-- 4. Conferência — ainda DENTRO da transação
-- ---------------------------------------------------------------------
-- O esperado:
--   * saldo_total IDÊNTICO ao de antes (mudar data não mexe em saldo);
--   * extrato_sobrando = 0 (continua batendo);
--   * negativos_na_janela = 0 (era isso que se queria consertar).
SELECT (SELECT ROUND(SUM(quantidade),3) FROM lc_sistemas.estoquesaldo) AS saldo_total,
       (SELECT COUNT(*) FROM lc_sistemas.estoquesaldo s
          JOIN lc_sistemas.produto p ON p.id = s.id_produto
          LEFT JOIN (SELECT id_produto, id_empresa, id_localestoque,
                            SUM(CASE WHEN operacao = 'E' THEN quantidade ELSE -quantidade END) AS extrato
                       FROM lc_sistemas.estoque
                      GROUP BY id_produto, id_empresa, id_localestoque) m
            ON  m.id_produto      = s.id_produto
            AND m.id_empresa      = s.id_empresa
            AND m.id_localestoque = s.id_localestoque
         WHERE p.tipo_produto = 'PRODUTO'
           AND ROUND(s.quantidade - COALESCE(m.extrato, 0), 4) > 0)      AS extrato_sobrando,
       (SELECT COUNT(*) FROM (
            SELECT id_produto,
                   SUM(CASE WHEN operacao = 'E' THEN quantidade ELSE -quantidade END) AS saldo
              FROM lc_sistemas.estoque
             WHERE data_hora <= (SELECT MAX(data_hora) FROM lc_sistemas.estoque
                                  WHERE descricao_tipo = 'AJUSTE DE ESTOQUE RAPIDO')
             GROUP BY id_produto) z
         WHERE saldo < 0)                                                 AS negativos_na_janela;

COMMIT;
-- ROLLBACK;   -- use esta no lugar do COMMIT se algo estiver errado
