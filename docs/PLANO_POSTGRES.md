# Plano — Suporte a PostgreSQL (multi-versão) no Migrador Web

> Status: **Fases 0–4 implementadas e compilando**. Aguardando teste end-to-end no portal.
> Regra de ouro: **o caminho Firebird NÃO pode quebrar** — Postgres é path paralelo.
>
> **Validado (sem Docker e com Docker):**
> - Detecção de versão pelo header do .backup → 9.6.6 → postgres:9.6 ✓
> - Restore schema-only `-n public` (rápido) ✓
> - Binding `127.0.0.1:porta:5432` (contorna reserva WinNAT) + porta alcançável ✓
> - Os 12 SELECTs-fonte dos steps Arpa* parseiam contra o schema real ✓
> - build.bat compila worker (Firebird intacto) + tsc do portal OK ✓
> - Pendente: 1 migração real ponta-a-ponta (restore com dados + geração do .sql).

## Contexto

Hoje o worker migra apenas de **Firebird** (`.fdb`/`.fbk`): detecta ODS, sobe o
binário da versão certa, conecta via JDBC, lê linha-a-linha nos `*Step`, grava
no **H2 (MySQL mode)** staging e gera `TabelasParaImportacao.sql`.

Agora adicionamos **PostgreSQL** como banco de origem, multi-versão
(9.3 → 17), preparado para rodar **local e online** (mesmo código).

## Decisões travadas (com o Ruan)

| Decisão | Escolha |
|---|---|
| Formato de backup | **Custom** (`pg_dump -Fc` → `.backup`/`.dump`) — restaurado com `pg_restore` |
| Runtime das instâncias PG | **Docker** (`postgres:<versão>` oficial) — portável local + VPS |
| Versão do backup | **Auto-detectar** do header do dump + override manual no portal |
| Escopo do restore | **Só o schema usado** (`pg_restore -n <schema>`) |
| Execução da migração | **Steps Java** (padrão GDoor): lê do PG via JDBC, escreve no H2 |
| Destino | **H2 (MySQL mode)** — igual Firebird; saída continua `.sql` |

### Por que Docker (e não binário empacotado)
- Cobre 9.3 → 17 (imagens oficiais existem todas).
- Roda **idêntico** no Windows (Docker Desktop) e no VPS Linux — binário `.exe`
  empacotado não vai pro online.
- Isolamento: cada job = container próprio + porta própria, destruído no fim.

## Validação do backup de exemplo (ARPA)

`control_20260527_170002.backup` (~3 GB):
- Magic `PGDMP` (custom) ✅
- **Versão servidor: 9.6.6** (lida direto do header → `postgres:9.6`)
- Banco: `control` | schema de interesse: **`arpa`** (entre backup/cobranca/coletorxml/...)
- Encoding: `WIN1252` (acentos preservados via JDBC)
- `pg_restore -n arpa` restaura só o necessário → muito mais rápido

## Arquitetura — onde Postgres encaixa

```
upload .backup → DetectorPostgres (versão do header)
   → GerenciadorPostgres: docker run postgres:<v> → pg_restore -n arpa --no-owner --no-privileges
   → JDBC postgresql (jdbc:postgresql://localhost:<porta>/control)
   → [Arpa*Step lêem arpa.* e escrevem lc_sistemas.*] → H2 → dump .sql
   → docker rm -f
```

`tipoOrigem` (`firebird` | `postgres`) com **default `firebird`** ⇒ comportamento
atual byte-idêntico. `MigracaoEngine` ramifica **só** nos passos [2/5] (subir motor)
e [3/5] (conectar). Steps, destino e geração de SQL ficam iguais.

## Fases de implementação

### Fase 0 — Fundação (não toca Firebird)
- [ ] `postgresql-42.x.jar` em `worker-java/lib/`
- [ ] `tipoOrigem` em `MigracaoConfig` (default `firebird`) + campos PG + `buildUrlPostgres()`
- [ ] Mapa `sistema → tipoOrigem` (`arpa → postgres`)

### Fase 1 — Detecção de versão
- [ ] `DetectorPostgres.detectarVersao(File)` — lê versão do header do `.backup`
- [ ] Override manual opcional (portal)

### Fase 2 — Ciclo de vida Docker
- [ ] `GerenciadorPostgres`: prepararInstancia / encerrar / limparOrfaos
- [ ] `docker run` + `pg_restore -n <schema> --no-owner --no-privileges` + wait healthy

### Fase 3 — Roteamento upload + engine
- [ ] `AppWorker`: aceitar `.backup`/`.dump`; não quebrar `.fdb`/`.fbk`
- [ ] `MigracaoEngine`: branch por `tipoOrigem` nos passos [2]/[3]
- [ ] `FabricaMigracao`: já roteia por `sistema`; adicionar caso ARPA

