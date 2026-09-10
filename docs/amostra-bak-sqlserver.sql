/* ===========================================================================
   Backup pequeno de um banco SQL Server grande — só as tabelas da migração
   ---------------------------------------------------------------------------
   O SQL Server NÃO faz backup de tabelas: BACKUP DATABASE é o banco inteiro,
   ou por filegroup. O SYSPDV do cliente tem um único data file de 67 GB, então
   nem o atalho do filegroup existe.

   O caminho é outro: criar um banco pequeno com as tabelas que a migração lê,
   e fazer backup DELE. O .BAK resultante restaura no worker como qualquer
   outro, e o teste continua sendo com dado real do cliente.

   Aposta por trás disso: os 67 GB estão em vendas e movimento, que a migração
   não lê. As 13 tabelas abaixo são cadastro e financeiro — provavelmente poucos
   GB. O PASSO 1 mede antes de copiar, então você confirma isso em segundos.

   ⚠ ATENÇÃO — isto ESCREVE no servidor do cliente:
     · cria um banco novo (precisa de espaço em disco lá, do tamanho medido no
       passo 1) e o apaga no fim, no passo 5;
     · não altera nem lê de forma exclusiva nenhuma tabela do sistema dele —
       são SELECTs;
     · se houver instância de homologação, prefira criar o banco lá.
   Rode passo a passo, conferindo cada resultado. Não rode tudo de uma vez.
   =========================================================================== */


/* ===========================  PASSO 1 — MEDIR  =============================
   Quanto ocupam, de fato, as tabelas que interessam. Rode só isto primeiro:
   se a soma for aceitável, siga; se alguma vier gigante, me mande esta saída
   antes de copiar e a gente decide o corte junto. */

USE [syspdv];   -- << ajuste o nome do banco se for outro
GO

;WITH alvo AS (
    SELECT nome FROM (VALUES
        ('PRODUTO'), ('PRODUTOAUX'), ('TRIBUTACAO'), ('UNIDADE'), ('SECAO'),
        ('GRUPO'), ('FABRICANTE'), ('FORNECEDOR'), ('CLIENTE'), ('ESTOQUE'),
        ('CONTARECEBER'), ('CONTAPAGAR'), ('TB_MUNICIPIO')
    ) AS t(nome)
)
SELECT
    t.name                                    AS tabela,
    SUM(CASE WHEN p.index_id IN (0,1) THEN p.rows ELSE 0 END) AS linhas,
    CAST(SUM(a.total_pages) * 8.0 / 1024 AS DECIMAL(12,1))    AS mb
FROM sys.tables t
JOIN sys.indexes i     ON i.object_id = t.object_id
JOIN sys.partitions p  ON p.object_id = i.object_id AND p.index_id = i.index_id
JOIN sys.allocation_units a ON a.container_id = p.partition_id
WHERE t.name IN (SELECT nome FROM alvo)
GROUP BY t.name
ORDER BY mb DESC;
GO

/* Total, para comparar com o espaço livre do servidor. */
;WITH alvo AS (
    SELECT nome FROM (VALUES
        ('PRODUTO'), ('PRODUTOAUX'), ('TRIBUTACAO'), ('UNIDADE'), ('SECAO'),
        ('GRUPO'), ('FABRICANTE'), ('FORNECEDOR'), ('CLIENTE'), ('ESTOQUE'),
        ('CONTARECEBER'), ('CONTAPAGAR'), ('TB_MUNICIPIO')
    ) AS t(nome)
)
SELECT CAST(SUM(a.total_pages) * 8.0 / 1024 AS DECIMAL(12,1)) AS total_mb
FROM sys.tables t
JOIN sys.indexes i     ON i.object_id = t.object_id
JOIN sys.partitions p  ON p.object_id = i.object_id AND p.index_id = i.index_id
JOIN sys.allocation_units a ON a.container_id = p.partition_id
WHERE t.name IN (SELECT nome FROM alvo);
GO


/* =====================  PASSO 2 — CRIAR O BANCO PEQUENO  ==================== */

