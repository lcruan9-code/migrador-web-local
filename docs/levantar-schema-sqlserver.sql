/* ===========================================================================
   Levantamento de schema — origem SQL Server
   ---------------------------------------------------------------------------
   Para que serve: dar ao mapeamento tudo que ele precisa da origem (tabelas,
   colunas, tipos, tamanhos, chaves e volume) SEM precisar restaurar o backup.

   Por que existe: o .BAK do SYSPDV que chegou em 09/09/2026 tem 66,5 GB e o
   arquivo de dados restaurado pede 67,4 GB. Não há volume nesta máquina que
   caiba os dois, e o banco tem um único data file — não dá nem para restaurar
   só o filegroup PRIMARY. Só que o mapeamento nunca precisou dos dados: ele
   precisa do desenho das tabelas, e isso sai daqui em segundos.

   Como usar: abra no SSMS conectado ao banco de origem, escolha o banco no topo
   (USE), rode tudo (F5) e mande os resultados de volta. Em "Results to file"
   (Ctrl+Shift+F) sai um arquivo só, de poucos MB.

   É SOMENTE LEITURA. Nenhum comando aqui altera dado ou estrutura.
   =========================================================================== */

USE [syspdv];   -- << troque pelo nome do banco, se for outro
GO

/* --- 1. Tabelas e volume -----------------------------------------------------
   O volume importa para o mapeamento: tabela com 0 linha muda a leitura de um
   step (é o dado, não é falha) e tabela gigante decide se vale índice ou não. */
SELECT
    s.name                                   AS esquema,
    t.name                                   AS tabela,
    SUM(CASE WHEN p.index_id IN (0,1) THEN p.rows ELSE 0 END) AS linhas
FROM sys.tables t
JOIN sys.schemas s     ON s.schema_id = t.schema_id
LEFT JOIN sys.partitions p ON p.object_id = t.object_id
GROUP BY s.name, t.name
ORDER BY linhas DESC, s.name, t.name;
GO

/* --- 2. Colunas, tipos e tamanhos -------------------------------------------
   É a parte que o mapeamento consome linha por linha: sem o tamanho exato não
   dá para saber onde o fit() corta, e sem a nulabilidade não dá para saber se a
   coluna pode entrar sem valor. */
SELECT
    s.name        AS esquema,
    t.name        AS tabela,
    c.column_id   AS ordem,
    c.name        AS coluna,
    ty.name       AS tipo,
    CASE
        WHEN ty.name IN ('varchar','char','varbinary','binary')
             THEN CASE WHEN c.max_length = -1 THEN -1 ELSE c.max_length END
        WHEN ty.name IN ('nvarchar','nchar')
             THEN CASE WHEN c.max_length = -1 THEN -1 ELSE c.max_length / 2 END
        ELSE NULL
    END           AS tamanho,          -- -1 = MAX
    c.precision,
    c.scale,
    c.is_nullable AS aceita_nulo,
    c.is_identity AS identity_,
    OBJECT_DEFINITION(c.default_object_id) AS valor_padrao
FROM sys.columns c
JOIN sys.tables t   ON t.object_id = c.object_id
JOIN sys.schemas s  ON s.schema_id = t.schema_id
JOIN sys.types ty   ON ty.user_type_id = c.user_type_id
ORDER BY s.name, t.name, c.column_id;
GO

/* --- 3. Chaves primárias ----------------------------------------------------
   Dizem qual é a chave que os mapas de FK do step vão usar, e se ela é
   composta (o que muda a chave do mapa em memória). */
SELECT
    s.name AS esquema, t.name AS tabela, i.name AS chave,
    ic.key_ordinal AS ordem, c.name AS coluna
FROM sys.indexes i
JOIN sys.tables t        ON t.object_id = i.object_id
JOIN sys.schemas s       ON s.schema_id = t.schema_id
JOIN sys.index_columns ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
JOIN sys.columns c       ON c.object_id = ic.object_id AND c.column_id = ic.column_id
WHERE i.is_primary_key = 1
ORDER BY s.name, t.name, ic.key_ordinal;
GO

/* --- 4. Chaves estrangeiras -------------------------------------------------
   É o desenho das ligações. Cada uma vira um mapa em memória no step, porque a
   origem é somente leitura e não dá para fazer UPDATE ... JOIN nela. */
SELECT
    sp.name AS esquema_filho,  tp.name AS tabela_filho,  cp.name AS coluna_filho,
    sr.name AS esquema_pai,    tr.name AS tabela_pai,    cr.name AS coluna_pai,
    fk.name AS constraint_
FROM sys.foreign_keys fk
JOIN sys.foreign_key_columns fkc ON fkc.constraint_object_id = fk.object_id
JOIN sys.tables  tp ON tp.object_id = fkc.parent_object_id
JOIN sys.schemas sp ON sp.schema_id = tp.schema_id
JOIN sys.columns cp ON cp.object_id = fkc.parent_object_id AND cp.column_id = fkc.parent_column_id
JOIN sys.tables  tr ON tr.object_id = fkc.referenced_object_id
JOIN sys.schemas sr ON sr.schema_id = tr.schema_id
JOIN sys.columns cr ON cr.object_id = fkc.referenced_object_id AND cr.column_id = fkc.referenced_column_id
ORDER BY sp.name, tp.name, fk.name, fkc.constraint_column_id;
GO

/* --- 5. Versão e collation --------------------------------------------------
   A versão decide a imagem do container que o worker sobe para restaurar; a
   collation decide se comparação de texto ignora caixa (muda todo filtro do
   step, é a armadilha §3.1 da memória de migração). */
SELECT
    SERVERPROPERTY('ProductVersion')  AS versao,
    SERVERPROPERTY('ProductLevel')    AS nivel,
    SERVERPROPERTY('Edition')         AS edicao,
    SERVERPROPERTY('Collation')       AS collation_servidor,
    DATABASEPROPERTYEX(DB_NAME(),'Collation') AS collation_banco,
    DB_NAME()                         AS banco;
GO
