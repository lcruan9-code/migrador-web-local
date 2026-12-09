"use client";

import { useEffect, useRef, useState } from "react";
import type { ChangeEvent, CSSProperties } from "react";
import * as XLSX from "xlsx";
// Partes do envio e download vão DIRETO ao worker quando NEXT_PUBLIC_WORKER_URL
// está definida (a função serverless da Vercel tem teto de 4,5 MB por corpo).
import { urlPesada, enviarParte, CHUNK_PLANILHA } from "@/lib/migracaoApi";
import { ehSysmarketTxt, lerSysmarketTxt } from "@/lib/sysmarketTxt";

/* Paleta — espelha a do portal principal (page.tsx). */
const C = {
  bg0: "#07060d", bg1: "#0d0b17", card: "#15122a", card2: "#1b1736",
  line: "#2a2446", line2: "#3a2f63", text: "#e8e6f5", textDim: "#a49fc7", textMute: "#6e6895",
  indigo: "#6366f1", violet: "#8b5cf6", green: "#22c55e", red: "#ef4444",
  grad: "linear-gradient(90deg,#7c3aed 0%,#6366f1 50%,#22d3ee 100%)",
};

type Campo = { key: string; label: string; req?: boolean };
type Entidade = "produto" | "cliente" | "receber";
type Dataset = { fileName: string; headers: string[]; rows: unknown[][]; mapping: Record<string, string> };
type Estado = { id: number; uf: string; nome: string; iduf: string };
type Cidade = { id: number; nome: string };

const EMPTY_DS: Dataset = { fileName: "", headers: [], rows: [], mapping: {} };

/* ── Filtros por aba ── */
type Regra = { coluna: string; op: string; valor: string };   // coluna = índice do header, ou "__calc__"
type Filtro = {
  ativo: boolean;
  calc: boolean; colA: string; op: string; colB: string; destino: string;  // resultado = colA op colB → destino (campo LC)
  comb: "E" | "OU";
  regras: Regra[];
};
const EMPTY_FILTRO: Filtro = { ativo: false, calc: false, colA: "", op: "-", colB: "", destino: "", comb: "E", regras: [] };

const OPERADORES: { k: string; n: string }[] = [
  { k: "=", n: "= igual" }, { k: "!=", n: "≠ diferente" },
  { k: ">", n: "> maior" }, { k: "<", n: "< menor" },
  { k: ">=", n: "≥ maior/igual" }, { k: "<=", n: "≤ menor/igual" },
  { k: "contem", n: "contém" }, { k: "ncontem", n: "não contém" },
  { k: "vazio", n: "vazio" }, { k: "nvazio", n: "não vazio" },
];

/** Número tolerante a pt-BR/us (para cálculo e comparação numérica no filtro). */
function parseNum(raw: string): number {
  if (!raw) return 0;
  let v = raw.trim().replace(/[^0-9,.-]/g, "");
  if (!v || v === "-") return 0;
  const temV = v.includes(","), temP = v.includes(".");
  if (temV && temP) v = v.lastIndexOf(",") > v.lastIndexOf(".") ? v.replace(/\./g, "").replace(",", ".") : v.replace(/,/g, "");
  else if (temV) v = v.replace(",", ".");
  const n = parseFloat(v);
  return isNaN(n) ? 0 : n;
}

/* Campos do LC que uma linha de PRODUTO pode preencher (v1). */
const CAMPOS_PRODUTO: Campo[] = [
  { key: "nome",          label: "Nome do produto", req: true },
  { key: "codigo",        label: "Código (interno do sistema)" },
  { key: "referencia",    label: "Referência" },
  { key: "codigo_barras", label: "Código de barras (EAN)" },
  { key: "descricao",     label: "Descrição complementar" },
  { key: "ncm",           label: "NCM" },
  { key: "cest",          label: "CEST" },
  { key: "cst",           label: "CST / CSOSN" },
  { key: "pis",           label: "PIS (CST)" },
  { key: "pis_aliquota",  label: "Alíquota PIS (%)" },
  { key: "cofins",        label: "COFINS (CST)" },
  { key: "cofins_aliquota", label: "Alíquota COFINS (%)" },
  // Alíquota de ICMS da saída. Vem depois de `cst` por causa do "icms" solto no sinônimo —
  // ver a nota em lib/catalogoSistemas.ts.
  { key: "icms_aliquota", label: "Alíquota ICMS (%)" },
  { key: "preco_custo",   label: "Preço de custo" },
  { key: "preco_venda",   label: "Preço de venda" },
  // Antes dos preços 2/3/4: no passo "contém" vence quem vem primeiro, e `preco_venda2` tem
  // o sinônimo solto "atacado", que casa com o cabeçalho "Unidade Atacado 2". Ver a nota em
  // lib/catalogoSistemas.ts.
  // A qtd. mínima tem a MESMA exigência de ordem: "Qtd Minima Atacado 2" contém "minima"
  // (sinônimo solto de estoque_minimo) e "quantidade"/"qtd" (de estoque), e os dois vêm
  // depois na lista. Ver a nota em lib/catalogoSistemas.ts.
  { key: "unidade_atacado2", label: "Unidade do preço 2 (atacado — UN, CX, FD…)" },
  { key: "qtd_minima2",      label: "Qtd. mínima do preço 2 (atacado — 0 a 999)" },
  { key: "unidade_atacado3", label: "Unidade do preço 3" },
  { key: "qtd_minima3",      label: "Qtd. mínima do preço 3 (0 a 999)" },
  { key: "unidade_atacado4", label: "Unidade do preço 4" },
  { key: "qtd_minima4",      label: "Qtd. mínima do preço 4 (0 a 999)" },
  { key: "preco_venda2",  label: "Preço de venda 2 (atacado)" },
  { key: "preco_venda3",  label: "Preço de venda 3" },
  { key: "preco_venda4",  label: "Preço de venda 4" },
  // Antes do estoque: no passo "contém" vence quem vem primeiro, e "Localização no
  // Estoque" contém "estoque". Ver a nota em lib/catalogoSistemas.ts.
  // Par obrigatorio da `unidade_tributavel`: a unidade so' e' migrada com ela (ver o
  // ExcelProdutoStep). Vem ANTES do estoque porque "Quantidade Tributavel" contem
  // "quantidade", sinonimo solto de `estoque`, e no passo "contem" vence quem vem antes.
  // A tela com o controle ao lado da unidade e' a do assistente (_assistente), nao esta.
  { key: "qtd_tributavel", label: "Quantidade tributável (qTrib — fator por unidade)" },
  { key: "local",         label: "Localização (prateleira, gôndola, corredor)" },
  { key: "estoque",       label: "Estoque (quantidade)" },
  // `estoque_minimo` e `fornecedor` existiam no catálogo (lib/catalogoSistemas.ts) e no worker,
  // mas faltavam nesta tela desde a v1 — planilha que os trazia perdia os dois em silêncio.
  // Apareceu no export do SYSMARKET, que tem as duas colunas.
  { key: "estoque_minimo", label: "Estoque mínimo" },
  { key: "fornecedor",    label: "Fornecedor (só o nome já serve)" },
  // Antes das duas dedicadas: é UMA coluna com a sigla dizendo qual balança. Aqui a ordem
  // é obrigatória — `balanca` tem o sinônimo "pesa", que casa por "contém" dentro de
  // "pesaveis" e levaria a coluna, onde "CX"/"B" viram N e as duas balanças somem calado.
  { key: "pesaveis",      label: "Pesáveis — uma coluna só (CX = checkout, B = etiqueta/MGV)" },
  { key: "balanca",       label: "Balança (S/N → pesável + fracionado)" },
  { key: "lerpeso",       label: "Balança checkout (S/N → lê o peso no caixa)" },
  // Antes de `unidade`: "Unidade Tributável" contém "unidade" e seria roubada no passo
  // "contém". Ver a nota em lib/catalogoSistemas.ts.
  { key: "unidade_tributavel", label: "Unidade tributável (uTrib da NF-e — UN, KG…)" },
  { key: "unidade",       label: "Unidade (UN, KG…)" },
  { key: "categoria",     label: "Categoria" },
  { key: "fabricante",    label: "Fabricante / marca" },
];

