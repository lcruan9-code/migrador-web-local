/**
 * Cliente HTTP do Migrador — usado pela NOVA interface em etapas (`/assistente`).
 *
 * Reproduz FIELMENTE o contrato que as telas atuais (`app/page.tsx` e
 * `app/excel/page.tsx`) já usam: mesmos endpoints, mesmos nomes de campo, mesmos
 * tamanhos de chunk e o mesmo limiar de upload fatiado. O back-end (rotas
 * `app/api/*` e o worker Java) NÃO foi alterado — por isso nada aqui pode
 * divergir dos nomes abaixo.
 *
 * Contrato (não renomear). O caminho é o mesmo nos dois casos; muda só a base:
 * "leve" vai pelo proxy Next, "pesado" vai direto ao worker quando
 * NEXT_PUBLIC_WORKER_URL está definida (ver BASE_WORKER abaixo).
 *   GET  /api/estados                              leve
 *   GET  /api/cidades?uf=XX                        leve
 *   GET  {workerBase}/health                       (wake-up)
 *   POST /api/chunk-aux/{uuid}/{nomeLdf}/{i}       PESADO (application/octet-stream)
 *   POST /api/chunk/{uuid}/{i}                     PESADO (application/octet-stream)
 *   POST /api/finalize/{uuid}                      leve (JSON)
 *   POST /api/processar                            PESADO (multipart/form-data)
 *   GET  /api/status/{jobId}                       leve
 *   GET  /api/download/{jobId}                     PESADO
 *   POST /api/cancel/{jobId}                       leve
 */

export type JobStatus =
  | "idle" | "PENDENTE" | "FILA" | "PROCESSANDO" | "CONCLUIDO" | "ERRO" | "CANCELADO";

export type Estado = { id: number; uf: string; nome: string; iduf: string };
export type Cidade = { id: number; nome: string };

/**
 * Base das chamadas PESADAS (partes do upload e download do .sql).
 *
 * Na Vercel as rotas `app/api/*` rodam como função serverless, que tem teto de
 * 4,5 MB de corpo por requisição — um chunk de 50 MB nunca passaria por ali, e o
 * `.sql` gerado (centenas de MB) não cabe na resposta. Com
 * `NEXT_PUBLIC_WORKER_URL` definida, essas chamadas vão DIRETO ao worker, que já
 * responde CORS e OPTIONS (AppWorker.java). Vazia = mesmo domínio, que é o
 * comportamento local de sempre (proxy `app/api/*`).
 *
 * As chamadas leves (estados, cidades, status, finalize, cancel) continuam no
 * proxy: cabem folgado no limite e mantêm o segredo do admin fora do navegador.
 */
const BASE_WORKER = (process.env.NEXT_PUBLIC_WORKER_URL ?? "").replace(/\/+$/, "");

/** Monta a URL de um endpoint pesado (direto no worker quando configurado). */
export const urlPesada = (caminho: string) => `${BASE_WORKER}${caminho}`;

/**
 * Tamanho da parte do upload.
 *
 * Era 50 MB (e 40 MB na planilha) e virou 8 MB em 17/11/2026, depois de o HIPER
 * (.BAK de 98 MB) falhar três vezes seguidas com "Falha de rede no envio" sem nem
 * um byte chegar ao worker.
 *
 * O QUE FOI MEDIDO, no túnel real, com o worker de pé (`curl` direto, sem navegador):
 *   worker local (127.0.0.1:8080), 50 MB  → HTTP 200 em 0,11 s
 *   túnel, 8 MB, 12 tentativas            → 8 ok em ~4,5 s (1,8 MB/s) · 4 travadas
 *   túnel, 12 / 16 / 24 / 50 MB           → travaram em ~40 KB/s e morreram
 *
 * Ou seja: o worker não tem culpa, e não é falta de banda — ~1/3 das requisições
 * entra num arrasto de ~40 KB/s e nunca termina. Nesse estado um chunk de 50 MB NUNCA
 * cabe nos ~100 s que a Cloudflare dá à origem; de 8 MB cabe com folga de 20×.
 * A tentativa travada que é abandonada volta rápida na seguinte — por isso o
 * `enviarParte` abaixo existe. Parte menor também barateia cada retentativa.
 */
export const CHUNK_BANCO = 8 * 1024 * 1024;
/** Mesma decisão do banco — o transporte é o mesmo. */
export const CHUNK_PLANILHA = 8 * 1024 * 1024;
/**
 * Acima disto (ou havendo .LDF) o upload vai fatiado + finalize.
 *
 * Era 80 MB e derrubava todo arquivo da faixa intermediária. O túnel da
 * Cloudflare corta a requisição em 100 s se a origem ainda não respondeu, e o
 * POST único de `/api/processar` precisa subir o arquivo INTEIRO e o worker
 * parsear o multipart antes de responder — tudo dentro desses 100 s.
 *
 * Medido em 11/09/2026 com o CLIPP.FDB do cliente (70,5 MB), pelo túnel real:
 *   POST único  /api/processar  → 133,4 s, 554 KB/s  → HTTP 524 (Cloudflare)
 *   Fatiado     /api/chunk ×2   →  24,1 s, ~3 MB/s   → HTTP 200
 * O fatiado é mais rápido porque cada parte é só bytes, sem multipart para
 * parsear, e nenhuma requisição isolada chega perto dos 100 s.
 *
 * O teto absoluto seria 554 KB/s × 100 s ≈ 55 MB, sem margem nenhuma. 20 MB dá
 * ~36 s no POST único e continua seguro se a conexão cair pela metade.
 *
 * Ao mexer aqui, mexer também em `app/classico/page.tsx` (mesma decisão, cópia
 * própria) — senão uma página passa a fatiar e a outra não.
 */
export const LIMIAR_CHUNK = 20 * 1024 * 1024;

