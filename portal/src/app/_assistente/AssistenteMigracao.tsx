"use client";

/**
 * NOVA interface do Migrador — assistente guiado em etapas (tema claro LC).
 *
 * Migração de front SEM tocar no back: usa exatamente os mesmos endpoints e
 * campos das telas antigas (via `lib/migracaoApi`). Renderizada em `/` (padrão) e
 * em `/assistente`. A tela anterior continua existindo em `/classico`, mas SEM
 * link na interface: no modo online ela nao e' oferecida ao usuario. A rota
 * permanece porque o teste de contrato (scripts/teste-contrato-api.mjs) usa
 * `app/classico/page.tsx` como referencia do contrato com o worker.
 */

import { useEffect, useRef, useState } from "react";
import type { ChangeEvent, CSSProperties, DragEvent } from "react";
import * as XLSX from "xlsx";

import "./assistente.css";

import {
  SISTEMAS_GRUPOS, GRUPO_INFO, GRUPOS_TABELAS, SECOES_TABELAS,
  SISTEMA_GRUPOS_INDISPONIVEIS, ABAS_EXCEL, ehAbaApoio, SISTEMAS_PLANILHA, SISTEMAS_PLANILHA_OPCIONAL,
  ARQUIVOS_DO_PACOTE,
  aceitaMultiplos, accitaExtensoes, aceitaContasPlanilha, CONTAS_HIPER_SLOTS,
  autoMapearColunas, tabelasDosGrupos, ESTADOS_DEFAULT,
  SISTEMAS_POR_PAGINA, sistemasDoGrupo, paginasDoGrupo, nomesResumidos,
  SISTEMAS_UI, buscarSistemas, sistemaUI,
  type AbaExcel, type SistemaUI,
  PRECOS_DA_ORIGEM,
  PRECOS_PADRAO,
  exigeEscolhaDePreco,
} from "@/lib/catalogoSistemas";
import {
  buscarCidades, buscarEstados, buscarStatus, cancelarJob,
  enviarMigracaoBanco, enviarPlanilhas, enviarUnificacao, executarUnificacao,
  enviarExtracao, executarExtracao, urlDownload,
  type Cidade, type Estado, type JobStatus, type LinhasPlanilha,
  buscarLocaisEstoque, LOCAL_ESTOQUE_TODOS, SISTEMAS_COM_LOCAL_ESTOQUE,
  SISTEMAS_ESTOQUE_FILIAL,
  SISTEMAS_COM_FILTRO_PRODUTO, SISTEMAS_COM_FILTRO_CLIENTE, filtrosPadrao,
  SISTEMAS_CODIGO_BALANCA, MODOS_CODIGO_BALANCA, type CodigoBalanca,
  type InspecaoUnificacao, type AlocacaoProposta, type ResultadoUnificacao,
  type ResultadoExtracao, type LocalEstoque,
} from "@/lib/migracaoApi";

import { acharCabecalho, ehRelatorioEmBlocos, expandirRelatorioEmBlocos,
         juntarPlanilhas, linhasDaPlanilha, valorCelula, identificarAbaPlanilha,
         identificarApoio, montarApoio, aplicarApoio,
  type ParteDePlanilha, type AlvoApoio } from "@/lib/planilha";

import { lerContasHiper, type LeituraContas, type TipoConta } from "@/lib/hiperContas";
import SeletorCidade from "./SeletorCidade";

/**
 * Traduz a inspeção do unificador para o log, no mesmo formato "[Etapa] frase"
 * das outras migrações. O JSON inteiro tem centenas de linhas e enterra o que o
 * operador precisa decidir: em qual empresa a filial entra e quanto será
 * aproveitado do cadastro que já existe.
 */
function resumoInspecao(insp: InspecaoUnificacao): string[] {
  const n = (v: number) => v.toLocaleString("pt-BR");
  const linhas: string[] = ["[Inspeção] Leitura concluída."];

  const matriz = insp.matriz;
  if (matriz) {
    for (const e of matriz.empresas ?? []) {
      const vazia = e.estado === "CADASTRADA_VAZIA" ? " — cadastrada e sem movimento" : "";
      linhas.push(`[Matriz] Empresa ${e.id}: ${e.razaoSocial} (${e.cnpj})${vazia}`);
      if (e.totalMovimento > 0) {
        linhas.push(`[Matriz]   ${n(e.produtos)} produtos · ${n(e.receber)} a receber · ${n(e.pagar)} a pagar`);
      }
    }
  }

  for (const f of insp.filiais ?? []) {
    const e = (f.empresas ?? [])[0];
    if (e) {
      linhas.push(`[Filial] ${e.razaoSocial} (${e.cnpj})`);
      linhas.push(`[Filial]   ${n(e.produtos)} produtos · ${n(e.receber)} a receber · ${n(e.pagar)} a pagar`);
    }
    const p = f.previaDedup;
    if (p) {
      linhas.push(`[Dedup] Produtos: ${n(p.produtoPorBarras)} por código de barras, `
        + `${n(p.produtoSoPorNome)} só pelo nome, ${n(p.produtoNovo)} novos`);
      linhas.push(`[Dedup] Clientes: ${n(p.clientePorDocumento)} já existem, ${n(p.clienteNovo)} novos`);
      linhas.push(`[Dedup] Fornecedores: ${n(p.fornecedorPorDocumento)} já existem, ${n(p.fornecedorNovo)} novos`);
    }
  }

  for (const a of insp.alocacao ?? []) {
    linhas.push(`[Proposta] A filial entra como empresa ${a.idEmpresa}, `
      + `estoque no local ${a.idLocalEstoque} — ${a.motivo}.`);
    if (a.criarEmpresa) linhas.push("[Proposta]   A empresa será criada.");
    if (a.criarLocal) linhas.push("[Proposta]   O local de estoque será criado.");
  }

  linhas.push("[Inspeção] Nada foi gravado ainda: esta etapa só lê e propõe.");
  return linhas;
}

/**
 * Traduz o resultado da gravação para o log, no mesmo formato "[Etapa] frase".
 * O JSON tem um objeto por step de cada filial; quem lê a tela quer saber o que
 * entrou no banco e se sobrou algum erro.
 */
function resumoUnificacao(r: ResultadoUnificacao): string[] {
  const n = (v: number) => v.toLocaleString("pt-BR");
  const linhas: string[] = [];

  for (const f of r.filiais ?? []) {
    linhas.push(`[Filial] ${f.arquivo} → empresa ${f.idEmpresa}, `
      + `estoque no local ${f.idLocalEstoque}: ${n(f.totalInserido)} registro(s).`);
    for (const s of f.steps ?? []) {
      const detalhe = s.detalhe ? ` — ${s.detalhe}` : "";
      linhas.push(`[Step] ${s.step}: ${n(s.inseridos)} inserido(s), `
        + `${n(s.ignorados)} ignorado(s), ${n(s.erros)} erro(s)${detalhe}`);
    }
    for (const e of f.amostraErros ?? []) linhas.push(`[Erro] ${e}`);
  }

  const mb = (r.tamanhoBytes ?? 0) / 1048576;
  linhas.push(`[Unificação] Banco unificado gerado: ${r.arquivo} (${mb.toFixed(0)} MB).`);
  return linhas;
}

/**
 * Mesma ideia para a extração: "[Etapa] frase", nunca o JSON cru. O que o
 * operador precisa saber é quantas empresas saíram, o que cada step fez e se
 * sobrou erro — não a forma do objeto que o worker devolveu.
 */
function resumoExtracao(r: ResultadoExtracao): string[] {
  const n = (v: number) => v.toLocaleString("pt-BR");
  const linhas: string[] = [];

  for (const e of r.empresas ?? []) {
    linhas.push(`[Empresa] Empresa ${e.idEmpresa} → estoque no local ${e.idLocalEstoque}.`);
  }
  for (const s of r.steps ?? []) {
    const detalhe = s.detalhe ? ` — ${s.detalhe}` : "";
    linhas.push(`[Step] ${s.step}: ${n(s.inseridos)} registro(s), `
      + `${n(s.ignorados)} descartado(s), ${n(s.erros)} erro(s)${detalhe}`);
  }
  for (const e of r.amostraErros ?? []) linhas.push(`[Erro] ${e}`);

  const mb = (r.tamanhoBytes ?? 0) / 1048576;
  linhas.push(`[Extração] Arquivo gerado: ${r.arquivo} (${mb.toFixed(0)} MB).`);
  return linhas;
}

/* ─── Etapas ──────────────────────────────────────────────────────────────── */
const ETAPAS_BANCO = ["Sistema", "Empresa", "Arquivo", "Tabelas", "Revisão", "Migração"];
const ETAPAS_EXCEL = ["Sistema", "Empresa", "Planilhas", "Mapeamento", "Revisão", "Importação"];
const ETAPAS_UNIFICAR = ["Sistema", "Empresa", "Bancos", "Tabelas", "Revisão", "Unificação"];
const ETAPAS_EXTRAIR = ["Sistema", "Empresa", "Banco", "Tabelas", "Revisão", "Extração"];

const ETAPA_FINAL = 5;
const STATUS_FINAIS: JobStatus[] = ["CONCLUIDO", "ERRO", "CANCELADO"];

/**
 * O que o operador decide na tela que aparece DEPOIS do upload, com o arquivo já no
 * servidor: de qual local vem o estoque e como filtrar a base.
 *
 * Viajam juntas porque são resolvidas juntas, num único clique em "Continuar".
 */
type EscolhaBase = {
  /** So' o gestores tem local de estoque hoje. */
  localEstoque?: number;
  /** Depende do local escolhido, por isso continua nesta tela e nao na Revisao. */
  somenteComEstoque: boolean;
  /** De-para de preco: quatro colunas separadas por virgula; vazio = nao migrar. */
  mapaPrecos?: string;
  /** Trazer o saldo das outras lojas do pacote; ausente = so' a matriz. */
  migrarEstoqueFiliais?: boolean;
};

type Planilha = {
  fileName: string;
  headers: string[];
  rows: string[][];
  mapping: Record<string, string>;
};

const mb = (n: number) => (n / 1048576).toFixed(n < 10 * 1048576 ? 1 : 0);


