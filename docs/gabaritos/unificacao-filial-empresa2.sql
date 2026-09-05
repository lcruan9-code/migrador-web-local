/* ============================================================================
   GABARITO DA UNIFICACAO — NAO E' PARA RODAR EM PRODUCAO A PARTIR DAQUI.
   ----------------------------------------------------------------------------
   Este arquivo e' a REFERENCIA da implementacao do unificador no worker
   (syspdv/unificador/). Foi executado e conferido contra os bancos reais da
   MDV COMERCIAL em 2026-09-03; os steps Java precisam produzir exatamente os
   mesmos numeros.

   Ja se perdeu uma vez (estava so' em Downloads). Se mudar a regra, mude aqui
   junto com o codigo.

   DIVERGENCIA CONHECIDA — `documento` do financeiro:
   o BLOCO 10 abaixo copia `r.documento` / `p.documento` do original. Depois
   desta rodada ficou decidido que, para empresa de destino >= 2, o campo
   `documento` vai com '00', porque ele guarda o id da venda/entrada da origem,
   que NAO e' migrada — apontaria para registro inexistente. A implementacao
   deve gravar '00'; este arquivo mantem o texto original da rodada validada.
   ========================================================================== */

/* ============================================================================
   UNIFICACAO  ->  banco `empresa` (FILIAL)  DENTRO DE  `lc_sistemas` (MATRIZ)
   ----------------------------------------------------------------------------
   Cadastro (produto/cliente/fornecedor) = UNIFICADO na empresa 1
   Estoque                               = SEPARADO  no local 3 (empresa 2)
   Financeiro (receber/pagar)            = SEPARADO  na empresa 2

   REGRAS DE DEDUPLICACAO
     produto     : codigo_barras -> nome exato -> novo   (desempate MIN(id))
     cliente     : cpf_cnpj valido                       (desempate MIN(id))
     fornecedor  : cnpj_cpf valido -> nome               (desempate MIN(id))
     documentos zerados (000...) NUNCA sao usados como chave
     CLIENTE FINAL / SAIDAS (ids 1 e 2 da filial) NAO sao migrados

   COMO RODAR
     Execute BLOCO A BLOCO, na ordem. Cada bloco DML esta em transacao com
     relatorio de conferencia antes do COMMIT. Se o relatorio acusar
     divergencia, troque o COMMIT pelo ROLLBACK que esta logo abaixo dele.
     FACA BACKUP DE lc_sistemas ANTES DE COMECAR.
   ========================================================================== */


/* ############################################################################
   BLOCO 0 - PARAMETROS  (rode junto com CADA bloco: variaveis sao por sessao)
   ######################################################################### */
SET @empresa       := 2;    -- empresa DESTINO do estoque e do financeiro
SET @local_estoque := 3;    -- localestoque da empresa 2  (NAO e 2!)
SET @empresa_cad   := 1;    -- empresa do cadastro unificado
SET @grupo_trib    := 1;    -- GRUPO PADRAO (filial nao tem tributacao)
SET @cst_padrao    := 14;   -- CSOSN 102
SET @cfop_padrao   := 289;  -- CFOP 5102
SET @plano_receber := 29;   -- Vendas
SET @plano_pagar   := 109;  -- Compras de Mercadorias
SET @conta_mov     := 1;    -- CAIXA EMPRESA
SET @nat_ajuste    := 13;   -- Ajuste de estoque por correcao de divergencia (E)
SET @usuario       := 1;
SET @carimbo       := CONCAT('ORIGEM FILIAL (banco empresa) - MIGRADO EM ', DATE(NOW()));

SELECT @empresa emp, @local_estoque local_est, @empresa_cad cad, @grupo_trib grupo;


/* ############################################################################
   BLOCO 1 - PREPARO  (DDL - fora de transacao)
   ######################################################################### */

-- 1.1 indices de apoio  (se ja existirem, o erro 1061 pode ser ignorado)
CREATE INDEX idx_mig_lc_prod_barras  ON lc_sistemas.produto (codigo_barras);
CREATE INDEX idx_mig_lc_prod_nome    ON lc_sistemas.produto (nome);
CREATE INDEX idx_mig_emp_prod_barras ON empresa.produto (codigo_barras);
CREATE INDEX idx_mig_emp_prod_nome   ON empresa.produto (nome);
CREATE INDEX idx_mig_lc_cli_doc      ON lc_sistemas.cliente (cpf_cnpj);
CREATE INDEX idx_mig_emp_cli_doc     ON empresa.cliente (cpf_cnpj);

-- 1.2 tabelas de de-para (ficam no banco para auditoria)
DROP TABLE IF EXISTS lc_sistemas.mig_map_fornecedor;
CREATE TABLE lc_sistemas.mig_map_fornecedor (
  id_origem  INT NOT NULL PRIMARY KEY,
  id_destino INT NULL,
  criterio   VARCHAR(20) NULL,
  KEY ix_dest (id_destino)
) ENGINE=InnoDB;

DROP TABLE IF EXISTS lc_sistemas.mig_map_cliente;
CREATE TABLE lc_sistemas.mig_map_cliente (
  id_origem  INT NOT NULL PRIMARY KEY,
  id_destino INT NULL,
  criterio   VARCHAR(20) NULL,
  KEY ix_dest (id_destino)
) ENGINE=InnoDB;

DROP TABLE IF EXISTS lc_sistemas.mig_map_produto;
CREATE TABLE lc_sistemas.mig_map_produto (
  id_origem       INT NOT NULL PRIMARY KEY,
  id_destino      INT NULL,
  id_lider_origem INT NULL,   -- dedup interno da filial (nomes repetidos)
  criterio        VARCHAR(20) NULL,
  KEY ix_dest (id_destino),
  KEY ix_lider (id_lider_origem)
) ENGINE=InnoDB;

-- 1.3 coluna temporaria para amarrar o registro novo a sua origem
ALTER TABLE lc_sistemas.fornecedor ADD COLUMN mig_id_origem INT NULL;
ALTER TABLE lc_sistemas.cliente    ADD COLUMN mig_id_origem INT NULL;
ALTER TABLE lc_sistemas.produto    ADD COLUMN mig_id_origem INT NULL;