/* ─── UUID (com fallback p/ navegador sem crypto.randomUUID) ───────────────── */
export function safeUuid(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

/* ─── Upload com progresso real (XHR; fetch não emite upload.onprogress) ───── */
export type UpResp = { ok: boolean; status: number; text: string };

export function xhrUpload(
  url: string,
  body: Blob | FormData,
  onProgress: (loaded: number, total: number) => void,
  signal?: AbortSignal,
  contentType?: string,
  tempoMaximoMs?: number,
): Promise<UpResp> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open("POST", url);
    if (contentType) xhr.setRequestHeader("Content-Type", contentType);
    // Sem isto o XHR espera para sempre. Com o túnel arrastando a ~40 KB/s, quem corta é a
    // Cloudflare aos ~100 s — e o que chega ao navegador é um erro de rede seco, sem status.
    if (tempoMaximoMs) xhr.timeout = tempoMaximoMs;
    xhr.upload.onprogress = (e) => { if (e.lengthComputable) onProgress(e.loaded, e.total); };
    xhr.onload = () => resolve({ ok: xhr.status >= 200 && xhr.status < 300, status: xhr.status, text: xhr.responseText });
    xhr.onerror = () => reject(new Error("Falha de rede no envio"));
    xhr.ontimeout = () => reject(Object.assign(
      new Error(`A parte passou de ${Math.round((tempoMaximoMs ?? 0) / 1000)} s sem terminar`),
      { name: "TimeoutError" }));
    xhr.onabort = () => reject(Object.assign(new Error("AbortError"), { name: "AbortError" }));
    if (signal) {
      // Antes do `send` o `abort()` não dispara `onabort` — só saía do `if` e a Promise
      // ficava pendurada para sempre. Com retentativa isso prenderia o laço inteiro.
      if (signal.aborted) {
        reject(Object.assign(new Error("AbortError"), { name: "AbortError" }));
        return;
      }
      signal.addEventListener("abort", () => xhr.abort());
    }
    xhr.send(body);
  });
}

/**
 * Teto de cada TENTATIVA de parte. Medido em 17/11/2026 no túnel: 8 MB saudáveis levam
 * 4,2 a 6,4 s. 45 s é ~8× isso — aguenta uma linha ruim de verdade (180 KB/s) e ainda
 * assim desiste bem antes dos ~100 s em que a Cloudflare mata a requisição.
 */
export const TEMPO_MAX_PARTE_MS = 45_000;
/** 1/3 das tentativas trava. Com 6, a chance de uma parte não passar é ~0,1%. */
export const TENTATIVAS_PARTE = 6;

/**
 * Envia UMA parte do upload, insistindo quando o túnel engasga.
 *
 * Por que existe: até 17/11/2026 uma única requisição ruim derrubava o upload inteiro — o
 * .BAK de 98 MB do HIPER morria com "Falha de rede no envio" e o operador recomeçava do
 * zero, três vezes seguidas. E a medição mostrou que a tentativa travada é abandonável:
 * das 12 tentativas de 8 MB, as 4 que arrastaram a ~40 KB/s foram SEMPRE seguidas de uma
 * rápida. Repetir a mesma parte é seguro porque o worker grava cada índice no seu próprio
 * arquivo (`chunk-aux`/`chunk` por nome e índice): reenviar sobrescreve, não duplica.
 */
export async function enviarParte(opcoes: {
  url: string;
  parte: Blob;
  /** Como a parte aparece no log do operador, ex.: "parte 3 de 13". */
  rotulo: string;
  onProgress?: (loaded: number) => void;
  onLog?: (msg: string) => void;
  signal?: AbortSignal;
}): Promise<void> {
  const { url, parte, rotulo, onProgress, onLog, signal } = opcoes;
  let ultimaFalha = "";

  for (let tentativa = 1; tentativa <= TENTATIVAS_PARTE; tentativa++) {
    let fatal: Error | null = null;
    try {
      const r = await xhrUpload(
        url, parte, (loaded) => onProgress?.(loaded), signal,
        "application/octet-stream", TEMPO_MAX_PARTE_MS,
      );
      if (r.ok) return;
      // 4xx é recusa do servidor (nome inválido, job desconhecido): insistir não resolve.
      if (r.status < 500) fatal = new Error(`${rotulo} recusada pelo servidor: HTTP ${r.status}`);
      else ultimaFalha = `HTTP ${r.status}`;
    } catch (e) {
      const err = e as Error;
      if (err.name === "AbortError") fatal = err;   // foi o operador que cancelou
      else ultimaFalha = err.message;
    }
    if (fatal) throw fatal;

    if (tentativa < TENTATIVAS_PARTE) {
      onLog?.(`[Portal] ${rotulo}: ${ultimaFalha}. Tentando de novo `
            + `(${tentativa + 1}ª de ${TENTATIVAS_PARTE})...`);
      await new Promise((r) => setTimeout(r, 1000 * tentativa));
    }
  }

  throw new Error(
    `${rotulo} não subiu depois de ${TENTATIVAS_PARTE} tentativas (última: ${ultimaFalha}). `
    + "O túnel entre o site e o servidor está derrubando o envio — quem publica o worker "
    + "precisa reiniciar o túnel (deploy/Publicar-Producao.ps1).",
  );
}

/* ─── Consultas simples ────────────────────────────────────────────────────── */
export async function buscarEstados(): Promise<Estado[]> {
  const r = await fetch("/api/estados");
  if (!r.ok) throw new Error(`Falha ao carregar estados (HTTP ${r.status})`);
  const j = await r.json();
  return Array.isArray(j) ? j : (j.estados ?? []);
}

export async function buscarCidades(uf: string): Promise<Cidade[]> {
  const r = await fetch(`/api/cidades?uf=${encodeURIComponent(uf)}`);
  if (!r.ok) throw new Error(`Falha ao carregar cidades (HTTP ${r.status})`);
  const j = await r.json();
  return Array.isArray(j) ? j : (j.cidades ?? []);
}

/** Ping para acordar o worker (best-effort, nunca lança). */
export async function acordarWorker(workerBase: string): Promise<void> {
  try { await fetch(`${workerBase}/health`, { signal: AbortSignal.timeout(10000) }); } catch { /* ok */ }
}

export const urlDownload = (jobId: string) => urlPesada(`/api/download/${jobId}`);

export async function buscarStatus(
  jobId: string,
): Promise<{ notFound: boolean; data?: Record<string, unknown> }> {
  const res = await fetch(`/api/status/${jobId}`);
  if (res.status === 404) return { notFound: true };
  return { notFound: false, data: await res.json() };
}

export async function cancelarJob(jobId: string): Promise<boolean> {
  try {
    const r = await fetch(`/api/cancel/${jobId}`, { method: "POST" });
    return r.ok;
  } catch { return false; }
}