/* Campos do LC que uma linha de CLIENTE pode preencher (cadastro básico). */
const CAMPOS_CLIENTE: Campo[] = [
  { key: "codigo",      label: "Código (→ nº cartão)" },
  { key: "nome",        label: "Nome / Razão social", req: true },
  { key: "apelido",     label: "Apelido / Nome fantasia" },
  { key: "cpf_cnpj",    label: "CPF / CNPJ" },
  { key: "tipo",        label: "Tipo pessoa (F/J)" },
  { key: "logradouro",  label: "Logradouro" },
  { key: "numero",      label: "Número" },
  { key: "complemento", label: "Complemento" },
  { key: "referencia",  label: "Referência" },
  { key: "bairro",      label: "Bairro" },
  { key: "cidade",      label: "Cidade" },
  { key: "estado",      label: "Estado (UF)" },
  { key: "cep",         label: "CEP" },
  { key: "telefone",    label: "Telefone" },
  { key: "email",       label: "E-mail" },
  { key: "ativo",       label: "Ativo" },
];

/* Campos do LC que uma linha de CONTAS A RECEBER (em aberto) pode preencher. */
const CAMPOS_RECEBER: Campo[] = [
  { key: "cliente_codigo", label: "Código do cliente (liga por nº cartão)" },
  { key: "cliente_nome",   label: "Nome do cliente (liga por nome)" },
  { key: "documento",      label: "Documento / nº doc" },
  { key: "parcela",        label: "Parcela" },
  { key: "emissao",        label: "Emissão / lançamento" },
  { key: "vencimento",     label: "Vencimento" },
  { key: "valor",          label: "Valor", req: true },
  { key: "obs",            label: "Observação" },
  // Os dois abaixo NÃO vão para o LC: servem para saber se o título está em aberto.
  { key: "situacao",       label: "Situação (Quitada / Atrasada / Aguardando…)" },
  { key: "pagamento",      label: "Data de pagamento (usada só para saber se quitou)" },
];

/** Campos de apoio: ficam fora do JSON enviado ao worker. */
const CAMPOS_APOIO_RECEBER = ["situacao", "pagamento"];

/* Sinônimos: os curtos (<4) só casam por igualdade EXATA; os >=4 também por "contém".
   Evitamos genéricos demais (ex.: "codigo","obs","preco") que geravam falso-positivo. */
const SINONIMOS_PRODUTO: Record<string, string[]> = {
  nome:            ["nome", "produto", "descricao", "nome do produto", "mercadoria"],
  codigo:          ["codigo", "cod", "codprod", "cod prod", "codigo produto", "cod produto"],
  referencia:      ["referencia", "ref", "codigo interno", "plu"],
  codigo_barras:   ["codigo de barras", "codigo barras", "ean", "gtin", "barras", "codbarras"],
  descricao:       ["descricao complementar", "detalhe", "complemento", "observacao"],
  ncm:             ["ncm"],
  cest:            ["cest"],
  cst:             ["cst", "csosn", "cst csosn", "situacao tributaria"],
  pis:             ["pis", "cst pis", "pis saida", "situacao pis"],
  pis_aliquota:    ["aliquota pis", "aliq pis", "pis aliquota", "percentual pis"],
  cofins:          ["cofins", "cst cofins", "cofins saida", "situacao cofins"],
  cofins_aliquota: ["aliquota cofins", "aliq cofins", "cofins aliquota", "percentual cofins"],
  icms_aliquota:   ["aliquota icms", "aliq icms", "icms aliquota", "percentual icms",
                    "icms percent", "icms"],
  preco_custo:     ["preco custo", "preco de custo", "custo", "vlr custo", "valor custo"],
  preco_venda:     ["preco venda", "preco de venda", "venda", "pvenda", "valor venda", "vlr venda"],
  preco_venda2:    ["preco venda 2", "preco de venda 2", "venda 2", "preco 2", "pvenda 2", "preco atacado", "atacado", "venda atacado", "preco venda2", "preco2", "tabela 2", "tabela preco 2"],
  preco_venda3:    ["preco venda 3", "preco de venda 3", "venda 3", "preco 3", "pvenda 3", "preco venda3", "preco3", "tabela 3", "tabela preco 3"],
  preco_venda4:    ["preco venda 4", "preco de venda 4", "venda 4", "preco 4", "pvenda 4", "preco venda4", "preco4", "tabela 4", "tabela preco 4"],
  /* A unidade em que cada tabela de preço é vendida (produto.id_unidadeatacado2..4). Vem como
     sigla — "UN", "CX", "FD" — e resolve na MESMA tabela `unidade` do campo `unidade`. O
     sinônimo NUMERADO é obrigatório nas três: o passo "exato" roda antes do "contém" e é só
     ele que impede "Unidade Atacado 3" de cair em `unidade_atacado2`, cujo último sinônimo é
     "unidade atacado" solto (para a planilha que traz uma coluna só de atacado). */
  unidade_atacado2: ["unidade atacado 2", "unidade atacado2", "un atacado 2", "und atacado 2",
                     "unidade preco 2", "unidade venda 2", "unidade tabela 2",
                     "unidade de atacado", "unidade atacado"],
  unidade_atacado3: ["unidade atacado 3", "unidade atacado3", "un atacado 3", "und atacado 3",
                     "unidade preco 3", "unidade venda 3", "unidade tabela 3"],
  unidade_atacado4: ["unidade atacado 4", "unidade atacado4", "un atacado 4", "und atacado 4",
                     "unidade preco 4", "unidade venda 4", "unidade tabela 4"],
  /* A partir de quantas unidades o preço daquela tabela passa a valer (qtd_minimapv2..4).
     Inteiro de 0 a 999. Ver a nota em lib/catalogoSistemas.ts. */
  qtd_minima2:     ["qtd minima 2", "quantidade minima 2", "qtd min 2", "minimo atacado 2",
                    "qtd minima atacado 2", "quantidade minima atacado 2",
                    "qtd minima atacado", "quantidade minima atacado", "minimo atacado"],
  qtd_minima3:     ["qtd minima 3", "quantidade minima 3", "qtd min 3", "minimo atacado 3",
                    "qtd minima atacado 3", "quantidade minima atacado 3"],
  qtd_minima4:     ["qtd minima 4", "quantidade minima 4", "qtd min 4", "minimo atacado 4",
                    "qtd minima atacado 4", "quantidade minima atacado 4"],
  /* O sinônimo EXATO "local de estoque" é o que segura este campo: esse cabeçalho contém
     "estoque" e, sem o exato, o passo "contém" daria a coluna para `estoque`. "setor" fica
     de fora: já é sinônimo de `categoria`. Ver a nota em lib/catalogoSistemas.ts. */
  local:           ["local", "localizacao", "local de estoque", "local estoque",
                    "localizacao do produto", "local do produto", "localizacao no estoque",
                    "prateleira", "gondola", "corredor", "posicao", "endereco",
                    "endereco do produto", "deposito", "armazem"],
  estoque:         ["estoque", "quantidade", "saldo", "qtde", "estoque atual", "qtd"],
  /* Sinônimo EXATO obrigatório: "Estoque Minimo" contém "estoque", e sem o exato o passo
     "contém" daria a coluna para o campo `estoque` — o saldo viraria o mínimo. */
  estoque_minimo:  ["estoque minimo", "est minimo", "estoque min", "minimo", "minima"],
  fornecedor:      ["fornecedor", "nome fornecedor", "razao social fornecedor", "forn"],
  /* As duas balanças da planilha são colunas VIZINHAS e as duas falam de peso, então
     cada uma precisa do nome exato: no automap, sinônimo que casa por "contém" rouba a
     coluna do vizinho (medido no CPLUG, cabeçalho "Produto Pesado" | "Balança CheckOut"). */
  pesaveis:        ["pesaveis", "pesavel cx b", "pesaveis cx b", "tipo balanca",
                    "tipo de balanca", "balanca tipo", "tipo pesavel"],
  balanca:         ["balanca", "pesavel", "produto balanca", "produto pesado", "pesado", "pesa"],
  lerpeso:         ["balanca checkout", "balanca check out", "checkout", "check out",
                    "ler peso", "lerpeso", "le o peso", "balanca caixa", "pesa no caixa"],
  /* Sinônimo EXATO obrigatório: o cabeçalho contém "unidade" e cairia no campo da
     unidade comercial. Ver a nota em lib/catalogoSistemas.ts. */
  unidade_tributavel: ["unidade tributavel", "unid tributavel", "unidade trib",
                       "unidade tributaria", "utrib", "u trib", "unidade fiscal"],
  qtd_tributavel:  ["quantidade tributavel", "qtd tributavel", "qtde tributavel",
                    "quantidade trib", "qtd trib", "qtrib", "q trib",
                    "fator unidade", "fator de unidade", "fator conversao",
                    "fator de conversao", "fator tributavel"],
  unidade:         ["unidade", "unid", "und", "un", "medida", "unidade medida"],
  categoria:       ["categoria", "grupo", "secao", "departamento", "familia"],
  fabricante:      ["fabricante", "marca"],
};