-- 1.4 colunas de texto na filial para resolver os cadastros auxiliares por NOME
ALTER TABLE empresa.produto
  ADD COLUMN mig_categoria    VARCHAR(100) NULL,
  ADD COLUMN mig_subcategoria VARCHAR(100) NULL,
  ADD COLUMN mig_fabricante   VARCHAR(100) NULL,
  ADD COLUMN mig_unidade      VARCHAR(10)  NULL,
  ADD COLUMN mig_ncm          VARCHAR(10)  NULL,
  ADD COLUMN mig_cest         VARCHAR(10)  NULL;

UPDATE empresa.produto p INNER JOIN empresa.categoria    c ON c.id = p.id_categoria    SET p.mig_categoria    = c.nome      WHERE c.nome <> 'PADRAO';
UPDATE empresa.produto p INNER JOIN empresa.subcategoria c ON c.id = p.id_subcategoria SET p.mig_subcategoria = c.nome      WHERE c.nome <> 'PADRAO';
UPDATE empresa.produto p INNER JOIN empresa.fabricante   c ON c.id = p.id_fabricante   SET p.mig_fabricante   = c.nome      WHERE c.nome <> 'PADRAO';
UPDATE empresa.produto p INNER JOIN empresa.unidade      c ON c.id = p.id_unidade      SET p.mig_unidade      = c.descricao;
UPDATE empresa.produto p INNER JOIN empresa.ncm          c ON c.id = p.id_ncm          SET p.mig_ncm          = c.codigo;
UPDATE empresa.produto p INNER JOIN empresa.cest         c ON c.id = p.id_cest         SET p.mig_cest         = c.cest;


/* ############################################################################
   BLOCO 2 - DE-PARA FORNECEDOR   (so escreve nas tabelas mig_*)
   ######################################################################### */
INSERT INTO lc_sistemas.mig_map_fornecedor (id_origem) SELECT id FROM empresa.fornecedor;

-- 2.1 por CNPJ/CPF valido
UPDATE lc_sistemas.mig_map_fornecedor m
INNER JOIN empresa.fornecedor e ON e.id = m.id_origem
SET m.id_destino = (SELECT MIN(l.id) FROM lc_sistemas.fornecedor l WHERE l.cnpj_cpf = e.cnpj_cpf),
    m.criterio   = 'CNPJ'
WHERE LENGTH(REPLACE(REPLACE(REPLACE(IFNULL(e.cnpj_cpf,''),'.',''),'-',''),'/','')) >= 11
  AND REPLACE(REPLACE(REPLACE(e.cnpj_cpf,'.',''),'-',''),'/','') NOT IN ('00000000000','00000000000000')
  AND EXISTS (SELECT 1 FROM lc_sistemas.fornecedor l WHERE l.cnpj_cpf = e.cnpj_cpf);

-- 2.2 fallback por NOME (resolve PADRAO / AJUSTE DE ESTOQUE e cia)
UPDATE lc_sistemas.mig_map_fornecedor m
INNER JOIN empresa.fornecedor e ON e.id = m.id_origem
SET m.id_destino = (SELECT MIN(l.id) FROM lc_sistemas.fornecedor l WHERE l.nome = e.nome),
    m.criterio   = 'NOME'
WHERE m.id_destino IS NULL
  AND LENGTH(IFNULL(e.nome,'')) >= 1
  AND EXISTS (SELECT 1 FROM lc_sistemas.fornecedor l WHERE l.nome = e.nome);

SELECT IFNULL(criterio,'(NOVO)') criterio, COUNT(*) qtd FROM lc_sistemas.mig_map_fornecedor GROUP BY 1;


/* ############################################################################
   BLOCO 3 - DE-PARA CLIENTE   (so escreve nas tabelas mig_*)
   ######################################################################### */
INSERT INTO lc_sistemas.mig_map_cliente (id_origem)
SELECT id FROM empresa.cliente WHERE id NOT IN (1,2);   -- 1=CLIENTE FINAL 2=SAIDAS

UPDATE lc_sistemas.mig_map_cliente m
INNER JOIN empresa.cliente e ON e.id = m.id_origem
SET m.id_destino = (SELECT MIN(l.id) FROM lc_sistemas.cliente l WHERE l.cpf_cnpj = e.cpf_cnpj),
    m.criterio   = 'CPF_CNPJ'
WHERE LENGTH(REPLACE(REPLACE(REPLACE(IFNULL(e.cpf_cnpj,''),'.',''),'-',''),'/','')) >= 11
  AND REPLACE(REPLACE(REPLACE(e.cpf_cnpj,'.',''),'-',''),'/','') NOT IN ('00000000000','00000000000000')
  AND EXISTS (SELECT 1 FROM lc_sistemas.cliente l WHERE l.cpf_cnpj = e.cpf_cnpj);

SELECT IFNULL(criterio,'(NOVO)') criterio, COUNT(*) qtd FROM lc_sistemas.mig_map_cliente GROUP BY 1;


/* ############################################################################
   BLOCO 4 - DE-PARA PRODUTO   (barras -> nome -> lider interno)
   ######################################################################### */
INSERT INTO lc_sistemas.mig_map_produto (id_origem) SELECT id FROM empresa.produto;

-- 4.1 casamento por CODIGO DE BARRAS (prioridade)
UPDATE lc_sistemas.mig_map_produto m
INNER JOIN empresa.produto e ON e.id = m.id_origem
SET m.id_destino = (SELECT MIN(l.id) FROM lc_sistemas.produto l WHERE l.codigo_barras = e.codigo_barras),
    m.criterio   = 'BARRAS'
WHERE LENGTH(IFNULL(e.codigo_barras,'')) >= 1
  AND EXISTS (SELECT 1 FROM lc_sistemas.produto l WHERE l.codigo_barras = e.codigo_barras);

