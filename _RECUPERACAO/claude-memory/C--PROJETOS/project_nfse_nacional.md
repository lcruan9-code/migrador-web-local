---
name: project-nfse-nacional
description: Projeto NFS-e Padrão Nacional — API de emissão (protótipo offline → SaaS comercial)
metadata: 
  node_type: memory
  type: project
  originSessionId: 64ae0e06-3983-4fa1-8899-c054e8eb653f
  modified: 2026-08-15T15:42:16.641Z
---

Projeto novo iniciado em 2026-08-13 em `C:\PROJETOS\Ruan\NFS-e\`. Origem: dois `.txt` de spec
genérica (implantação.txt, RECOMENDAÇÕES.txt) descrevendo uma plataforma SaaS de NFS-e.

**Ambição:** produto SaaS / API comercial de NFS-e (outras software houses contratam). **Começo:**
protótipo, provando viabilidade do pedaço mais valioso primeiro.

**Decomposição (5 subsistemas):** #1 Emissão Padrão Nacional (ADN) ← foco atual; #2 API comercial
própria; #3 async (fila+webhook); #4 cofre de certificados; #5 legado das prefeituras (adiado — é
onde projetos afundam).

**Protótipo #1 (em andamento):** núcleo OFFLINE que gera DPS assinada (XMLDSig) + válida no XSD +
empacotada (gzip+base64). **Sem A1 disponível** → transmissão real (mTLS) fica fora; assina com
cert autoassinado de teste. Critério de sucesso = teste JUnit valida a DPS contra o XSD oficial.

**Stack/ambiente (gotcha):** Spring Boot 4.1 / Java 17 / Maven via wrapper (`mvnw`). A máquina tem
Java 8 como PADRÃO (PATH+JAVA_HOME → jdk1.8.0_311, usado pelos migradores NetBeans/Ant) e JDK 17 em
`C:\Program Files\Java\jdk-17`. **Build aponta o JDK 17 só por sessão; NUNCA mexer no JAVA_HOME global.**
Git local em `C:\PROJETOS\Ruan\NFS-e\` (branch master), sem push (ver [[feedback_git_local_only]]).

**Fatos oficiais confirmados (schema v1.01, publicado 2026-02-09):** raiz `DPS_v1.01.xsd` →
elemento `DPS`/`TCDPS`, ns `http://www.sped.fazenda.gov.br/nfse`; assinatura enveloped âncorada em
`infDPS`/`Id`; endpoint (transmissão futura) `POST https://sefin.nfse.gov.br/SefinNacional/nfse`
(corpo = XML assinado→gzip→base64). Algoritmo exato (SHA1×SHA256) pendente do manual, não bloqueia.

**Status (2026-08-13):** Protótipo #1 COMPLETO e verde (12 testes). Endpoint `POST /dps/preview`
roda ponta-a-ponta: monta DPS → valida no XSD → assina (XMLDSig RSA-SHA256) → empacota (gzip+base64).
Pivotou de JAXB para builder DOM por template (XSD como juiz). Pegadinha resolvida: âncoras `^$` nos
patterns do XSD (ver [[reference-xsd-ancoras-java]]). Falta só transmissão real (bloqueada por A1).

**Subsistema #2 (API comercial, só NFS-e) — em andamento.** **33 testes verdes** (2026-08-14).
- **2b (Auth + Multi-tenant) COMPLETA:** Conta→Empresas em Postgres (Docker `nfse-postgres` porta
  **55432**), JPA+Flyway, `X-Api-Key` (sk_test_/sk_live_, SHA-256) via Spring Security,
  `POST /admin/contas` (X-Admin-Key), `GET /v1/whoami`, `/v1/empresas` CRUD escopado (cross-tenant 404).