const SINONIMOS_CLIENTE: Record<string, string[]> = {
  codigo:      ["codigo", "cod", "codigo cliente", "matricula", "id"],
  nome:        ["nome", "razao social", "nome razao social", "razao", "cliente", "nome cliente"],
  apelido:     ["apelido", "nome fantasia", "fantasia", "apelido nome fantasia"],
  cpf_cnpj:    ["cpf cnpj", "cnpj cpf", "cpf", "cnpj", "documento", "doc"],
  tipo:        ["tipo pessoa", "tipo", "pessoa", "fisica juridica"],
  logradouro:  ["logradouro", "endereco", "rua", "end"],
  numero:      ["numero", "num", "nro", "n"],
  complemento: ["complemento", "compl"],
  referencia:  ["referencia", "ponto de referencia", "ref"],
  bairro:      ["bairro"],
  cidade:      ["cidade", "municipio"],
  estado:      ["estado", "uf"],
  cep:         ["cep"],
  telefone:    ["telefone", "fone", "celular", "tel", "contato", "whatsapp"],
  email:       ["email", "e mail", "correio"],
  ativo:       ["ativo", "situacao", "status"],
};

const SINONIMOS_RECEBER: Record<string, string[]> = {
  cliente_codigo: ["codigo cliente", "cod cliente", "codigo", "cod", "cliente codigo", "id cliente"],
  cliente_nome:   ["cliente", "nome cliente", "nome", "razao social", "sacado", "cliente nome"],
  documento:      ["documento", "doc", "n documento", "numero documento", "nf", "nota"],
  parcela:        ["parcela", "parc", "parcelas"],
  emissao:        ["emissao", "data emissao", "lancamento", "data lancamento", "data"],
  vencimento:     ["vencimento", "data vencimento", "venc", "data venc"],
  valor:          ["valor", "valor parcela", "valor titulo", "vlr", "saldo", "valor aberto", "valor em aberto"],
  obs:            ["obs", "observacao", "historico", "descricao"],
  situacao:       ["situacao", "status", "situacao titulo", "situacao parcela"],
  pagamento:      ["data pagamento", "data de pagamento", "pagamento", "data baixa", "baixa", "data quitacao"],
};

/* ── Contas a receber: só o que está em aberto, e datas ajustáveis ──────────
   Três problemas reais da planilha que motivaram isto (medidos no arquivo do
   cliente em 10/09/2026, 9.252 linhas):

   1. A planilha mistura tudo: 6.853 Quitada, 2.386 Atrasada, 12 Aguardando
      pagamento e 1 Cancelada. Sem filtro, TODAS iam para o LC — inclusive as
      6.853 já pagas, cobrando do cliente o que ele já quitou. O filtro genérico
      permitia montar essa regra na mão, mas o padrão era levar tudo, e o padrão
      é o que acontece quando ninguém lembra.

   2. Não existe coluna de emissão, só vencimento e pagamento. O campo `emissao`
      sempre existiu no mapeamento; o que faltava era como preenchê-lo quando a
      planilha não traz.

   3. Não havia como deslocar as datas. */

type OpcoesReceber = {
  /** Só título em aberto. Ligado por padrão: errar para o lado de não cobrar quem já pagou. */
  somenteAbertas: boolean;
  /** Emissão calculada a partir do vencimento (para planilha sem coluna de emissão). */
  emissaoDoVencimento: boolean;
  /** Dias somados à emissão. Negativo = antes. -30 = "30 dias antes do vencimento". */
  diasEmissao: number;
  /** Dias somados ao vencimento. */
  diasVencimento: number;
};

const OPCOES_RECEBER_PADRAO: OpcoesReceber = {
  somenteAbertas: true, emissaoDoVencimento: true, diasEmissao: -30, diasVencimento: 0,
};

/** Situações que significam "ainda devo". Comparadas por `norm` (sem acento, sem caixa). */
const SITUACOES_ABERTAS = [
  "atrasada", "atrasado", "aguardando pagamento", "aguardando", "em aberto", "aberto",
  "aberta", "pendente", "vencida", "vencido", "a receber", "a vencer", "parcial",
];
/** Situações que significam "não devo mais" — inclui cancelada, que também não é dívida. */
const SITUACOES_FECHADAS = [
  "quitada", "quitado", "paga", "pago", "liquidada", "liquidado", "recebida", "recebido",
  "baixada", "baixado", "cancelada", "cancelado", "estornada", "estornado",
];

/**
 * O título está em aberto?
 *
 * Ordem de decisão, da informação mais explícita para a menos: a coluna de situação manda;
 * sem ela, data de pagamento preenchida significa quitado; sem as duas, não há como saber e
 * a linha passa (com aviso na tela) — inventar "quitado" aqui apagaria dívida real.
 */
function ehEmAberto(situacao: string, pagamento: string): boolean {
  const sit = norm(situacao);
  if (sit) {
    if (SITUACOES_FECHADAS.some((f) => temTermo(sit, f))) return false;
    if (SITUACOES_ABERTAS.some((a) => temTermo(sit, a))) return true;
    return true;   // situação que não reconhecemos: não descarta dívida por palpite
  }
  return pagamento.trim() === "";
}

/**
 * O termo aparece na situação como palavra inteira?
 *
 * <b>Não use `includes` aqui.</b> "Aguardando pagamento" casava com o termo "paga" — porque
 * "paga" é pedaço de "pagamento" — e os 12 títulos nessa situação iam para o LC como quitados,
 * ou seja, desapareciam. Foi medido na planilha do cliente: 2.386 em vez dos 2.398 corretos.
 * Casar palavra inteira resolve, e vale para os dois lados: "a vencer" não pode casar dentro de
 * "vencida", nem "pago" dentro de "pagamento".
 */
function temTermo(situacaoNorm: string, termo: string): boolean {
  return (" " + situacaoNorm + " ").includes(" " + termo + " ");
}

/** Data da planilha (dd/MM/yyyy, yyyy-MM-dd ou serial do Excel) → Date, ou null. */
function paraData(raw: string): Date | null {
  const v = (raw || "").trim();
  if (!v) return null;
  let m = /^(\d{4})-(\d{2})-(\d{2})/.exec(v);
  if (m) return new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]));
  m = /^(\d{1,2})[/-](\d{1,2})[/-](\d{2,4})$/.exec(v);
  if (m) {
    let a = Number(m[3]);
    if (a < 100) a += 2000;
    return new Date(a, Number(m[2]) - 1, Number(m[1]));
  }
  if (/^\d+(\.\d+)?$/.test(v)) {           // serial do Excel: dias desde 1899-12-30
    const dias = Math.floor(Number(v));
    if (dias > 20000 && dias < 60000) {
      const d = new Date(1899, 11, 30);
      d.setDate(d.getDate() + dias);
      return d;
    }
  }
  return null;
}