-- 4.2 casamento por NOME exato (so para quem sobrou)
UPDATE lc_sistemas.mig_map_produto m
INNER JOIN empresa.produto e ON e.id = m.id_origem
SET m.id_destino = (SELECT MIN(l.id) FROM lc_sistemas.produto l WHERE l.nome = e.nome),
    m.criterio   = 'NOME'
WHERE m.id_destino IS NULL
  AND LENGTH(IFNULL(e.nome,'')) >= 1
  AND EXISTS (SELECT 1 FROM lc_sistemas.produto l WHERE l.nome = e.nome);

-- 4.3 dedup INTERNO da filial: entre os que sobraram, nomes repetidos elegem
--     um LIDER (menor id). So o lider vira produto novo; os demais apontam
--     para ele e tem o estoque SOMADO.
DROP TABLE IF EXISTS lc_sistemas.mig_tmp_lider;
CREATE TABLE lc_sistemas.mig_tmp_lider (
  nome     VARCHAR(250) NOT NULL PRIMARY KEY,
  id_lider INT NOT NULL
) ENGINE=InnoDB;

INSERT INTO lc_sistemas.mig_tmp_lider (nome, id_lider)
SELECT e.nome, MIN(e.id)
FROM empresa.produto e
INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = e.id
WHERE m.id_destino IS NULL AND LENGTH(IFNULL(e.nome,'')) >= 1
GROUP BY e.nome;

UPDATE lc_sistemas.mig_map_produto m
INNER JOIN empresa.produto e           ON e.id   = m.id_origem
INNER JOIN lc_sistemas.mig_tmp_lider t ON t.nome = e.nome
SET m.id_lider_origem = t.id_lider
WHERE m.id_destino IS NULL;

-- produtos sem nome e sem casamento: cada um e lider de si mesmo
UPDATE lc_sistemas.mig_map_produto
SET id_lider_origem = id_origem
WHERE id_destino IS NULL AND id_lider_origem IS NULL;

SELECT IFNULL(criterio,'(NOVO)') criterio, COUNT(*) qtd,
       COUNT(DISTINCT id_lider_origem) lideres
FROM lc_sistemas.mig_map_produto GROUP BY 1;


/* ############################################################################
   BLOCO 5 - CADASTROS AUXILIARES  (SO ACRESCENTA o que falta - nenhum DELETE)
   ######################################################################### */
START TRANSACTION;

  INSERT INTO lc_sistemas.categoria (nome, comissao, pode_gourmet, datahora_alteracao, ativo)
  SELECT DISTINCT e.mig_categoria, 0.0, 'SIM', NOW(), 1
  FROM empresa.produto e
  INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL AND m.id_lider_origem = e.id
    AND LENGTH(IFNULL(e.mig_categoria,'')) >= 1
    AND NOT EXISTS (SELECT 1 FROM lc_sistemas.categoria c WHERE c.nome = e.mig_categoria);

  INSERT INTO lc_sistemas.subcategoria (id_categoria, nome, datahora_alteracao, ativo)
  SELECT DISTINCT 1, e.mig_subcategoria, NOW(), 1
  FROM empresa.produto e
  INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL AND m.id_lider_origem = e.id
    AND LENGTH(IFNULL(e.mig_subcategoria,'')) >= 1
    AND NOT EXISTS (SELECT 1 FROM lc_sistemas.subcategoria c WHERE c.nome = e.mig_subcategoria);

  INSERT INTO lc_sistemas.fabricante (nome, datahora_alteracao, ativo)
  SELECT DISTINCT e.mig_fabricante, NOW(), 1
  FROM empresa.produto e
  INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL AND m.id_lider_origem = e.id
    AND LENGTH(IFNULL(e.mig_fabricante,'')) >= 1
    AND NOT EXISTS (SELECT 1 FROM lc_sistemas.fabricante c WHERE c.nome = e.mig_fabricante);

  INSERT INTO lc_sistemas.unidade (descricao, nome, fator_conversao, datahora_alteracao, ativo)
  SELECT DISTINCT e.mig_unidade, '', 1, NOW(), 1
  FROM empresa.produto e
  INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL AND m.id_lider_origem = e.id
    AND LENGTH(IFNULL(e.mig_unidade,'')) >= 1
    AND NOT EXISTS (SELECT 1 FROM lc_sistemas.unidade c WHERE c.descricao = e.mig_unidade);

  INSERT INTO lc_sistemas.ncm (codigo, ex, descricao, aliquota_nacional, aliquota_internacional,
                               aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim,
                               chave, versao, ativo)
  SELECT DISTINCT e.mig_ncm, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1
  FROM empresa.produto e
  INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL AND m.id_lider_origem = e.id
    AND LENGTH(IFNULL(e.mig_ncm,'')) >= 1
    AND NOT EXISTS (SELECT 1 FROM lc_sistemas.ncm c WHERE c.codigo = e.mig_ncm);

  INSERT INTO lc_sistemas.cest (cest, ncm, descricao)
  SELECT DISTINCT e.mig_cest, '00000000', ''
  FROM empresa.produto e
  INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL AND m.id_lider_origem = e.id
    AND LENGTH(IFNULL(e.mig_cest,'')) >= 1
    AND NOT EXISTS (SELECT 1 FROM lc_sistemas.cest c WHERE c.cest = e.mig_cest);

  -- CONFERENCIA: todos os "nao_resolvido" devem ser 0
  SELECT 'categoria' tabela, COUNT(*) nao_resolvido FROM empresa.produto e INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem=e.id WHERE m.id_destino IS NULL AND m.id_lider_origem=e.id AND LENGTH(IFNULL(e.mig_categoria,''))>=1    AND NOT EXISTS(SELECT 1 FROM lc_sistemas.categoria    c WHERE c.nome=e.mig_categoria)
  UNION ALL SELECT 'subcategoria', COUNT(*) FROM empresa.produto e INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem=e.id WHERE m.id_destino IS NULL AND m.id_lider_origem=e.id AND LENGTH(IFNULL(e.mig_subcategoria,''))>=1 AND NOT EXISTS(SELECT 1 FROM lc_sistemas.subcategoria c WHERE c.nome=e.mig_subcategoria)
  UNION ALL SELECT 'fabricante',   COUNT(*) FROM empresa.produto e INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem=e.id WHERE m.id_destino IS NULL AND m.id_lider_origem=e.id AND LENGTH(IFNULL(e.mig_fabricante,''))>=1   AND NOT EXISTS(SELECT 1 FROM lc_sistemas.fabricante   c WHERE c.nome=e.mig_fabricante)
  UNION ALL SELECT 'unidade',      COUNT(*) FROM empresa.produto e INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem=e.id WHERE m.id_destino IS NULL AND m.id_lider_origem=e.id AND LENGTH(IFNULL(e.mig_unidade,''))>=1      AND NOT EXISTS(SELECT 1 FROM lc_sistemas.unidade      c WHERE c.descricao=e.mig_unidade)
  UNION ALL SELECT 'ncm',          COUNT(*) FROM empresa.produto e INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem=e.id WHERE m.id_destino IS NULL AND m.id_lider_origem=e.id AND LENGTH(IFNULL(e.mig_ncm,''))>=1          AND NOT EXISTS(SELECT 1 FROM lc_sistemas.ncm          c WHERE c.codigo=e.mig_ncm)
  UNION ALL SELECT 'cest',         COUNT(*) FROM empresa.produto e INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem=e.id WHERE m.id_destino IS NULL AND m.id_lider_origem=e.id AND LENGTH(IFNULL(e.mig_cest,''))>=1         AND NOT EXISTS(SELECT 1 FROM lc_sistemas.cest         c WHERE c.cest=e.mig_cest);