export default function AssistenteMigracao() {
  /* ── Navegação ── */
  const [etapa, setEtapa] = useState(0);
  const [maxEtapa, setMaxEtapa] = useState(0);

  /* ── Origem + empresa ── */
  const [sistema, setSistema] = useState<string>("");
  /** Página atual do carrossel de cada categoria de sistema (chave = grupo). */
  const [paginaGrupo, setPaginaGrupo] = useState<Record<string, number>>({});
  /** Busca por nome do sistema — indispensável com o catálogo completo. */
  const [buscaSistema, setBuscaSistema] = useState("");
  const [uf, setUf] = useState("");
  const [cidade, setCidade] = useState("");
  const [regime, setRegime] = useState("SIMPLES");
  const [cnpj, setCnpj] = useState("");
  const [estados, setEstados] = useState<Estado[]>(ESTADOS_DEFAULT);
  const [cidades, setCidades] = useState<Cidade[]>([]);

  /* ── Arquivos (fluxo banco) ── */
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [arquivoLdf, setArquivoLdf] = useState<File | null>(null);
  /** Contas lidas das planilhas do Hiper, que sobem junto com o banco. */
  const [contasHiper, setContasHiper] =
    useState<Partial<Record<TipoConta, LeituraContas & { fileName: string }>>>({});
  const [arqMatriz, setArqMatriz] = useState<File | null>(null);
  const [arqFiliais, setArqFiliais] = useState<File[]>([]);
  const [arrastando, setArrastando] = useState(false);

  /* ── Tabelas (fluxo banco) ── */
  const [grupos, setGrupos] = useState<Set<string>>(
    () => new Set(["produto", "fornecedores", "cliente", "estoque", "receber", "pagar"]),
  );
  const [gerarLcWeb, setGerarLcWeb] = useState(false);

  /* — Local de estoque (hoje so' o gestores; ver SISTEMAS_COM_LOCAL_ESTOQUE) —
     `localEstoque = null` enquanto ninguem escolheu: e' isso que trava o
     Continuar. A lista so' pode ser lida depois que o arquivo chega ao worker
     (ela vive dentro do backup), entao ate' la' vale a saida manual — sistema
     nenhum pode ficar sem caminho. */
  const [locais, setLocais] = useState<LocalEstoque[] | null>(null);
  const [localEstoque, setLocalEstoque] = useState<number | null>(null);
  /**
   * De-para de preço escolhido pelo operador: posição 0..3 = preço 1..4 do LC, vazio = não
   * migrar aquele preço. Começa no padrão do sistema; só aparece para quem tem a escolha.
   */
  const [precos, setPrecos] = useState<string[]>([]);
  const [erroLocais, setErroLocais] = useState("");
  const [buscandoLocais, setBuscandoLocais] = useState(false);
  const [modoManualLocal, setModoManualLocal] = useState(false);
  /* — Filtros da base (mesma tela do local de estoque) —
     Ambos comecam em "todos": e' o que o migrador sempre fez, e ninguem deve
     perder produto por causa de um padrao novo que nao escolheu. */
  const [somenteAtivos, setSomenteAtivos] = useState(false);
  const [somenteClientesAtivos, setSomenteClientesAtivos] = useState(false);
  const [codigoBalanca, setCodigoBalanca] = useState<CodigoBalanca>("NENHUM");
  const [somenteComEstoque, setSomenteComEstoque] = useState(false);
  /* Trazer o saldo das outras lojas junto com o cadastro da matriz. Desligado por padrão:
     exige um banco por loja no pacote, e a maioria dos clientes manda só a matriz. */
  const [migrarEstoqueFiliais, setMigrarEstoqueFiliais] = useState(false);

  /** Ligado enquanto o upload terminou e o job aguarda a escolha do local. */
  const [aguardandoLocal, setAguardandoLocal] = useState(false);
  /* Resolve quando o operador confirma — e' o que destrava o finalize.
     Carrega as TRES escolhas juntas, e nao so' o local: o antesDeFinalizar fica
     parado num await, entao ler o estado depois dele pegaria o valor do render
     em que o envio comecou, nao o que o operador acabou de marcar. Quem resolve
     e' o confirmarLocal, que roda num closure novo a cada render e enxerga o
     estado atual. */
  const escolhaLocalRef = useRef<((e: EscolhaBase) => void) | null>(null);
  const uuidPendenteRef = useRef<string>("");

  /* ── Planilhas (fluxo Excel) ── */
  const [planilhas, setPlanilhas] = useState<Record<AbaExcel, Planilha | null>>({
    produto: null, cliente: null, fornecedor: null, receber: null, pagar: null,
    categoria: null, cidade: null,
  });
  const [abaMapa, setAbaMapa] = useState<AbaExcel>("produto");

  /* ── VELO: dados que a extensão captura e devolve aqui (já chaveados pelos
     campos do LC). Quando presentes, substituem as planilhas — o destino, o
     LC WEB e tudo mais já estão preenchidos neste assistente. ── */
  const [dadosVelo, setDadosVelo] = useState<Record<AbaExcel, LinhasPlanilha> | null>(null);
  const [extensaoVeloPresente, setExtensaoVeloPresente] = useState(false);
  const [conectandoVelo, setConectandoVelo] = useState(false);
  const [logVelo, setLogVelo] = useState<string[]>([]);

  /* ── Job ── */
  const [jobId, setJobId] = useState<string | null>(null);
  const [status, setStatus] = useState<JobStatus>("idle");
  const [logs, setLogs] = useState<string[]>([]);
  const [progresso, setProgresso] = useState(0);
  const [totalSteps, setTotalSteps] = useState(15);
  const [downloadUrl, setDownloadUrl] = useState<string | null>(null);
  const [uploadPct, setUploadPct] = useState(0);
  const [uploadInfo, setUploadInfo] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [fila, setFila] = useState({ posicao: -1, rodando: 0, aguardando: 0 });
  const [workerOnline, setWorkerOnline] = useState<boolean | null>(null);
  const [lcWebNoJob, setLcWebNoJob] = useState(false);

  /* ── Unificador ──
     A inspeção fica guardada porque a etapa 6 mostra a proposta e só grava
     depois que o operador confirma. `alocacao` é editável: o sistema propõe e
     explica, quem decide em qual empresa a filial entra é o operador. */
  const [jobUni, setJobUni] = useState<string | null>(null);
  const [inspecaoUni, setInspecaoUni] = useState<InspecaoUnificacao | null>(null);
  const [alocacao, setAlocacao] = useState<AlocacaoProposta[]>([]);
  const [faseUni, setFaseUni] = useState<"inspecao" | "gravando" | "pronto">("inspecao");
  const [dedupPorNome, setDedupPorNome] = useState(true);

  // Quantidade tributavel (qTrib) digitada de uma vez para TODOS os produtos, para a planilha
  // que traz a unidade tributavel mas nao traz a quantidade. A coluna mapeada, quando existe,
  // ganha desta: o valor por linha e' sempre mais especifico que o valor unico da tela.
  const [qtdTribFixa, setQtdTribFixa] = useState("");

  const pollRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const abortRef = useRef<AbortController | null>(null);
  const inputArquivoRef = useRef<HTMLInputElement | null>(null);
  const inputMatrizRef = useRef<HTMLInputElement | null>(null);
  const inputFiliaisRef = useRef<HTMLInputElement | null>(null);
  const carrosseisRef = useRef<HTMLDivElement | null>(null);

  // Planilha nao e' um sistema so': o importador generico e o VELO usam o mesmo fluxo de
  // tres arquivos (produtos, clientes, receber). Amarrar isto ao literal "excel" fazia o
  // VELO cair no fluxo de banco, que aceita UM arquivo — e a migracao dele sao tres.
  // Sistema que existe nas duas formas (hoje so' o DIGISAT) comeca no banco — e' o que o
  // cliente manda quando tem o sistema inteiro — e o operador troca para planilha quando o
  // que chegou foram os relatorios exportados.
  const [modoOrigem, setModoOrigem] = useState<"banco" | "planilha">("banco");
  const temDuasOrigens = SISTEMAS_PLANILHA_OPCIONAL.has(sistema);
  const isExcel = SISTEMAS_PLANILHA.has(sistema) || (temDuasOrigens && modoOrigem === "planilha");
  // LC Sistemas nao tem "migracao simples": trazer um banco LC para outro LC e'
  // sempre uma das duas operacoes abaixo. Unificar e' o padrao por ser a mais usada.
  const [modoLc, setModoLc] = useState<"unificar" | "unificarMigracao" | "extrair">("unificar");

  // --- Buscar Solicitação (integração Portal LC — sem IA, só HTTP) ---
  type SolicitacaoPortal = {
    id: number;
    nomeCliente: string;
    cnpjCliente: string;
    cidadeCliente: string;
    estadoCliente: string;
    regimeEmpresa: string;
    nomeSistemaAntigo: string;
    tipoBaseAntiga: string;
    tabelasMigrar: string;
    status: string;
    isAnexo: boolean;
    linkRecebimentoBase: string;
  };
  const [solModalAberto, setSolModalAberto] = useState(false);
  const [solId, setSolId] = useState("");
  const [solCarregando, setSolCarregando] = useState(false);
  const [solErro, setSolErro] = useState("");
  const [solDados, setSolDados] = useState<SolicitacaoPortal | null>(null);

  async function verificarSolicitacao() {
    const alvo = solId.trim();
    if (!alvo) return;
    setSolCarregando(true);
    setSolErro("");
    setSolDados(null);
    try {
      const resp = await fetch(`/api/solicitacao/${encodeURIComponent(alvo)}`);
      const json = await resp.json();
      if (!resp.ok) throw new Error(json.error || `Erro ${resp.status}`);
      setSolDados(json as SolicitacaoPortal);
    } catch (e: unknown) {
      setSolErro(e instanceof Error ? e.message : "Falha ao buscar a solicitação");
    } finally {
      setSolCarregando(false);
    }
  }

  const [solUsando, setSolUsando] = useState(false);

  // Sugere o sistema do catálogo a partir do nome livre da solicitação ("SYSON PDV" → syson).
  function acharSistemaSugerido(nome: string): SistemaUI | null {
    const termos = [nome, ...nome.split(/[\s/\-]+/)].map((t) => t.trim()).filter((t) => t.length >= 2);
    for (const termo of termos) {
      const achados = buscarSistemas(termo, 1);
      if (achados.length > 0) return achados[0];
    }
    return null;
  }

  // Aproveita a solicitação verificada: seleciona o sistema, preenche a empresa e carrega a base anexa.
  async function usarNaMigracao() {
    if (!solDados) return;
    setSolUsando(true);
    setSolErro("");
    try {
      const sugestao = acharSistemaSugerido(solDados.nomeSistemaAntigo);
      if (sugestao) selecionarSistema(sugestao.value);

      setRegime(solDados.regimeEmpresa.toUpperCase().includes("SIMPLES") ? "SIMPLES" : "NORMAL");
      if (solDados.estadoCliente) setUf(solDados.estadoCliente);
      if (solDados.cidadeCliente) setCidade(solDados.cidadeCliente);

      // Base anexa → carrega no campo de arquivo da etapa 3 (só para sistema de banco).
      // Isolado: se a base falhar (ex.: arquivo grande acima do teto de 4,5 MB da Vercel),
      // NÃO trava o avanço — só avisa para anexar manualmente na etapa de Arquivo.
      if (solDados.isAnexo && sugestao && !SISTEMAS_PLANILHA.has(sugestao.value)) {
        try {
          const resp = await fetch(`/api/solicitacao/${solDados.id}/base`);
          if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
          const blob = await resp.blob();
          const cd = resp.headers.get("content-disposition") || "";
          const m = /filename\*?=(?:UTF-8''|")?([^";]+)"?/i.exec(cd);
          const nome = m ? decodeURIComponent(m[1].trim()) : `base-${solDados.id}`;
          setArquivo(new File([blob], nome, { type: blob.type || "application/octet-stream" }));
        } catch {
          setErro("Dados da solicitação preenchidos, mas a base não baixou automaticamente — anexe o arquivo na etapa Arquivo.");
        }
      }

      // Segue a rota: fecha o modal e avança para a etapa Empresa (já preenchida).
      // A etapa 1 (Sistema) fica selecionada e visitada — clique nela para conferir/trocar.
      setSolModalAberto(false);
      setMaxEtapa((m) => Math.max(m, 1));
      setEtapa(1);
    } catch (e: unknown) {
      setSolErro(e instanceof Error ? e.message : "Falha ao preparar a migração");
    } finally {
      setSolUsando(false);
    }
  }
  /* "Unificar migração" usa o MESMO fluxo do unificador: o que muda é a entrada — em vez de
     bancos LC inteiros, são as saídas de migração (TabelasParaImportacao.sql), que não trazem
     empresa nem localestoque (essas duas nascem com o LC, na instalação). */
  const isUnificarMigracao = sistema === "lcsistemas" && modoLc === "unificarMigracao";
  const isUnificar = sistema === "lcsistemas"
    && (modoLc === "unificar" || modoLc === "unificarMigracao");
  // Um banco so', pelo mesmo campo de arquivo da migracao comum — o que muda e' o
  // que o worker faz com ele: sanear em vez de converter.
  const isExtrair  = sistema === "lcsistemas" && modoLc === "extrair";
  const etapas = isUnificar ? ETAPAS_UNIFICAR
               : isExtrair ? ETAPAS_EXTRAIR
               : isExcel ? ETAPAS_EXCEL : ETAPAS_BANCO;
  const rodando = status === "PENDENTE" || status === "FILA" || status === "PROCESSANDO" || enviando;

  /* ── Carrega estados (e checa se o worker responde) ── */
  useEffect(() => {
    let vivo = true;
    (async () => {
      try {
        const lista = await buscarEstados();
        if (!vivo) return;
        if (lista.length > 0) setEstados(lista);
        setWorkerOnline(true);
      } catch {
        if (vivo) setWorkerOnline(false);
      }
    })();
    return () => { vivo = false; };
  }, []);

  /* Cada sistema comeca com o padrao que ELE ja' praticava antes desta tela existir.
     Reaplicado quando o sistema muda, senao a escolha de um vazaria para o outro. */
  useEffect(() => {
    const p = filtrosPadrao(sistema);
    setSomenteAtivos(p.somenteAtivos);
    setSomenteClientesAtivos(p.somenteClientesAtivos);
    setSomenteComEstoque(p.somenteComEstoque);
  }, [sistema]);

  /* ── Cidades da UF escolhida ── */
  useEffect(() => {
    let vivo = true;
    (async () => {
      if (!uf) { if (vivo) setCidades([]); return; }
      try {
        const lista = await buscarCidades(uf);
        if (vivo) setCidades(lista);
      } catch {
        if (vivo) setCidades([]);
      }
    })();
    return () => { vivo = false; };
  }, [uf]);

  /* ── Moldura do carrossel acompanha a altura da página ativa ──
     Sem isso a última página (que pode ter 2 cartões) deixaria o vazio de uma
     grade de 3 linhas. Só mexe em style.height via ref — nenhum estado. */
  useEffect(() => {
    const raiz = carrosseisRef.current;
    if (!raiz) return;
    const ajustar = () => {
      raiz.querySelectorAll<HTMLElement>(".carousel").forEach((car) => {
        const vp = car.querySelector<HTMLElement>(".cviewport");
        const ativa = car.querySelectorAll<HTMLElement>(".cpage")[Number(car.dataset.pg ?? 0)];
        if (vp && ativa) vp.style.height = `${ativa.offsetHeight}px`;
      });
    };
    ajustar();
    window.addEventListener("resize", ajustar);
    return () => window.removeEventListener("resize", ajustar);
  }, [etapa, paginaGrupo]);

  /* ── Polling do status do job (mesmo intervalo do portal atual: 2s) ── */
  useEffect(() => {
    if (!jobId || STATUS_FINAIS.includes(status)) {
      if (pollRef.current) { clearInterval(pollRef.current); pollRef.current = null; }
      return;
    }
    pollRef.current = setInterval(async () => {
      try {
        const { notFound, data } = await buscarStatus(jobId);
        if (notFound) {
          setStatus("ERRO");
          setLogs((l) => [...l, "[Worker] Job não encontrado — o container reiniciou. Tente novamente."]);
          return;
        }
        if (!data) return;
        const st = data.status as JobStatus | undefined;
        if (st) setStatus(st);
        setProgresso((data.progresso as number) ?? 0);
        setTotalSteps((data.total as number) ?? 15);
        setFila({
          posicao: (data.posicaoFila as number) ?? -1,
          rodando: (data.rodando as number) ?? 0,
          aguardando: (data.aguardando as number) ?? 0,
        });
        const lg = data.logs as string[] | undefined;
        if (lg && lg.length > 0) setLogs(lg);
        if (st === "CONCLUIDO") setDownloadUrl(urlDownload(jobId));
        if (st && STATUS_FINAIS.includes(st)) setEnviando(false);
      } catch { /* worker inicializando */ }
    }, 2000);
    return () => { if (pollRef.current) { clearInterval(pollRef.current); pollRef.current = null; } };
  }, [jobId, status]);

  /* ── Validação por etapa ─────────────────────────────────────────────────── */
  const planilhasCarregadas = ABAS_EXCEL.filter((a) => planilhas[a.key] !== null).map((a) => a.key);
  const totalDadosVelo = dadosVelo
    ? (Object.values(dadosVelo) as LinhasPlanilha[]).reduce((s, x) => s + x.length, 0) : 0;
  // Entrada do fluxo Excel: planilha enviada OU dados capturados do VELO pela extensão.
  const temEntradaExcel = planilhasCarregadas.length > 0 || totalDadosVelo > 0;

  const stepOk = (i: number): boolean => {
    if (i === 0) return !!sistema;
    if (i === 1) return !!uf && !!cidade.trim();
    if (i === 2) return isUnificar ? (!!arqMatriz && arqFiliais.length > 0)
                 : isExcel ? temEntradaExcel : !!arquivo;
    if (i === 3) return isExcel ? temEntradaExcel : grupos.size > 0;
    return true;
  };

  const irPara = (destino: number) => {
    let alvo = destino;
    if (destino > etapa) {
      for (let j = etapa; j < destino; j++) if (!stepOk(j)) { alvo = j; break; }
    }
    setEtapa(alvo);
    setMaxEtapa((m) => Math.max(m, alvo));
    if (typeof window !== "undefined") window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const avancar = () => { if (stepOk(etapa) && etapa < ETAPA_FINAL) irPara(etapa + 1); };
  const voltar = () => { if (etapa > 0) irPara(etapa - 1); };

  /* ── Seleção de sistema ── */
  const selecionarSistema = (valor: string) => {
    const eraExcel = isExcel;
    setSistema(valor);
    setErro(null);
    setModoOrigem("banco");
    // Trocar entre planilha e banco muda o significado das etapas seguintes.
    if (SISTEMAS_PLANILHA.has(valor) !== eraExcel) {
      setMaxEtapa((m) => Math.min(m, 1));
      setArquivo(null); setArquivoLdf(null);
      setPlanilhas({ produto: null, cliente: null, fornecedor: null, receber: null, pagar: null,
                     categoria: null, cidade: null });
    }
  };

  /** Banco <-> planilha muda o que as etapas seguintes significam; o que ja' entrou sai. */
  const trocarModoOrigem = (m: "banco" | "planilha") => {
    setModoOrigem(m);
    setErro(null);
    setMaxEtapa((x) => Math.min(x, 1));
    setArquivo(null); setArquivoLdf(null);
    setPlanilhas({ produto: null, cliente: null, fornecedor: null, receber: null, pagar: null,
                     categoria: null, cidade: null });
  };

  /* ── Cartão de sistema + tarja de situação ──
     "Ok" = o worker migra hoje · "Mapeado" = existe script manual completo ·
     "Incompleto" = script parcial ou inexistente (precisa mapear). */
  const TARJA: Record<string, string> = { ok: "Ok", mapeado: "Mapeado", incompleto: "Incompleto" };

  const cartaoSistema = (s: SistemaUI) => (
    <button key={s.value} type="button"
      className={`sys ${sistema === s.value ? "sel" : ""}`}
      title={s.status === "ok" ? "Migração automática disponível"
        : s.faltando && s.faltando.length > 0
          ? `Falta mapear: ${s.faltando.join(", ")}`
          : "Script manual completo — ainda não implementado no migrador"}
      onClick={() => selecionarSistema(s.value)}>
      <span className="badge" style={{ background: GRUPO_INFO[s.grupo]?.cor }}>{s.sigla}</span>
      <span className="info"><b>{s.label}</b><span>{s.arquivo}</span></span>
      <span className={`tarja tarja-${s.status}`}>{TARJA[s.status]}</span>
      <span className="check">✓</span>
    </button>
  );

  /** Navega o carrossel de uma categoria (a transição do CSS faz o slide). */
  const irParaPaginaGrupo = (grupo: string, destino: number, total: number) => {
    setPaginaGrupo((atual) => ({ ...atual, [grupo]: Math.max(0, Math.min(total - 1, destino)) }));
  };

  /* ── Arquivo de backup ── */
  const aplicarArquivos = (lista: FileList | null) => {
    if (!lista || lista.length === 0) return;
    const arr = Array.from(lista);
    if (aceitaMultiplos(sistema)) {
      const ldf = arr.find((f) => f.name.toLowerCase().endsWith(".ldf")) ?? null;
      const principal = arr.find((f) => !f.name.toLowerCase().endsWith(".ldf")) ?? null;
      if (principal) setArquivo(principal);
      setArquivoLdf(ldf);
    } else {
      setArquivo(arr[0]);
      setArquivoLdf(null);
    }
    setErro(null);
  };

  const onDrop = (e: DragEvent<HTMLDivElement>) => {
    e.preventDefault(); setArrastando(false);
    aplicarArquivos(e.dataTransfer.files);
  };

  /* ── Planilha (Excel) ── */
  const onPlanilha = async (aba: AbaExcel, e: ChangeEvent<HTMLInputElement>) => {
    const arquivos = Array.from(e.target.files ?? []);
    e.target.value = ""; // permite reenviar o mesmo arquivo
    if (arquivos.length === 0) return;
    try {
      // Mais de um arquivo = o cadastro veio repartido em relatorios (o DIGISAT manda
      // produtos num e os tributos noutro). Eles viram UMA planilha, casada pelo codigo.
      const partes: ParteDePlanilha[] = [];
      for (const f of arquivos) {
        const buf = await f.arrayBuffer();
        const wb = XLSX.read(buf, { type: "array", cellDates: true });
        const ws = wb.Sheets[wb.SheetNames[0]];
        const cru = XLSX.utils.sheet_to_json<unknown[]>(ws, { header: 1, blankrows: false, defval: "" });
        if (cru.length < 2) { setErro(`"${f.name}" precisa de cabeçalho + ao menos 1 linha.`); return; }
        // O VELO nao exporta tabela: exporta um bloco de 3 linhas por produto, com a grade
        // numa linha so'. Vira tabela comum aqui, uma linha por codigo da grade — para o
        // resto do fluxo e' uma planilha qualquer. Relatorio que nao e' em blocos passa
        // direto, sem tocar em nada.
        const aoa = ehRelatorioEmBlocos(cru) ? expandirRelatorioEmBlocos(cru) : cru;
        const iCab = acharCabecalho(aoa);
        partes.push({
          fileName: f.name,
          headers: (aoa[iCab] as unknown[]).map((h) => String(h ?? "").trim()),
          rows: aoa.slice(iCab + 1).map((r) => (r as unknown[]).map(valorCelula)),
        });
      }
      const { fileName, headers, rows } = juntarPlanilhas(partes);
      setPlanilhas((p) => ({
        ...p,
        [aba]: { fileName, headers, rows, mapping: autoMapearColunas(headers, aba) },
      }));
      setAbaMapa(aba);
      setErro(null);
    } catch (err) {
      setErro(`Não foi possível ler a planilha: ${err instanceof Error ? err.message : String(err)}`);
    }
  };

  const removerPlanilha = (aba: AbaExcel) => setPlanilhas((p) => ({ ...p, [aba]: null }));

  /* ── Contas por planilha, anexadas a um job de BANCO (hoje só o HIPER) ──
     O backup do Hiper pode vir sem o financeiro: o do COMERCIAL DIAS (16/11/2026) trouxe o
     cadastro inteiro e as tabelas de documento VAZIAS, porque os títulos ficam na nuvem do
     fabricante. O que o cliente exporta é a planilha da tela — então o job leva as duas
     coisas, e os títulos se ligam ao cadastro pelo nome. */
  const onContasHiper = async (e: ChangeEvent<HTMLInputElement>) => {
    const arquivos = Array.from(e.target.files ?? []);
    e.target.value = "";
    if (arquivos.length === 0) return;
    try {
      const lidas: Partial<Record<TipoConta, LeituraContas & { fileName: string }>> = {};
      for (const f of arquivos) {
        const wb = XLSX.read(await f.arrayBuffer(), { type: "array", cellDates: true });
        const aoa = XLSX.utils.sheet_to_json<unknown[]>(
          wb.Sheets[wb.SheetNames[0]], { header: 1, blankrows: false, defval: "" });
        const r = lerContasHiper(aoa);
        if (!r) {
          setErro(`"${f.name}" não parece o relatório de contas do Hiper. Esperado o export com `
                + `as colunas Loja, Cliente, Número, Descrição, Situação, Data de vencimento, `
                + `Valor e "A receber" (ou "A pagar").`);
          return;
        }
        // Quem manda é o CABEÇALHO, não a vaga em que o operador soltou o arquivo: trocar os
        // dois de lugar jogaria dívida de cliente na conta de fornecedor.
        lidas[r.tipo] = { ...r, fileName: f.name };
      }
      setContasHiper((c) => ({ ...c, ...lidas }));
      setErro(null);
    } catch (err) {
      setErro(`Não foi possível ler a planilha de contas: ${err instanceof Error ? err.message : String(err)}`);
    }
  };

  const removerContasHiper = (tipo: TipoConta) =>
    setContasHiper((c) => ({ ...c, [tipo]: undefined }));

  /** O que a leitura das planilhas tem a dizer ao operador (linhas fora, nome remontado). */
  const avisosContasHiper = [
    ...(contasHiper.receber?.avisos ?? []).map((a) => `Contas a receber: ${a}`),
    ...(contasHiper.pagar?.avisos ?? []).map((a) => `Contas a pagar: ${a}`),
  ];

  /**
   * As contas prontas para viajar com o banco, ou `null` quando o operador não anexou nada.
   *
   * `null` mantém o job exatamente como era: o worker lê o receber/pagar do próprio backup.
   */
  const contasParaEnviar = (contasHiper.receber || contasHiper.pagar)
    ? {
        receber: (contasHiper.receber?.linhas ?? []) as LinhasPlanilha,
        pagar: (contasHiper.pagar?.linhas ?? []) as LinhasPlanilha,
      }
    : null;

  const setMapeamento = (aba: AbaExcel, campo: string, coluna: string) => {
    setPlanilhas((p) => {
      const atual = p[aba];
      if (!atual) return p;
      const mapping = { ...atual.mapping };
      if (coluna) mapping[campo] = coluna; else delete mapping[campo];
      return { ...p, [aba]: { ...atual, mapping } };
    });
  };

  /**
   * As tabelas de apoio que o operador carregou, prontas para resolver os códigos.
   *
   * <p>São os dois blocos de baixo da tela (Categorias, Cidades). Não viram entidade no
   * JSON: servem para trocar o código pelo nome ANTES de enviar, porque o worker consome o
   * nome (ver `aplicarApoio`).
   */
  const apoiosCarregados = ABAS_EXCEL
    .filter((a) => ehAbaApoio(a.key) && planilhas[a.key])
    .map((a) => montarApoio(a.key as AlvoApoio, {
      fileName: planilhas[a.key]!.fileName,
      headers:  planilhas[a.key]!.headers,
      rows:     planilhas[a.key]!.rows,
    }));

  /** Aplica o mapeamento e devolve as linhas no formato que o worker espera. */
  const construirLinhas = (aba: AbaExcel): LinhasPlanilha => {
    let cruas = dadosVelo ? (dadosVelo[aba] ?? []) : linhasDaPlanilha(planilhas[aba], aba);
    // A quantidade digitada na tela entra ANTES do apoio, direto no campo da linha, para o
    // worker ter um caminho so' — nao saber se o numero veio da coluna ou da tela. Mesmo
    // arranjo que a "Qtd. minima atacado (padrao)" ja' usava.
    if (aba === "produto" && qtdTribFixa.trim()) {
      // String(): a linha da planilha guarda string | number | boolean, e a celula numerica
      // chega como number — `.trim()` nela quebra o build.
      cruas = cruas.map((r) =>
        String(r["qtd_tributavel"] ?? "").trim() ? r : { ...r, qtd_tributavel: qtdTribFixa });
    }
    if (ehAbaApoio(aba) || !apoiosCarregados.length) return cruas;
    return aplicarApoio(cruas, apoiosCarregados).registros;
  };

  /** Códigos que a tabela de apoio não soube resolver, por campo — para avisar na tela. */
  const naoResolvidos = (() => {
    if (!apoiosCarregados.length) return [] as { campo: string; codigos: string[] }[];
    const junta = new Map<string, Set<string>>();
    for (const aba of ["produto", "cliente"] as AbaExcel[]) {
      const cruas = dadosVelo ? (dadosVelo[aba] ?? []) : linhasDaPlanilha(planilhas[aba], aba);
      if (!cruas.length) continue;
      for (const [campo, cods] of aplicarApoio(cruas, apoiosCarregados).naoResolvidos) {
        if (!junta.has(campo)) junta.set(campo, new Set());
        cods.forEach((c) => junta.get(campo)!.add(c));
      }
    }
    return [...junta].map(([campo, set]) => ({ campo, codigos: [...set] }));
  })();

  /* ── Conector VELO: recebe os dados da extensão (mesma origem) e os guarda
     já no formato de linhas do LC, por aba. ── */
  const conectarVelo = () => {
    setConectandoVelo(true); setLogVelo([]); setDadosVelo(null);
    window.postMessage({ __veloPage: true, tipo: "conectar" }, window.location.origin);
  };
  useEffect(() => {
    function onMsg(ev: MessageEvent) {
      if (ev.origin !== window.location.origin) return;
      const d = ev.data as { __veloExt?: boolean; tipo?: string; msg?: unknown; payload?: Record<string, LinhasPlanilha> };
      if (!d || d.__veloExt !== true) return;
      if (d.tipo === "presente") setExtensaoVeloPresente(true);
      if (d.tipo === "log") setLogVelo((l) => [...l, String(d.msg)]);
      if (d.tipo === "dados" && d.payload) {
        const p = d.payload;
        setDadosVelo({
          produto: p.produtos ?? [], cliente: p.clientes ?? [], fornecedor: p.fornecedores ?? [],
          receber: p.receber ?? [], pagar: p.pagar ?? [],
          // O VELO nao manda tabela de apoio: ele ja' entrega a categoria por extenso.
          categoria: [], cidade: [],
        });
        setConectandoVelo(false);
      }
      if (d.tipo === "erro") { setConectandoVelo(false); setLogVelo((l) => [...l, "ERRO: " + String(d.msg)]); }
    }
    window.addEventListener("message", onMsg);
    window.postMessage({ __veloPage: true, tipo: "ping" }, window.location.origin);
    return () => window.removeEventListener("message", onMsg);
  }, []);

  /* ── Grupos de tabelas (com dependências) ── */
  const indisponiveis = SISTEMA_GRUPOS_INDISPONIVEIS[sistema] ?? [];
  const arquivosDoPacote = ARQUIVOS_DO_PACOTE[sistema] ?? [];

  /* ── Local de estoque ─────────────────────────────────────────────────────
     Só faz sentido quando o sistema guarda saldo por depósito E o operador
     pediu estoque. Pedir o local para quem nem vai migrar estoque seria travar
     a etapa por nada. */
  const exigeLocalEstoque = SISTEMAS_COM_LOCAL_ESTOQUE.has(sistema) && grupos.has("estoque");
  /* Estoque das filiais: só nos sistemas de um banco por loja, e só se o operador pediu
     estoque. Perguntar isso a quem não vai migrar estoque seria ruído. */
  const ofereceEstoqueFilial =
    SISTEMAS_ESTOQUE_FILIAL.has(sistema) && grupos.has("estoque");
  /* A escolha de preço só faz sentido quando o produto vai nesta migração. */
  const exigePreco = exigeEscolhaDePreco(sistema) && grupos.has("produto");
  const colunasDePreco = PRECOS_DA_ORIGEM[sistema] ?? [];
  /* Cada controle so' aparece se o worker DAQUELE sistema souber obedecer — e se o grupo
     correspondente estiver sendo migrado. Filtrar cliente numa migracao que nem leva cliente
     seria pedir uma decisao sem efeito. */
  const filtraProduto = SISTEMAS_COM_FILTRO_PRODUTO.has(sistema) && grupos.has("produto");
  const filtraCliente = SISTEMAS_COM_FILTRO_CLIENTE.has(sistema) && grupos.has("cliente");
  // So' quem vende por peso ve' a pergunta do codigo de balanca.
  const pedeCodigoBalanca = SISTEMAS_CODIGO_BALANCA.has(sistema) && grupos.has("produto");
  /* O painel DEPOIS do upload existe so' para o que nao da' para perguntar antes: a
     lista de locais vive dentro do backup. Ativo/inativo e' escolha pura e ficou na
     Revisao — obrigar o operador a esperar 600 MB subirem para responder isso era
     desperdicio do tempo dele. */
  /* O painel precisa abrir para QUALQUER escolha que viaje no finalize. O estoque das
     filiais entrou aqui junto com a sua caixa na tela: sem isto, o ARPA — que não tem local
     de estoque nem escolha de preço — nunca abriria o painel, e a opção marcada não chegaria
     ao worker. Falharia em silêncio, que é o pior jeito de falhar. */
  const abrePainel    = exigeLocalEstoque || exigePreco || ofereceEstoqueFilial;

  /**
   * Gancho entre o upload e o finalize (ver EnvioBanco.antesDeFinalizar).
   *
   * Com o arquivo ja' no worker, le' os locais e PARA, esperando o operador
   * escolher. O job so' comeca depois — por isso o upload pode continuar no fim
   * do assistente sem que a escolha vire adivinhacao.
   */
  const antesDeFinalizar = async (uuid: string) => {
    if (!abrePainel) return {};
    uuidPendenteRef.current = uuid;
    // A lista de locais vive DENTRO do backup; so' faz sentido ler para quem a usa.
    if (exigeLocalEstoque) {
      setUploadInfo("Lendo os locais de estoque…");
      await carregarLocais(uuid);
    }
    // O de-para de preço não depende do arquivo: é escolha pura. Só precisa começar
    // preenchido com o padrão, senão o operador vê quatro combos vazios.
    if (exigePreco && precos.length === 0) {
      setPrecos(PRECOS_PADRAO[sistema] ?? colunasDePreco.map((c) => c.valor));
    }
    setAguardandoLocal(true);
    // Corre contra o abort: sem isto, cancelar ou clicar em "Nova migração"
    // enquanto a tela espera deixaria esta promessa pendurada para sempre, e o
    // envio suspenso junto com ela.
    const sinal = abortRef.current?.signal;
    const escolha = await new Promise<EscolhaBase>((resolve, reject) => {
      escolhaLocalRef.current = resolve;
      sinal?.addEventListener("abort", () => reject(
        Object.assign(new Error("AbortError"), { name: "AbortError" })), { once: true });
    }).finally(() => {
      setAguardandoLocal(false);
      escolhaLocalRef.current = null;
    });
    return escolha;
  };

  /** Confirma as escolhas da tela e destrava o finalize. */
  const confirmarLocal = () => {
    if (exigeLocalEstoque && localEstoque == null) return;
    escolhaLocalRef.current?.({
      localEstoque: exigeLocalEstoque ? localEstoque ?? undefined : undefined,
      somenteComEstoque,
      migrarEstoqueFiliais: ofereceEstoqueFilial ? migrarEstoqueFiliais : undefined,
      mapaPrecos: exigePreco ? precos.join(",") : undefined,
    });
  };

  /**
   * Lê os locais do backup já enviado.
   *
   * Só funciona com um job no worker — a lista vive dentro do arquivo. Enquanto
   * o upload acontece só no fim do assistente, isto cai no erro e o operador
   * segue pela saída manual; quando o envio antecipado existir, a lista aparece
   * sozinha sem mexer nesta função.
   */
  const carregarLocais = async (uuid: string) => {
    setBuscandoLocais(true); setErroLocais("");
    try {
      const lista = await buscarLocaisEstoque(uuid);
      setLocais(lista);
      setModoManualLocal(lista.length === 0);
      if (lista.length === 0) setErroLocais("O backup não trouxe nenhum local de estoque.");
    } catch (e) {
      setLocais(null);
      setErroLocais(e instanceof Error ? e.message : "Não consegui ler os locais de estoque.");
      setModoManualLocal(true);
    } finally {
      setBuscandoLocais(false);
    }
  };

  const alternarGrupo = (id: string) => {
    if (indisponiveis.includes(id)) return;
    setGrupos((atual) => {
      const novo = new Set(atual);
      if (novo.has(id)) {
        novo.delete(id);
        // remove quem depende do grupo desmarcado
        for (const [gid, def] of Object.entries(GRUPOS_TABELAS)) {
          if (def.requires.includes(id)) novo.delete(gid);
        }
      } else {
        novo.add(id);
        // garante as dependências
        GRUPOS_TABELAS[id]?.requires.forEach((r) => { if (!indisponiveis.includes(r)) novo.add(r); });
      }
      return novo;
    });
  };

  const gruposEfetivos = Array.from(grupos).filter((g) => !indisponiveis.includes(g));
  const tabelasEfetivas = tabelasDosGrupos(gruposEfetivos);

  /* ── Iniciar ─────────────────────────────────────────────────────────────── */
  const iniciar = async () => {
    setErro(null);
    if (!stepOk(0) || !stepOk(1)) { setErro("Complete os dados do sistema e da empresa."); return; }

    const controller = new AbortController();
    abortRef.current = controller;
    const cnpjDigitos = cnpj.replace(/\D/g, "");

    setEnviando(true);
    setStatus("PENDENTE");
    setJobId(null); setDownloadUrl(null); setProgresso(0);
    setUploadPct(0); setUploadInfo("Acordando o servidor…");
    setLogs(["[Portal] Acordando o servidor..."]);
    setLcWebNoJob(gerarLcWeb);   // vale para planilha tambem desde 14/09/2026
    irPara(ETAPA_FINAL);


    try {
      let novoJob: string;
      if (isExcel) {
        const produtos = construirLinhas("produto");
        const clientes = construirLinhas("cliente");
        const fornecedores = construirLinhas("fornecedor");
        const receber = construirLinhas("receber");
        const pagar = construirLinhas("pagar");
        if (!produtos.length && !clientes.length && !fornecedores.length && !receber.length && !pagar.length) {
          throw new Error("Nenhuma linha válida para importar — confira o mapeamento das colunas.");
        }
        if (planilhas.receber && !planilhas.receber.mapping["cliente_codigo"] && !planilhas.receber.mapping["cliente_nome"]) {
          throw new Error("Contas a receber: mapeie o Código OU o Nome do cliente (chave de ligação).");
        }
        if (planilhas.pagar && !planilhas.pagar.mapping["fornecedor_codigo"] && !planilhas.pagar.mapping["fornecedor_nome"]) {
          throw new Error("Contas a pagar: mapeie o Código OU o Nome do fornecedor (chave de ligação).");
        }
        novoJob = await enviarPlanilhas({
          empresa: { sistema, uf, cidade, regime, cnpjDestino: cnpjDigitos, gerarLcWeb },
          produtos, clientes, fornecedores, receber, pagar,
          onLog: (m) => setLogs((l) => [...l, m]),
          onProgresso: ({ pct, texto }) => { setUploadPct(pct); setUploadInfo(texto); },
          signal: controller.signal,
        });
      } else if (isExtrair) {
        if (!arquivo) throw new Error("Selecione o banco a extrair.");
        const { jobId: jobIdExt, nomeNoServidor } = await enviarExtracao({
          banco: arquivo,
          onLog: (m) => setLogs((l) => [...l, m]),
          onProgresso: ({ pct, texto }) => { setUploadPct(pct); setUploadInfo(texto); },
          signal: controller.signal,
        });
        // De proposito NAO usa setJobId: aquele estado dispara o polling de
        // /api/status, que so' conhece jobs da fila de migracao. A extracao nao
        // passa por ela, entao o poller responderia "job nao encontrado" e
        // marcaria ERRO por cima de uma rodada que esta indo bem.
        setUploadInfo("");
        setStatus("PROCESSANDO");
        setLogs((l) => [...l, "[Extração] Saneando o banco para o CNPJ novo..."]);

        const r = await executarExtracao({
          jobId: jobIdExt,
          arquivo: nomeNoServidor,
          tabelas: tabelasEfetivas,
          onLog: (m) => setLogs((l) => [...l, m]),
          signal: controller.signal,
        });
        setLogs((l) => [...l, ...resumoExtracao(r)]);
        setDownloadUrl(urlDownload(jobIdExt));
        setStatus("CONCLUIDO");
        setEnviando(false);
        return;
      } else if (isUnificar) {
        if (!arqMatriz) throw new Error("Selecione o banco da matriz.");
        if (arqFiliais.length === 0) throw new Error("Adicione ao menos um banco de filial.");
        const { jobId: jobIdUni, inspecao } = await enviarUnificacao({
          matriz: arqMatriz, filiais: arqFiliais,
          onLog: (m) => setLogs((l) => [...l, m]),
          onProgresso: ({ pct, texto }) => { setUploadPct(pct); setUploadInfo(texto); },
          signal: controller.signal,
        });
        // Resumo, não o JSON inteiro: o log é para o operador ler, e despejar
        // centenas de linhas de objeto esconde justamente o que importa.

        setLogs((l) => [...l, ...resumoInspecao(inspecao)]);
        setJobUni(jobIdUni);
        setInspecaoUni(inspecao);
        const alocacaoProposta = inspecao.alocacao ?? [];
        setAlocacao(alocacaoProposta);
        setUploadInfo("");

        // Segue direto para a gravação: a inspeção já traz a proposta pronta e
        // parar aqui só obrigava um clique a mais. Se algo estiver errado, o passo
        // seguinte falha com o motivo — não é preciso conferir antes para saber.
        await gravarUnificacao(jobIdUni, alocacaoProposta, controller);
        return;
      } else {
        if (!arquivo) throw new Error("Selecione o arquivo de backup.");
        novoJob = await enviarMigracaoBanco({
          opcoes: {
            sistema, uf, cidade, regime, cnpjDestino: cnpjDigitos,
            tabelas: tabelasEfetivas, gruposSelecionados: gruposEfetivos, gerarLcWeb,
            // Escolhidos na Revisao: sao decisoes puras, nao dependem de ler o backup.
            ...(filtraProduto ? { somenteAtivos } : {}),
            ...(filtraCliente ? { somenteClientesAtivos } : {}),
            ...(pedeCodigoBalanca ? { codigoBalanca } : {}),
          },
          arquivo, arquivoLdf,
          // Só vai quando o operador anexou. Sem isso o job é o de sempre, e o worker lê o
          // receber/pagar de dentro do próprio backup.
          contasPlanilha: contasParaEnviar,
          antesDeFinalizar: abrePainel ? antesDeFinalizar : undefined,
          onProgresso: ({ pct, texto }) => { setUploadPct(pct); setUploadInfo(texto); },
          onLog: (m) => setLogs((l) => [...l, m]),
          signal: controller.signal,
        });
      }
      setJobId(novoJob);
      setUploadInfo("");
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      if (msg !== "AbortError") {
        setErro(msg);
        setStatus("ERRO");
        setLogs((l) => [...l, `[Portal] ERRO: ${msg}`]);
      }
      setEnviando(false);
    }
  };

  /* ── Etapa 2 do unificador: grava e entrega o arquivo ──
     Encadeada logo depois da inspeção (o operador não precisa confirmar), mas
     continua chamável sozinha pelo botão quando ele ajusta a proposta e refaz.
     O worker recusa apontar uma filial para empresa em uso, ou duas filiais para
     a mesma empresa — o erro volta com o motivo. */
  const gravarUnificacao = async (
    jobIdArg?: string,
    alocacaoArg?: AlocacaoProposta[],
    controllerArg?: AbortController,
  ) => {
    const job = jobIdArg ?? jobUni;
    const alvo = alocacaoArg ?? alocacao;
    if (!job) return;
    const controller = controllerArg ?? new AbortController();
    abortRef.current = controller;

    setErro(null);
    setFaseUni("gravando");
    setStatus("PROCESSANDO");
    setEnviando(true);
    setLogs((l) => [...l, "[Unificação] Gravando o banco unificado..."]);

    try {
      const r = await executarUnificacao({
        jobId: job,
        alocacao: alvo,
        dedupProdutoPorNome: dedupPorNome,
        tabelas: tabelasEfetivas,
        onLog: (m) => setLogs((l) => [...l, m]),
        signal: controller.signal,
      });
      setLogs((l) => [...l, ...resumoUnificacao(r)]);
      setDownloadUrl(urlDownload(job));
      setFaseUni("pronto");
      setStatus("CONCLUIDO");
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      setErro(msg);
      setStatus("ERRO");
      setFaseUni("inspecao");
      setLogs((l) => [...l, `[Unificação] ERRO: ${msg}`]);
    } finally {
      setEnviando(false);
    }
  };

  /** Altera um campo da alocação proposta sem mexer nos demais itens. */
  const ajustarAlocacao = (i: number, campo: "idEmpresa" | "idLocalEstoque", valor: number) => {
    setAlocacao((atual) => atual.map((a, j) => (j === i ? { ...a, [campo]: valor } : a)));
  };

  const cancelar = async () => {
    abortRef.current?.abort();
    if (jobId) await cancelarJob(jobId);
    setStatus("CANCELADO");
    setEnviando(false);
  };

  const reiniciar = () => {
    abortRef.current?.abort();
    setJobId(null); setStatus("idle"); setLogs([]); setProgresso(0);
    setDownloadUrl(null); setUploadPct(0); setUploadInfo(""); setErro(null);
    setEnviando(false);
    setLocais(null); setLocalEstoque(null); setErroLocais(""); setModoManualLocal(false);
    setAguardandoLocal(false); escolhaLocalRef.current = null;
    setEtapa(0); setMaxEtapa(0);
    setJobUni(null); setInspecaoUni(null); setAlocacao([]); setFaseUni("inspecao");
  };

  /* ── Toggle do pacote LC WEB ──
     O CNPJ só existe enquanto o pacote está ligado; ao desligar limpamos o campo
     para que o que é enviado seja sempre o que está visível na tela. */
  const alternarLcWeb = () => {
    setGerarLcWeb((ligado) => {
      if (ligado) setCnpj("");
      return !ligado;
    });
  };

  /* ── Máscara de CNPJ ── */
  const onCnpj = (e: ChangeEvent<HTMLInputElement>) => {
    const d = e.target.value.replace(/\D/g, "").slice(0, 14);
    const fmt = d
      .replace(/^(\d{2})(\d)/, "$1.$2")
      .replace(/^(\d{2})\.(\d{3})(\d)/, "$1.$2.$3")
      .replace(/\.(\d{3})(\d)/, ".$1/$2")
      .replace(/(\d{4})(\d)/, "$1-$2");
    setCnpj(fmt);
  };

  /**
   * O switch da saída LC WEB, numa definição só.
   *
   * <p>Eram DOIS blocos iguais colados na tela — um no fluxo de banco, outro no de planilha — e
   * o terceiro caso, o do VELO, ficou sem nenhum: quem traz os dados pela extensão caía no ramo
   * `dadosVelo && planilhasCarregadas.length === 0`, que só mostra o aviso "nada a mapear". A
   * opção simplesmente não existia na tela, e como `gerarLcWeb` nasce `false`, o pacote nunca
   * era gerado — mesmo com o `/api/finalize` e o worker já preparados para receber a flag.
   * Com uma definição só, o próximo ramo que aparecer não nasce sem o controle.
   */
  const blocoLcWeb = (estilo?: CSSProperties) => (
    <div className={`switch-row ${gerarLcWeb ? "aberto" : ""}`} style={estilo}>
      <div className="switch-head">
        <button type="button" className={`switch ${gerarLcWeb ? "on" : ""}`}
          aria-pressed={gerarLcWeb} onClick={alternarLcWeb} />
        <div>
          <b>Gerar também o pacote LC WEB (.rar)</b>
          <span>Além do <code>TabelasParaImportacao.sql</code>, entrega o <code>exportacaoTabelas.xml</code> para importação no LC WEB.</span>
        </div>
      </div>
      {gerarLcWeb && (
        <div className="switch-extra">
          <div className="field" style={{ maxWidth: 340 }}>
            <label htmlFor="cnpj">CNPJ da empresa de destino</label>
            <input id="cnpj" className="control" value={cnpj} onChange={onCnpj}
              placeholder="00.000.000/0000-00" inputMode="numeric" autoFocus />
            <div className="hint">
              Vai no <code>exportacaoTabelas.xml</code> (tag <code>cnpj</code> da Empresa).
              Se vazio, mantém o CNPJ padrão da base.
            </div>
          </div>
        </div>
      )}
    </div>
  );

  const sistemaSel = sistemaUI(sistema);
  const resultadosBusca = buscaSistema.trim().length >= 2 ? buscarSistemas(buscaSistema) : null;
  const pctExibido = jobId ? Math.round((progresso / Math.max(1, totalSteps)) * 100) : uploadPct;

  /* ── Render ──────────────────────────────────────────────────────────────── */
  return (
    <div className="lcw">
      {/* Top bar */}
      <header className="topbar">
        <div className="brand">
          <svg className="logo" viewBox="0 0 40 40" aria-hidden="true">
            <rect width="40" height="40" rx="10" fill="#F6A21E" />
            <path d="M12 25.5c-2.4 0-4.3-1.9-4.3-4.2 0-2.1 1.5-3.8 3.5-4.1.5-2.7 2.9-4.7 5.7-4.7 2.3 0 4.3 1.3 5.2 3.3.4-.1.8-.2 1.2-.2 2.6 0 4.7 2.1 4.7 4.7s-2.1 4.7-4.7 4.7H12z" fill="#fff" />
            <path d="M27 13.5c1.8-.6 3.4.9 3 2.8-.3 1.6-2 2.9-3.9 2.6.3-2 .5-4 .9-5.4z" fill="#7E4FBC" />
          </svg>
          <div>
            <div className="name">LC<b>sistemas</b></div>
            <div className="sub">Migrador Web</div>
          </div>
        </div>
        <div className="vdiv" />
        {workerOnline === null
          ? <span className="pill">⏳ Verificando servidor…</span>
          : workerOnline
            ? <span className="pill on">● Servidor online</span>
            : <span className="pill off">● Servidor offline</span>}
        <div className="spacer" />
      </header>

      <div className="wrap">
        <div className="page-head">
          <h1>Nova migração</h1>
          <p>Siga as etapas — o assistente te guia até a finalização.</p>
        </div>

        {/* Stepper */}
        <div className="stepper">
          {etapas.map((nome, i) => {
            const visitada = i <= maxEtapa && i !== etapa;
            const cls = `step ${i < etapa ? "done" : i === etapa ? "active" : ""} ${visitada ? "clickable" : ""} ${i > maxEtapa ? "locked" : ""}`;
            return (
              <div key={nome} style={{ display: "flex", alignItems: "center", flex: i < etapas.length - 1 ? "1 1 auto" : "none" }}>
                <button type="button" className={cls} onClick={visitada ? () => irPara(i) : undefined}
                  title={visitada ? `Ir para: ${nome}` : undefined} disabled={!visitada}>
                  <span className="dot">{i < etapa ? "✓" : i + 1}</span>
                  <span className="lbl">{nome}</span>
                </button>
                {i < etapas.length - 1 && <span className={`step-line ${i < etapa ? "done" : ""}`} />}
              </div>
            );
          })}
        </div>
        {maxEtapa > 0 && (
          <div className="stepper-hint">↩️ Clique em uma etapa concluída para voltar e ajustar — seu progresso é mantido.</div>
        )}

        <div className="card">
          <div className="card-body">

            {/* ETAPA 1 — Sistema */}
            {etapa === 0 && (
              <section className="fade">
                <div className="card-head">
                  <div className="num">1</div>
                  <div><h2>Sistema de origem</h2><p>De qual sistema os dados serão migrados?</p></div>
                  <button type="button" className="btn btn-ghost" style={{ marginLeft: "auto" }}
                    onClick={() => setSolModalAberto(true)} title="Puxar dados de uma solicitação do Portal LC">
                    🔎 Buscar Solicitação
                  </button>
                </div>

                {/* Busca — com o catálogo completo (centenas de sistemas) é o caminho mais curto */}
                <div className="busca-sys">
                  <span className="bic">🔎</span>
                  <input className="control" value={buscaSistema} placeholder="Buscar o sistema pelo nome…"
                    onChange={(e) => setBuscaSistema(e.target.value)} />
                  {buscaSistema && (
                    <button type="button" className="blimpar" title="Limpar busca"
                      onClick={() => setBuscaSistema("")}>✕</button>
                  )}
                  <span className="btot">{SISTEMAS_UI.length} sistemas</span>
                </div>

                {resultadosBusca !== null ? (
                  <div className="res-busca">
                    <div className="res-head">
                      {resultadosBusca.length === 0
                        ? <>Nenhum sistema encontrado para <b>{buscaSistema}</b>. Fale com o setor de migração — pode ser um sistema novo.</>
                        : <>{resultadosBusca.length} resultado(s) para <b>{buscaSistema}</b></>}
                    </div>
                    {resultadosBusca.length > 0 && (
                      <div className="sys-grid">{resultadosBusca.map(cartaoSistema)}</div>
                    )}
                  </div>
                ) : (
                  <div ref={carrosseisRef}>
                    {SISTEMAS_GRUPOS.map((g) => {
                      const lista = sistemasDoGrupo(g.key);
                      if (lista.length === 0) return null;
                      const total = paginasDoGrupo(lista.length);
                      const pg = Math.min(paginaGrupo[g.key] ?? 0, total - 1);
                      const varias = total > 1;
                      const proxima = lista.slice((pg + 1) * SISTEMAS_POR_PAGINA, (pg + 2) * SISTEMAS_POR_PAGINA);
                      const anterior = lista.slice((pg - 1) * SISTEMAS_POR_PAGINA, pg * SISTEMAS_POR_PAGINA);
                      return (
                        <div key={g.key}>
                          <div className="grp-head">
                            <div className="group-title">
                              <span className="grp-dot" style={{ background: g.cor }} />{g.titulo}
                            </div>
                            <span className="grp-count">
                              {lista.length} {lista.length === 1 ? "sistema" : "sistemas"}
                              {varias && ` · página ${pg + 1}/${total}`}
                            </span>
                          </div>

                          <div className={`carousel ${pg < total - 1 ? "tem-proxima" : ""}`} data-pg={pg}>
                            {varias && (
                              <>
                                <button type="button" className="cnav prev" disabled={pg === 0}
                                  aria-label="Sistemas anteriores" title="Anteriores"
                                  onClick={() => irParaPaginaGrupo(g.key, pg - 1, total)}>‹</button>
                                <button type="button" className="cnav next" disabled={pg >= total - 1}
                                  aria-label="Mais sistemas" title="Mais sistemas"
                                  onClick={() => irParaPaginaGrupo(g.key, pg + 1, total)}>›</button>
                              </>
                            )}
                            <div className="cviewport">
                              <div className="ctrack" style={{ transform: `translateX(-${pg * 100}%)` }}>
                                {Array.from({ length: total }, (_, i) => (
                                  <div className="cpage" key={i}>
                                    <div className="sys-grid">
                                      {lista.slice(i * SISTEMAS_POR_PAGINA, (i + 1) * SISTEMAS_POR_PAGINA).map(cartaoSistema)}
                                    </div>
                                  </div>
                                ))}
                              </div>
                            </div>
                          </div>

                          {varias && (
                            <div className="cfoot">
                              {/* com muitas páginas as bolinhas viram ruído — o contador e o texto informam */}
                              <div className="cdots">
                                {total <= 10 && Array.from({ length: total }, (_, i) => (
                                  <button key={i} type="button" className={`cdot ${i === pg ? "on" : ""}`}
                                    aria-label={`Página ${i + 1}`} title={`Página ${i + 1}`}
                                    onClick={() => irParaPaginaGrupo(g.key, i, total)} />
                                ))}
                              </div>
                              {/* Diz em texto QUAIS sistemas estão na outra página. */}
                              <button type="button" className="cmais"
                                onClick={() => irParaPaginaGrupo(g.key, pg < total - 1 ? pg + 1 : pg - 1, total)}>
                                {pg < total - 1
                                  ? <>Mais {proxima.length} nesta categoria: <b>{nomesResumidos(proxima)} →</b></>
                                  : <b>← {nomesResumidos(anterior)}</b>}
                              </button>
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                )}

                {/* Aviso quando o sistema escolhido ainda não tem mapeamento automático */}
                {sistemaSel && sistemaSel.status !== "ok" && (
                  <div className={`aviso-mapa ${sistemaSel.temScript ? "" : "sem-script"}`}>
                    <b>{sistemaSel.status === "mapeado" ? "Mapeado" : "Incompleto"} — {sistemaSel.label} ainda não está no migrador automático.</b>
                    {sistemaSel.temScript
                      ? <span>
                          O setor de migração faz este sistema por <b>script manual</b>
                          {sistemaSel.faltando && sistemaSel.faltando.length > 0
                            ? <> e o script ainda não cobre: <b>{sistemaSel.faltando.join(", ")}</b>.</>
                            : <> cobrindo todos os grupos de dados.</>}
                          {" "}Se você seguir, a migração pode voltar com erro — acione o setor para o mapeamento.
                        </span>
                      : <span>
                          Não há script pronto para este sistema — <b>entre em contato com o setor de migração</b>
                          {" "}para mapear a origem antes de enviar o arquivo.
                        </span>}
                    {(sistemaSel.migracoes ?? 0) > 0 && (
                      <span className="hist">Histórico: {sistemaSel.migracoes} migração(ões) já entregue(s) manualmente.</span>
                    )}
                  </div>
                )}

                {temDuasOrigens && (
                  <div className="lcw-modos">
                    <h3>O que o cliente mandou?</h3>
                    <label className={modoOrigem === "banco" ? "lcw-modo lcw-modo-on" : "lcw-modo"}>
                      <input type="radio" name="modoOrigem" value="banco"
                             checked={modoOrigem === "banco"}
                             onChange={() => trocarModoOrigem("banco")} />
                      <span><b>O banco do sistema</b> — a migração completa: produtos,
                            clientes, fornecedores e tributação, direto da base.</span>
                    </label>
                    <label className={modoOrigem === "planilha" ? "lcw-modo lcw-modo-on" : "lcw-modo"}>
                      <input type="radio" name="modoOrigem" value="planilha"
                             checked={modoOrigem === "planilha"}
                             onChange={() => trocarModoOrigem("planilha")} />
                      <span><b>Os relatórios exportados</b> — só o cadastro de produtos.
                            O Digisat exporta <i>Lista de produtos</i> (barras, unidade, estoque,
                            custo e venda) e <i>Lista de produtos com tributos</i> (NCM, CEST e
                            CST): envie <b>os dois juntos</b> e eles são casados pelo código.</span>
                    </label>
                  </div>
                )}

                {sistema === "lcsistemas" && (
                  <div className="lcw-modos">
                    <h3>O que você quer fazer com este banco?</h3>
                    <label className={modoLc === "unificar" ? "lcw-modo lcw-modo-on" : "lcw-modo"}>
                      <input type="radio" name="modoLc" value="unificar"
                             checked={modoLc === "unificar"}
                             onChange={() => setModoLc("unificar")} />
                      <span><b>Unificar empresas</b> — juntar a matriz e as filiais num banco só,
                            com cadastro unificado e estoque e financeiro separados por empresa.</span>
                    </label>
                    <label className={modoLc === "unificarMigracao" ? "lcw-modo lcw-modo-on" : "lcw-modo"}>
                      <input type="radio" name="modoLc" value="unificarMigracao"
                             checked={modoLc === "unificarMigracao"}
                             onChange={() => setModoLc("unificarMigracao")} />
                      <span><b>Unificar migração</b> — juntar os arquivos que as migrações já
                            entregaram (TabelasParaImportacao.sql) num só, antes de importar no LC.
                            Use quando as lojas ainda não estão dentro de um banco LC.</span>
                    </label>
                    <label className={modoLc === "extrair" ? "lcw-modo lcw-modo-on" : "lcw-modo"}>
                      <input type="radio" name="modoLc" value="extrair"
                             checked={modoLc === "extrair"}
                             onChange={() => setModoLc("extrair")} />
                      <span><b>Extrair para novo CNPJ</b> — sanear este banco para começar
                            noutro CNPJ, mantendo as empresas, o estoque e o financeiro em aberto.</span>
                    </label>
                  </div>
                )}
              </section>
            )}

            {/* ETAPA 2 — Empresa */}
            {etapa === 1 && (
              <section className="fade">
                <div className="card-head">
                  <div className="num">2</div>
                  <div><h2>Dados da empresa de destino</h2><p>Estado, cidade, regime e CNPJ que serão gravados no LC.</p></div>
                </div>
                <div className="grid2">
                  <div className="field">
                    <label htmlFor="uf">Estado (UF) <span className="req">*</span></label>
                    <select id="uf" className="control" value={uf}
                      onChange={(e) => { setUf(e.target.value); setCidade(""); }}>
                      <option value="">Selecione…</option>
                      {estados.map((e) => <option key={e.id} value={e.uf}>{e.uf} — {e.nome}</option>)}
                    </select>
                    {estados.length === 0 && <div className="hint">Não foi possível carregar a lista — verifique se o servidor está online.</div>}
                  </div>
                  <div className="field">
                    <label htmlFor="cidade">Cidade <span className="req">*</span></label>
                    <SeletorCidade cidades={cidades} valor={cidade} onChange={setCidade}
                      disabled={!uf} uf={uf} />
                    {uf && cidades.length === 0 && (
                      <div className="hint">Lista de cidades indisponível (servidor offline) — digite o nome da cidade.</div>
                    )}
                  </div>
                </div>

                <div className="field" style={{ marginTop: 16 }}>
                  <label>Regime tributário <span className="req">*</span></label>
                  <div className="radio-row">
                    {[
                      { k: "SIMPLES", n: "Simples Nacional", d: "CST tabela B / CSOSN" },
                      { k: "NORMAL", n: "Regime Normal", d: "Lucro presumido / real — CST tabela A" },
                    ].map((o) => (
                      <button key={o.k} type="button" className={`radio ${regime === o.k ? "sel" : ""}`}
                        onClick={() => setRegime(o.k)}>
                        <span className="ring" />
                        <span><b>{o.n}</b><span className="d">{o.d}</span></span>
                      </button>
                    ))}
                  </div>
                </div>

              </section>
            )}

            {/* ETAPA 3 — Arquivo (banco) ou Planilhas (Excel) */}
            {etapa === 2 && (
              <section className="fade">
                <div className="card-head">
                  <div className="num">3</div>
                  <div>
                    <h2>{isUnificar ? "Bancos" : isExcel ? "Planilhas" : "Arquivo de backup"}</h2>
                    <p>{isUnificar
                      ? (isUnificarMigracao
                          ? "Suba o arquivo da loja principal e os das demais lojas — os .sql que as migrações entregaram."
                          : "Suba o banco da matriz e os bancos das filiais. Pode adicionar quantas filiais quiser.")
                      : isExcel
                      ? "Suba uma planilha por tipo de dado — as colunas são mapeadas na próxima etapa."
                      : `Backup do sistema ${sistemaSel?.label ?? ""} (${sistemaSel?.arquivo ?? ""}).`}</p>
                  </div>
                </div>

                {isUnificar && (
                  <>
                    <div className="map-note">
                      {isUnificarMigracao
                        ? <>📦 A <b>loja principal</b> é a base que recebe tudo e fica como empresa 1. As
                          <b> demais lojas</b> entram em fila — cada uma vira uma empresa própria. Sai um único
                          arquivo de importação; empresa e local de estoque quem cria é o LC, na instalação.</>
                        : <>📦 A <b>matriz</b> é o banco que recebe tudo. As <b>filiais</b> entram em fila e são
                          processadas na ordem — cada uma vira uma empresa própria, com estoque e financeiro separados.</>}
                    </div>

                    <div className="uni-slot">
                      <div className="uni-slot-cab"><span className="uni-tag">Matriz</span><span>1 arquivo</span></div>
                      <input ref={inputMatrizRef} type="file" style={{ display: "none" }} accept=".sql,.zip,.rar"
                        onChange={(e) => { const f = e.target.files?.[0]; if (f) setArqMatriz(f); e.target.value = ""; }} />
                      {!arqMatriz ? (
                        <div className="drop" onClick={() => inputMatrizRef.current?.click()}>
                          <div className="up-ic">⬆️</div>
                          <b>Clique para escolher o banco da matriz</b>
                          <p>Formato esperado: .sql / .zip / .rar</p>
                        </div>
                      ) : (
                        <div className="file-chip">
                          <div className="fic">🏢</div>
                          <div><b>{arqMatriz.name}</b><span>{mb(arqMatriz.size)} MB</span></div>
                          <button type="button" className="rm" title="Remover" onClick={() => setArqMatriz(null)}>✕</button>
                        </div>
                      )}
                    </div>

                    <div className="uni-slot">
                      <div className="uni-slot-cab">
                        <span className="uni-tag">Filiais</span>
                        <span>{arqFiliais.length === 0 ? "nenhuma ainda" : `${arqFiliais.length} na fila`}</span>
                      </div>
                      <input ref={inputFiliaisRef} type="file" style={{ display: "none" }} accept=".sql,.zip,.rar" multiple
                        onChange={(e) => {
                          const novos = Array.from(e.target.files ?? []);
                          if (novos.length) setArqFiliais((atual) => [...atual, ...novos]);
                          e.target.value = "";
                        }} />
                      {arqFiliais.map((f, i) => (
                        <div className="file-chip" key={`${f.name}-${i}`}>
                          <div className="fic">{i + 1}º</div>
                          <div><b>{f.name}</b><span>{mb(f.size)} MB · empresa {i + 2}</span></div>
                          <button type="button" className="rm" title="Remover"
                            onClick={() => setArqFiliais((atual) => atual.filter((_, j) => j !== i))}>✕</button>
                        </div>
                      ))}
                      <div className="drop uni-drop-mini" onClick={() => inputFiliaisRef.current?.click()}>
                        <b>＋ Adicionar filial</b>
                        <p>Pode escolher vários arquivos de uma vez</p>
                      </div>
                    </div>
                  </>
                )}

                {!isExcel && !isUnificar && (
                  <>
                    <input ref={inputArquivoRef} type="file" style={{ display: "none" }}
                      accept={accitaExtensoes(sistema)} multiple={aceitaMultiplos(sistema)}
                      onChange={(e) => aplicarArquivos(e.target.files)} />
                    <div className={`drop ${arrastando ? "over" : ""}`}
                      onClick={() => inputArquivoRef.current?.click()}
                      onDragOver={(e) => { e.preventDefault(); setArrastando(true); }}
                      onDragLeave={() => setArrastando(false)}
                      onDrop={onDrop}>
                      <div className="up-ic">⬆️</div>
                      <b>Arraste o arquivo aqui ou clique para selecionar</b>
                      <p>{aceitaMultiplos(sistema)
                        ? "Selecione o .MDF e o .LDF juntos (ou um .BAK)"
                        : `Formato esperado: ${sistemaSel?.arquivo ?? "—"}`}</p>
                      <p className="d">Pode enviar compactado em .zip ou .rar — o servidor extrai sozinho.</p>
                    </div>
                    {arquivo && (
                      <div className="file-chip">
                        <div className="fic">📦</div>
                        <div><b>{arquivo.name}</b><span>{mb(arquivo.size)} MB</span></div>
                        <button type="button" className="rm" title="Remover"
                          onClick={() => { setArquivo(null); setArquivoLdf(null); }}>✕</button>
                      </div>
                    )}
                    {arquivoLdf && (
                      <div className="file-chip">
                        <div className="fic">🧾</div>
                        <div><b>{arquivoLdf.name}</b><span>{mb(arquivoLdf.size)} MB · log do SQL Server</span></div>
                        <button type="button" className="rm" title="Remover" onClick={() => setArquivoLdf(null)}>✕</button>
                      </div>
                    )}

                    {aceitaContasPlanilha(sistema) && (
                      <>
                        <div className="map-note" style={{ marginTop: 14 }}>
                          📄 <b>Contas por planilha (opcional).</b> O backup do Hiper às vezes vem
                          {" "}<b>sem o financeiro</b> — o cadastro chega inteiro e as tabelas de
                          títulos vêm vazias, porque elas ficam na nuvem do Hiper. Nesse caso,
                          exporte <i>Contas a receber</i> e <i>Contas a pagar</i> na tela do Hiper e
                          anexe aqui: o cadastro vem do banco e os títulos da planilha, ligados pelo
                          nome. <b>Não precisa mapear coluna</b> — o relatório é reconhecido sozinho,
                          e o valor usado é sempre o <b>saldo</b> (&quot;A receber&quot; / &quot;A
                          pagar&quot;), nunca o valor de face.
                        </div>
                        <div className="excel-slots">
                          {CONTAS_HIPER_SLOTS.map((s) => {
                            const c = contasHiper[s.tipo];
                            return (
                              <label key={s.tipo} className={`eslot ${c ? "loaded" : ""}`}>
                                <input type="file" accept=".xlsx,.xls,.csv" multiple
                                  style={{ display: "none" }} onChange={onContasHiper} />
                                <span className="eic">{c ? "✓" : s.emoji}</span>
                                <span className="etx">
                                  <b>{s.label}</b>
                                  <span>{c
                                    ? `${c.fileName} · ${c.linhas.length} título(s) · R$ ${c.total.toLocaleString("pt-BR", { minimumFractionDigits: 2 })}`
                                    : "Clique para selecionar o relatório do Hiper"}</span>
                                </span>
                                {c
                                  ? <span className="etag ok" onClick={(ev) => { ev.preventDefault(); removerContasHiper(s.tipo); }}>Remover</span>
                                  : <span className="etag">Opcional</span>}
                              </label>
                            );
                          })}
                        </div>
                        {avisosContasHiper.length > 0 && (
                          <div className="map-note" style={{ borderLeft: "3px solid #d97706" }}>
                            {avisosContasHiper.map((a, i) => (
                              <span key={i} style={{ display: "block", marginTop: i ? 4 : 0 }}>⚠️ {a}</span>
                            ))}
                          </div>
                        )}
                      </>
                    )}
                  </>
                )}

                {isExcel && (
                  <>
                    {sistema === "velosistemas" && (
                      <div style={{ marginBottom: 12, padding: "14px 16px", borderRadius: 12, color: "#fff",
                        background: "linear-gradient(90deg,#7c3aed 0%,#6366f1 50%,#22d3ee 100%)" }}>
                        <b>⚡ Conectar direto ao VELO — sem baixar planilha</b>
                        {dadosVelo ? (
                          <div style={{ fontSize: 13, marginTop: 6 }}>
                            ✓ Capturado do VELO: {([
                              ["produto", "produtos"], ["cliente", "clientes"], ["fornecedor", "fornecedores"],
                              ["receber", "a receber"], ["pagar", "a pagar"],
                            ] as const)
                              .map(([k, rot]) => `${(dadosVelo[k as AbaExcel] ?? []).length.toLocaleString("pt-BR")} ${rot}`)
                              .join(" · ")}. Pode continuar para o envio.
                          </div>
                        ) : !extensaoVeloPresente ? (
                          <div style={{ fontSize: 13, marginTop: 6, fontWeight: 400 }}>
                            Instale a extensão uma vez (Chrome/Edge no computador) e depois é só login no VELO.{" "}
                            <a href="/extensao-velo.zip" download style={{ color: "#fff", fontWeight: 700 }}>Baixar extensão</a>
                            {" · "}
                            <a href="/velo" target="_blank" rel="noopener noreferrer" style={{ color: "#fff", textDecoration: "underline" }}>como instalar</a>.
                            <span style={{ display: "block", opacity: 0.85, marginTop: 2 }}>No celular, use o envio por planilha abaixo.</span>
                          </div>
                        ) : (
                          <div style={{ marginTop: 8 }}>
                            <button type="button" onClick={conectarVelo} disabled={conectandoVelo}
                              style={{ background: "#fff", color: "#5b21b6", fontWeight: 700, border: 0, borderRadius: 8,
                                padding: "9px 16px", cursor: conectandoVelo ? "default" : "pointer", opacity: conectandoVelo ? 0.7 : 1 }}>
                              {conectandoVelo ? "Conectando… faça o login no VELO" : "Conectar ao VELO"}
                            </button>
                            {(conectandoVelo || logVelo.length > 0) && (
                              <pre style={{ marginTop: 8, maxHeight: 120, overflow: "auto", background: "rgba(0,0,0,.25)",
                                borderRadius: 8, padding: 8, fontSize: 12, whiteSpace: "pre-wrap", color: "#fff" }}>
                                {logVelo.join("\n") || "Abrindo o VELO…"}
                              </pre>
                            )}
                          </div>
                        )}
                      </div>
                    )}
                    <div className="map-note">
                      📄 Envie ao menos uma planilha. O <b>cabeçalho é encontrado sozinho</b> — relatório com logo e linhas de título em cima funciona. Aceita .xlsx, .xls e .csv.
                      {" "}Quando o mesmo cadastro vem repartido em dois relatórios, <b>selecione os dois de uma vez</b>: eles são casados pela coluna de código.
                      {" "}Os <b>dois últimos blocos são de-para</b>: use quando o produto trouxer o <i>código</i> da categoria e o cliente o <i>código</i> da cidade, em vez do nome.
                    </div>
                    <div className="excel-slots">
                      {ABAS_EXCEL.map((a) => {
                        const p = planilhas[a.key];
                        return (
                          <label key={a.key} className={`eslot ${p ? "loaded" : ""}`}>
                            <input type="file" accept=".xlsx,.xls,.csv" multiple style={{ display: "none" }}
                              onChange={(e) => onPlanilha(a.key, e)} />
                            <span className="eic">{p ? "✓" : a.emoji}</span>
                            <span className="etx">
                              <b>{a.label}</b>
                              <span>{p ? `${p.fileName} · ${p.rows.length} linha(s)` : "Clique para selecionar a planilha"}</span>
                            </span>
                            {p
                              ? <span className="etag ok" onClick={(e) => { e.preventDefault(); removerPlanilha(a.key); }}>Remover</span>
                              : <span className={`etag ${a.obrigatoria ? "req" : ""}`}>{a.obrigatoria ? "Principal" : "Opcional"}</span>}
                          </label>
                        );
                      })}
                    </div>
                    {/* Os dois ultimos blocos sao de-para. Se algum codigo do cadastro nao
                        estiver na tabelinha, o registro entra do mesmo jeito e cai no padrao
                        — mas o operador precisa saber, senao a perda passa despercebida. */}
                    {naoResolvidos.length > 0 && (
                      <div className="map-note" style={{ borderLeft: "3px solid #d97706" }}>
                        <b>Códigos sem correspondência na tabela de de-para.</b> Os registros
                        entram assim mesmo e caem no padrão do LC (categoria PADRÃO, cidade
                        escolhida na etapa anterior). Confira se faltou linha na planilha:
                        {naoResolvidos.map((n) => (
                          <span key={n.campo} style={{ display: "block", marginTop: 4 }}>
                            <b>{n.campo}</b>: {n.codigos.slice(0, 12).join(", ")}
                            {n.codigos.length > 12 ? ` … (+${n.codigos.length - 12})` : ""}
                          </span>
                        ))}
                      </div>
                    )}
                  </>
                )}
              </section>
            )}

            {/* ETAPA 4 — Tabelas (banco) ou Mapeamento (Excel) */}
            {etapa === 3 && (
              <section className="fade">
                <div className="card-head">
                  <div className="num">4</div>
                  <div>
                    <h2>{isExcel ? "Mapeamento de colunas" : "O que migrar"}</h2>
                    <p>{isExcel
                      ? "Ligue cada campo do LC a uma coluna da planilha."
                      : "Escolha os grupos de dados e as opções de saída."}</p>
                  </div>
                </div>

                {!isExcel && (
                  <>
                    {/* Aviso do que este sistema NAO migra.
                        Antes isso existia so' como `title` no chip desabilitado: o
                        operador via a opcao apagada sem saber por que, e em toque o
                        tooltip nem aparece. Grupo que nao migra e' informacao de
                        entrega — tem de estar na tela, nao no hover. */}
                    {indisponiveis.length > 0 && (
                      <div className="map-note" style={{ borderColor: "var(--amber)", background: "#fffaf0" }}>
                        ⚠️ <b>{sistemaSel?.label ?? sistema}</b> migra apenas{" "}
                        <b>{SECOES_TABELAS.flatMap((s) => s.grupos)
                              .filter((g) => !indisponiveis.includes(g))
                              .map((g) => GRUPOS_TABELAS[g]?.label ?? g)
                              .join(", ")}</b>.{" "}
                        {indisponiveis.map((g) => GRUPOS_TABELAS[g]?.label ?? g).join(", ")}{" "}
                        {indisponiveis.length > 1 ? "não são migrados" : "não é migrado"} automaticamente
                        e {indisponiveis.length > 1 ? "ficam bloqueados" : "fica bloqueado"} abaixo.
                      </div>
                    )}
                    {/* O que tem de vir DENTRO do pacote.
                        Sistema que junta banco + relatorios (hoje so' o TORGE) migra um grupo
                        VAZIO quando falta um arquivo, e o operador so' descobre depois de
                        rodar. A lista fica aqui para ele conferir ANTES de ir buscar com o
                        cliente — um arquivo por linha, que e' como se confere. */}
                    {arquivosDoPacote.length > 0 && (
                      <div className="map-note pacote-note">
                        📦 O <b>.zip</b> ou <b>.rar</b> do <b>{sistemaSel?.label ?? sistema}</b>{" "}
                        precisa levar <b>{arquivosDoPacote.length} arquivos</b>. Sem algum deles,
                        aquele grupo migra vazio:
                        <ul className="pacote-lista">
                          {arquivosDoPacote.map((a) => (
                            <li key={a.arquivo}>
                              <code>{a.arquivo}</code> <span>— {a.traz}</span>
                            </li>
                          ))}
                        </ul>
                        O nome do arquivo pode ser outro: o worker reconhece cada relatório pelo
                        conteúdo.
                      </div>
                    )}
                    {SECOES_TABELAS.map((sec) => (
                      <div className="tbl-group" key={sec.titulo}>
                        <h4>{sec.titulo}</h4>
                        <div className="chips">
                          {sec.grupos.map((gid) => {
                            const def = GRUPOS_TABELAS[gid];
                            const bloqueado = indisponiveis.includes(gid);
                            const on = grupos.has(gid) && !bloqueado;
                            return (
                              <button key={gid} type="button"
                                className={`chip ${on ? "sel" : ""} ${bloqueado ? "disabled" : ""}`}
                                onClick={() => alternarGrupo(gid)} disabled={bloqueado}
                                // Neutro de proposito: para uns sistemas a origem nao tem o
                                // dado (SIEF, Supermarket), para outros e' o mapeamento que
                                // ainda nao cobre (Mercadinho). Afirmar a causa errada manda
                                // o operador procurar problema no lugar errado.
                                title={bloqueado ? "Este sistema não migra este grupo automaticamente" : def.hint}>
                                <span className="box">{on ? "✓" : ""}</span>
                                {def.label}
                                {def.requires.length > 0 && <small>· requer {def.requires.join(", ")}</small>}
                              </button>
                            );
                          })}
                        </div>
                      </div>
                    ))}
                    <div className="hint">Serão enviadas {tabelasEfetivas.length} tabela(s): {tabelasEfetivas.join(", ") || "—"}</div>

                    {blocoLcWeb()}
                  </>
                )}

                {isExcel && dadosVelo && planilhasCarregadas.length === 0 && (
                  <>
                    <div className="map-note">
                      ✓ Os dados vieram prontos do VELO ({totalDadosVelo.toLocaleString("pt-BR")} registro(s)) —
                      já chaveados pelos campos do LC. Nada a mapear aqui; é só continuar.
                    </div>
                    {/* Não ter o que mapear não quer dizer não ter o que escolher: o pacote LC
                        WEB independe da origem (o XML sai do H2 de destino, já migrado). */}
                    {blocoLcWeb({ marginTop: 18 })}
                  </>
                )}

                {isExcel && planilhasCarregadas.length > 0 && (
                  <>
                    <div className="map-note">
                      🔗 As colunas foram <b>mapeadas automaticamente</b> — ajuste o que precisar. Campos com <span style={{ color: "var(--red)" }}>*</span> são obrigatórios.
                    </div>
                    {blocoLcWeb({ marginBottom: 18 })}
                    <div className="map-tabs">
                      {planilhasCarregadas.map((k) => (
                        <button key={k} type="button" className={`map-tab ${abaMapa === k ? "sel" : ""}`}
                          onClick={() => setAbaMapa(k)}>
                          {ABAS_EXCEL.find((a) => a.key === k)!.label}
                        </button>
                      ))}
                    </div>
                    {(() => {
                      const aba = planilhasCarregadas.includes(abaMapa) ? abaMapa : planilhasCarregadas[0];
                      const p = planilhas[aba];
                      if (!p) return null;
                      const campos = ABAS_EXCEL.find((a) => a.key === aba)!.campos;
                      const amostra = p.rows.slice(0, 5);
                      return (
                        <>
                          <div className="preview-wrap">
                            <div className="preview-head">
                              👁️ Prévia — {ABAS_EXCEL.find((a) => a.key === aba)!.label}
                              <span className="tag">{amostra.length} de {p.rows.length} linhas · {p.fileName}</span>
                            </div>
                            <div className="preview-scroll">
                              <table className="preview">
                                <thead>
                                  <tr>{p.headers.map((h, i) => <th key={`${h}-${i}`}>{h || "—"}</th>)}</tr>
                                </thead>
                                <tbody>
                                  {amostra.map((r, ri) => (
                                    <tr key={ri}>
                                      {p.headers.map((_, ci) => <td key={ci}>{r[ci] || "—"}</td>)}
                                    </tr>
                                  ))}
                                </tbody>
                              </table>
                            </div>
                          </div>
                          <div className="map-grid">
                            {campos.map((c) => {
                              // A quantidade tributável não ganha linha própria: ela é o par
                              // da unidade tributável e aparece DENTRO da linha dela, logo
                              // abaixo. Linha solta no meio da grade deixava o operador
                              // mapear a unidade sem perceber que faltava a quantidade.
                              if (c.key === "qtd_tributavel") return null;
                              const val = p.mapping[c.key] ?? "";
                              const ehUnidTrib = c.key === "unidade_tributavel";
                              const colQtd = p.mapping["qtd_tributavel"] ?? "";
                              const semQtd = ehUnidTrib && !!val && !colQtd && !qtdTribFixa.trim();
                              return (
                                <div className="map-row" key={c.key}>
                                  <div className="fld">
                                    <span className={`dt ${val ? "on" : ""}`} />
                                    <span>{c.label}{c.req && <span className="req"> *</span>}</span>
                                  </div>
                                  <select className="control" value={val}
                                    onChange={(e) => setMapeamento(aba, c.key, e.target.value)}>
                                    <option value="">— não mapear —</option>
                                    {p.headers.map((h, i) => <option key={`${h}-${i}`} value={h}>{h}</option>)}
                                  </select>
                                  {ehUnidTrib && !!val && (
                                    <div className="qtrib">
                                      <span className="qtrib-lbl">
                                        Quantidade (qTrib) — a unidade só é migrada com ela
                                      </span>
                                      <div className="qtrib-ctl">
                                        <select className="control" value={colQtd}
                                          onChange={(e) => setMapeamento(aba, "qtd_tributavel", e.target.value)}>
                                          <option value="">— coluna da planilha —</option>
                                          {p.headers.map((h, i) => <option key={`${h}-${i}`} value={h}>{h}</option>)}
                                        </select>
                                        <input className="control" type="number" min={0} step="any"
                                          placeholder="ou valor fixo"
                                          value={qtdTribFixa} disabled={!!colQtd}
                                          onChange={(e) => setQtdTribFixa(e.target.value)} />
                                      </div>
                                      <span className={semQtd ? "qtrib-alerta" : "qtrib-ok"}>
                                        {semQtd
                                          ? "Sem quantidade, a unidade tributável NÃO será migrada — "
                                            + "unidade com qTrib zero é rejeitada na SEFAZ."
                                          : colQtd
                                            ? `Quantidade por produto, da coluna "${colQtd}".`
                                            : `Quantidade ${qtdTribFixa} para todos os produtos.`}
                                      </span>
                                    </div>
                                  )}
                                </div>
                              );
                            })}
                          </div>
                        </>
                      );
                    })()}
                  </>
                )}
              </section>
            )}

            {/* ETAPA 5 — Revisão */}
            {etapa === 4 && (
              <section className="fade">
                <div className="card-head">
                  <div className="num">5</div>
                  <div><h2>Revisão</h2><p>Confira antes de iniciar. Você ainda pode voltar e ajustar.</p></div>
                </div>
                <div className="review">
                  <div className="rev-item"><small>Origem</small><b>{sistemaSel?.label ?? "—"}</b></div>
                  {isExcel
                    ? <div className="rev-item"><small>Planilhas</small><b>
                        {planilhasCarregadas.map((k) => `${ABAS_EXCEL.find((a) => a.key === k)!.label} (${construirLinhas(k).length})`).join(", ") || "—"}
                      </b></div>
                    : <div className="rev-item"><small>Arquivo</small><b>
                        {arquivo ? `${arquivo.name} · ${mb(arquivo.size)} MB` : "—"}{arquivoLdf ? " + .LDF" : ""}
                      </b></div>}
                  <div className="rev-item"><small>Estado / Cidade</small><b>{uf || "—"} · {cidade || "—"}</b></div>
                  <div className="rev-item"><small>Regime</small><b>{regime === "SIMPLES" ? "Simples Nacional" : "Regime Normal"}</b></div>
                  {gerarLcWeb && (
                    <div className="rev-item"><small>CNPJ destino</small><b>{cnpj || "padrão da base"}</b></div>
                  )}
                  {!isExcel && <div className="rev-item"><small>Tabelas</small><b>{tabelasEfetivas.length} selecionada(s)</b></div>}
                  <div className="rev-item"><small>Saída LC WEB (.rar)</small><b>{gerarLcWeb ? "Sim" : "Não"}</b></div>
                </div>

                {pedeCodigoBalanca && (
                  <div className="filtros-base">
                    <p className="filtros-titulo">Código de balança</p>
                    <fieldset className="filtro-grupo">
                      <legend>Completar o código do produto</legend>
                      {MODOS_CODIGO_BALANCA.map((m) => (
                        <label className="filtro-op" key={m.valor}>
                          <input type="radio" name="rBalanca" checked={codigoBalanca === m.valor}
                            onChange={() => setCodigoBalanca(m.valor)} />
                          <span><b>{m.rotulo}</b> — {m.ajuda}</span>
                        </label>
                      ))}
                    </fieldset>
                    <p className="filtro-nota">
                      A balança só acha o produto se o código tiver o tamanho que ela espera, e
                      isso muda de cliente para cliente — por isso a escolha é sua. Só completa
                      com zero à esquerda, e só nos produtos que a origem marca como balança;
                      código que já passou do tamanho fica como está.
                    </p>
                  </div>
                )}

                {(filtraProduto || filtraCliente) && (
                  <div className="filtros-base">
                    <p className="filtros-titulo">O que levar para o LC</p>

                    {filtraProduto && (
                      <fieldset className="filtro-grupo">
                        <legend>Produtos</legend>
                        <label className="filtro-op">
                          <input type="radio" name="rProdutos" checked={!somenteAtivos}
                            onChange={() => setSomenteAtivos(false)} />
                          <span><b>Todos</b> — os inativos vêm marcados como inativos no LC</span>
                        </label>
                        <label className="filtro-op">
                          <input type="radio" name="rProdutos" checked={somenteAtivos}
                            onChange={() => setSomenteAtivos(true)} />
                          <span><b>Só os ativos</b> — os inativos não entram no arquivo final</span>
                        </label>
                      </fieldset>
                    )}

                    {filtraCliente && (
                      <fieldset className="filtro-grupo">
                        <legend>Clientes</legend>
                        <label className="filtro-op">
                          <input type="radio" name="rClientes" checked={!somenteClientesAtivos}
                            onChange={() => setSomenteClientesAtivos(false)} />
                          <span><b>Todos</b> — o cadastro inteiro de clientes</span>
                        </label>
                        <label className="filtro-op">
                          <input type="radio" name="rClientes" checked={somenteClientesAtivos}
                            onChange={() => setSomenteClientesAtivos(true)} />
                          <span><b>Só os ativos</b> — os inativos não entram no arquivo final</span>
                        </label>
                      </fieldset>
                    )}

                    <p className="filtro-nota">
                      Produto ou cliente que fica de fora não vai para o arquivo final desta
                      migração — na dúvida, traga tudo: o que vem inativo chega marcado como
                      inativo no LC, e dá para esconder depois.
                    </p>
                  </div>
                )}

                {erro && <div className="erro">{erro}</div>}
              </section>
            )}

            {/* ETAPA 6 — Execução */}
            {etapa === 5 && (
              <section className="fade">
                <div className="card-head">
                  <div className="num">6</div>
                  <div>
                    <h2>{isUnificar ? "Unificação" : isExtrair ? "Extração"
                        : isExcel ? "Importação" : "Migração"}</h2>
                    <p>{status === "CONCLUIDO" ? "Finalizado."
                      : status === "ERRO" ? "A execução falhou."
                      : status === "CANCELADO" ? "Cancelado pelo usuário."
                      : jobId ? "Processando os dados no servidor…" : (uploadInfo || "Enviando…")}</p>
                  </div>
                </div>

                {fila.posicao > 0 && !STATUS_FINAIS.includes(status) && (
                  <div className="fila">⏳ Na fila — posição {fila.posicao} · {fila.rodando} em andamento, {fila.aguardando} aguardando</div>
                )}

                {!STATUS_FINAIS.includes(status) && (
                  <>
                    <div className="prog-top">
                      <div>
                        <div className="prog-pct">{pctExibido}%</div>
                        <div style={{ color: "var(--muted)", fontSize: 12.5 }}>
                          {jobId ? `Etapa ${progresso} de ${totalSteps}` : (uploadInfo || "Preparando…")}
                        </div>
                      </div>
                    </div>
                    <div className="bar"><i style={{ width: `${pctExibido}%` }} /></div>
                  </>
                )}

                {aguardandoLocal && (
                  <div className="done-card" style={{ borderColor: "var(--amber)" }}>
                    <div className="done-ic" style={{ background: "var(--amber)" }}>?</div>
                    <h2 style={{ margin: "0 0 6px" }}>
                      {exigeLocalEstoque ? "De qual local vem o estoque?"
                        : exigePreco ? "Qual preço é qual?" : "O que levar para o LC?"}
                    </h2>
                    <p style={{ color: "var(--muted)", margin: "0 0 14px" }}>
                      O arquivo já está no servidor.{" "}
                      {exigeLocalEstoque
                        ? "Esta origem guarda um saldo por local — escolha de onde vem o estoque gravado no LC."
                        : exigePreco
                        ? "Esta origem tem quatro faixas de preço e os nomes das colunas não dizem qual é qual. Diga o que vira cada preço do LC."
                        : "Confira o que entra nesta migração antes de começar."}{" "}
                      <b>A migração começa depois da sua escolha.</b>
                    </p>

                    {exigeLocalEstoque && (locais && locais.length > 0 && !modoManualLocal ? (
                      <div className="field" style={{ maxWidth: 420, margin: "0 auto", textAlign: "left" }}>
                        <select className="control" value={localEstoque ?? ""}
                          onChange={(e) => setLocalEstoque(e.target.value === "" ? null : Number(e.target.value))}>
                          <option value="">Selecione…</option>
                          {locais.map((l) => (
                            <option key={l.cod} value={l.cod}>{l.cod} — {l.desc}</option>
                          ))}
                          <option value={LOCAL_ESTOQUE_TODOS}>✦ Somar todos os locais</option>
                        </select>
                      </div>
                    ) : (
                      <div style={{ maxWidth: 480, margin: "0 auto", textAlign: "left" }}>
                        <div className="map-note" style={{ borderColor: "var(--amber)", background: "#fffaf0" }}>
                          ⚠️ {erroLocais || "Não consegui ler os locais deste backup."}
                        </div>
                        <button type="button" className="btn btn-ghost" style={{ margin: "10px 0" }}
                          onClick={() => carregarLocais(uuidPendenteRef.current)} disabled={buscandoLocais}>
                          {buscandoLocais ? "Lendo…" : "↻ Tentar de novo"}
                        </button>
                        {modoManualLocal && (
                          <div style={{ display: "flex", gap: 16, flexWrap: "wrap", alignItems: "flex-end" }}>
                            <div className="field" style={{ maxWidth: 190 }}>
                              <label htmlFor="codlocal">Código do local</label>
                              <input id="codlocal" className="control" inputMode="numeric"
                                value={localEstoque != null && localEstoque !== LOCAL_ESTOQUE_TODOS ? String(localEstoque) : ""}
                                onChange={(e) => {
                                  const d = e.target.value.replace(/\D/g, "");
                                  setLocalEstoque(d === "" ? null : Number(d));
                                }} />
                            </div>
                            <button type="button"
                              className={`btn ${localEstoque === LOCAL_ESTOQUE_TODOS ? "btn-primary" : "btn-ghost"}`}
                              onClick={() => setLocalEstoque(LOCAL_ESTOQUE_TODOS)}>
                              ✦ Somar todos os locais
                            </button>
                          </div>
                        )}
                      </div>
                    ))}

                    {exigePreco && (
                      <div className="filtros-base" style={{ marginBottom: 14 }}>
                        <p className="filtros-titulo">De qual coluna vem cada preço</p>
                        <p className="filtro-nota" style={{ marginTop: 0 }}>
                          As quatro faixas saem do mesmo custo, só muda a margem — e o nome da
                          coluna engana: <b>PRECO_MINIMO não é o menor</b> e <b>PRECO2 não é o
                          preço 2</b>. Deixe em <b>Não migrar</b> o preço que a loja não usa.
                        </p>
                        {[1, 2, 3, 4].map((n) => (
                          <label key={n} className="filtro-op" style={{ alignItems: "center" }}>
                            <span style={{ minWidth: 92, fontWeight: 600 }}>Preço {n}</span>
                            <select
                              value={precos[n - 1] ?? ""}
                              onChange={(e) => setPrecos((atual) => {
                                const novo = [...atual];
                                while (novo.length < 4) novo.push("");
                                novo[n - 1] = e.target.value;
                                return novo;
                              })}
                              style={{ flex: 1, padding: "6px 8px" }}
                            >
                              <option value="">— Não migrar este preço —</option>
                              {colunasDePreco.map((c) => (
                                <option key={c.valor} value={c.valor}>{c.label}</option>
                              ))}
                            </select>
                          </label>
                        ))}
                        {precos.filter((v) => v).length === 0 && (
                          <div className="map-note" style={{ borderColor: "var(--amber)", background: "#fffaf0", color: "#8a5a00" }}>
                            ⚠️ Nenhum preço escolhido: o produto vai para o LC <b>sem preço de
                            venda</b>. Se foi sem querer, escolha ao menos o preço 1.
                          </div>
                        )}
                        {new Set(precos.filter((v) => v)).size < precos.filter((v) => v).length && (
                          <div className="map-note" style={{ borderColor: "var(--amber)", background: "#fffaf0", color: "#8a5a00" }}>
                            ⚠️ A mesma coluna está em mais de um preço. Dá para fazer, mas
                            confira se é isso mesmo.
                          </div>
                        )}
                        <p className="filtro-nota">
                          O <b>custo</b> não entra nesta escolha: <b>C_INICIAL</b> é o preço de
                          compra e <b>C_FINAL</b> é o custo, sempre.
                        </p>
                      </div>
                    )}

                    <div className="filtros-base">
                      <p className="filtros-titulo">O que levar para o LC</p>



                      {exigeLocalEstoque && (
                      <fieldset className="filtro-grupo">
                        <legend>Estoque</legend>
                        <label className="filtro-op">
                          <input type="radio" name="fEstoque" checked={!somenteComEstoque}
                            onChange={() => setSomenteComEstoque(false)} />
                          <span><b>Todos</b> — inclusive saldo zerado ou negativo</span>
                        </label>
                        <label className="filtro-op">
                          <input type="radio" name="fEstoque" checked={somenteComEstoque}
                            onChange={() => setSomenteComEstoque(true)} />
                          <span><b>Só os positivos</b> — no local escolhido acima</span>
                        </label>
                      </fieldset>
                      )}

                      {ofereceEstoqueFilial && (
                      <fieldset className="filtro-grupo">
                        <legend>Filiais</legend>
                        <label className="filtro-op">
                          <input type="radio" name="fFilial" checked={!migrarEstoqueFiliais}
                            onChange={() => setMigrarEstoqueFiliais(false)} />
                          <span><b>Só a matriz</b> — o estoque das outras lojas fica de fora</span>
                        </label>
                        <label className="filtro-op">
                          <input type="radio" name="fFilial" checked={migrarEstoqueFiliais}
                            onChange={() => setMigrarEstoqueFiliais(true)} />
                          <span><b>Migrar estoques das filiais</b> — cada loja com o saldo dela</span>
                        </label>
                      </fieldset>
                      )}

                      {ofereceEstoqueFilial && migrarEstoqueFiliais && (
                        <div className="map-note">
                          Cada loja do ARPA é <b>um banco separado</b>: mande um <b>.zip/.rar com
                          uma pasta por loja</b>. O maior banco vira a <b>matriz</b> e leva o
                          cadastro inteiro; das outras vem <b>só o saldo</b>, cada uma no seu
                          local de estoque. A empresa da filial <b>não</b> é cadastrada — isso
                          fica para quem montar o LC. Se o pacote tiver um banco só, a migração
                          segue normal e o log avisa.
                        </div>
                      )}

                      {somenteComEstoque && localEstoque !== LOCAL_ESTOQUE_TODOS && (
                        <div className="map-note" style={{ borderColor: "var(--amber)", background: "#fffaf0", color: "#8a5a00" }}>
                          ⚠️ Você escolheu <b>um local só</b> e <b>só estoque positivo</b>. Vale o saldo
                          daquele depósito: produto cheio em outro local fica de fora. Numa base real
                          isso foi de 44.807 produtos para 16 — confira o local antes de continuar.
                        </div>
                      )}

                      <p className="filtro-nota">
                        Os dois começam em <b>Todos</b>, que é o comportamento de sempre. Produto
                        que fica de fora não vai para o LC nesta migração — na dúvida, traga tudo.
                      </p>
                    </div>

                    <div className="dl-row">
                      <button type="button" className="btn btn-primary btn-lg"
                        onClick={confirmarLocal} disabled={exigeLocalEstoque && localEstoque == null}>
                        Continuar a migração →
                      </button>
                    </div>
                  </div>
                )}

                {STATUS_FINAIS.includes(status) && (
                  <div className="done-card">
                    <div className={`done-ic ${status === "CONCLUIDO" ? "" : "err"}`}>
                      {status === "CONCLUIDO" ? "✓" : status === "CANCELADO" ? "■" : "!"}
                    </div>
                    <h2 style={{ margin: "0 0 6px" }}>
                      {status === "CONCLUIDO"
                        ? (isUnificar
                            ? (faseUni === "pronto" ? "Banco unificado gerado!" : "Inspeção concluída!")
                            : isExcel ? "Importação concluída!" : "Migração concluída!")
                        : status === "CANCELADO" ? "Execução cancelada" : "A execução falhou"}
                    </h2>
                    <p style={{ color: "var(--muted)", margin: 0 }}>
                      {status === "CONCLUIDO"
                        ? (isUnificar
                            ? (faseUni === "pronto"
                                ? "Cadastro unificado, estoque e financeiro separados por empresa. Baixe o arquivo abaixo."
                                : "Os bancos foram lidos. Confira a proposta abaixo e grave quando estiver certa — nada foi gravado ainda.")
                            : lcWebNoJob ? "Gerados o .sql padrão e o pacote LC WEB (.rar)." : "Arquivo TabelasParaImportacao.sql gerado.")
                        : "Confira o log abaixo para entender o motivo."}
                    </p>
                    <div className="dl-row">
                      {downloadUrl && status === "CONCLUIDO" && (!isUnificar || faseUni === "pronto") && (
                        <a className="btn btn-primary btn-lg" href={downloadUrl}>⬇️ Baixar resultado</a>
                      )}
                      <button type="button" className="btn btn-ghost" onClick={reiniciar}>↺ Nova migração</button>
                    </div>
                  </div>
                )}

                {/* Proposta de alocação + botão de gravar (modo unificar) */}
                {isUnificar && inspecaoUni && faseUni !== "gravando" && (
                  <div style={{ marginTop: 18 }}>
                    <div style={{ fontSize: 12, fontWeight: 700, color: "var(--muted)", marginBottom: 8, textTransform: "uppercase", letterSpacing: ".4px" }}>
                      Proposta de unificação
                    </div>
                    <div className="review">
                      {alocacao.map((a, i) => {
                        const filial = (inspecaoUni.filiais ?? [])[i];
                        const dados = filial?.empresas?.[0];
                        const p = filial?.previaDedup;
                        return (
                          <div className="rev-item" key={a.schemaFilial} style={{ display: "block" }}>
                            <small>{dados ? `${dados.razaoSocial} (${dados.cnpj})` : a.schemaFilial}</small>
                            <div style={{ display: "flex", gap: 10, alignItems: "center", flexWrap: "wrap", marginTop: 4 }}>
                              <label style={{ fontSize: 12.5 }}>
                                Empresa{" "}
                                <input type="number" min={2} value={a.idEmpresa}
                                  disabled={faseUni === "pronto"}
                                  onChange={(e) => ajustarAlocacao(i, "idEmpresa", Number(e.target.value))}
                                  style={{ width: 70 }} />
                              </label>
                              <label style={{ fontSize: 12.5 }}>
                                Local de estoque{" "}
                                <input type="number" min={1} value={a.idLocalEstoque ?? ""}
                                  disabled={faseUni === "pronto" || a.criarLocal}
                                  placeholder={a.criarLocal ? "será criado" : ""}
                                  onChange={(e) => ajustarAlocacao(i, "idLocalEstoque", Number(e.target.value))}
                                  style={{ width: 90 }} />
                              </label>
                            </div>
                            <div style={{ color: "var(--muted)", fontSize: 12, marginTop: 4 }}>
                              {a.motivo}
                              {p ? ` · ${p.produtoPorBarras} produtos por código de barras, `
                                 + `${p.produtoSoPorNome} só pelo nome, ${p.produtoNovo} novos` : ""}
                            </div>
                          </div>
                        );
                      })}
                    </div>

                    {faseUni === "inspecao" && (
                      <>
                        <label style={{ display: "flex", gap: 8, alignItems: "flex-start", margin: "12px 0", fontSize: 12.5 }}>
                          <input type="checkbox" checked={dedupPorNome}
                                 onChange={() => setDedupPorNome((v) => !v)} />
                          <span>
                            Juntar produtos pelo <b>nome exato</b> quando não houver código de barras.
                            Desligue se o catálogo tiver descrições genéricas — nome exato é chave frágil.
                          </span>
                        </label>
                        <button type="button" className="btn btn-orange btn-lg"
                                onClick={() => gravarUnificacao()} disabled={rodando}>
                          🚀 Gravar banco unificado
                        </button>
                      </>
                    )}
                  </div>
                )}

                {erro && <div className="erro" style={{ marginBottom: 14 }}>{erro}</div>}

                <div style={{ marginTop: 18 }}>
                  <div style={{ fontSize: 12, fontWeight: 700, color: "var(--muted)", marginBottom: 8, textTransform: "uppercase", letterSpacing: ".4px" }}>
                    Log da execução
                  </div>
                  <div className="logbox">
                    {logs.length === 0 ? "Aguardando…" : logs.map((l, i) => (
                      <div key={i} className={/ERRO|FALHOU|Erro/.test(l) ? "l-err" : /OK|concluíd|concluid|✓/.test(l) ? "l-ok" : /^\[Step|^\[Config|^\[Worker/.test(l) ? "l-step" : undefined}>
                        {l}
                      </div>
                    ))}
                  </div>
                </div>

                {!STATUS_FINAIS.includes(status) && (
                  <div className="foot">
                    <div className="spacer" />
                    <button type="button" className="btn btn-danger" onClick={cancelar}>Cancelar execução</button>
                  </div>
                )}
              </section>
            )}

            {/* Navegação */}
            {etapa < ETAPA_FINAL && (
              <div className="foot">
                {etapa > 0 && <button type="button" className="btn btn-ghost" onClick={voltar}>← Voltar</button>}
                <div className="spacer" />
                <span style={{ color: "var(--muted)", fontSize: 12.5 }}>Etapa {etapa + 1} de {etapas.length}</span>
                {etapa === 4
                  ? <button type="button" className="btn btn-orange" onClick={iniciar} disabled={rodando}>
                      {rodando ? <><span className="spin" /> Enviando…</> : <>🚀 {isExcel ? "Iniciar importação" : "Iniciar migração"}</>}
                    </button>
                  : <button type="button" className="btn btn-primary" onClick={avancar} disabled={!stepOk(etapa)}>
                      Continuar →
                    </button>}
              </div>
            )}

          </div>
        </div>
      </div>

      {/* Modal — Buscar Solicitação (Portal LC) */}
      {solModalAberto && (
        <div
          onClick={() => setSolModalAberto(false)}
          style={{ position: "fixed", inset: 0, background: "rgba(20,24,34,.45)", display: "grid", placeItems: "center", zIndex: 100, padding: 16 }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            style={{ width: "min(640px, 100%)", maxHeight: "90vh", overflow: "auto", background: "var(--surface)", borderRadius: "var(--radius)", padding: 22, boxShadow: "0 20px 60px rgba(20,24,34,.25)" }}
          >
            <div className="card-head">
              <div className="num">🔎</div>
              <div><h2>Buscar solicitação</h2><p>Informe o ID da solicitação do Portal LC.</p></div>
              <button type="button" className="blimpar" style={{ marginLeft: "auto" }} title="Fechar" onClick={() => setSolModalAberto(false)}>✕</button>
            </div>

            <div style={{ display: "flex", gap: 8 }}>
              <input
                className="control"
                inputMode="numeric"
                value={solId}
                placeholder="ID da solicitação (ex: 5228)"
                onChange={(e) => setSolId(e.target.value)}
                onKeyDown={(e) => e.key === "Enter" && verificarSolicitacao()}
              />
              <button type="button" className="btn btn-primary" style={{ flex: "none" }} onClick={verificarSolicitacao} disabled={solCarregando || !solId.trim()}>
                {solCarregando ? <><span className="spin" /> Verificando…</> : "Verificar"}
              </button>
            </div>

            {solErro && (
              <p style={{ marginTop: 12, background: "#fdecec", color: "#b4232a", padding: "10px 12px", borderRadius: 8, fontSize: 13 }}>{solErro}</p>
            )}

            {solDados && (
              <div style={{ marginTop: 16 }}>
                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "10px 18px" }}>
                  {([
                    ["Cliente", solDados.nomeCliente],
                    ["CNPJ", solDados.cnpjCliente],
                    ["Cidade", solDados.cidadeCliente],
                    ["UF", solDados.estadoCliente],
                    ["Regime", solDados.regimeEmpresa],
                    ["Sistema de origem", solDados.nomeSistemaAntigo],
                    ["Banco de origem", solDados.tipoBaseAntiga],
                    ["Status", solDados.status],
                  ] as [string, string][]).map(([k, v]) => (
                    <div key={k}>
                      <div style={{ fontSize: 11, textTransform: "uppercase", letterSpacing: ".04em", color: "var(--muted)" }}>{k}</div>
                      <div style={{ fontSize: 13.5, color: "var(--text)" }}>{v || "—"}</div>
                    </div>
                  ))}
                </div>

                <div style={{ marginTop: 12 }}>
                  <div style={{ fontSize: 11, textTransform: "uppercase", letterSpacing: ".04em", color: "var(--muted)" }}>Tabelas a migrar</div>
                  <div style={{ fontSize: 13, color: "var(--text)" }}>{solDados.tabelasMigrar || "—"}</div>
                </div>

                {(() => {
                  const sug = acharSistemaSugerido(solDados.nomeSistemaAntigo);
                  return (
                    <div style={{ marginTop: 14, padding: "10px 12px", background: "var(--lc-purple-100)", borderRadius: 8, fontSize: 12.5, color: "var(--text)" }}>
                      {sug ? (
                        <>Sistema sugerido: <b>{sug.label}</b> <span className={`tarja tarja-${sug.status}`}>{TARJA[sug.status]}</span>{" "}
                          — confirme na etapa 1 ao continuar.</>
                      ) : (
                        <>Nenhum sistema do catálogo casou com <b>{solDados.nomeSistemaAntigo}</b> — escolha manualmente na etapa 1.</>
                      )}
                    </div>
                  );
                })()}

                <div style={{ marginTop: 14, display: "flex", gap: 10, alignItems: "center", flexWrap: "wrap" }}>
                  {solDados.isAnexo ? (
                    <a className="btn btn-ghost" href={`/api/solicitacao/${solDados.id}/base`}>⬇ Baixar base anexada</a>
                  ) : (
                    <span style={{ fontSize: 12.5, color: "var(--muted)" }}>
                      Base por LINK —{" "}
                      {solDados.linkRecebimentoBase ? (
                        <a href={solDados.linkRecebimentoBase} target="_blank" rel="noopener noreferrer" style={{ color: "var(--lc-purple)" }}>abrir link</a>
                      ) : (
                        "sem link"
                      )}{" "}
                      (carga automática da base só p/ anexos)
                    </span>
                  )}
                  <div style={{ marginLeft: "auto" }} />
                  <button type="button" className="btn btn-primary" onClick={usarNaMigracao} disabled={solUsando}>
                    {solUsando ? <><span className="spin" /> Preparando…</> : "Usar na migração →"}
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