/** yyyy-MM-dd — o formato que o worker lê sem ambiguidade de dia/mês. */
function paraISO(d: Date): string {
  const p = (n: number) => String(n).padStart(2, "0");
  return d.getFullYear() + "-" + p(d.getMonth() + 1) + "-" + p(d.getDate());
}

function somarDias(d: Date, dias: number): Date {
  const r = new Date(d.getTime());
  r.setDate(r.getDate() + dias);
  return r;
}

const norm = (s: string) =>
  s.toLowerCase().normalize("NFD")
    .split("").filter((c) => { const n = c.charCodeAt(0); return n < 0x300 || n > 0x36f; }).join("")
    .replace(/[^a-z0-9]+/g, " ").trim();

function autoMap(headers: string[], campos: Campo[], sinonimos: Record<string, string[]>): Record<string, string> {
  const nh = headers.map(norm);
  const used = new Set<number>();
  const map: Record<string, string> = {};
  const syn: Record<string, string[]> = {};
  for (const c of campos) syn[c.key] = (sinonimos[c.key] || []).map(norm);

  // Passada 1 — igualdade EXATA (claim antes de qualquer "contém", evita colisão).
  for (const c of campos) {
    map[c.key] = "";
    for (let i = 0; i < nh.length; i++) {
      if (used.has(i)) continue;
      if (syn[c.key].includes(nh[i])) { map[c.key] = String(i); used.add(i); break; }
    }
  }
  // Passada 2 — "contém" (só sinônimos com >=4 chars; sinônimos curtos são exact-only).
  for (const c of campos) {
    if (map[c.key] !== "") continue;
    const syns = [...syn[c.key]].sort((a, b) => b.length - a.length);
    for (let i = 0; i < nh.length; i++) {
      if (used.has(i)) continue;
      if (syns.some((s) => s.length >= 4 && nh[i].includes(s))) { map[c.key] = String(i); used.add(i); break; }
    }
  }
  return map;
}

/* UUID resiliente: crypto.randomUUID só existe em contexto seguro (HTTPS/localhost);
   em HTTP por IP de LAN caímos no getRandomValues (disponível em qualquer contexto). */
function safeUuid(): string {
  const c = globalThis.crypto;
  if (c && typeof c.randomUUID === "function") return c.randomUUID();
  const b = new Uint8Array(16);
  if (c && typeof c.getRandomValues === "function") c.getRandomValues(b);
  else for (let i = 0; i < 16; i++) b[i] = Math.floor(Math.random() * 256);
  b[6] = (b[6] & 0x0f) | 0x40;
  b[8] = (b[8] & 0x3f) | 0x80;
  const h = Array.from(b, (x) => x.toString(16).padStart(2, "0")).join("");
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
}

/* ── estilos reutilizáveis ── */
const cardStyle: CSSProperties = { background: C.card, border: `1px solid ${C.line}`, borderRadius: 14, padding: 18, marginBottom: 18 };
const labelStyle: CSSProperties = { fontSize: 12, color: C.textDim, marginBottom: 5, display: "block" };
const selectStyle: CSSProperties = { width: "100%", background: C.bg0, border: `1px solid ${C.line}`, color: C.text, padding: "9px 11px", borderRadius: 9, fontSize: 13, outline: "none" };
const sectionTitle: CSSProperties = { fontSize: 13, fontWeight: 700, color: C.text, marginBottom: 14, letterSpacing: 0.3, textTransform: "uppercase" };