-- Todos zerados -> COMMIT
COMMIT;
-- ROLLBACK;


/* ############################################################################
   BLOCO 6 - FORNECEDORES NOVOS
   ######################################################################### */
START TRANSACTION;

  INSERT INTO lc_sistemas.fornecedor
    (mig_id_origem, id_empresa, id_estado, id_cidade, id_planocontas, tipo, tipo_fornecedor,
     nome, razao_social, cnpj_cpf, ie, endereco, numero, bairro, cep, fone, fax, email_site, obs, ativo)
  SELECT e.id, @empresa_cad, e.id_estado, e.id_cidade, e.id_planocontas, e.tipo, e.tipo_fornecedor,
         e.nome, e.razao_social, e.cnpj_cpf, e.ie, e.endereco, e.numero, e.bairro, e.cep,
         e.fone, e.fax, e.email_site, e.obs, e.ativo
  FROM empresa.fornecedor e
  INNER JOIN lc_sistemas.mig_map_fornecedor m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL;

  UPDATE lc_sistemas.mig_map_fornecedor m
  INNER JOIN lc_sistemas.fornecedor l ON l.mig_id_origem = m.id_origem
  SET m.id_destino = l.id, m.criterio = 'NOVO'
  WHERE m.id_destino IS NULL;

  -- CONFERENCIA: sem_destino deve ser 0
  SELECT COUNT(*) total_filial,
         SUM(id_destino IS NULL)  sem_destino,
         SUM(criterio = 'NOVO')   inseridos,
         SUM(criterio <> 'NOVO')  reaproveitados
  FROM lc_sistemas.mig_map_fornecedor;

COMMIT;
-- ROLLBACK;


/* ############################################################################
   BLOCO 7 - PRODUTOS NOVOS  (so os lideres sem casamento)
   ######################################################################### */