### Fase 4 — Steps ARPA (ordem CONFIRMADA com o Ruan)

> Regra: `GrupoTributacaoStep` é **SEMPRE o último**; antes dele
> `AjustePosMigracaoStep` → `AjusteGeralStep` corrigem nulos/ajustes.
> Sempre confirmar a ordem do `buildSteps()` com o Ruan antes de codar.

| # | Step | Observação |
|---|---|---|
| 1 | `ArpaNcmStep` | distinct cod_ncm (len=8), `replace(',','')` |
| 2 | `ArpaCestStep` | distinct cest (len=7), `replace('.','')` |
| 3 | `ArpaUnidadeStep` | distinct unidade (preserva id>36) |
| 4 | `ArpaCategoriaStep` | de `grupo_produtos.nome` (substr 45) |
| 5 | `ArpaSubcategoriaStep` | de `subgrupo_produtos.nome` (id_categoria=1) |
| 6 | `ArpaFabricanteStep` | de `marcas.nome` |
| 7 | `ArpaCstCfopStep` | st_fora → cst (Normal tab.A / Simples tab.B) + cfop CASE |
| 8 | `ArpaProdutoStep` | usa mapas 1–7; lpad(codigo,4,0) p/ balança |
| 9 | `ArpaClienteStep` | **cidade por CEP** (arpa.cidades→codigo_cidade→lc.cidades) |
| 10 | `ArpaFornecedorStep` | idem CEP; mapa nome→id p/ pagar |
| 11 | `ArpaReceberStep` | parcelas + parcelas_clientes − parcelas_quitadas |
| 12 | `ArpaPagarStep` | apagar + apagar_quitadas; fornecedor por nome; só não-pagos |
| 13 | `AjustePosMigracaoStep` | corrige nulos (reusa existente) |
| 14 | `AjusteGeralStep` | ajustes gerais (reusa existente) |
| 15 | `GrupoTributacaoStep` | **ÚLTIMO** — `NOVOGRUPOTRIB2('AP')` (reusa existente) |

Depois: `MigracaoArpa` (adapter, respeita `tabelasSelecionadas`), case no
`FabricaMigracao`, opção no portal, helpers herdados (`fit`, `limparTelefone`,
`guardarAmostraErro`, `carregarMapaCidade`).

### Fase 5 — Online / deploy
- Worker no VPS com acesso ao Docker (nativo ou socket montado).
- Portas PG só em `localhost` (worker→container) — sem abrir firewall.
- Pré-pull das versões comuns; limpeza de containers órfãos no startup.

## Particularidades ARPA (atenção redobrada)
- **Cidade por CEP** (cadeia `arpa.cidades`) — diferente do GDoor (nome+UF).
- **CST/CFOP** com lógica Simples/Normal do `st_fora` — replicar o CASE do script.
- Cliente: `numero_cartao = codigo` (liga receber). Fornecedor: liga pagar por **nome**.

## Schema real ARPA (confirmado via restore schema-only — ground truth)

Banco `control`, schema **`public`**. Versão servidor **9.6.6** → `postgres:9.6`.

**produtos**: codigo(int), codigodefabrica(60), descricao(120), unidade(6), grupo(int→grupo_produtos),
subgrupo(int→subgrupo_produtos), marca(**varchar(1)**→marcas.codigo), cod_ncm(varchar9),
cest(varchar7), st_fora(varchar4), genero_item(int), codigo_anvisa(varchar13), pesado(bool),
quantidade/precovenda/precocusto/icms/comissao/peso_bruto/peso_liquido(numeric),
estoqueminimo/estoquemaximo(numeric), codbarra(14), localizacao(20), desc_catalogo(30).

**grupo_produtos**(codigo,nome45) · **subgrupo_produtos**(codigo,nome70) · **marcas**(codigo,nome50)

**clientes**(74 col): codigo(int), nome(60), fantasia(60), endereco(60), bairro(60), cep(9),
numero(10), complemento(255), cpf_cnpj(18), inscricaoest(20), email(500), fone(14), fax(14),
celular(14), contato(50), datacad(date). (sem razao_social — usa nome)

**fornecedores**(42 col): codigo, nome(60), fantasia(60), endereco(60), bairro(60), cep(9),
numero(10), complemento(60), cnpj(18), inscricaoest(20), email(500), fone(14), fax(14),
contato(50), datacad.

**cidades**: cep(9), cidade(60), uf(2), codigo_cidade(int=IBGE), codigo_cidade_nfse(10)