/* ─── Payload comum ───────────────────────────────────────────────────────── */
export type DadosEmpresa = {
  sistema: string;
  uf: string;
  cidade: string;
  regime: string;         // "SIMPLES" | "NORMAL"
  cnpjDestino?: string;   // somente dígitos
  /**
   * Gera também o pacote LC WEB (.rar com o exportacaoTabelas.xml).
   *
   * Opcional aqui porque `OpcoesBanco` (fluxo de banco) já o declara obrigatório;
   * no fluxo de planilha ele é o mesmo campo, lido pelo mesmo `/api/finalize`.
   * O worker não distingue origem para isto: o XML é escrito a partir do H2 de
   * destino, que já está preenchido quando a geração roda.
   */
  gerarLcWeb?: boolean;
};

export type OpcoesBanco = DadosEmpresa & {
  tabelas: string[];
  gruposSelecionados: string[];
  gerarLcWeb: boolean;
  /**
   * Local de estoque de origem, para sistemas que guardam saldo por depósito.
   *
   * Hoje só o GESTORES/BRAJAN usa: `est_estoque` tem uma linha de `saldo_atual`
   * por (produto, local), e `est_local_estoque` dá o nome de cada local. Sem
   * escolher, não dá para saber se o estoque do LC é o da loja, o do depósito,
   * ou a soma — e o script do setor resolvia isso com um `cod_local = 2` fixo,
   * que é o depósito DAQUELE cliente. Em outro cliente o 2 é outra coisa.
   *
   * `null`/ausente = campo não se aplica ao sistema. {@link LOCAL_ESTOQUE_TODOS}
   * = somar todos os locais. Qualquer outro número = aquele `cod_local`.
   */
  localEstoque?: number | null;

  /**
   * De-para de preço escolhido na tela: quatro nomes de coluna da origem separados por
   * vírgula, na ordem preço 1, 2, 3, 4. Posição vazia = NÃO migrar aquele preço.
   *
   * Ausente = o worker usa o padrão do sistema. Só viaja para quem tem a tela de escolha
   * (ver `PRECOS_DA_ORIGEM` em catalogoSistemas).
   */
  mapaPrecos?: string | null;

  /**
   * Trazer só os produtos ATIVOS (`true`) ou todos (`false`/ausente).
   *
   * Ausente significa TODOS de propósito: é o que o migrador sempre fez, e um job antigo
   * reenviado não pode mudar de resultado por causa de um campo novo.
   */
  somenteAtivos?: boolean;

  /**
   * Trazer só os produtos com estoque POSITIVO (`true`) ou todos (`false`/ausente).
   *
   * "Positivo" é medido no local já escolhido em {@link OpcoesBanco.localEstoque} — se o
   * operador somou todos os locais, o saldo considerado é a soma.
   */
  somenteComEstoque?: boolean;

  /**
   * Trazer só os CLIENTES ativos (`true`) ou todos (`false`/ausente).
   *
   * Separado de {@link OpcoesBanco.somenteAtivos} porque são decisões diferentes: é comum
   * querer o cadastro inteiro de clientes e só os produtos que ainda se vende.
   */
  somenteClientesAtivos?: boolean;

  /**
   * Trazer o estoque das FILIAIS junto com o cadastro da matriz (`true`), ou só a matriz
   * (`false`/ausente).
   *
   * Vale para os sistemas em que cada loja é um banco próprio (ver `SISTEMAS_ESTOQUE_FILIAL`).
   * O operador manda um pacote com uma pasta por loja; o maior banco é a matriz e leva o
   * cadastro inteiro, e das outras vem só o saldo, cada uma com o seu `id_empresa`. A empresa
   * da filial não é cadastrada.
   */
  migrarEstoqueFiliais?: boolean;

  /**
   * Como completar o código de balança do produto, com zero à esquerda.
   *
   * A balança do cliente só acha o produto se o código tiver o tamanho que ela espera, e
   * isso muda de cliente para cliente — por isso é escolha do operador, não regra fixa.
   * Ausente/`NENHUM` não mexe em nada, que é o que todo sistema sempre fez.
   */
  codigoBalanca?: CodigoBalanca;
};

/** Modos de completar o código de balança. Espelha o `MigracaoConfig` do worker. */
export type CodigoBalanca = "NENHUM" | "PROXIMO" | "SEIS" | "QUATRO";

/** Os modos na ordem em que a tela mostra, com o texto que o operador lê. */
export const MODOS_CODIGO_BALANCA: ReadonlyArray<{ valor: CodigoBalanca; rotulo: string; ajuda: string }> = [
  { valor: "NENHUM",  rotulo: "Não completar",        ajuda: "O código vai como está na origem." },
  { valor: "PROXIMO", rotulo: "4 ou 6 (o mais perto)", ajuda: "Até 4 dígitos vira 4; 5 ou 6 vira 6. Ex.: 17 → 0017, 12345 → 012345." },
  { valor: "SEIS",    rotulo: "Sempre 6 dígitos",      ajuda: "Ex.: 17 → 000017." },
  { valor: "QUATRO",  rotulo: "Sempre 4 dígitos",      ajuda: "Ex.: 17 → 0017." },
];

/**
 * Sistemas cuja tela oferece a escolha do código de balança.
 *
 * Fica numa lista porque é pergunta que só faz sentido para quem vende por peso — num
 * sistema sem balança ela só atrapalharia o operador.
 */
export const SISTEMAS_CODIGO_BALANCA = new Set<string>(["i9amazon"]);

/** Sentinela de "somar todos os locais" no campo {@link OpcoesBanco.localEstoque}. */
export const LOCAL_ESTOQUE_TODOS = -1;

/** Um local de armazenagem da origem, como o worker devolve. */
export type LocalEstoque = { cod: number; desc: string };

/**
 * Sistemas cujo estoque é por local, e que por isso exigem a escolha.
 *
 * Set, e não `if (sistema === "gestores")` espalhado pela tela: quando o
 * segundo sistema precisar disto, entra aqui e em mais lugar nenhum.
 */
export const SISTEMAS_COM_LOCAL_ESTOQUE = new Set<string>(["gestores"]);

/**
 * Sistemas em que o cliente com várias lojas tem UM BANCO POR LOJA, e dá para trazer o
 * estoque das filiais junto com o cadastro da matriz.
 *
 * O operador manda um .zip/.rar com uma pasta por loja; o worker usa o maior banco como
 * matriz e, das demais, aproveita só o saldo — gravado com o `id_empresa` de cada filial. A
 * empresa da filial NÃO é cadastrada: isso fica para quem montar o LC depois.
 *
 * Só aparece para quem está aqui, senão a tela ganharia uma pergunta sem sentido nos outros
 * sistemas, que são de loja única.
 */