START TRANSACTION;

  INSERT INTO lc_sistemas.produto
    (mig_id_origem, codigo, referencia, codigo_barras, nome, descricao, id_grupotributacao,
     id_categoria, id_cfop, id_cst, id_ncm, id_cest, id_fabricante, id_fornecedor, id_unidade,
     id_unidadeatacado2, id_unidadeatacado3, id_unidadeatacado4, id_unidadeembalagem,
     id_subcategoria, id_nutricional, id_empresa, pode_desconto, pode_fracionado, pode_balanca,
     pode_lote, pode_comissao, pode_lerpeso, pode_atualizarncm, pode_producao_propria,
     pode_saneamento_fiscal, datahora_cadastro, datahora_alteracao, preco_compra, valor_compra,
     preco_custo, custo_medio, preco_pmc, preco_venda, margem_ideal, margem_lucro, desconto_max,
     preco_venda2, margem_lucro2, qtd_minimapv2, desconto_max2, preco_venda3, margem_lucro3,
     qtd_minimapv3, desconto_max3, preco_venda4, margem_lucro4, qtd_minimapv4, desconto_max4,
     preco_antigo, valor_frete, ipi, preco_promocao, data_promocaoinicial, data_promocaofinal,
     comissao, comissao_valor, fidelidade_pontos, estoque, estoque_minimo, estoque_max,
     estoque_tara, qtd_embalagem, qtd_diasvalidade, peso_bruto, peso_liquido, tipo_produto,
     origem_produto, ex_tipi, ativo, observacoes, local,
     ref_cruzada1, ref_cruzada2, ref_cruzada3, ref_cruzada4, ref_cruzada5, ref_cruzada6, cod_ean,
     trib_issaliqsaida, trib_icmsaliqsaida, trib_icmsaliqredbasecalcsaida, trib_icmsobs,
     trib_icmsfcpaliq, trib_ipisaida, trib_ipialiqsaida, trib_pissaida, trib_pisaliqsaida,
     trib_cofinssaida, trib_cofinsaliqsaida, trib_genero)
  SELECT
     e.id, e.codigo, e.referencia, e.codigo_barras, e.nome, e.descricao, @grupo_trib,
     IFNULL((SELECT MIN(c.id) FROM lc_sistemas.categoria    c WHERE c.nome      = e.mig_categoria),    1),
     @cfop_padrao, @cst_padrao,
     IFNULL((SELECT MIN(c.id) FROM lc_sistemas.ncm          c WHERE c.codigo    = e.mig_ncm),          1),
     IFNULL((SELECT MIN(c.id) FROM lc_sistemas.cest         c WHERE c.cest      = e.mig_cest),         1),
     IFNULL((SELECT MIN(c.id) FROM lc_sistemas.fabricante   c WHERE c.nome      = e.mig_fabricante),   1),
     IFNULL((SELECT mf.id_destino FROM lc_sistemas.mig_map_fornecedor mf WHERE mf.id_origem = e.id_fornecedor), 1),
     IFNULL((SELECT MIN(c.id) FROM lc_sistemas.unidade      c WHERE c.descricao = e.mig_unidade),      1),
     0, 0, 0, 0,
     IFNULL((SELECT MIN(c.id) FROM lc_sistemas.subcategoria c WHERE c.nome      = e.mig_subcategoria), 1),
     0, @empresa_cad,
     e.pode_desconto, e.pode_fracionado, e.pode_balanca, e.pode_lote, e.pode_comissao,
     e.pode_lerpeso, e.pode_atualizarncm, e.pode_producao_propria, e.pode_saneamento_fiscal,
     IFNULL(e.datahora_cadastro, NOW()), NOW(),
     e.preco_compra, e.valor_compra, e.preco_custo, e.custo_medio, e.preco_pmc, e.preco_venda,
     e.margem_ideal, e.margem_lucro, e.desconto_max, e.preco_venda2, e.margem_lucro2,
     e.qtd_minimapv2, e.desconto_max2, e.preco_venda3, e.margem_lucro3, e.qtd_minimapv3,
     e.desconto_max3, e.preco_venda4, e.margem_lucro4, e.qtd_minimapv4, e.desconto_max4,
     e.preco_antigo, e.valor_frete, e.ipi, e.preco_promocao, e.data_promocaoinicial,
     e.data_promocaofinal, e.comissao, e.comissao_valor, e.fidelidade_pontos,
     0.000,                                   -- estoque da EMPRESA 1 nasce zerado
     e.estoque_minimo, e.estoque_max, e.estoque_tara, e.qtd_embalagem, e.qtd_diasvalidade,
     e.peso_bruto, e.peso_liquido, e.tipo_produto, IFNULL(e.origem_produto,'0'), e.ex_tipi,
     e.ativo, e.observacoes, e.local,
     e.ref_cruzada1, e.ref_cruzada2, e.ref_cruzada3, e.ref_cruzada4, e.ref_cruzada5,
     e.ref_cruzada6, e.cod_ean,
     e.trib_issaliqsaida, e.trib_icmsaliqsaida, e.trib_icmsaliqredbasecalcsaida, e.trib_icmsobs,
     e.trib_icmsfcpaliq, e.trib_ipisaida, e.trib_ipialiqsaida, e.trib_pissaida,
     e.trib_pisaliqsaida, e.trib_cofinssaida, e.trib_cofinsaliqsaida, e.trib_genero
  FROM empresa.produto e
  INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL AND m.id_lider_origem = e.id;

  -- amarra o lider ao produto recem-criado
  UPDATE lc_sistemas.mig_map_produto m
  INNER JOIN lc_sistemas.produto l ON l.mig_id_origem = m.id_origem
  SET m.id_destino = l.id, m.criterio = 'NOVO'
  WHERE m.id_destino IS NULL;

  -- os seguidores (nome repetido na filial) herdam o destino do lider
  UPDATE lc_sistemas.mig_map_produto m
  INNER JOIN lc_sistemas.mig_map_produto lider ON lider.id_origem = m.id_lider_origem
  SET m.id_destino = lider.id_destino, m.criterio = 'SEGUIDOR'
  WHERE m.id_destino IS NULL AND lider.id_destino IS NOT NULL;

  -- CONFERENCIA: sem_destino deve ser 0
  SELECT COUNT(*) total_filial,
         SUM(id_destino IS NULL)    sem_destino,
         SUM(criterio = 'BARRAS')   casou_barras,
         SUM(criterio = 'NOME')     casou_nome,
         SUM(criterio = 'NOVO')     inseridos,
         SUM(criterio = 'SEGUIDOR') seguidores
  FROM lc_sistemas.mig_map_produto;

  -- CONFERENCIA: nenhum codigo de barras pode ter ficado duplicado na matriz
  SELECT COUNT(*) barras_duplicadas_na_matriz FROM (
    SELECT codigo_barras FROM lc_sistemas.produto
    WHERE LENGTH(IFNULL(codigo_barras,'')) >= 1
    GROUP BY codigo_barras HAVING COUNT(*) > 1) x;

COMMIT;
-- ROLLBACK;


/* ############################################################################
   BLOCO 8 - ESTOQUE DA FILIAL NO LOCAL 3 / EMPRESA 2
   O campo lc_sistemas.produto.estoque NAO e alterado.
   ######################################################################### */

-- 8.1 consolidacao (DDL - fora da transacao). SOMA quando dois produtos da
--     filial casaram no mesmo produto da matriz.
DROP TABLE IF EXISTS lc_sistemas.mig_tmp_estoque;
CREATE TABLE lc_sistemas.mig_tmp_estoque (
  id_produto INT NOT NULL PRIMARY KEY,
  quantidade DECIMAL(18,4) NOT NULL
) ENGINE=InnoDB;

INSERT INTO lc_sistemas.mig_tmp_estoque (id_produto, quantidade)
SELECT m.id_destino, SUM(es.quantidade)
FROM empresa.estoquesaldo es
INNER JOIN empresa.produto e             ON e.id       = es.id_produto
INNER JOIN lc_sistemas.mig_map_produto m ON m.id_origem = es.id_produto
WHERE es.quantidade > 0
  AND e.tipo_produto = 'PRODUTO'
  AND m.id_destino IS NOT NULL
GROUP BY m.id_destino;