**parcelas**: ordem(int), parcela(int), valor(num), vencimento(date), codigo(int PK), data(date)
**parcelas_clientes**: parcela(int=parcelas.codigo), cliente(int=cliente.codigo)
**parcelas_quitadas**: parcela(int=parcelas.codigo) — exclui as quitadas
**apagar**: codigo(int), vencimento(date), valor(num), documento(20), data_emissao(date), fornecedor(int=forn.codigo)
**apagar_quitadas**: parcela(int=apagar.codigo), data_pgto(date) — só migra não-pagos

> Quirk: `produtos.marca varchar(1)` faz JOIN com `marcas.codigo`(int) — ler como String e casar.
> Cidade resolvida por **CEP** (não nome+UF): cliente.cep → cidades.codigo_cidade → lc.cidades.codigocidade.

## Fila de migração + limpeza + portal admin (implementado)

**Fila (worker):** dispatcher FIFO com limite de migrações simultâneas. A migração
fica enfileirada (status `FILA`) e só roda quando há vaga; a vaga é mantida até a
migração concluir de verdade (latch + timeout de 2h de segurança).
- ETA: média das últimas 20 durações (persistida em `duracoes.json`; default 15min).
- `/api/status` agora retorna `posicaoFila`, `etaSegundos`, `rodando`, `aguardando`.
- `/api/fila` (público): agregado `{rodando, aguardando, concorrencia, mediaDuracaoSeg}`.
- Portal cliente: card "Você está na fila — posição N · ~M min" (sem ver dados de outros).

**Limpeza automática (worker):** agendador interno a cada 1h (1ª após 10min):
- Remove jobs finalizados/erro e uploads abandonados além da retenção.
- `pruneDocker()`: `container prune` (só label migrador-job) + `image prune` (só
  dangling — **nunca `-a`**, preserva postgres:X) + `volume prune` (só órfãos).

**Portal admin (`/admin`):** separado do portal do cliente, protegido por senha.
Mostra métricas (CPU/RAM/disco/fila/duração) ao vivo e edita configs em runtime.
Proxies: `/api/metrics` e `/api/admin/config` (encaminham `X-Admin-Senha`).

### Variáveis de ambiente (worker) — como ajustar sem recompilar

| Env | Default | O que faz |
|-----|---------|-----------|
| `MIGRACOES_SIMULTANEAS` | `2` | nº de migrações em paralelo |
| `RETENCAO_HORAS` | `48` | horas até a limpeza remover o job (editável também no /admin) |
| `ADMIN_SENHA` | `lcadmin` | senha do portal `/admin` (**troque em produção**) |

> Concorrência e retenção também são editáveis ao vivo no `/admin` e persistem em
> `config-runtime.json` (têm prioridade sobre a env). A senha admin é só por env.

## Sistema GESTORES/BRAJAN (Postgres 12, implementado)

Segundo sistema Postgres — classes **próprias** (`Gestores*Step`, `MigracaoGestores`,
`GestoresCidadeResolver`), **sem tocar no ARPA** (regra de separação).

- Backup: custom, **versão 12.3** → `postgres:12`, schema **public**, encoding UTF8, ~48 MB.
- Steps: Categoria/Subcategoria/Fabricante/Unidade/Ncm/Cest/Produto/Cliente/Fornecedor/Receber
  + AjustePos/AjusteGeral/GrupoTributacao('ES'). **Sem CST/CFOP. Sem PAGAR.**
- Particularidades: preço vem de `est_produto_preco`; estoque do saldo mensal **mais recente**
  (`DISTINCT ON ... ORDER BY data DESC`); cliente = todas as pessoas, fornecedor = `tipo='F'`;
  cidade resolvida por **nome+UF** (mais robusto que o script, que caía no default);
  documentos (cpf/cnpj/ie/rg) via `pes_documento.id_tip_documento` 2/3/4/1.
- **Portal**: opção "GESTORES / BRAJAN"; o grupo **PAGAR fica opaco/indisponível** só para
  este sistema (`SISTEMA_GRUPOS_INDISPONIVEIS = { gestores: ["pagar"] }`), e é removido da
  seleção ao trocar de sistema. Validado: 12 SELECTs-fonte parseiam no schema real.

### Mecanismo de grupos indisponíveis por sistema (portal)
`SISTEMA_GRUPOS_INDISPONIVEIS[sistema]` → grupos renderizados opacos + não-clicáveis no
`ExtractSection` (prop `unavailable`), excluídos do "Selecionar tudo" e da seleção ao trocar.

## Futuro: MySQL como origem
`tipoOrigem` nasce como enum aberto. MySQL multi-versão reusa o mesmo Docker
(`mysql:5.7/8.0`); drivers MySQL/MariaDB já estão na `lib/`. Quase de graça.