export const SISTEMAS_ESTOQUE_FILIAL = new Set<string>(["arpa"]);

/* ── Quais filtros cada sistema realmente honra ────────────────────────────
   Cada conjunto abaixo corresponde a codigo que EXISTE no worker. Mostrar um
   controle que o worker ignora seria pior que nao mostrar: o operador marcaria,
   migraria, e o resultado sairia igual sem explicacao. */

/** Sistemas cujo step de produto sabe filtrar por ativo. */
export const SISTEMAS_COM_FILTRO_PRODUTO = new Set<string>(["gestores", "interage"]);

/** Sistemas cujo step de cliente sabe filtrar por ativo. */
export const SISTEMAS_COM_FILTRO_CLIENTE = new Set<string>(["interage"]);

/** Algum controle de filtro se aplica a este sistema? */
export function temFiltrosDeBase(sistema: string): boolean {
  return SISTEMAS_COM_FILTRO_PRODUTO.has(sistema)
      || SISTEMAS_COM_FILTRO_CLIENTE.has(sistema)
      || SISTEMAS_COM_LOCAL_ESTOQUE.has(sistema);
}

/**
 * Como os filtros comecam, POR SISTEMA.
 *
 * O padrao de cada um e' o que aquele sistema ja' fazia antes de existir a tela — e nao um
 * padrao bonito e uniforme. No gestores tudo vinha, entao comeca em "todos". No interage os
 * produtos com RGEVENTO=3 (excluidos na origem) sempre ficaram de fora, entao comeca em "so'
 * ativos": ninguem deve ganhar 366 produtos excluidos numa migracao por causa de uma tela nova
 * que nao mexeu.
 */
export function filtrosPadrao(sistema: string): {
  somenteAtivos: boolean;
  somenteClientesAtivos: boolean;
  somenteComEstoque: boolean;
} {
  return {
    somenteAtivos: sistema === "interage",
    somenteClientesAtivos: false,
    somenteComEstoque: false,
  };
}

/**
 * Locais de armazenagem de um job já enviado.
 *
 * Só pode ser chamada depois que o arquivo chegou ao worker — a lista vive
 * dentro do backup. Lança em qualquer falha; quem chama mostra o motivo e
 * oferece a saída manual, porque um sistema sem lista não pode ficar sem
 * caminho.
 */
export async function buscarLocaisEstoque(jobUuid: string): Promise<LocalEstoque[]> {
  const r = await fetch(urlPesada(`/api/gestores/locais/${jobUuid}`), {
    signal: AbortSignal.timeout(120000),   // restaura 1 tabela; não é instantâneo
  });
  if (!r.ok) throw new Error(`O servidor respondeu ${r.status} ao listar os locais.`);
  const d = await r.json();
  if (!Array.isArray(d?.locais)) throw new Error(d?.erro || "Resposta sem a lista de locais.");
  return d.locais as LocalEstoque[];
}

/**
 * Corpo do POST /api/finalize/{uuid} no fluxo de banco.
 * Função PURA — usada também nos testes de contrato.
 */
export function montarCorpoFinalize(o: OpcoesBanco, filename: string): Record<string, unknown> {
  return {
    sistema: o.sistema,
    uf: o.uf,
    cidade: o.cidade,
    regime: o.regime,
    filename,
    cnpjDestino: o.cnpjDestino ?? "",
    gruposSelecionados: o.gruposSelecionados,
    tabelas: o.tabelas,
    gerarLcWeb: o.gerarLcWeb,
    // Só viajam quando o sistema tem a tela de filtros; os outros nem veem os campos.
    ...(o.localEstoque != null ? { localEstoque: o.localEstoque } : {}),
    ...(o.somenteAtivos != null ? { somenteAtivos: o.somenteAtivos } : {}),
    ...(o.somenteComEstoque != null ? { somenteComEstoque: o.somenteComEstoque } : {}),
    ...(o.somenteClientesAtivos != null ? { somenteClientesAtivos: o.somenteClientesAtivos } : {}),
    ...(o.migrarEstoqueFiliais != null ? { migrarEstoqueFiliais: o.migrarEstoqueFiliais } : {}),
    ...(o.codigoBalanca && o.codigoBalanca !== "NENHUM" ? { codigoBalanca: o.codigoBalanca } : {}),
    ...(o.mapaPrecos ? { mapaPrecos: o.mapaPrecos } : {}),
  };
}

/**
 * FormData do POST /api/processar (upload único).
 * Campos opcionais só vão quando preenchidos — igual ao portal atual.
 */
export function montarFormData(o: OpcoesBanco, arquivo: File): FormData {
  const fd = new FormData();
  fd.append("sistema", o.sistema);
  fd.append("uf", o.uf);
  fd.append("cidade", o.cidade);
  fd.append("regime", o.regime);
  fd.append("arquivo", arquivo, arquivo.name);
  if (o.cnpjDestino) fd.append("cnpjDestino", o.cnpjDestino);
  if (o.tabelas.length > 0) fd.append("tabelas", o.tabelas.join(","));
  if (o.gruposSelecionados.length > 0) fd.append("gruposSelecionados", o.gruposSelecionados.join(","));
  fd.append("gerarLcWeb", o.gerarLcWeb ? "true" : "false");
  // Mesmo campo do finalize. Na pratica o gestores sempre cai no fatiado (backup
  // grande), mas os dois caminhos tem de carregar o mesmo contrato — divergir aqui
  // e' como o campo some sem ninguem notar.
  if (o.localEstoque != null) fd.append("localEstoque", String(o.localEstoque));
  if (o.somenteAtivos != null) fd.append("somenteAtivos", String(o.somenteAtivos));
  if (o.somenteComEstoque != null) fd.append("somenteComEstoque", String(o.somenteComEstoque));
  if (o.somenteClientesAtivos != null) fd.append("somenteClientesAtivos", String(o.somenteClientesAtivos));
  if (o.migrarEstoqueFiliais != null) fd.append("migrarEstoqueFiliais", String(o.migrarEstoqueFiliais));
  if (o.codigoBalanca && o.codigoBalanca !== "NENHUM") fd.append("codigoBalanca", o.codigoBalanca);
  if (o.mapaPrecos) fd.append("mapaPrecos", o.mapaPrecos);
  return fd;
}

/* ─── Fluxo BANCO (backup .fdb/.bak/.mdf+.ldf/.backup/.sql/.zip) ──────────── */
export type ProgressoUpload = (info: { pct: number; texto: string }) => void;