-- 8.2 gravacao
START TRANSACTION;

  INSERT INTO lc_sistemas.ajusteestoque
    (id_empresa, id_localestoque, id_naturezaoperacao, id_produto, id_usuario, id_lote,
     estoque_desejado, estoque_antigo, diferenca, data_hora, obs, status)
  SELECT @empresa, @local_estoque, @nat_ajuste, t.id_produto, @usuario, 0,
         t.quantidade, 0.000, t.quantidade, NOW(), @carimbo, 'AEC'
  FROM lc_sistemas.mig_tmp_estoque t;

  INSERT INTO lc_sistemas.estoque
    (id_empresa, id_localestoque, id_naturezaoperacao, id_controle, id_produto, id_lote,
     quantidade, data_hora, operacao, tipo, descricao_tipo, descricao)
  SELECT a.id_empresa, a.id_localestoque, a.id_naturezaoperacao, a.id, a.id_produto, 0,
         a.diferenca, a.data_hora, 'E', 'AE', 'AJUSTE DE ESTOQUE RAPIDO', 'AJUSTE DE ESTOQUE RAPIDO'
  FROM lc_sistemas.ajusteestoque a
  WHERE a.id_empresa = @empresa AND a.id_localestoque = @local_estoque AND a.obs = @carimbo;

  INSERT INTO lc_sistemas.estoquesaldo
    (id_empresa, id_produto, id_localestoque, quantidade, datahora_alteracao)
  SELECT @empresa, t.id_produto, @local_estoque, t.quantidade, NOW()
  FROM lc_sistemas.mig_tmp_estoque t;

  -- CONFERENCIA (1): as 4 linhas devem ter qtd e total IDENTICOS
  SELECT 'ORIGEM filial (saldo>0)' ponto, COUNT(*) qtd_produtos, ROUND(SUM(quantidade),4) total
  FROM lc_sistemas.mig_tmp_estoque
  UNION ALL
  SELECT 'DESTINO ajusteestoque', COUNT(*), ROUND(SUM(diferenca),4)
  FROM lc_sistemas.ajusteestoque
  WHERE id_empresa = @empresa AND id_localestoque = @local_estoque AND obs = @carimbo
  UNION ALL
  SELECT 'DESTINO estoque (mov)', COUNT(*), ROUND(SUM(e.quantidade),4)
  FROM lc_sistemas.estoque e
  INNER JOIN lc_sistemas.ajusteestoque a ON a.id = e.id_controle AND a.obs = @carimbo
  WHERE e.id_empresa = @empresa AND e.id_localestoque = @local_estoque AND e.tipo = 'AE'
  UNION ALL
  SELECT 'DESTINO estoquesaldo', COUNT(*), ROUND(SUM(quantidade),4)
  FROM lc_sistemas.estoquesaldo
  WHERE id_empresa = @empresa AND id_localestoque = @local_estoque;

  -- CONFERENCIA (2): tem que voltar ZERO linhas
  SELECT t.id_produto, t.quantidade qtd_origem, d.quantidade qtd_destino
  FROM lc_sistemas.mig_tmp_estoque t
  LEFT JOIN lc_sistemas.estoquesaldo d
         ON d.id_produto = t.id_produto AND d.id_empresa = @empresa AND d.id_localestoque = @local_estoque
  WHERE d.quantidade IS NULL OR ABS(d.quantidade - t.quantidade) > 0.0001;

  -- CONFERENCIA (3): o estoque da empresa 1 nao pode ter mudado
  --                  (esperado: 23510 linhas / 536131.4960)
  SELECT COUNT(*) linhas_local1, ROUND(SUM(quantidade),4) total_local1
  FROM lc_sistemas.estoquesaldo WHERE id_empresa = 1 AND id_localestoque = 1;

COMMIT;
-- ROLLBACK;


/* ############################################################################
   BLOCO 9 - CLIENTES NOVOS
   ######################################################################### */
