# Design — Exportação LC WEB (exportacaoTabelas.xml) no migrador

**Data:** 2026-07-30
**Autor:** Ruan + Claude (skill brainstorming)
**Status:** Aprovado o desenho; plano escrito. **Atualizado 2026-07-30** com o código-fonte autoritativo do LC ERP (recebido do time de dev): `docs/superpowers/specs/lcweb-erp-reference/` (`EstruturaExportacao.java` = contrato JAXB, `IEArquivo.java` = lógica de export/import, `IEDao.java` = campos por tabela, `IETabelaTela.java`, layout `.docx`).

## 1. Contexto e objetivo

Hoje o worker (`worker-java`) migra o cliente e entrega **`TabelasParaImportacao.sql`** (formato LC ERP — dump MySQL das 16 tabelas de `lc_sistemas`, gerado por `SqlFileWriter` a partir do H2 destino).

Existe um segundo formato usado pelo **LC WEB**: `exportacaoTabelas.xml` (dentro de `exportacaoTabelas.zip`). Hoje esse XML é produzido **manualmente**: importa-se o `.sql` num **LC ERP desktop**, que tem a função "exportar para LC WEB" (serialização JAXB do grafo de entidades JPA) e gera o XML.

**Objetivo:** adicionar ao migrador uma opção que, quando marcada, **também** gera o XML do LC WEB — sem intervenção manual do LC ERP — reaproveitando a mesma migração.

## 2. Modelo de entrega (additive)

- A migração roda **normalmente** e sempre produz `TabelasParaImportacao.sql`.
- No portal há um **checkbox "LC WEB"** (opcional, desmarcado por padrão). Não é um seletor de formato — é uma saída **adicional**.
- Se marcado, o deliverable final é **um `.rar`** contendo, nesta ordem/estrutura:
  ```
  <migracao>.rar
  ├── TabelasParaImportacao.sql        (padrão LC ERP)
  └── exportacaoTabelas.zip
        └── exportacaoTabelas.xml       (LC WEB)
  ```
- Se desmarcado: comportamento atual inalterado (só o `.sql`).

## 3. Arquitetura

Sem tocar nos steps de nenhum sistema — é apenas uma nova SAÍDA a partir do mesmo H2 destino.

- **`XmlFileWriter`** (novo, irmão de `SqlFileWriter`): recebe a conexão H2 destino ao fim da migração e escreve `exportacaoTabelas.xml`.
  - **Núcleo genérico:** para cada tabela/seção, lê `ResultSetMetaData` e emite `<coluna>valor</coluna>` em **ordem alfabética** de coluna (comportamento observado na amostra na maioria das tabelas).
  - **Overrides por seção** (config declarativa): trata as divergências do modelo LC ERP em relação ao `banco_novo`:
    - **renome de campo** (ex.: `codigotributario` → `<codigo_tributario>`, `codigofiscal` → `<codigo_fiscal>` na seção CST);
    - **campos extras** (ex.: `<id_unidade>` no `ncm`);
    - **campos derivados por join** (ex.: `<cidade_codigocidade>` = IBGE via `lc_sistemas.cidades`; `<estado_iduf>` via `lc_sistemas.estados`);
    - **objetos aninhados** (ex.: `produto` → `<categoria>/<categoriaSub>/<cest>/<fabricante>/<fornecedor>`; `cliente` → `<cidade>/<estado>/<vendedor>`; `pagameno` → `<contaMovimento><contaBancariaLC>`);
    - **nome do wrapper** (PascalCase plural) e do **registro** (singular), incluindo o typo real **`<pagameno>`** dentro de `<Pagamento>`.
- **Empacotamento:**
  - `exportacaoTabelas.xml` → `exportacaoTabelas.zip` via `java.util.zip` (Java puro).
  - `.sql` + `.zip` → `.rar` via **`Rar.exe`** (CLI do WinRAR — presente em `C:\Program Files\WinRAR\Rar.exe`), invocado por `ProcessBuilder`.
  - **Fallback**: se `Rar.exe` não existir no host, empacotar em `.zip` externo (mesma estrutura interna) e logar aviso.
- **Ponto de integração:** `AppWorker` (fim do job). Após gerar o `.sql`, se a flag LC WEB estiver ligada, gera o `.xml` → `.zip` → `.rar`.

## 4. Formato do XML (levantado da amostra PRODO Super Car)

- Declaração: `<?xml version="1.0" encoding="ISO-8859-1" standalone="yes"?>`.
- Raiz `<Tabelas>`; primeiro filho `<timezone>America/Sao_Paulo</timezone>`.
- **Ordem das seções** (autoritativa via `EstruturaExportacao.java`): `timezone, Categorias, Subcategorias, Fabricantes, Unidades, Fornecedores, NCMs, CESTs, CFOPs, CSTs, GruposTributacao, Produtos, EstoqueSaldo, Cliente, LocalEstoque, Empresa, Pagamento(<pagameno>), Receber, Pagar`. (A amostra não trouxe Receber/Pagar só porque o cliente não tinha títulos — no LC WEB `podeFinanceiro=true`, então entram.)
- **Transforms de produto no LC WEB** (autoritativo via `IEArquivo.exportar`): `nome = removerAcentos(nome)`; se `pode_balanca == "S"` então `codigo = removeZeroEsquerda(codigo)`. `timezone = ZoneId.systemDefault()`.
- **Nomes de elemento = campos das entidades JAXB** (@XmlAccessType.FIELD, ordem alfabética). Em geral == colunas do `banco_novo`; exceções confirmadas: `cst` (`codigo_tributario`/`codigo_fiscal`), `ncm` (`id_unidade`). O importador ignora elementos extras (JAXB descarta não-mapeados) — foco nos campos que as entidades/`IEDao` expõem.
- Formatos: datas `yyyy-MM-dd HH:mm:ss.S` (datetime) e `yyyy-MM-dd` (date); decimais `0.0`; boolean/ativo `1`/`0`; strings vazias como `<tag></tag>`.
- Mapa seção → registro → fonte:

| Seção (wrapper) | Registro | Fonte | Observações |
|---|---|---|---|
| Categorias | categoria | H2 migrado | nomes == colunas |
| Subcategorias | subcategoria | H2 migrado | == colunas |
| Fabricantes | fabricante | H2 migrado | == colunas |
| Unidades | unidade | H2 migrado | == colunas |
| Fornecedores | fornecedor | H2 migrado + join | extras `cidade_codigocidade`, `estado_iduf`; `empresaCadastro`, `id_banco`, `id_planocontas` |
| NCMs | ncm | H2 migrado | extra `id_unidade` |
| CESTs | cest | H2 migrado | |
| CFOPs | cfop | **Referência** | 615 linhas; nomes == colunas |
| CSTs | cst | **Referência** | 23 linhas; renome `codigo_tributario`/`codigo_fiscal` |
| GruposTributacao | grupoTributacao | H2 migrado + aninhados | aninha `<cest>`, `<cfop>` completos |
| Produtos | produto | H2 migrado + aninhados | ~150 campos; aninha categoria/categoriaSub/cest/fabricante/fornecedor; extras `cmv`, `cestCodigo` |
| EstoqueSaldo | estoqueSaldo | H2 migrado | |
| Cliente | cliente | H2 migrado + aninhados | ~100 campos; aninha `<cidade>/<estado>/<vendedor>` |
| LocalEstoque | localEstoque | **Referência** | default "LOJA" |
| Empresa | empresa | **Referência** | na amostra vem **vazio** (`<empresa></empresa>`) |
| Pagamento | **pagameno** | **Referência** | typo real; aninha `<contaMovimento>` |

## 5. Fontes de dados

- **Migradas** (Categorias, Subcategorias, Fabricantes, Unidades, Fornecedores, NCMs, CESTs, GruposTributacao, Produtos, EstoqueSaldo, Cliente): do **H2 destino**.
- **Derivadas** (`cidade_codigocidade`/IBGE, `estado_iduf`, nested cidade/estado): join com `lc_sistemas.cidades`/`estados` (o worker já lê essas tabelas via `carregarMapaCidade`).
- **Referência** (CFOP 615, CST 23, Empresa, LocalEstoque, Pagamento): do H2 onde o `banco_novo` já tiver a lista completa; onde faltar (o `banco_novo` só tem ~3 CFOP/~1 Pagamento hoje), usar **snapshot fixo extraído desta amostra**, embutido como recurso no worker. (Verificar cobertura real do H2 na fase de implementação.)

## 6. Portal + worker (wiring)

- **Portal:** checkbox "Gerar também LC WEB (.rar com .sql + .zip)"; envia campo novo no request (ex.: `gerarLcWeb=true`).
- **AppWorker:** lê a flag; após `SqlFileWriter`, se ligada → `XmlFileWriter` → zip → rar. Caminho do deliverable retornado ao portal para download.
- **Isolamento:** nenhuma mudança em steps/sistemas; nenhuma mudança no `.sql` atual.

## 7. Validação (critério de aceite)

Temos a amostra da PRODO Super Car (`.sql` + `exportacaoTabelas.xml`). Aceite:
1. Rodar a migração **PRODO Super Car** no worker com LC WEB marcado.
2. Gerar nosso `exportacaoTabelas.xml`.
3. **Diff** contra a amostra, **normalizando** timestamps (`datahora_*`) e ordem de linhas dentro de cada seção.
4. Zero divergência estrutural (elementos/ordem/aninhamento/encoding). Divergências viram punch-list.

## 8. Riscos e faseamento

- **Fidelidade:** risco bastante reduzido — agora temos o **código-fonte autoritativo** (`EstruturaExportacao`/`IEArquivo`/`IEDao` + layout `.docx`) definindo estrutura, ordem, encoding e transforms. Resta obter as **classes de entidade** (Produto, Cliente, GrupoTributacao, Empresa, Pagamento…) para o conjunto/ordem EXATO de campos e objetos aninhados; enquanto isso a **amostra** serve de oráculo field-level, e o diff dirige a convergência.
- **`Rar.exe` em produção:** o host de produção precisa do `Rar.exe` (WinRAR é licenciado). Fallback `.zip` externo se ausente.
- **Cobertura de referência no H2:** confirmar se CFOP/CST/Pagamento completos existem no H2; senão, snapshot da amostra.
## 9. Fora de escopo

- Alterar o formato `.sql` atual.
- Obter/portar o código desktop do LC ERP (será insumo futuro para elevar a fidelidade).

## 10. Critérios de aprovação final

- Checkbox LC WEB no portal funcionando; `.rar` com estrutura `.sql` + `.zip(.xml)`.
- Build verde + pente fino (se aplicável a colunas).
- Diff do XML gerado vs amostra PRODO Super Car sem divergência estrutural (normalizando timestamps/ordem).
