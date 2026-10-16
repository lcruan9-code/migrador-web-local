---
name: reference-boot4-testcontainers
description: Gotchas Spring Boot 4 (auto-config modularizado) + Testcontainers no Windows/Docker 29
metadata: 
  node_type: memory
  type: reference
  originSessionId: 64ae0e06-3983-4fa1-8899-c054e8eb653f
  modified: 2026-08-14T12:38:19.675Z
---

Aprendizados montando API Spring Boot 4.1 / Java 17 / Postgres (projeto [[project-nfse-nacional]]):

**Boot 4 modularizou o auto-configure** em módulos por tecnologia (`spring-boot-jdbc`,
`spring-boot-jpa`, `spring-boot-security`, `spring-boot-flyway`, etc.). Consequências:
- **Flyway não roda** só com `flyway-core` — falta o auto-config; adicionar
  `org.springframework.boot:spring-boot-flyway` (versão gerenciada pelo BOM). Sintoma: app sobe,
  zero log de Flyway, nenhuma tabela.
- **`@AutoConfigureMockMvc` some** com o starter granular `spring-boot-starter-webmvc-test`
  (pacote `...test.autoconfigure.web.servlet` não existe). Alternativa à prova de versão: testes de
  integração com `@SpringBootTest(RANDOM_PORT)` + `RestClient` (spring-web) batendo HTTP real; para
  fatias de controller sem contexto, `MockMvcBuilders.standaloneSetup(...)`.
- **`@LocalServerPort` mudou de pacote** — usar `@Value("${local.server.port}") int port`.
- Boot 4 **não gerencia a versão do Testcontainers** — importar o `testcontainers-bom` explícito.

**Testcontainers no Windows + Docker Desktop novo (Docker 29 / API 1.54):**
- TC **1.20.6** dá `Could not find a valid Docker environment` → 400 BadRequest (docker-java velho não
  fala com o daemon novo). **Subir para 1.21.4** resolve (auto-detecta o pipe `docker_engine`).
- TC **2.x** mudou os coordinates dos módulos (o BOM 2.0.5 não gerencia `postgresql`/`junit-jupiter`).
  Ficar na linha **1.21.x** com Boot 4.
- **Compartilhar container entre classes de teste:** NÃO usar `@Container` estático + `@Testcontainers`
  numa base abstrata (para o container após a 1ª classe → `Connection refused` + Hikari 30s nas
  seguintes). Usar **padrão singleton**: `static { POSTGRES.start(); }` + `@DynamicPropertySource`
  (nunca parar; o Ryuk limpa no fim da JVM).

**Postgres nativo no Windows ocupa a 5432** (serviços `postgresql-x64-*`): rodar o container de dev em
porta alternativa (ex.: **55432**) e apontar o `application.yml` pra ela; senão o app conecta no
Postgres nativo e falha auth. Volume Docker pré-existente ignora `POSTGRES_PASSWORD` (só aplica no
initdb de dir vazio) — recriar o volume ou `ALTER USER ... PASSWORD`.

**Jackson 3 no Boot 4** (descoberto no [[project-canhoto-digital]], Boot 4.1): o starter traz
`tools.jackson.core:jackson-databind` **3.x**, não `com.fasterxml.jackson.databind`. Importar o
pacote antigo dá `package com.fasterxml.jackson.databind does not exist` mesmo com o
`spring-boot-starter-jackson` presente (só `jackson-annotations` continua no `com.fasterxml`).
Usar `tools.jackson.databind.ObjectMapper`; `writeValueAsString` agora lança
`tools.jackson.core.JacksonException`, **não verificada** (o `try/catch` vira opcional, serve só
para trocar a mensagem).

**Postgres locais desta máquina** (corrige o parágrafo acima): a 5432 é o **9.5** (serviço
`postgresql-x64-9.5`, do [[reference-linkpro]]) — velho demais para `gen_random_uuid()`. Existe
também **PostgreSQL 17.2 na porta 5433** (`postgresql-x64-17`, `postgres`/`postgres`), que serve
para validar migrations Flyway + `ddl-auto: validate` sem depender do Docker.