START TRANSACTION;

  INSERT INTO lc_sistemas.cliente
    (mig_id_origem, cpf_cnpj, ie, ie_indicador, im, nome, rg, isuf, razao_social, endereco, numero,
     referencia, cep, bairro, telefone, tel_comercial, fax, limite_credito, obs, endereco2, numero2,
     referencia2, cep2, bairro2, ativo, tipo, id_pais, id_estado, id_cidade, id_estado2, id_cidade2,
     id_empresa, id_clientecanal, pai_adi, mae_adi, nascimento_adi, sexo_adi, estcivil_adi,
     apelido_adi, email_adi, id_cidades_adi, id_estados_adi, empresa, fone_emp, endereco_emp,
     numero_emp, cep_emp, bairro_emp, cargo_emp, renda_emp, admissao_emp, id_cidades_emp,
     id_estados_emp, conjuje, cpf_conj, rg_conj, nascimento_conj, empresa_conj, fone_conj,
     endereco_conj, numero_conj, cep_conj, bairro_conj, cargo_conj, renda_conj, admissao_conj,
     id_cidades_conj, id_estados_conj, referencias, comercial_1, comercial_2, comercial_3,
     bancaria_1, bancaria_2, emissao, orgao, data_cadastro, datahora_alteracao, poupanca,
     pode_aprazo, pode_cartacobranca, numero_contrato, numero_cartao, tabela_preco, id_vendedor,
     filiacao_fonemae, filiacao_fonepai, filiacao_endereco, filiacao_referencia, filiacao_numero,
     filiacao_cep, filiacao_bairro, filiacao_idcidade, filiacao_idestado, avalista_nome,
     avalista_cpf, avalista_rg, avalista_nascimento, avalista_fone, avalista_endereco,
     avalista_numero, avalista_cep, avalista_bairro, avalista_empresa, avalista_cargo,
     avalista_renda, avalista_admissao, avalista_idcidade, avalista_idestado)
  SELECT
     e.id, e.cpf_cnpj, e.ie, e.ie_indicador, e.im, e.nome, e.rg, e.isuf, e.razao_social, e.endereco,
     e.numero, e.referencia, e.cep, e.bairro, e.telefone, e.tel_comercial, e.fax, e.limite_credito,
     e.obs, e.endereco2, e.numero2, e.referencia2, e.cep2, e.bairro2, e.ativo, e.tipo, e.id_pais,
     e.id_estado, e.id_cidade, e.id_estado2, e.id_cidade2, @empresa_cad, e.id_clientecanal,
     e.pai_adi, e.mae_adi, e.nascimento_adi, e.sexo_adi, e.estcivil_adi, e.apelido_adi, e.email_adi,
     e.id_cidades_adi, e.id_estados_adi, e.empresa, e.fone_emp, e.endereco_emp, e.numero_emp,
     e.cep_emp, e.bairro_emp, e.cargo_emp, e.renda_emp, e.admissao_emp, e.id_cidades_emp,
     e.id_estados_emp, e.conjuje, e.cpf_conj, e.rg_conj, e.nascimento_conj, e.empresa_conj,
     e.fone_conj, e.endereco_conj, e.numero_conj, e.cep_conj, e.bairro_conj, e.cargo_conj,
     e.renda_conj, e.admissao_conj, e.id_cidades_conj, e.id_estados_conj, e.referencias,
     e.comercial_1, e.comercial_2, e.comercial_3, e.bancaria_1, e.bancaria_2, e.emissao, e.orgao,
     IFNULL(e.data_cadastro, NOW()), NOW(), e.poupanca, e.pode_aprazo, e.pode_cartacobranca,
     e.numero_contrato, e.numero_cartao, e.tabela_preco, e.id_vendedor, e.filiacao_fonemae,
     e.filiacao_fonepai, e.filiacao_endereco, e.filiacao_referencia, e.filiacao_numero,
     e.filiacao_cep, e.filiacao_bairro, e.filiacao_idcidade, e.filiacao_idestado, e.avalista_nome,
     e.avalista_cpf, e.avalista_rg, e.avalista_nascimento, e.avalista_fone, e.avalista_endereco,
     e.avalista_numero, e.avalista_cep, e.avalista_bairro, e.avalista_empresa, e.avalista_cargo,
     e.avalista_renda, e.avalista_admissao, e.avalista_idcidade, e.avalista_idestado
  FROM empresa.cliente e
  INNER JOIN lc_sistemas.mig_map_cliente m ON m.id_origem = e.id
  WHERE m.id_destino IS NULL;

  UPDATE lc_sistemas.mig_map_cliente m
  INNER JOIN lc_sistemas.cliente l ON l.mig_id_origem = m.id_origem
  SET m.id_destino = l.id, m.criterio = 'NOVO'
  WHERE m.id_destino IS NULL;

  -- CONFERENCIA: sem_destino deve ser 0
  SELECT COUNT(*) total_migravel,
         SUM(id_destino IS NULL)    sem_destino,
         SUM(criterio = 'NOVO')     inseridos,
         SUM(criterio = 'CPF_CNPJ') reaproveitados
  FROM lc_sistemas.mig_map_cliente;

  -- CONFERENCIA: nenhum CPF pode ter sido duplicado por esta carga (deve ser 0)
  SELECT COUNT(*) cpf_duplicado_por_esta_carga FROM (
    SELECT l.cpf_cnpj FROM lc_sistemas.cliente l
    WHERE l.mig_id_origem IS NOT NULL
      AND REPLACE(REPLACE(REPLACE(l.cpf_cnpj,'.',''),'-',''),'/','') NOT IN ('00000000000','00000000000000')
      AND EXISTS (SELECT 1 FROM lc_sistemas.cliente o
                  WHERE o.cpf_cnpj = l.cpf_cnpj AND o.mig_id_origem IS NULL)
    GROUP BY l.cpf_cnpj) x;

COMMIT;
-- ROLLBACK;


/* ############################################################################
   BLOCO 10 - FINANCEIRO EM ABERTO -> EMPRESA 2
   status 'CA' = titulo em aberto.  CC (credito) e PC (pagamento) ficam fora.

   ATENCAO: ver o cabecalho deste arquivo — na implementacao, `documento` deve
   ir com '00' para empresa >= 2. O texto abaixo e' o da rodada validada.
   ######################################################################### */
SET @max_rec := (SELECT IFNULL(MAX(id),0) FROM lc_sistemas.receber);
SET @max_pag := (SELECT IFNULL(MAX(id),0) FROM lc_sistemas.pagar);
SELECT @max_rec, @max_pag;