export type EnvioBanco = {
  opcoes: OpcoesBanco;
  arquivo: File;
  arquivoLdf?: File | null;
  /**
   * Gancho entre o upload e o finalize, com o arquivo JA' no worker.
   *
   * Devolve opcoes que so' podem ser decididas depois de ver o conteudo do
   * backup — hoje o local de estoque do GESTORES, cuja lista vive dentro do
   * arquivo. O upload continua no fim do assistente; o que muda e' que o job
   * so' comeca depois que o operador escolheu.
   *
   * Quando presente FORCA o caminho fatiado: e' o unico que separa upload de
   * finalize. No POST unico os dois sao a mesma requisicao, e nao haveria
   * momento para perguntar nada.
   */
  antesDeFinalizar?: (jobUuid: string) => Promise<Partial<OpcoesBanco>>;
  /**
   * Contas que vieram por PLANILHA, para subir junto com o banco.
   *
   * Existe porque backup nem sempre traz o financeiro: o do HIPER chega com o cadastro inteiro
   * e as tabelas de documento vazias, porque os títulos ficam na nuvem do fabricante. O job
   * leva as duas coisas — banco para o cadastro, planilha para as contas.
   *
   * Vai como arquivo auxiliar, pelo mesmo caminho do `.LDF`, com nome fixo combinado com o
   * worker. Presente, FORÇA o envio fatiado: é o único que separa upload de finalize, e o
   * auxiliar precisa estar no servidor antes do job começar.
   */
  contasPlanilha?: { receber: LinhasPlanilha; pagar: LinhasPlanilha } | null;
  onProgresso: ProgressoUpload;
  onLog: (msg: string) => void;
  signal?: AbortSignal;
};

/** Nome do auxiliar de contas. Combinado com `AppWorker.ARQUIVO_CONTAS_PLANILHA`. */
export const ARQUIVO_CONTAS_PLANILHA = "contas-planilha.json";

/** Envia o backup e inicia o job. Retorna o jobId devolvido pelo back. */
export async function enviarMigracaoBanco({
  opcoes, arquivo, arquivoLdf, contasPlanilha, onProgresso, onLog, signal, antesDeFinalizar,
}: EnvioBanco): Promise<string> {
  const mb = (n: number) => (n / 1048576).toFixed(0);
  const usarChunks = arquivo.size > LIMIAR_CHUNK || !!arquivoLdf || !!antesDeFinalizar
    || !!contasPlanilha;
  let resposta: Record<string, unknown>;

  if (usarChunks) {
    const jobUuid = safeUuid();

    // 0) Contas por planilha, quando o operador anexou. Vai primeiro e inteira: é JSON de
    //    algumas centenas de linhas, nunca os GBs de um .LDF.
    if (contasPlanilha) {
      const corpo = new Blob(
        [JSON.stringify({ receber: contasPlanilha.receber, pagar: contasPlanilha.pagar })],
        { type: "application/octet-stream" });
      onLog(`[Portal] Enviando as contas da planilha (${contasPlanilha.receber.length} a receber, `
          + `${contasPlanilha.pagar.length} a pagar)...`);
      await enviarParte({
        url: urlPesada(`/api/chunk-aux/${jobUuid}/${encodeURIComponent(ARQUIVO_CONTAS_PLANILHA)}/0`),
        parte: corpo,
        rotulo: "O envio das contas da planilha",
        onProgress: () => onProgresso({ pct: 0, texto: "Enviando as contas da planilha…" }),
        onLog, signal,
      });
    }

    // 1) Arquivo auxiliar (.LDF do SQL Server), quando houver.
    if (arquivoLdf) {
      const ldf = arquivoLdf;
      const partes = Math.max(1, Math.ceil(ldf.size / CHUNK_BANCO));
      onLog(`[Portal] Enviando ${ldf.name} (${mb(ldf.size)} MB) em ${partes} parte(s)...`);
      for (let i = 0; i < partes; i++) {
        const ini = i * CHUNK_BANCO;
        const parte = ldf.slice(ini, Math.min(ini + CHUNK_BANCO, ldf.size));
        await enviarParte({
          url: urlPesada(`/api/chunk-aux/${jobUuid}/${encodeURIComponent(ldf.name)}/${i}`),
          parte,
          rotulo: `O .LDF (parte ${i + 1} de ${partes})`,
          onProgress: (loaded) => onProgresso({
            pct: Math.round(((ini + loaded) / ldf.size) * 100),
            texto: `.LDF ${mb(ini + loaded)} / ${mb(ldf.size)} MB · parte ${i + 1} de ${partes}`,
          }),
          onLog, signal,
        });
      }
    }

    // 2) Arquivo principal em partes.
    const partes = Math.max(1, Math.ceil(arquivo.size / CHUNK_BANCO));
    onLog(`[Portal] Enviando ${arquivo.name} (${mb(arquivo.size)} MB) em ${partes} parte(s)...`);
    for (let i = 0; i < partes; i++) {
      const ini = i * CHUNK_BANCO;
      const fim = Math.min(ini + CHUNK_BANCO, arquivo.size);
      await enviarParte({
        url: urlPesada(`/api/chunk/${jobUuid}/${i}`),
        parte: arquivo.slice(ini, fim),
        rotulo: `A parte ${i + 1} de ${partes}`,
        onProgress: (loaded) => onProgresso({
          pct: Math.round(((ini + loaded) / arquivo.size) * 100),
          texto: `${mb(ini + loaded)} / ${mb(arquivo.size)} MB · parte ${i + 1} de ${partes}`,
        }),
        onLog, signal,
      });
    }

    // 3) Pergunta o que so' da' para saber com o arquivo la' (ex.: local de estoque).
    const extras = antesDeFinalizar ? await antesDeFinalizar(jobUuid) : {};

    // 4) Finalize → inicia o job.
    onProgresso({ pct: 100, texto: "Montando o arquivo no servidor…" });
    onLog("[Portal] Finalizando e iniciando migração...");
    const fin = await fetch(`/api/finalize/${jobUuid}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(montarCorpoFinalize({ ...opcoes, ...extras }, arquivo.name)),
      signal,
    });
    resposta = await fin.json();
  } else {
    // Upload único (arquivos pequenos).
    onLog(`[Portal] Enviando arquivo ${arquivo.name} (${mb(arquivo.size)} MB)... aguarde`);
    const r = await xhrUpload(
      urlPesada("/api/processar"),
      montarFormData(opcoes, arquivo),
      (loaded, total) => onProgresso({
        pct: Math.round((loaded / total) * 100),
        texto: loaded >= total ? "Processando o arquivo no servidor…" : `${mb(loaded)} / ${mb(total)} MB`,
      }),
      signal,
    );
    resposta = JSON.parse(r.text || "{}");
  }

  const jobId = resposta?.jobId as string | undefined;
  if (!jobId) {
    const erro = (resposta?.erro || resposta?.error) as string | undefined;
    throw new Error(erro || "Falha ao iniciar o job.");
  }
  return jobId;
}

/* ─── Fluxo PLANILHA (Excel) ──────────────────────────────────────────────── */
export type LinhasPlanilha = Record<string, string | number | boolean | null>[];

export type EnvioPlanilha = {
  empresa: DadosEmpresa;            // sistema: "excel" (generico) ou o sistema de planilha (VELO)
  produtos: LinhasPlanilha;
  clientes: LinhasPlanilha;
  fornecedores?: LinhasPlanilha;
  receber: LinhasPlanilha;
  pagar?: LinhasPlanilha;
  onLog: (msg: string) => void;
  onProgresso?: ProgressoUpload;
  signal?: AbortSignal;
};

/**
 * Serializa as linhas mapeadas em JSON, envia fatiado e inicia o job.
 * Formato: {produtos, clientes, fornecedores, receber, pagar} + filename fixo. As listas vazias
 * vao junto — o worker trata cada uma como opcional.
 */
export async function enviarPlanilhas({
  empresa, produtos, clientes, fornecedores = [], receber, pagar = [], onLog, onProgresso, signal,
}: EnvioPlanilha): Promise<string> {
  const payload = JSON.stringify({ produtos, clientes, fornecedores, receber, pagar });
  const blob = new Blob([payload], { type: "application/octet-stream" });
  const uuid = safeUuid();
  const partes = Math.max(1, Math.ceil(blob.size / CHUNK_PLANILHA));

  onLog(`[Portal] Preparando ${produtos.length} produto(s), ${clientes.length} cliente(s), `
      + `${fornecedores.length} fornecedor(es), ${receber.length} conta(s) a receber e `
      + `${pagar.length} a pagar...`);

  for (let i = 0; i < partes; i++) {
    const parte = blob.slice(i * CHUNK_PLANILHA, Math.min((i + 1) * CHUNK_PLANILHA, blob.size));
    await enviarParte({
      url: urlPesada(`/api/chunk/${uuid}/${i}`),
      parte,
      rotulo: `A parte ${i + 1} de ${partes}`,
      onLog, signal,
    });
    onProgresso?.({ pct: Math.round(((i + 1) / partes) * 100), texto: `parte ${i + 1} de ${partes}` });
  }

  onLog("[Portal] Finalizando e iniciando importação...");
  const fin = await fetch(`/api/finalize/${uuid}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      // O sistema vem de quem chamou (o VELO tambem migra por planilha) e so' cai no
      // importador generico quando ninguem informou — e' o que a tela antiga manda.
      sistema: empresa.sistema && empresa.sistema.trim() ? empresa.sistema.trim() : "excel",
      uf: empresa.uf,
      cidade: empresa.cidade,
      regime: empresa.regime,
      filename: "planilha.json",
      cnpjDestino: empresa.cnpjDestino ?? "",
      // Mesmo campo que o fluxo de banco manda; o /api/finalize é o mesmo handler.
      gerarLcWeb: empresa.gerarLcWeb ?? false,
    }),
    signal,
  });
  const data = await fin.json();
  if (!fin.ok || !data.jobId) throw new Error(data.erro || data.error || "Falha ao iniciar o job.");
  return data.jobId as string;
}