- **2a (Emissão Sandbox) COMPLETA:** Empresa carrega o regime fiscal (alinhado ao Spedy →
  DPS regTrib); `POST /v1/nfse` (async-shaped **202**) monta+valida+assina DPS real (reusa o core #1,
  cert sandbox não-ICP em resources) e **simula** a autorização (`SimuladorNfse`, chave 50 díg.,
  campo `simular`); `GET /v1/nfse/{id}` escopado; chave de produção → **501**. Migrations V2 (regime)/V3
  (emissoes). Testes: singleton Testcontainers + limpeza de BD por `@BeforeEach` (chaves colidem senão).
Stack Boot 4: ver [[reference-boot4-testcontainers]]. **Próximas fatias:** 2c (cofre de cert A1
AES-GCM), 2d (transmissão real ao ADN — precisa A1), 2e (async real + webhooks).
Referência de DX/doc: **Spedy** (https://docs.spedy.com.br).

**Cliente de teste `lc_nfse` (Swing, padrão LC ERP) — COMPLETO (2026-08-14):** em
`C:\PROJETOS\Ruan\NFS-e\lc_nfse\`. Lê a empresa do **MySQL do LC** (`lc_relatorio` 127.0.0.1:3306
root/123456, empresa id 1 = MARAJO TECH, IBGE 1501808 via join `cidades.codigocidade`), chama a nossa
API sandbox (`POST /v1/nfse`) e gera um **DANFSE fictício em PDF** (iText 2.1.7). Usa os componentes
REAIS do LC (`newpackage.CampoTexto/CampoValorNumerico` de `C:\LC sistemas - Softhouse - 321\lib\`) —
telas LC são `JDialog`. **PI.jar não é tocado.** Build: `build.bat`/`run.bat` (javac JDK17 contra lib/).
Tenant fixo pré-criado no Postgres (chave `sk_test_lctela...`, empresaId `10996008-...`) no
`lc_nfse.properties`. Smoke end-to-end passou (DAO+API+PDF). GUI validada pelo Ruan.
Rodar: subir a API+Postgres → `run.bat`. PI foi buildado com Ant+JDK17 (LC ERP já no 17).

**DANFSE conforme NT 008/2026:** o `DanfsePdf` reproduz o DANFSe v2.0 (logo oficial baixado do
gov.br/nfse/biblioteca/logos, fontes Arial+Microsoft Sans Serif, "NFS-e SEM VALIDADE JURÍDICA",
QR ≥1,52cm via ZXing do `lib/`, sombreamento no valor líquido). QR usa ZXing (`core-2.3.0.jar` +
`javase-2.2.jar`), PDF via iText.

**IBS/CBS (Reforma Tributária) nas 3 camadas:** #1 DpsBuilder tem overload `construir(dto, IbsCbs)`
que emite o grupo `IBSCBS` (finNFSe/cIndOp/indDest/CST/cClassTrib — só CST+cClassTrib são obrigatórios;
alíquotas/valores são apuradas pelo ADN, não vão no DPS) — validado no XSD. 2a: EmissaoService monta o
DPS com `IbsCbs.padrao()` (CST 000/cClassTrib 000001) e apura CBS/IBS (default homolog. 0,90%/0,10%)
retornando na resposta; migration V4 (colunas na emissoes). lc_nfse: tela tem campos de alíquota CBS/IBS,
DANFSE mostra os valores apurados.

**Deploy FEITO (2026-08-14) — API no ar:** **https://nfse-nacional.onrender.com** (Render free, Docker
multi-stage) + **Neon** Postgres 16 (`ep-rapid-butterfly-ac0ywq6r-pooler.sa-east-1.aws.neon.tech/neondb`,
JDBC com `sslmode=require&prepareThreshold=0` p/ o pooler PgBouncer). Repo privado
**github.com/lcruan9-code/nfse-nacional** (branch master, `gh` logado como lcruan9-code); config via
`render.yaml` (Blueprint) + Dockerfile em `nfse-nacional/`; `server.port=${PORT}`, endpoint `/health`.
Segredos em env vars do Render (SPRING_DATASOURCE_*, NFSE_ADMIN_KEY). Flyway migrou V1–V4 no Neon; health
+ POST /admin/contas + whoami validados ao vivo. Boot ~133s (CPU free lenta). **Pendências:** Keep-Alive
(UptimeRobot no /health, free hiberna 15min); trocar NFSE_ADMIN_KEY (Ruan pôs = senha Neon temporária);
`lc_nfse.properties` fora do repo (gitignore + .example). **AWS** depois se precisar robustez. Casa com
[[project-wyd-imperium]] (Vercel/Render/Neon).

**Subsistema #5 (legado municipal / cidades FORA do ADN) — DESIGN aprovado (2026-08-14).** Driver:
cobertura comercial máxima. 1º adaptador = **ABRASF 2.04 canônico**, rota SEPARADA `POST /v1/nfse-municipal`
(isolada do ADN), **modo laboratório** (monta→valida XSD ABRASF→assina→envelope SOAP→SIMULA; sucesso =
teste JUnit no XSD). Arquitetura A (Strategy `ProvedorMunicipal` + `FabricaProvedor`), **`ResolvedorProvedor`
roteia por código IBGE** (é o cérebro; sabe ADN vs provedor). Pacote novo isolado `core/municipal/*` +
`api/municipal/*`; extrai `core/xsd/SanitizadorAncoras` do DpsValidator p/ reuso. **NÃO reinventar:**
PORTAR montagem+assinatura de **`ACBrNet/ACBr.Net.NFSe` (C#, MIT)** classes `ProviderABRASF20x`; XSDs de
`abrasf.org.br` (1 XSD monolítico/versão); **SEMEAR registro do `frones/ACBr` `ACBrNFSeXServicos.ini`**
(5.571 cidades por IBGE + URLs prod/hom) + `Provedores-Implementados.txt` (provedor→versão) — dados = fatos
(Pascal é LGPL, não copiar código). Pegadinha confirmada: ABRASF clássico = **RSA-SHA1+digest SHA1+C14N
inclusiva+enveloped**, assina 2 níveis; Java `secureValidation` bloqueia SHA1 → desligar SÓ no caminho SHA1
(algoritmo é campo do registro, default SHA1). Migrations V5 (provedores_municipais)/V6 (emissoes_municipais).
Sandboxes homolog p/ fatia futura: Ginfes/Abaco/BHISS/Fiorilli. Spec:
`docs/superpowers/specs/2026-08-14-nfse-municipal-abrasf-design.md` (commit ff2a7de).
**PLANO escrito (commit 16d70a6):** `docs/superpowers/plans/2026-08-14-nfse-municipal-abrasf.md` — 11 tasks TDD.
XSD ABRASF 2.04 já baixado (namespace http://www.abrasf.org.br/nfse.xsd, elementFormDefault=qualified, import dsig
espera `xmldsig-core-schema20020212.xsd`; assina sobre InfDeclaracaoPrestacaoServico, Signature irmã dentro do <Rps>
wrapper). Fatos do código: CertificadoLoader.carregar(InputStream,char[]) (testes /certs/teste.p12 senha changeit;
runtime sandbox.p12); OpSimplesNacional NAO_OPTANTE(1)/MEI(2)/ME_EPP(3); ApiExceptionHandler mapeia 409/422/404/501;
/v1/** exige ROLE_TENANT.

**IMPLEMENTADO E COMPLETO (2026-08-15, subagent-driven, 11 tasks, commits 01cc121..15d87f6 no master):** subsistema
`core/municipal/*` + `api/municipal/*` isolado do ADN; kernel compartilhado `core/xsd` (SanitizadorAncoras aceita xs:/xsd:,
ResultadoValidacao). Pipeline ABRASF 2.04 (montar→validar XSD→assinar XMLDSig RSA-SHA1→envelope SOAP→SIMULA→parse),
rota `POST /v1/nfse-municipal` (202/409 ADN/422 desconhecido/404 cross-tenant/501 produção), ResolvedorProvedor por IBGE
(tabela provedores_municipais V5, seed AMOSTRA 4204608=ABRASF/1501808=ADN), emissoes_municipais V6. **Suíte 59/59 verde**
(JUnit+Testcontainers, Docker 29.5.2, JDK17). Cada task revisada + review final (opus): mergeable como fatia lab, 0 Critical.
Correções aplicadas na execução: XXE hardening no RetornoParser; cache do Schema 1x/JVM (AbrasfValidator); switch pattern
Java21→instanceof (Java17); assert 202; rename EmissaoMunicipalIT→Test (surefire ignora *IT). Bug do XSD oficial: CompNfse
global com minOccurs/maxOccurs (ilegal XSD1.0) saneado no load. Plano: docs/superpowers/plans/2026-08-14-nfse-municipal-abrasf.md;
ledger .superpowers/sdd/progress.md.
**FOLLOW-UPS (bloqueadores da fatia de TRANSMISSÃO REAL, não do lab; chips criados):** (1) numero_nfse=count+1 tem
corrida/sem unique → usar sequence; (2) sem Bean Validation na borda (EmitirNfseMunicipalRequest) → NPE/500. Menores:
escapar todos campos texto do builder; unificar DocumentBuilderFactory endurecido; TODO(lab-only) no campo simular; JaCoCo.
**FATIA 2 — IMPORT DO MAPA ACBr COMPLETA (2026-08-15, commits ea4745a..32c7028, master):** cidade-piloto escolhida
**Mãe do Rio/PA** (IBGE 1504059, provedor **ISSIntel**, **ABRASF 1.00**, endpoint https://maedorio-pa.issintegra.com.br/webservices/abrasf/api,
só produção). Diagnóstico do endpoint: **NÃO é mTLS** (openssl conecta, cert Let's Encrypt *.issintegra.com.br, sem pedir cert
de cliente) — o A1 é só p/ assinar o conteúdo, não p/ conectar; curl no Windows/schannel falha mas Java/Linux alcança.
Import: migration **V7** (coluna `provedor`) + **V8** (~3.079 cidades por IBGE do ACBrNFSeXServicos.ini; script versionado
`scripts/gerar_seed_provedores.py`; INI de 38k linhas NÃO commitado). Classificação honesta: `tipo`=ADN (PadraoNacional, 8
cidades) | NAO_SUPORTADO (3.071) — **zero ABRASF_2X** (nenhum provedor real validado ainda). Resolvedor agora string-based
(trata NAO_SUPORTADO→CidadeNaoSuportada(ibge,provedor), sabe qual provedor falta). Testes desacoplados do seed (fixtures
fictícios 9999xxx idempotentes). **Suíte 61/61 verde** (27 testes municipais, e2e incluso). Spec/plano:
docs/superpowers/{specs,plans}/2026-08-15-import-mapa-acbr*. Top provedores p/ priorizar adaptadores: Fiorilli 379, Betha 337,
EL 155, IPM 148, Saatri 125, ISSIntel 34.

**PRÓXIMO (fatia 3, planejada):** spike de conectividade no endpoint real da Mãe do Rio (sem A1, prova transporte+parser,
revela layout ISSIntel) → **adaptador ABRASF 1.x (ISSIntel)** informado pelo spike → nota válida quando houver A1.
**PENDENTE geral:** transmissão real (A1 ICP + homologação; sandboxes Ginfes/Abaco/BHISS/Fiorilli); dialetos além do 2.04;
2 follow-ups Important da fatia 1 (numeração sem corrida; Bean Validation na borda) = bloqueadores de transmissão real.
Trabalho local no master; publicar só quando o Ruan pedir (ver [[feedback_git_local_only]]).

**Docs:** spec em `docs/superpowers/specs/2026-08-13-nfse-nacional-nucleo-design.md`; plano em
`docs/superpowers/plans/2026-08-13-nfse-nacional-nucleo.md`; decisões oficiais em
`nfse-nacional/src/main/resources/schemas/DECISOES.md`.