START TRANSACTION;

  INSERT INTO lc_sistemas.receber
    (id_empresa, id_cliente, id_usuario, id_cobrador, id_vendedor, id_operador, id_pagamento,
     id_planocontas, id_contamovimento, id_convenio, tipo, status, documento, n_documento,
     lancamento, emissao, vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec,
     multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, conciliado,
     numero_cheque, numero_boleto, historico, obs)
  SELECT
     @empresa, m.id_destino, @usuario, 0, 0, 0, r.id_pagamento,
     @plano_receber, @conta_mov, 0, r.tipo, r.status, r.documento, r.n_documento,
     r.lancamento, r.emissao, r.vencimento, r.parcela, r.valor_original, r.valor_rec, r.data_rec,
     r.juros_rec, r.multa_rec, r.retencao_rec, r.valor_arec, r.valor_desconto, r.agencia, r.conta,
     r.conciliado, r.numero_cheque, r.numero_boleto, r.historico,
     CONCAT(IFNULL(r.obs,''), '\n', @carimbo)
  FROM empresa.receber r
  INNER JOIN lc_sistemas.mig_map_cliente m ON m.id_origem = r.id_cliente
  WHERE r.status = 'CA' AND r.tipo <> 'CC' AND m.id_destino IS NOT NULL;

  INSERT INTO lc_sistemas.pagar
    (id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, id_contamovimento,
     tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, parcela,
     valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros,
     agencia, conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs)
  SELECT
     @usuario, @empresa, p.id_pagamento, @plano_pagar, m.id_destino, @conta_mov,
     p.tipo, p.status, p.documento, p.numero_nf, p.lancamento, p.emissao, p.vencimento,
     p.competencia, p.parcela, p.valor_original, p.valor, p.valor_desc, p.valor_pag, p.data_pag,
     p.juros_pag, p.multa_pag, p.multa, p.juros, p.agencia, p.conta, p.conciliado,
     p.numero_cheque, p.numero_boleto, p.historico, p.valor_arec,
     CONCAT(IFNULL(p.obs,''), '\n', @carimbo)
  FROM empresa.pagar p
  INNER JOIN lc_sistemas.mig_map_fornecedor m ON m.id_origem = p.id_fornecedor
  WHERE p.status = 'CA' AND p.tipo <> 'PC' AND m.id_destino IS NOT NULL;

  -- CONFERENCIA RECEBER: as 2 linhas devem bater em qtd e valor
  SELECT 'RECEBER origem (filial CA)' ponto, COUNT(*) qtd, ROUND(SUM(r.valor_original),2) total
  FROM empresa.receber r
  INNER JOIN lc_sistemas.mig_map_cliente m ON m.id_origem = r.id_cliente
  WHERE r.status = 'CA' AND r.tipo <> 'CC' AND m.id_destino IS NOT NULL
  UNION ALL
  SELECT 'RECEBER inserido (empresa 2)', COUNT(*), ROUND(SUM(valor_original),2)
  FROM lc_sistemas.receber WHERE id > @max_rec;

  -- CONFERENCIA PAGAR
  SELECT 'PAGAR origem (filial CA)' ponto, COUNT(*) qtd, ROUND(SUM(p.valor_original),2) total
  FROM empresa.pagar p
  INNER JOIN lc_sistemas.mig_map_fornecedor m ON m.id_origem = p.id_fornecedor
  WHERE p.status = 'CA' AND p.tipo <> 'PC' AND m.id_destino IS NOT NULL
  UNION ALL
  SELECT 'PAGAR inserido (empresa 2)', COUNT(*), ROUND(SUM(valor_original),2)
  FROM lc_sistemas.pagar WHERE id > @max_pag;

  -- CONFERENCIA: tudo deve voltar 0
  SELECT (SELECT COUNT(*) FROM lc_sistemas.receber r WHERE r.id > @max_rec
            AND NOT EXISTS (SELECT 1 FROM lc_sistemas.cliente c WHERE c.id = r.id_cliente)) receber_orfao,
         (SELECT COUNT(*) FROM lc_sistemas.pagar p WHERE p.id > @max_pag
            AND NOT EXISTS (SELECT 1 FROM lc_sistemas.fornecedor f WHERE f.id = p.id_fornecedor)) pagar_orfao,
         (SELECT COUNT(*) FROM lc_sistemas.receber r WHERE r.id > @max_rec AND r.id_empresa <> @empresa) receber_empresa_errada,
         (SELECT COUNT(*) FROM lc_sistemas.pagar   p WHERE p.id > @max_pag AND p.id_empresa <> @empresa) pagar_empresa_errada;

COMMIT;
-- ROLLBACK;


/* ############################################################################
   BLOCO 11 - CONFERENCIA FINAL (somente leitura - rode antes da limpeza)
   ######################################################################### */
SELECT 'produtos empresa 1' item, COUNT(*) qtd FROM lc_sistemas.produto WHERE id_empresa = 1
UNION ALL SELECT 'produtos criados por esta carga',     COUNT(*) FROM lc_sistemas.produto    WHERE mig_id_origem IS NOT NULL
UNION ALL SELECT 'clientes criados por esta carga',     COUNT(*) FROM lc_sistemas.cliente    WHERE mig_id_origem IS NOT NULL
UNION ALL SELECT 'fornecedores criados por esta carga', COUNT(*) FROM lc_sistemas.fornecedor WHERE mig_id_origem IS NOT NULL
UNION ALL SELECT 'saldos empresa 1 / local 1', COUNT(*) FROM lc_sistemas.estoquesaldo WHERE id_empresa = 1 AND id_localestoque = 1
UNION ALL SELECT 'saldos empresa 2 / local 3', COUNT(*) FROM lc_sistemas.estoquesaldo WHERE id_empresa = 2 AND id_localestoque = 3
UNION ALL SELECT 'receber empresa 2', COUNT(*) FROM lc_sistemas.receber WHERE id_empresa = 2
UNION ALL SELECT 'pagar empresa 2',   COUNT(*) FROM lc_sistemas.pagar   WHERE id_empresa = 2;

-- produtos com grupo de tributacao inexistente (deve voltar 0)
SELECT COUNT(*) produto_sem_grupo FROM lc_sistemas.produto p
WHERE NOT EXISTS (SELECT 1 FROM lc_sistemas.grupotributacao g WHERE g.id = p.id_grupotributacao);


/* ############################################################################
   BLOCO 12 - LIMPEZA (DDL - so depois de tudo conferido e commitado)
   ######################################################################### */
ALTER TABLE lc_sistemas.fornecedor DROP COLUMN mig_id_origem;
ALTER TABLE lc_sistemas.cliente    DROP COLUMN mig_id_origem;
ALTER TABLE lc_sistemas.produto    DROP COLUMN mig_id_origem;

ALTER TABLE empresa.produto
  DROP COLUMN mig_categoria, DROP COLUMN mig_subcategoria, DROP COLUMN mig_fabricante,
  DROP COLUMN mig_unidade,   DROP COLUMN mig_ncm,          DROP COLUMN mig_cest;

DROP TABLE IF EXISTS lc_sistemas.mig_tmp_lider;
DROP TABLE IF EXISTS lc_sistemas.mig_tmp_estoque;

ALTER TABLE lc_sistemas.produto DROP INDEX idx_mig_lc_prod_barras;
ALTER TABLE lc_sistemas.produto DROP INDEX idx_mig_lc_prod_nome;
ALTER TABLE lc_sistemas.cliente DROP INDEX idx_mig_lc_cli_doc;

-- Guarde as tabelas de de-para por alguns dias. Depois, se quiser:
-- DROP TABLE lc_sistemas.mig_map_produto, lc_sistemas.mig_map_cliente, lc_sistemas.mig_map_fornecedor;