/* ─── Unificador de empresas ──────────────────────────────────────────────
   Sobe a matriz e as filiais pelo mesmo caminho de chunks da migração normal
   (chunk-aux grava cada arquivo pelo NOME no diretório do job) e depois pede
   a inspeção. O worker devolve o que encontrou em cada banco + a proposta de
   alocação de empresas.                                                      */

export type EmpresaInspecionada = {
  id: number; razaoSocial: string; cnpj: string; estado: string;
  produtos: number; saldos: number; receber: number; pagar: number;
  vendas: number; totalMovimento: number;
};

export type PreviaDedup = {
  produtoPorBarras: number; produtoSoPorNome: number; produtoNovo: number;
  clientePorDocumento: number; clienteNovo: number;
  fornecedorPorDocumento: number; fornecedorNovo: number;
};

export type DumpInspecionado = {
  papel: string; schema: string; arquivo: string;
  empresas: EmpresaInspecionada[];
  previaDedup?: PreviaDedup;
};

export type AlocacaoProposta = {
  schemaFilial: string; idEmpresa: number; idLocalEstoque: number;
  criarEmpresa: boolean; criarLocal: boolean; motivo: string;
};

export type InspecaoUnificacao = {
  jobId?: string;
  status?: string;
  erro?: string;
  matriz?: DumpInspecionado;
  filiais?: DumpInspecionado[];
  alocacao?: AlocacaoProposta[];
};

/**
 * Mesma regra do ChunkAuxHandler no worker (AppWorker.java): o nome recebido é
 * gravado com todo caractere fora de [\w.-] trocado por "_". Espelhamos aqui para
 * pedir a inspeção pelo nome que existe em disco, não pelo que o usuário escolheu.
 */
function nomeNoServidor(nome: string): string {
  const limpo = nome.replace(/[^\w.\-]/g, "_");
  return limpo === "" ? "aux.dat" : limpo;
}