export default function ExcelImportPage() {
  const [aba, setAba]             = useState<Entidade>("produto");
  const [dsProduto, setDsProduto] = useState<Dataset>(EMPTY_DS);
  const [dsCliente, setDsCliente] = useState<Dataset>(EMPTY_DS);
  const [dsReceber, setDsReceber] = useState<Dataset>(EMPTY_DS);
  const [filtroProduto, setFiltroProduto] = useState<Filtro>(EMPTY_FILTRO);
  const [filtroCliente, setFiltroCliente] = useState<Filtro>(EMPTY_FILTRO);
  const [filtroReceber, setFiltroReceber] = useState<Filtro>(EMPTY_FILTRO);
  const [opcRec, setOpcRec] = useState<OpcoesReceber>(OPCOES_RECEBER_PADRAO);

  const [regime, setRegime]       = useState("SIMPLES");
  const [uf, setUf]               = useState("");
  const [cidade, setCidade]       = useState("");
  const [cnpjDestino, setCnpj]    = useState("");
  // Mesma lacuna que a tela do VELO tinha: o campo de CNPJ estava aqui, mas a flag não ia no
  // corpo do /api/finalize — o worker recebia false e o pacote LC WEB nunca saía.
  const [gerarLcWeb, setGerarLcWeb] = useState(false);
  /* Qual sistema vai no payload. "excel" é o importador genérico; o export de largura fixa do
     SYSMARKET manda "sysmarket" para o job aparecer com o nome dele no log e no relatório de
     migrações, em vez de virar mais um "excel" sem dono. */
  const [sistemaOrigem, setSistemaOrigem] = useState("excel");
  const [ncmPadrao, setNcmPadrao] = useState("");
  /* Qtd. mínima de atacado digitada: vale para as tabelas 2, 3 e 4 que tiverem preço e NÃO
     tiverem coluna própria na planilha. A coluna, quando existe, sempre vence — é o dado do
     cliente. Mesmo desenho do NCM padrão logo acima. */
  const [qtdMinAtacado, setQtdMinAtacado] = useState("");
  const [estados, setEstados]     = useState<Estado[]>([]);
  const [cidades, setCidades]     = useState<Cidade[]>([]);
  const [erro, setErro]           = useState("");

  const [jobId, setJobId]         = useState<string | null>(null);
  const [status, setStatus]       = useState("");
  const [progresso, setProgresso] = useState(0);
  const [total, setTotal]         = useState(0);
  const [logs, setLogs]           = useState<string[]>([]);
  const [downloadUrl, setDownload] = useState<string | null>(null);
  const [enviando, setEnviando]   = useState(false);
  const logRef = useRef<HTMLDivElement>(null);

  const campos    = aba === "receber" ? CAMPOS_RECEBER : aba === "cliente" ? CAMPOS_CLIENTE : CAMPOS_PRODUTO;
  const sinonimos = aba === "receber" ? SINONIMOS_RECEBER : aba === "cliente" ? SINONIMOS_CLIENTE : SINONIMOS_PRODUTO;
  const ds        = aba === "receber" ? dsReceber : aba === "cliente" ? dsCliente : dsProduto;
  const setDs     = aba === "receber" ? setDsReceber : aba === "cliente" ? setDsCliente : setDsProduto;
  const filtro    = aba === "receber" ? filtroReceber : aba === "cliente" ? filtroCliente : filtroProduto;
  const setFiltro = aba === "receber" ? setFiltroReceber : aba === "cliente" ? setFiltroCliente : setFiltroProduto;

  /* Carrega estados no mount e cidades quando a UF (fallback) muda — igual à home. */
  useEffect(() => {
    fetch("/api/estados").then((r) => r.json()).then((d) => { if (Array.isArray(d)) setEstados(d); }).catch(() => {});
  }, []);
  useEffect(() => {
    if (!uf) { setCidades([]); return; }
    let ativo = true;
    fetch(`/api/cidades?uf=${uf}`).then((r) => r.json()).then((d) => { if (ativo && Array.isArray(d)) setCidades(d); }).catch(() => {});
    return () => { ativo = false; };
  }, [uf]);

  async function onFile(e: ChangeEvent<HTMLInputElement>) {
    setErro("");
    const f = e.target.files?.[0];
    if (!f) return;
    try {
      const buf = await f.arrayBuffer();

      // SYSMARKET: export de LARGURA FIXA, não planilha — o SheetJS não lê isto. A origem é
      // windows-1252 (medido: 0xC7 = Ç uma vez por linha, no "PREÇO" da cobrança); ler como
      // UTF-8 estraga todo nome acentuado. O layout é fixo, então o mapeamento já vem pronto
      // e não há passo de mapear — ver lib/sysmarketTxt.ts.
      if (f.name.toLowerCase().endsWith(".txt")) {
        const texto = new TextDecoder("windows-1252").decode(buf);
        if (!ehSysmarketTxt(texto)) {
          setErro("Este .txt não é o export de produtos do SYSMARKET (confiro o cabeçalho e a "
                + "largura da linha). Para outras origens, envie .xlsx, .xls ou .csv.");
          return;
        }
        const { headers, rows, mapping } = lerSysmarketTxt(texto);
        setSistemaOrigem("sysmarket");
        setDs({ fileName: f.name, headers, rows, mapping });
        return;
      }

      const wb = XLSX.read(buf, { type: "array", cellDates: true });
      const ws = wb.Sheets[wb.SheetNames[0]];
      const aoa = XLSX.utils.sheet_to_json<unknown[]>(ws, { header: 1, blankrows: false, defval: "" });
      if (!aoa.length) { setErro("Planilha vazia."); return; }
      const rawHdr = (aoa[0] as unknown[]).map((c) => String(c ?? "").trim());
      const rawBody = aoa.slice(1) as unknown[][];
      const nCols = Math.max(rawHdr.length, ...rawBody.map((r) => r.length), 0);

      // Descarta colunas 100% em branco (cabeçalho vazio E todas as células vazias).
      const manter: number[] = [];
      for (let ci = 0; ci < nCols; ci++) {
        const headerVazio = !(rawHdr[ci] && rawHdr[ci] !== "");
        let dadosVazios = true;
        for (const r of rawBody) { if (String(r[ci] ?? "").trim() !== "") { dadosVazios = false; break; } }
        if (!(headerVazio && dadosVazios)) manter.push(ci);
      }
      const hdr = manter.map((i) => rawHdr[i] ?? "");
      const body = rawBody.map((r) => manter.map((i) => r[i]));
      setDs({ fileName: f.name, headers: hdr, rows: body, mapping: autoMap(hdr, campos, sinonimos) });
    } catch (err) {
      setErro("Não foi possível ler a planilha: " + (err instanceof Error ? err.message : String(err)));
    }
  }

  function cell(row: unknown[], idx: string): string {
    if (idx === "") return "";
    const v = row[Number(idx)];
    if (v == null) return "";
    if (v instanceof Date) {   // datas → ISO yyyy-mm-dd (não perde no envio)
      const y = v.getFullYear(), m = String(v.getMonth() + 1).padStart(2, "0"), d = String(v.getDate()).padStart(2, "0");
      return `${y}-${m}-${d}`;
    }
    return String(v).trim();
  }

  /** Resultado do cálculo (colA op colB) da linha, como string (2 casas); "" se sem cálculo. */
  function calcResultado(f: Filtro, row: unknown[]): string {
    if (!f.calc || f.colA === "" || f.colB === "") return "";
    const a = parseNum(cell(row, f.colA)), b = parseNum(cell(row, f.colB));
    let r = 0;
    if (f.op === "+") r = a + b;
    else if (f.op === "-") r = a - b;
    else if (f.op === "*") r = a * b;
    else if (f.op === "/") r = b !== 0 ? a / b : 0;
    return String(Math.round(r * 100) / 100);
  }

  function regraPassa(rg: Regra, row: unknown[], resultado: string): boolean {
    const a = rg.coluna === "__calc__" ? resultado : cell(row, rg.coluna);
    const b = rg.valor;
    switch (rg.op) {
      case "=":       return norm(a) === norm(b);
      case "!=":      return norm(a) !== norm(b);
      case ">":       return parseNum(a) > parseNum(b);
      case "<":       return parseNum(a) < parseNum(b);
      case ">=":      return parseNum(a) >= parseNum(b);
      case "<=":      return parseNum(a) <= parseNum(b);
      case "contem":  return norm(a).includes(norm(b));
      case "ncontem": return !norm(a).includes(norm(b));
      case "vazio":   return a.trim() === "";
      case "nvazio":  return a.trim() !== "";
      default:        return true;
    }
  }

  /** true se a linha passa no filtro (ou filtro inativo/sem regras). */
  function linhaPassa(f: Filtro, row: unknown[]): boolean {
    if (!f.ativo || f.regras.length === 0) return true;
    const resultado = calcResultado(f, row);
    const res = f.regras.map((rg) => regraPassa(rg, row, resultado));
    return f.comb === "OU" ? res.some(Boolean) : res.every(Boolean);
  }

  function adicionarRegra() { setFiltro((f) => ({ ...f, regras: [...f.regras, { coluna: "", op: ">", valor: "" }] })); }
  function removerRegra(i: number) { setFiltro((f) => ({ ...f, regras: f.regras.filter((_, j) => j !== i) })); }
  function atualizarRegra(i: number, patch: Partial<Regra>) {
    setFiltro((f) => ({ ...f, regras: f.regras.map((r, j) => (j === i ? { ...r, ...patch } : r)) }));
  }

  function construir(dset: Dataset, cmps: Campo[], ent: Entidade, chave: string, f: Filtro): Record<string, string>[] {
    const out: Record<string, string>[] = [];
    for (const row of dset.rows) {
      if (!linhaPassa(f, row)) continue;                    // condições de linha
      const reg: Record<string, string> = {};
      for (const campo of cmps) {
        const val = cell(row, dset.mapping[campo.key] ?? "");
        if (val !== "") reg[campo.key] = val;
      }

      if (ent === "receber") {
        // Só o que o cliente ainda deve
        if (opcRec.somenteAbertas
            && !ehEmAberto(reg["situacao"] ?? "", reg["pagamento"] ?? "")) continue;

        // Vencimento deslocado; emissão da planilha quando existe, do vencimento quando não.
        // O deslocamento de emissão é aplicado UMA vez, nos dois caminhos.
        const venc = paraData(reg["vencimento"] ?? "");
        const vencFinal = venc ? somarDias(venc, opcRec.diasVencimento) : null;
        if (vencFinal) reg["vencimento"] = paraISO(vencFinal);

        const emiPlanilha = paraData(reg["emissao"] ?? "");
        if (emiPlanilha) {
          reg["emissao"] = paraISO(somarDias(emiPlanilha, opcRec.diasEmissao));
        } else if (opcRec.emissaoDoVencimento && vencFinal) {
          reg["emissao"] = paraISO(somarDias(vencFinal, opcRec.diasEmissao));
        }

        // Campos de apoio ficam fora do que vai para o worker
        for (const k of CAMPOS_APOIO_RECEBER) delete reg[k];
      }
      if (f.ativo && f.calc && f.destino) {                 // resultado do cálculo vira o valor do campo destino
        const rc = calcResultado(f, row);
        if (rc !== "") reg[f.destino] = rc;
      }
      if (ent === "produto" && ncmPadrao && !reg["ncm"]) reg["ncm"] = ncmPadrao;
      // Qtd. mínima digitada: só onde a tabela TEM preço e a planilha não trouxe a coluna.
      // Sem o preço, a mínima não significa nada — e o ajuste geral zeraria os dois no fim.
      if (ent === "produto" && qtdMinAtacado) {
        for (const n of ["2", "3", "4"]) {
          if (reg["preco_venda" + n] && !reg["qtd_minima" + n]) reg["qtd_minima" + n] = qtdMinAtacado;
        }
      }
      if ((reg[chave] || "").length > 0) out.push(reg);
    }
    return out;
  }

  async function enviar() {
    setErro("");
    const temProd = dsProduto.rows.length > 0;
    const temCli = dsCliente.rows.length > 0;
    const temRec = dsReceber.rows.length > 0;
    if (!temProd && !temCli && !temRec) { setErro("Envie ao menos uma planilha (produtos, clientes ou contas a receber)."); return; }
    if (temProd && !dsProduto.mapping["nome"]) { setErro("Produtos: mapeie a coluna de NOME (obrigatório)."); return; }
    if (temCli && !dsCliente.mapping["nome"]) { setErro("Clientes: mapeie a coluna de NOME / Razão social (obrigatório)."); return; }
    if (temRec) {
      if (!dsReceber.mapping["valor"]) { setErro("Contas a receber: mapeie a coluna de VALOR (obrigatório)."); return; }
      if (!dsReceber.mapping["cliente_codigo"] && !dsReceber.mapping["cliente_nome"]) {
        setErro("Contas a receber: mapeie o Código OU o Nome do cliente (chave de ligação)."); return;
      }
    }
    if ((temProd || temCli) && !uf) { setErro("Selecione o Estado (UF) — usado como padrão dos clientes e na tributação."); return; }

    const produtos = temProd ? construir(dsProduto, CAMPOS_PRODUTO, "produto", "nome", filtroProduto) : [];
    const clientes = temCli ? construir(dsCliente, CAMPOS_CLIENTE, "cliente", "nome", filtroCliente) : [];
    const receber  = temRec ? construir(dsReceber, CAMPOS_RECEBER, "receber", "valor", filtroReceber) : [];
    if (!produtos.length && !clientes.length && !receber.length) { setErro("Nenhuma linha válida para importar."); return; }

    setEnviando(true);
    setLogs([`[Portal] Preparando ${produtos.length} produto(s), ${clientes.length} cliente(s) e ${receber.length} conta(s) a receber...`]);
    setStatus("PENDENTE"); setProgresso(0); setDownload(null); setJobId(null);

    try {
      const payload = JSON.stringify({ produtos, clientes, receber });
      const blob = new Blob([payload], { type: "application/octet-stream" });
      const uuid = safeUuid();

      // Tamanho da parte e retentativa vêm da lib — o túnel é o mesmo e foi ele que
      // derrubou o upload do HIPER em 17/11/2026 (ver CHUNK_BANCO).
      const CHUNK = CHUNK_PLANILHA;
      const totalChunks = Math.max(1, Math.ceil(blob.size / CHUNK));
      for (let i = 0; i < totalChunks; i++) {
        const part = blob.slice(i * CHUNK, Math.min((i + 1) * CHUNK, blob.size));
        await enviarParte({
          url: urlPesada(`/api/chunk/${uuid}/${i}`),
          parte: part,
          rotulo: `A parte ${i + 1} de ${totalChunks}`,
          onLog: (m) => setLogs((l) => [...l, m]),
        });
      }

      setLogs((l) => [...l, "[Portal] Finalizando e iniciando importação..."]);
      const fin = await fetch(`/api/finalize/${uuid}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          sistema: sistemaOrigem,
          uf,
          cidade,
          regime,
          filename: "planilha.json",
          cnpjDestino: cnpjDestino.replace(/\D/g, ""),
          gerarLcWeb,
        }),
      });
      const data = await fin.json();
      if (!fin.ok || !data.jobId) throw new Error(data.erro || data.error || "Falha ao iniciar o job.");
      setJobId(data.jobId);
    } catch (err) {
      setErro(err instanceof Error ? err.message : String(err));
      setStatus("ERRO");
      setEnviando(false);
    }
  }

  /* Polling do status enquanto houver job ativo. */
  useEffect(() => {
    if (!jobId) return;
    let parar = false;
    const tick = async () => {
      try {
        const r = await fetch(`/api/status/${jobId}`);
        const d = await r.json();
        setStatus(d.status || "");
        setProgresso(d.progresso || 0);
        setTotal(d.total || 0);
        if (Array.isArray(d.logs)) setLogs(d.logs);
        if (d.status === "CONCLUIDO") { setDownload(urlPesada(`/api/download/${jobId}`)); setEnviando(false); parar = true; }
        else if (d.status === "ERRO" || d.status === "CANCELADO") { setEnviando(false); parar = true; }
      } catch { /* tenta de novo */ }
    };
    tick();
    const id = setInterval(() => { if (!parar) tick(); }, 1500);
    return () => clearInterval(id);
  }, [jobId]);

  useEffect(() => {
    if (logRef.current) logRef.current.scrollTop = logRef.current.scrollHeight;
  }, [logs]);

  const preview = ds.rows.slice(0, 5);
  const passamCount = filtro.ativo && filtro.regras.length > 0
    ? ds.rows.filter((r) => linhaPassa(filtro, r)).length : ds.rows.length;

  // Quantos títulos entram, com as opções atuais — o operador vê antes de enviar.
  const colSit = dsReceber.mapping["situacao"] ?? "";
  const colPag = dsReceber.mapping["pagamento"] ?? "";
  const semComoSaber = colSit === "" && colPag === "";
  const abertasCount = dsReceber.rows.filter((r) =>
    ehEmAberto(cell(r, colSit), cell(r, colPag))).length;
  const statusColor = status === "CONCLUIDO" ? C.green : status === "ERRO" || status === "CANCELADO" ? C.red : C.indigo;
  const abas: [Entidade, string, Dataset][] = [
    ["produto", "Produtos", dsProduto],
    ["cliente", "Clientes", dsCliente],
    ["receber", "Contas a Receber", dsReceber],
  ];
  const rotuloAba = aba === "receber" ? "contas a receber" : aba === "cliente" ? "clientes" : "produtos";

  return (
    <main style={{ minHeight: "100vh", background: C.bg1, color: C.text, padding: "28px 32px" }}>
      <div style={{ maxWidth: 1400, margin: "0 auto" }}>
        {/* Cabeçalho */}
        <div style={{ display: "flex", alignItems: "baseline", justifyContent: "space-between", flexWrap: "wrap", gap: 8, marginBottom: 6 }}>
          <h1 style={{ fontSize: 26, fontWeight: 800, background: C.grad, WebkitBackgroundClip: "text", backgroundClip: "text", color: "transparent" }}>
            Importar de Excel
          </h1>
          <a href="/" style={{ fontSize: 12.5, color: C.textDim, textDecoration: "none" }}>← Voltar ao portal</a>
        </div>
        <p style={{ color: C.textMute, marginBottom: 16, fontSize: 13 }}>
          Configure Produtos e/ou Clientes (cada um opcional), trate as colunas e gere um único .sql com os dois.
        </p>

        {/* Abas — cada uma mantém sua própria planilha/mapeamento */}
        <div style={{ display: "inline-flex", gap: 6, marginBottom: 20, background: C.card, border: `1px solid ${C.line}`, borderRadius: 12, padding: 6 }}>
          {abas.map(([k, n, d]) => {
            const on = aba === k;
            return (
              <button key={k} onClick={() => setAba(k)} style={{
                background: on ? "linear-gradient(180deg, rgba(99,102,241,.28), rgba(99,102,241,.10))" : "transparent",
                border: `1px solid ${on ? C.indigo : "transparent"}`,
                color: on ? "#fff" : C.textDim, padding: "8px 22px", borderRadius: 9,
                fontSize: 13, fontWeight: 600, cursor: "pointer",
                boxShadow: on ? "0 0 0 3px rgba(99,102,241,.15)" : "none",
                display: "flex", alignItems: "center", gap: 8,
              }}>
                {n}
                {d.rows.length > 0 && (
                  <span style={{ fontSize: 11, fontWeight: 700, color: C.green }}>✓ {d.rows.length}</span>
                )}
              </button>
            );
          })}
        </div>

        {/* 1. Arquivo (da aba atual) */}
        <section style={cardStyle}>
          <div style={sectionTitle}>1. Planilha de {rotuloAba}</div>
          <label style={{
            display: "inline-flex", alignItems: "center", gap: 10, cursor: "pointer",
            background: "linear-gradient(180deg, rgba(99,102,241,.24), rgba(99,102,241,.08))",
            border: `1px solid ${C.indigo}`, color: "#fff", padding: "10px 16px", borderRadius: 10, fontSize: 13, fontWeight: 600,
          }}>
            📄 Escolher arquivo
            <input type="file" accept=".xlsx,.xls,.csv,.txt" onChange={onFile} style={{ display: "none" }} />
          </label>
          {ds.fileName && (
            <p style={{ marginTop: 12, color: C.textDim, fontSize: 13 }}>
              <b style={{ color: C.text }}>{ds.fileName}</b> — {ds.headers.length} coluna(s), {ds.rows.length} linha(s).
            </p>
          )}
        </section>

        {/* 2. Mapeamento */}
        {ds.headers.length > 0 && (
          <section style={cardStyle}>
            <div style={sectionTitle}>2. Mapeamento coluna → campo do LC</div>
            <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(320px, 1fr))", gap: 14 }}>
              {campos.map((campo) => (
                <div key={campo.key}>
                  <label style={labelStyle}>
                    {campo.label}{campo.req && <span style={{ color: C.red }}> *</span>}
                  </label>
                  <select
                    style={selectStyle}
                    value={ds.mapping[campo.key] ?? ""}
                    onChange={(e) => setDs((m) => ({ ...m, mapping: { ...m.mapping, [campo.key]: e.target.value } }))}
                  >
                    <option value="">— não usar —</option>
                    {ds.headers.map((h, i) => (
                      <option key={i} value={String(i)}>{h || `Coluna ${i + 1}`}</option>
                    ))}
                  </select>
                </div>
              ))}
            </div>
          </section>
        )}

        {/* 2a-bis. Contas a receber: o que entra e como ficam as datas */}
        {aba === "receber" && ds.headers.length > 0 && (
          <section style={cardStyle}>
            <div style={{ ...sectionTitle }}>Contas a receber — o que migrar</div>

            <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 13, cursor: "pointer" }}>
              <input type="checkbox" checked={opcRec.somenteAbertas}
                onChange={(e) => setOpcRec((o) => ({ ...o, somenteAbertas: e.target.checked }))} />
              Migrar somente os títulos <b>em aberto</b>
            </label>
            <p style={{ margin: "6px 0 0", fontSize: 12, color: opcRec.somenteAbertas ? C.green : C.red }}>
              {opcRec.somenteAbertas
                ? `${abertasCount} de ${dsReceber.rows.length} título(s) em aberto entram.`
                : `ATENÇÃO: vão TODOS os ${dsReceber.rows.length} títulos, inclusive os já quitados — ` +
                  `o cliente seria cobrado de novo pelo que já pagou.`}
            </p>
            {opcRec.somenteAbertas && semComoSaber && (
              <p style={{ margin: "6px 0 0", fontSize: 12, color: C.red }}>
                Nenhuma coluna de <b>Situação</b> nem de <b>Data de pagamento</b> foi mapeada, então não há
                como saber o que está quitado — por isso tudo está passando. Mapeie uma das duas no passo
                anterior.
              </p>
            )}

            <div style={{ ...sectionTitle, marginTop: 18, marginBottom: 8 }}>Datas</div>
            <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 13, cursor: "pointer" }}>
              <input type="checkbox" checked={opcRec.emissaoDoVencimento}
                onChange={(e) => setOpcRec((o) => ({ ...o, emissaoDoVencimento: e.target.checked }))} />
              Calcular a <b>emissão</b> a partir do vencimento quando a planilha não tiver a coluna
            </label>

            <div style={{ display: "flex", gap: 18, flexWrap: "wrap", marginTop: 12 }}>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12.5, color: C.textDim }}>
                Deslocar emissão (dias)
                <input type="number" style={{ ...selectStyle, width: 130 }} value={opcRec.diasEmissao}
                  onChange={(e) => setOpcRec((o) => ({ ...o, diasEmissao: Number(e.target.value) || 0 }))} />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12.5, color: C.textDim }}>
                Deslocar vencimento (dias)
                <input type="number" style={{ ...selectStyle, width: 130 }} value={opcRec.diasVencimento}
                  onChange={(e) => setOpcRec((o) => ({ ...o, diasVencimento: Number(e.target.value) || 0 }))} />
              </label>
            </div>
            <p style={{ margin: "8px 0 0", fontSize: 12, color: C.textMute }}>
              Negativo é antes, positivo é depois: <code>-30</code> joga 30 dias para trás,
              <code> 30</code> joga 30 dias para frente. O deslocamento da emissão vale tanto para a
              emissão que vem da planilha quanto para a calculada do vencimento.
            </p>
          </section>
        )}

        {/* 2b. Filtros (opcional, por aba) */}
        {ds.headers.length > 0 && (
          <section style={cardStyle}>
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
              <div style={{ ...sectionTitle, marginBottom: 0 }}>Filtros (opcional)</div>
              <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 12.5, color: C.textDim, cursor: "pointer" }}>
                <input type="checkbox" checked={filtro.ativo} onChange={(e) => setFiltro((f) => ({ ...f, ativo: e.target.checked }))} />
                Ativar filtros desta aba
              </label>
            </div>

            {filtro.ativo && (
              <div style={{ marginTop: 14 }}>
                {/* Cálculo entre 2 colunas */}
                <div style={{ padding: 12, background: C.bg0, borderRadius: 10, border: `1px solid ${C.line}`, marginBottom: 14 }}>
                  <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 12.5, color: C.text, marginBottom: filtro.calc ? 10 : 0, cursor: "pointer" }}>
                    <input type="checkbox" checked={filtro.calc} onChange={(e) => setFiltro((f) => ({ ...f, calc: e.target.checked }))} />
                    Calcular resultado entre 2 colunas
                  </label>
                  {filtro.calc && (
                    <div style={{ display: "flex", flexWrap: "wrap", gap: 8, alignItems: "center" }}>
                      <span style={{ color: C.textDim, fontSize: 12 }}>Resultado =</span>
                      <select style={{ ...selectStyle, width: "auto" }} value={filtro.colA} onChange={(e) => setFiltro((f) => ({ ...f, colA: e.target.value }))}>
                        <option value="">coluna A…</option>
                        {ds.headers.map((h, i) => <option key={i} value={String(i)}>{h || `Col ${i + 1}`}</option>)}
                      </select>
                      <select style={{ ...selectStyle, width: "auto" }} value={filtro.op} onChange={(e) => setFiltro((f) => ({ ...f, op: e.target.value }))}>
                        <option value="-">−</option><option value="+">+</option><option value="*">×</option><option value="/">÷</option>
                      </select>
                      <select style={{ ...selectStyle, width: "auto" }} value={filtro.colB} onChange={(e) => setFiltro((f) => ({ ...f, colB: e.target.value }))}>
                        <option value="">coluna B…</option>
                        {ds.headers.map((h, i) => <option key={i} value={String(i)}>{h || `Col ${i + 1}`}</option>)}
                      </select>
                      <span style={{ color: C.textDim, fontSize: 12 }}>→ salvar em</span>
                      <select style={{ ...selectStyle, width: "auto" }} value={filtro.destino} onChange={(e) => setFiltro((f) => ({ ...f, destino: e.target.value }))}>
                        <option value="">(só usar no filtro)</option>
                        {campos.map((c) => <option key={c.key} value={c.key}>{c.label}</option>)}
                      </select>
                    </div>
                  )}
                </div>

                {/* Condições de linha */}
                <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 10 }}>
                  <span style={{ fontSize: 12.5, color: C.textDim }}>Importar linhas que satisfazem</span>
                  <select style={{ ...selectStyle, width: "auto" }} value={filtro.comb} onChange={(e) => setFiltro((f) => ({ ...f, comb: e.target.value as "E" | "OU" }))}>
                    <option value="E">TODAS as regras</option>
                    <option value="OU">QUALQUER regra</option>
                  </select>
                </div>
                {filtro.regras.map((rg, idx) => (
                  <div key={idx} style={{ display: "flex", flexWrap: "wrap", gap: 8, alignItems: "center", marginBottom: 8 }}>
                    <select style={{ ...selectStyle, width: "auto", minWidth: 180 }} value={rg.coluna} onChange={(e) => atualizarRegra(idx, { coluna: e.target.value })}>
                      <option value="">coluna…</option>
                      {filtro.calc && <option value="__calc__">➤ Resultado do cálculo</option>}
                      {ds.headers.map((h, i) => <option key={i} value={String(i)}>{h || `Col ${i + 1}`}</option>)}
                    </select>
                    <select style={{ ...selectStyle, width: "auto" }} value={rg.op} onChange={(e) => atualizarRegra(idx, { op: e.target.value })}>
                      {OPERADORES.map((o) => <option key={o.k} value={o.k}>{o.n}</option>)}
                    </select>
                    {rg.op !== "vazio" && rg.op !== "nvazio" && (
                      <input style={{ ...selectStyle, width: 160 }} value={rg.valor} onChange={(e) => atualizarRegra(idx, { valor: e.target.value })} placeholder="valor" />
                    )}
                    <button onClick={() => removerRegra(idx)} style={{ background: "transparent", border: `1px solid ${C.line2}`, color: C.textDim, borderRadius: 8, padding: "6px 10px", cursor: "pointer", fontSize: 12 }}>remover</button>
                  </div>
                ))}
                <button onClick={adicionarRegra} style={{ background: C.card2, border: `1px solid ${C.line}`, color: C.text, borderRadius: 8, padding: "7px 14px", cursor: "pointer", fontSize: 12.5, marginTop: 4 }}>+ adicionar regra</button>
                <p style={{ marginTop: 12, fontSize: 12, color: passamCount < ds.rows.length ? C.green : C.textMute }}>
                  {passamCount} de {ds.rows.length} linha(s) passam no filtro.
                </p>
              </div>
            )}
          </section>
        )}

        {/* 3. Prévia */}
        {preview.length > 0 && (
          <section style={cardStyle}>
            <div style={sectionTitle}>Prévia (5 primeiras linhas)</div>
            <div style={{ overflowX: "auto" }}>
              <table style={{ borderCollapse: "collapse", fontSize: 12, width: "100%" }}>
                <thead>
                  <tr>{ds.headers.map((h, i) => (
                    <th key={i} style={{ border: `1px solid ${C.line}`, padding: "6px 10px", textAlign: "left", background: C.card2, color: C.textDim, whiteSpace: "nowrap" }}>
                      {h || `Col ${i + 1}`}
                    </th>
                  ))}</tr>
                </thead>
                <tbody>
                  {preview.map((row, ri) => (
                    <tr key={ri}>{ds.headers.map((_, ci) => (
                      <td key={ci} style={{ border: `1px solid ${C.line}`, padding: "6px 10px", color: C.text, whiteSpace: "nowrap" }}>
                        {cell(row, String(ci))}
                      </td>
                    ))}</tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        )}

        {/* 4. Config (compartilhada) */}
        <section style={cardStyle}>
          <div style={sectionTitle}>Dados da empresa / localização</div>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(240px, 1fr))", gap: 16 }}>
            <div>
              <label style={labelStyle}>Regime (produtos)</label>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
                {[{ k: "SIMPLES", n: "Simples Nacional" }, { k: "NORMAL", n: "Regime Normal" }].map((opt) => {
                  const on = regime === opt.k;
                  return (
                    <div key={opt.k} onClick={() => setRegime(opt.k)} style={{
                      background: on ? "linear-gradient(180deg, rgba(99,102,241,.24), rgba(99,102,241,.08))" : C.bg0,
                      border: `1px solid ${on ? C.indigo : C.line}`,
                      color: on ? "#fff" : C.textDim,
                      padding: "9px 10px", borderRadius: 9, cursor: "pointer", fontSize: 12.5, fontWeight: 500,
                      textAlign: "center", userSelect: "none",
                      boxShadow: on ? "0 0 0 3px rgba(99,102,241,.15)" : "none",
                    }}>{opt.n}</div>
                  );
                })}
              </div>
            </div>
            <div>
              <label style={labelStyle}>Estado (UF) <span style={{ color: C.red }}>*</span></label>
              <select style={selectStyle} value={uf} onChange={(e) => { setUf(e.target.value); setCidade(""); }}>
                <option value="">Selecione…</option>
                {estados.map((e) => <option key={e.uf} value={e.uf}>{e.uf} — {e.nome}</option>)}
              </select>
            </div>
            <div>
              <label style={labelStyle}>Cidade (fallback dos clientes)</label>
              <select style={selectStyle} value={cidade} disabled={!uf} onChange={(e) => setCidade(e.target.value)}>
                <option value="">{uf ? "Selecione…" : "Escolha o estado"}</option>
                {cidades.map((c) => <option key={c.id} value={c.nome}>{c.nome}</option>)}
              </select>
            </div>
            <div>
              <label style={labelStyle}>NCM padrão (produtos)</label>
              <input style={selectStyle} value={ncmPadrao} maxLength={8} placeholder="00000000"
                onChange={(e) => setNcmPadrao(e.target.value.replace(/\D/g, ""))} />
            </div>
            <div>
              <label style={labelStyle}>Qtd. mínima atacado (padrão)</label>
              <input style={selectStyle} type="number" min={0} max={999} step={1} placeholder="0 a 999"
                value={qtdMinAtacado}
                onChange={(e) => {
                  // 0 a 999: acima disso não é quantidade mínima de atacado, é digitação errada.
                  const n = e.target.value.replace(/\D/g, "");
                  setQtdMinAtacado(n === "" ? "" : String(Math.min(999, Number(n))));
                }} />
            </div>
            <div>
              <label style={labelStyle}>CNPJ destino (opcional)</label>
              <input style={selectStyle} value={cnpjDestino} onChange={(e) => setCnpj(e.target.value)} placeholder="00.000.000/0000-00" />
            </div>
            <div>
              <label style={labelStyle}>Saída LC WEB</label>
              <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 13, color: C.text }}>
                <input type="checkbox" checked={gerarLcWeb} onChange={(e) => setGerarLcWeb(e.target.checked)} />
                Gerar também o pacote .rar do LC WEB
              </label>
            </div>
          </div>
          <p style={{ marginTop: 10, color: C.textMute, fontSize: 11.5 }}>
            O Estado/Cidade são o <b>fallback</b> dos clientes: quando a linha não traz cidade/UF (ou não casa),
            o cliente usa esses valores em id_cidade/id_estado e id_cidade2/id_estado2. Também definem a UF da tributação dos produtos.
          </p>
        </section>

        {erro && (
          <p style={{ marginBottom: 16, background: "rgba(239,68,68,.12)", border: `1px solid ${C.red}`, color: "#fca5a5", padding: "10px 14px", borderRadius: 10, fontSize: 13 }}>
            {erro}
          </p>
        )}

        <button onClick={enviar} disabled={enviando} style={{
          background: enviando ? C.line2 : C.grad, border: "none", borderRadius: 10,
          padding: "13px 22px", color: "#fff", fontWeight: 700, fontSize: 14,
          cursor: enviando ? "not-allowed" : "pointer", opacity: enviando ? 0.7 : 1,
        }}>
          {enviando ? "Processando…" : "Gerar .sql"}
        </button>

        {/* 5. Status */}
        {(status || logs.length > 0) && (
          <section style={{ ...cardStyle, marginTop: 18 }}>
            <div style={{ marginBottom: 10, fontWeight: 700, color: statusColor }}>
              Status: {status || "—"} {total > 0 && `(${progresso}/${total})`}
            </div>
            <div ref={logRef} style={{ maxHeight: 300, overflowY: "auto", background: C.bg0, border: `1px solid ${C.line}`, borderRadius: 10, padding: 12, fontFamily: "JetBrains Mono, monospace", fontSize: 12, color: C.textDim, lineHeight: 1.6 }}>
              {logs.map((l, i) => <div key={i}>{l}</div>)}
            </div>
            {downloadUrl && (
              <a href={downloadUrl} style={{ display: "inline-block", marginTop: 14, background: C.green, color: "#04120a", padding: "11px 18px", borderRadius: 10, fontWeight: 700, fontSize: 14, textDecoration: "none" }}>
                ⬇ Baixar TabelasParaImportacao.sql
              </a>
            )}
          </section>
        )}
      </div>
    </main>
  );
}