USE [master];
GO
IF DB_ID('syspdv_amostra') IS NOT NULL
BEGIN
    ALTER DATABASE [syspdv_amostra] SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE [syspdv_amostra];
END
GO
CREATE DATABASE [syspdv_amostra];
GO
/* Log mínimo na cópia: sem isto o log cresce do tamanho do dado copiado. */
ALTER DATABASE [syspdv_amostra] SET RECOVERY SIMPLE;
GO


/* =======================  PASSO 3 — COPIAR AS TABELAS  ======================
   SELECT ... INTO cria a tabela com as mesmas colunas e tipos e traz os dados.

   O que ele NÃO traz: chave primária, chave estrangeira, índice e default.
   Para o mapeamento isso não faz falta — esses metadados vêm da consulta
   docs/levantar-schema-sqlserver.sql, que você roda no banco ORIGINAL.

   Se alguma tabela não existir nesta versão do sistema, o comando dela falha e
   os outros seguem: me diga qual faltou, porque isso é informação de versão. */

SELECT * INTO [syspdv_amostra].[dbo].[PRODUTO]      FROM [syspdv].[dbo].[PRODUTO];
SELECT * INTO [syspdv_amostra].[dbo].[PRODUTOAUX]   FROM [syspdv].[dbo].[PRODUTOAUX];
SELECT * INTO [syspdv_amostra].[dbo].[TRIBUTACAO]   FROM [syspdv].[dbo].[TRIBUTACAO];
SELECT * INTO [syspdv_amostra].[dbo].[UNIDADE]      FROM [syspdv].[dbo].[UNIDADE];
SELECT * INTO [syspdv_amostra].[dbo].[SECAO]        FROM [syspdv].[dbo].[SECAO];
SELECT * INTO [syspdv_amostra].[dbo].[GRUPO]        FROM [syspdv].[dbo].[GRUPO];
SELECT * INTO [syspdv_amostra].[dbo].[FABRICANTE]   FROM [syspdv].[dbo].[FABRICANTE];
SELECT * INTO [syspdv_amostra].[dbo].[FORNECEDOR]   FROM [syspdv].[dbo].[FORNECEDOR];
SELECT * INTO [syspdv_amostra].[dbo].[CLIENTE]      FROM [syspdv].[dbo].[CLIENTE];
SELECT * INTO [syspdv_amostra].[dbo].[ESTOQUE]      FROM [syspdv].[dbo].[ESTOQUE];
SELECT * INTO [syspdv_amostra].[dbo].[CONTARECEBER] FROM [syspdv].[dbo].[CONTARECEBER];
SELECT * INTO [syspdv_amostra].[dbo].[CONTAPAGAR]   FROM [syspdv].[dbo].[CONTAPAGAR];
SELECT * INTO [syspdv_amostra].[dbo].[TB_MUNICIPIO] FROM [syspdv].[dbo].[TB_MUNICIPIO];
GO

/* Confere o que foi copiado — compare com as linhas do PASSO 1. */
SELECT t.name AS tabela,
       SUM(CASE WHEN p.index_id IN (0,1) THEN p.rows ELSE 0 END) AS linhas
FROM [syspdv_amostra].sys.tables t
JOIN [syspdv_amostra].sys.partitions p ON p.object_id = t.object_id
GROUP BY t.name ORDER BY t.name;
GO


/* =========================  PASSO 4 — BACKUP  ==============================
   WITH COMPRESSION porque o .BAK vai viajar. Ajuste o caminho para uma pasta
   onde o SERVIÇO do SQL Server tenha permissão de escrita. */

BACKUP DATABASE [syspdv_amostra]
    TO DISK = N'C:\Backup\syspdv_amostra.bak'
    WITH INIT, COMPRESSION, STATS = 10,
         NAME = N'SYSPDV - amostra das tabelas da migracao';
GO


/* =====================  PASSO 5 — LIMPAR O SERVIDOR  =======================
   Depois de copiar o .BAK para fora, apague o banco de amostra. Não deixe
   sobrando no servidor do cliente. */

USE [master];
GO
ALTER DATABASE [syspdv_amostra] SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
GO
DROP DATABASE [syspdv_amostra];
GO