export async function enviarUnificacao({
  matriz, filiais, onProgresso, onLog, signal,
}: {
  matriz: File;
  filiais: File[];
  onProgresso: (p: { pct: number; texto: string }) => void;
  onLog: (m: string) => void;
  signal?: AbortSignal;
}): Promise<{ jobId: string; inspecao: InspecaoUnificacao }> {
  const mb = (n: number) => (n / 1048576).toFixed(0);
  const jobUuid = safeUuid();
  const todos = [matriz, ...filiais];
  const totalBytes = todos.reduce((s, f) => s + f.size, 0);
  let enviados = 0;

  for (const f of todos) {
    const partes = Math.max(1, Math.ceil(f.size / CHUNK_BANCO));
    const papel = f === matriz ? "matriz" : "filial";
    onLog(`[Portal] Enviando ${papel}: ${f.name} (${mb(f.size)} MB) em ${partes} parte(s)...`);
    for (let i = 0; i < partes; i++) {
      const ini = i * CHUNK_BANCO;
      const fim = Math.min(ini + CHUNK_BANCO, f.size);
      const base = enviados + ini;
      await enviarParte({
        url: urlPesada(`/api/chunk-aux/${jobUuid}/${encodeURIComponent(f.name)}/${i}`),
        parte: f.slice(ini, fim),
        rotulo: `${f.name} (parte ${i + 1} de ${partes})`,
        onProgress: (loaded) => onProgresso({
          pct: Math.round(((base + loaded) / totalBytes) * 100),
          texto: `${f.name} · ${mb(base + loaded)} / ${mb(totalBytes)} MB`,
        }),
        onLog, signal,
      });
    }
    enviados += f.size;
  }

  onProgresso({ pct: 100, texto: "Inspecionando os bancos no servidor…" });
  onLog("[Portal] Bancos enviados. Restaurando e inspecionando (isso leva alguns minutos)...");

  const resp = await fetch(urlPesada("/api/unificar/inspecionar"), {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    // O nome vai sanitizado: o ChunkAuxHandler grava com [^\w.-] trocado por "_",
    // então "MATRIZ 2026 1310.rar" está em disco como "MATRIZ_2026_1310.rar".
    // Mandar o nome original aqui daria "arquivo não encontrado".
    body: JSON.stringify({ jobId: jobUuid, arquivos: todos.map((f) => nomeNoServidor(f.name)) }),
    signal,
  });
  const aceite = (await resp.json()) as { erro?: string };
  if (!resp.ok || aceite.erro) {
    throw new Error(String(aceite.erro ?? `Inspeção falhou: HTTP ${resp.status}`));
  }

  // A inspeção leva de 10 a 15 minutos (extrair GBs de .rar + restaurar cada dump).
  // Esperar isso numa única resposta não funciona: o túnel do Cloudflare derruba a
  // conexão bem antes e o navegador mostra "Failed to fetch" com o worker ainda
  // trabalhando. Por isso o POST só aceita o trabalho e acompanhamos por polling.
  const inspecao = await aguardarInspecao(jobUuid, onLog, signal);
  return { jobId: jobUuid, inspecao };
}

/* ─── Unificador: etapa 2 (execução) ───────────────────────────────────────
   A inspeção só lê e propõe. Aqui o worker grava de fato: restaura os dumps de
   novo, roda os steps por filial contra a matriz que vai crescendo e devolve o
   `TabelasParaImportacao.sql` unificado para download.                        */

export type ContagemStepUnificacao = {
  step: string; inseridos: number; ignorados: number; erros: number; detalhe: string;
};

export type ResultadoFilialUnificacao = {
  schema: string; arquivo: string; idEmpresa: number; idLocalEstoque: number;
  totalInserido: number;
  steps: ContagemStepUnificacao[];
  amostraErros: string[];
};

export type ResultadoUnificacao = {
  jobId?: string;
  status?: string;
  erro?: string;
  arquivo?: string;
  tamanhoBytes?: number;
  filiais?: ResultadoFilialUnificacao[];
};

export async function executarUnificacao({
  jobId, alocacao, dedupProdutoPorNome, tabelas, onLog, signal,
}: {
  jobId: string;
  alocacao: AlocacaoProposta[];
  dedupProdutoPorNome: boolean;
  tabelas: string[];
  onLog: (m: string) => void;
  signal?: AbortSignal;
}): Promise<ResultadoUnificacao> {
  const resp = await fetch(urlPesada("/api/unificar/executar"), {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      jobId,
      filiais: alocacao.map((a) => ({
        schema: a.schemaFilial,
        idEmpresa: a.idEmpresa,
        idLocalEstoque: a.idLocalEstoque ?? null,
        criarEmpresa: a.criarEmpresa,
        criarLocal: a.criarLocal,
      })),
      dedupProdutoPorNome,
      tabelas,
    }),
    signal,
  });
  const aceite = (await resp.json()) as { erro?: string };
  if (!resp.ok || aceite.erro) {
    throw new Error(String(aceite.erro ?? `Unificação recusada: HTTP ${resp.status}`));
  }

  onLog("[Unificação] Pedido aceito. Restaurando os bancos e gravando (isso leva vários minutos)...");
  return aguardarExecucao(jobId, onLog, signal);
}

async function aguardarExecucao(
  jobId: string,
  onLog: (m: string) => void,
  signal?: AbortSignal,
): Promise<ResultadoUnificacao> {
  const ciclosPorMinuto = Math.round(60000 / POLL_INSPECAO_MS);
  let ciclos = 0;
  for (;;) {
    if (signal?.aborted) throw new Error("Unificação cancelada.");
    await new Promise((r) => setTimeout(r, POLL_INSPECAO_MS));

    let corpo: (ResultadoUnificacao & { status?: string }) | null = null;
    try {
      const r = await fetch(urlPesada(`/api/unificar/execucao/${jobId}`), { signal });
      // 404 = o worker não conhece este job. Esperar mais não traz resultado
      // nenhum — só deixaria a tela em polling eterno.
      if (r.status === 404) {
        const j = (await r.json().catch(() => ({}))) as { erro?: string };
        throw new Error(String(j.erro ?? "O servidor perdeu esta unificação. Reenvie os bancos."));
      }
      if (r.ok) corpo = await r.json();
    } catch (e) {
      if (e instanceof Error && e.message.includes("unificação")) throw e;
      corpo = null;   // falha de rede pontual: o worker segue trabalhando
    }

    if (corpo && corpo.status !== "processando") {
      if (corpo.erro) throw new Error(String(corpo.erro));
      return corpo as ResultadoUnificacao;
    }

    ciclos += 1;
    if (ciclos % ciclosPorMinuto === 0) {
      onLog(`[Unificação] Ainda gravando (${ciclos / ciclosPorMinuto} min)...`);
    }
  }
}

const POLL_INSPECAO_MS = 5000;

async function aguardarInspecao(
  jobId: string,
  onLog: (m: string) => void,
  signal?: AbortSignal,
): Promise<InspecaoUnificacao> {
  // Conta CICLOS (inteiro), não minutos acumulados em float: somar 5000/60000
  // doze vezes não dá exatamente 1, e a mensagem de progresso sumia.
  const ciclosPorMinuto = Math.round(60000 / POLL_INSPECAO_MS);
  let ciclos = 0;
  for (;;) {
    if (signal?.aborted) throw new Error("Inspeção cancelada.");
    await new Promise((r) => setTimeout(r, POLL_INSPECAO_MS));

    let corpo: (InspecaoUnificacao & { status?: string }) | null = null;
    try {
      const r = await fetch(urlPesada(`/api/unificar/inspecao/${jobId}`), { signal });
      // 404 = o worker não conhece este job (foi reiniciado, por exemplo).
      // Esperar mais não traz resultado nenhum — só deixaria a tela parada.
      if (r.status === 404) {
        const j = (await r.json().catch(() => ({}))) as { erro?: string };
        throw new Error(String(j.erro ?? "O servidor perdeu esta inspeção. Reenvie os bancos."));
      }
      if (r.ok) corpo = await r.json();
    } catch (e) {
      if (e instanceof Error && e.message.includes("inspeção")) throw e;
      // Falha de rede pontual não cancela o acompanhamento: o worker segue
      // trabalhando e a próxima tentativa reencontra o resultado.
      corpo = null;
    }

    if (corpo && corpo.status !== "processando") {
      if (corpo.erro) throw new Error(String(corpo.erro));
      return corpo as InspecaoUnificacao;
    }

    ciclos += 1;
    if (ciclos % ciclosPorMinuto === 0) {
      const min = ciclos / ciclosPorMinuto;
      onLog(`[Portal] Ainda restaurando e inspecionando (${min} min)...`);
    }
  }
}

/* ─── Extração para novo CNPJ ──────────────────────────────────────────────
   Um banco só. O worker restaura, sanea (estoque por empresa, financeiro em
   aberto, tributação) e devolve o `.zip` com as 18 tabelas de entrega.        */

export type ContagemStepExtracao = {
  step: string; inseridos: number; ignorados: number; erros: number; detalhe: string;
};

export type EmpresaExtracao = { idEmpresa: number; idLocalEstoque: number };

export type ResultadoExtracao = {
  jobId?: string;
  status?: string;
  erro?: string;
  arquivo?: string;
  tamanhoBytes?: number;
  empresas?: EmpresaExtracao[];
  steps?: ContagemStepExtracao[];
  amostraErros?: string[];
};

export async function enviarExtracao({
  banco, onProgresso, onLog, signal,
}: {
  banco: File;
  onProgresso: (p: { pct: number; texto: string }) => void;
  onLog: (m: string) => void;
  signal?: AbortSignal;
}): Promise<{ jobId: string; nomeNoServidor: string }> {
  const mb = (n: number) => (n / 1048576).toFixed(0);
  const jobUuid = safeUuid();
  const partes = Math.max(1, Math.ceil(banco.size / CHUNK_BANCO));

  onLog(`[Portal] Enviando o banco: ${banco.name} (${mb(banco.size)} MB) em ${partes} parte(s)...`);
  for (let i = 0; i < partes; i++) {
    const ini = i * CHUNK_BANCO;
    const fim = Math.min(ini + CHUNK_BANCO, banco.size);
    await enviarParte({
      url: urlPesada(`/api/chunk-aux/${jobUuid}/${encodeURIComponent(banco.name)}/${i}`),
      parte: banco.slice(ini, fim),
      rotulo: `${banco.name} (parte ${i + 1} de ${partes})`,
      onProgress: (loaded) => onProgresso({
        pct: Math.round(((ini + loaded) / banco.size) * 100),
        texto: `${banco.name} · ${mb(ini + loaded)} / ${mb(banco.size)} MB`,
      }),
      onLog, signal,
    });
  }

  onProgresso({ pct: 100, texto: "Banco enviado. Preparando a extração…" });
  // O nome vai sanitizado: o ChunkAuxHandler grava com [^\w.-] trocado por "_",
  // então "BANCO 2026 1310.rar" está em disco como "BANCO_2026_1310.rar".
  // Mandar o nome original aqui daria "arquivo não encontrado".
  return { jobId: jobUuid, nomeNoServidor: nomeNoServidor(banco.name) };
}

export async function executarExtracao({
  jobId, arquivo, tabelas, onLog, signal,
}: {
  jobId: string;
  arquivo: string;
  tabelas: string[];
  onLog: (m: string) => void;
  signal?: AbortSignal;
}): Promise<ResultadoExtracao> {
  const resp = await fetch(urlPesada("/api/extrair/executar"), {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ jobId, arquivo, tabelas }),
    signal,
  });
  const aceite = (await resp.json()) as { erro?: string };
  if (!resp.ok || aceite.erro) {
    throw new Error(String(aceite.erro ?? `Extração recusada: HTTP ${resp.status}`));
  }

  onLog("[Extração] Pedido aceito. Restaurando o banco e saneando (isso leva vários minutos)...");
  return aguardarExtracao(jobId, onLog, signal);
}

async function aguardarExtracao(
  jobId: string,
  onLog: (m: string) => void,
  signal?: AbortSignal,
): Promise<ResultadoExtracao> {
  const ciclosPorMinuto = Math.round(60000 / POLL_INSPECAO_MS);
  let ciclos = 0;
  for (;;) {
    if (signal?.aborted) throw new Error("Extração cancelada.");
    await new Promise((r) => setTimeout(r, POLL_INSPECAO_MS));

    let corpo: (ResultadoExtracao & { status?: string }) | null = null;
    try {
      const r = await fetch(urlPesada(`/api/extrair/execucao/${jobId}`), { signal });
      // 404 = o worker não conhece este job. Esperar mais não traz resultado
      // nenhum — só deixaria a tela em polling eterno.
      if (r.status === 404) {
        const j = (await r.json().catch(() => ({}))) as { erro?: string };
        throw new Error(String(j.erro ?? "O servidor perdeu esta extração. Reenvie o banco."));
      }
      if (r.ok) corpo = await r.json();
    } catch (e) {
      if (e instanceof Error && e.message.includes("extração")) throw e;
      corpo = null;   // falha de rede pontual: o worker segue trabalhando
    }

    if (corpo && corpo.status !== "processando") {
      if (corpo.erro) throw new Error(String(corpo.erro));
      return corpo as ResultadoExtracao;
    }

    ciclos += 1;
    if (ciclos % ciclosPorMinuto === 0) {
      onLog(`[Extração] Ainda saneando (${ciclos / ciclosPorMinuto} min)...`);
    }
  }
}
