/**
 * Leitura das planilhas de CONTAS que o HIPER exporta, para subir junto com o banco.
 *
 * ## Por que existe
 *
 * O backup do Hiper pode chegar **sem o financeiro**. No do COMERCIAL DIAS (16/11/2026, 97,9 MB,
 * gerado no próprio servidor do cliente) as tabelas `documento_receber` e `documento_pagar`
 * vieram com **zero linhas**, enquanto a tela do Hiper mostrava 285 títulos a receber
 * (R$ 21.863,65) e 27 a pagar (R$ 13.936,82). O cadastro veio inteiro — os 44 nomes de cliente
 * do relatório existem, um a um, em `dbo.entidade`. Os títulos moram na nuvem do fabricante.
 *
 * O que o cliente consegue exportar é a planilha da tela. Então o job leva as duas coisas: o
 * banco para o cadastro e a planilha para as contas, ligadas **pelo nome**.
 *
 * ## O layout é fixo, e por isso não há tela de mapeamento
 *
 * O export do Hiper sai sempre com as mesmas colunas, e as duas listas **não** têm a mesma
 * ordem no fim:
 *
 * ```
 * receber: Loja; Cliente; Número; Descrição; Situação; Data de vencimento; Valor; A receber; Recebido
 * pagar:   Loja; Cliente; Número; Descrição; Situação; Data de vencimento; Valor; Pago;      A pagar
 * ```
 *
 * Note o fim invertido. É exatamente por isso que aqui se lê **pelo nome da coluna**, nunca
 * pela posição: mapear por índice colocaria, no pagar, o valor JÁ PAGO no lugar do saldo.
 *
 * ## A coluna do valor é o SALDO, nunca o "Valor"
 *
 * As duas colunas existem e divergem: os 285 títulos somam 21.863,65 de face mas só
 * **19.850,69 a receber** — R$ 2.012,96 já foram recebidos em títulos que continuam abertos
 * (o REC-9: face 2.224,00, recebido 750,00, a receber 1.474,00). Migrar a face cobraria do
 * cliente final o que ele já pagou. Aqui o `valor` que vai para o LC é sempre
 * "A receber" / "A pagar" — e isso fica travado no código, fora do alcance de um clique errado.
 */
import { normalizarTexto } from "@/lib/catalogoSistemas";
import { acharCabecalho, valorCelula } from "@/lib/planilha";

export type TipoConta = "receber" | "pagar";

/** Uma linha já no formato que o worker consome (`ExcelReceberStep`/`ExcelPagarStep`). */
export type LinhaConta = Record<string, string>;

export type LeituraContas = {
  tipo: TipoConta;
  linhas: LinhaConta[];
  /** Soma do saldo das linhas aceitas — é o número que o operador confere contra o Hiper. */
  total: number;
  /** Fora por situação diferente de "Aberta". */
  fechadas: number;
  /** Fora por saldo zerado ou negativo. */
  semSaldo: number;
  avisos: string[];
};

/** Colunas que identificam o export, em qualquer uma das duas listas. */
const COLUNAS_COMUNS = ["loja", "cliente", "numero", "descricao", "situacao",
                        "data de vencimento", "valor"];
/** A coluna do saldo decide se a planilha é de receber ou de pagar. */
const COLUNA_SALDO: Record<TipoConta, string> = { receber: "a receber", pagar: "a pagar" };
/** A coluna do que já foi liquidado — só vai para a observação. */
const COLUNA_LIQUIDADO: Record<TipoConta, string> = { receber: "recebido", pagar: "pago" };
/** O campo do nome da contraparte muda de lado conforme a lista. */
const CAMPO_CONTRAPARTE: Record<TipoConta, string> = {
  receber: "cliente_nome", pagar: "fornecedor_nome",
};

/**
 * As situações que o Hiper chama de "em aberto".
 *
 * <p><b>"Vencida" também é em aberto</b> — é dívida que passou do prazo, não dívida paga. O
 * script do setor filtra exatamente `situação in ('aberta','vencida')`, e deixar a vencida de
 * fora apagaria justamente o título mais antigo, que é o que a loja mais quer cobrar. No
 * relatório do COMERCIAL DIAS as 285 linhas vieram todas como "Aberta", então o defeito não
 * aparecia ali — apareceria no primeiro cliente com título atrasado.
 *
 * <p>O que NÃO entra: quitada, cancelada, estornada. Título pago não vira cobrança no LC
 * (CONTRATO §5).
 */
const SITUACOES_EM_ABERTO = new Set(["aberta", "vencida", "aberto", "vencido"]);

/**
 * Qual das duas listas do Hiper é esta planilha — ou `null` se não for export do Hiper.
 *
 * Exige as colunas comuns MAIS a do saldo do tipo. Uma planilha qualquer com "cliente" e
 * "valor" não passa: sem "loja", "situacao" e "data de vencimento" juntas, não é o export.
 */
export function tipoDasContasHiper(cabecalhos: string[]): TipoConta | null {
  const norm = cabecalhos.map((c) => normalizarTexto(valorCelula(c)));
  const tem = (c: string) => norm.includes(c);
  if (!COLUNAS_COMUNS.every(tem)) return null;
  if (tem(COLUNA_SALDO.receber)) return "receber";
  if (tem(COLUNA_SALDO.pagar)) return "pagar";
  return null;
}

/**
 * Converte a planilha do Hiper nas linhas que o worker grava.
 *
 * @param aoa a planilha como matriz (SheetJS `sheet_to_json(ws, { header: 1 })`)
 */
export function lerContasHiper(aoa: unknown[][]): LeituraContas | null {
  if (!aoa || aoa.length < 2) return null;
  const iCab = acharCabecalho(aoa);
  const cabecalho = (aoa[iCab] ?? []).map((c) => valorCelula(c));
  const tipo = tipoDasContasHiper(cabecalho);
  if (!tipo) return null;

  const norm = cabecalho.map((c) => normalizarTexto(c));
  const idx = (nome: string) => norm.indexOf(nome);
  const iCliente = idx("cliente");
  const iNumero = idx("numero");
  const iDescricao = idx("descricao");
  const iSituacao = idx("situacao");
  const iVencimento = idx("data de vencimento");
  const iSaldo = idx(COLUNA_SALDO[tipo]);
  const iFace = idx("valor");
  const iLiquidado = idx(COLUNA_LIQUIDADO[tipo]);

  const linhas: LinhaConta[] = [];
  const avisos: string[] = [];
  let total = 0, fechadas = 0, semSaldo = 0, remontadas = 0;

  for (let i = iCab + 1; i < aoa.length; i++) {
    // SEM aparar: a remontagem abaixo precisa dos espaços de borda. O `;` que parte a linha é
    // justamente o do `&amp;`, e aparar engoliria o espaço de "C &amp; J", deixando um nome que
    // não casa com o do cadastro.
    const bruta = (aoa[i] ?? []).map((c) => celulaCrua(c));
    if (bruta.every((c) => c.trim() === "")) continue;

    const celulas = alinharLinha(bruta, iVencimento, iCliente);
    if (celulas.remontada) remontadas++;
    const col = (j: number) => (j >= 0 ? (celulas.valores[j] ?? "").trim() : "");

    const situacao = normalizarTexto(col(iSituacao));
    if (situacao && !SITUACOES_EM_ABERTO.has(situacao)) { fechadas++; continue; }

    const saldo = paraNumero(col(iSaldo));
    if (!(saldo > 0)) { semSaldo++; continue; }

    const nome = col(iCliente);
    const numero = col(iNumero);
    const descricao = col(iDescricao);

    const linha: LinhaConta = {
      [CAMPO_CONTRAPARTE[tipo]]: nome,
      documento: numero,
      vencimento: col(iVencimento),
      valor: String(saldo),
      obs: montarObs(descricao, paraNumero(col(iFace)), paraNumero(col(iLiquidado))),
    };
    const parcela = acharParcela(numero, descricao);
    if (parcela) linha.parcela = parcela;

    linhas.push(linha);
    total += saldo;
  }

  if (remontadas > 0) {
    avisos.push(
      `${remontadas} linha(s) tinham ponto-e-vírgula dentro do nome e foram remontadas pelo fim `
      + `da linha. Confira esses nomes — se algum ficar estranho, peça o arquivo em .xlsx, que `
      + `não tem esse problema.`);
  }
  if (fechadas > 0) avisos.push(`${fechadas} título(s) fora: situação diferente de "Aberta".`);
  if (semSaldo > 0) avisos.push(`${semSaldo} título(s) fora: saldo zerado — já liquidados.`);

  return { tipo, linhas, total: arredondar(total), fechadas, semSaldo, avisos };
}

/* ── apoio ──────────────────────────────────────────────────────────────── */

/**
 * O texto da célula preservando os espaços das pontas.
 *
 * `valorCelula` apara — o que é certo em toda leitura de planilha, menos aqui: a linha quebrada
 * pelo `;` só volta ao original se os pedaços mantiverem o espaço que estava na borda do corte.
 * Data e número continuam saindo pelo caminho normal, que é o que normaliza o formato.
 */
function celulaCrua(c: unknown): string {
  return typeof c === "string" ? c : valorCelula(c);
}

/**
 * O `;` dentro de um campo de texto desloca a linha inteira no CSV.
 *
 * Acontece de verdade, e o culpado é o próprio escape: o fornecedor
 * `C &amp; J DISTRIBUIDORA AMAZONIA LTDA` está gravado **assim, escapado, no banco do Hiper**
 * (`dbo.entidade` id 17), e o `;` do `&amp;` conta como separador — o arquivo não usa aspas.
 * A linha sai com um campo a mais e tudo depois do nome anda uma casa.
 *
 * **Não dá para detectar isso contando células.** O SheetJS iguala todas as linhas à largura da
 * planilha, então a linha quebrada e as sãs chegam aqui com o mesmo tamanho — foi assim que, na
 * primeira versão, o título do C &amp; J (R$ 374,95) sumiu calado: o campo "Situação" passou a
 * conter "Nota fiscal #1745414 - (2/2)", que não é "Aberta", e a linha foi descartada como
 * título fechado. O relatório fechou 13.561,87 em vez de 13.936,82.
 *
 * O que delata o deslocamento é a **data de vencimento**: ou ela está na coluna dela, ou a linha
 * andou. Achando a data uma ou duas casas à frente, o que ficou no meio é o nome partido, que
 * volta a ser um só. Quando o `;` estiver na DESCRIÇÃO em vez do nome isto erra — por isso a
 * leitura avisa o operador em vez de remontar calada.
 */
function alinharLinha(bruta: string[], iVencimento: number, iCliente: number):
    { valores: string[]; remontada: boolean } {
  if (iCliente < 0 || iVencimento < 0 || iVencimento <= iCliente) {
    return { valores: bruta, remontada: false };
  }
  if (ehData(bruta[iVencimento])) return { valores: bruta, remontada: false };
  for (let d = 1; d <= 3; d++) {
    if (!ehData(bruta[iVencimento + d])) continue;
    const nome = bruta.slice(iCliente, iCliente + d + 1).join(";");
    return {
      valores: [...bruta.slice(0, iCliente), nome, ...bruta.slice(iCliente + d + 1)],
      remontada: true,
    };
  }
  return { valores: bruta, remontada: false };
}

/** dd/mm/aaaa (como o Hiper exporta) ou aaaa-mm-dd (como o SheetJS devolve uma data de verdade). */
function ehData(v: string | undefined): boolean {
  const s = (v || "").trim();
  return /^\d{1,2}[/-]\d{1,2}[/-]\d{2,4}$/.test(s) || /^\d{4}-\d{2}-\d{2}/.test(s);
}

/**
 * "NFE-29-1-5/10" ou "Nota fiscal #100350 - (6/6)" → "5/10" / "6/6".
 *
 * A origem **não tem coluna de parcela** — conferido nas 22 colunas de `documento_receber` e nas
 * 27 de `documento_pagar`. O número da parcela só existe dentro do texto, e é o que o cliente vê
 * na tela. Sem isto todo título vira "1/1" e quem confere perde a referência.
 */
export function acharParcela(numero: string, descricao: string): string {
  for (const texto of [numero, descricao]) {
    const m = /(\d{1,2})\s*\/\s*(\d{1,2})\s*\)?\s*$/.exec(texto || "");
    if (!m) continue;
    const parcela = `${Number(m[1])}/${Number(m[2])}`;
    if (parcela.length <= 6) return parcela;   // lc_sistemas.receber.parcela é varchar(6)
  }
  return "";
}

/**
 * A observação guarda o que não cabe em campo próprio: a descrição do Hiper e, quando houve
 * liquidação parcial, o valor de face e o quanto já entrou. É esse par que explica, no LC, por
 * que o título vale menos do que a nota.
 */
function montarObs(descricao: string, face: number, liquidado: number): string {
  const partes: string[] = [];
  if (descricao) partes.push(descricao);
  if (liquidado > 0) {
    partes.push(`HIPER: valor original ${moeda(face)}, já liquidado ${moeda(liquidado)}`);
  }
  return partes.join(" · ");
}

/** pt-BR ou en-US, com ou sem milhar — o Hiper exporta "1107.31" e o Excel pode virar "1.107,31". */
export function paraNumero(raw: string): number {
  const v = (raw || "").replace(/[^0-9,.-]/g, "");
  if (!v || v === "-") return 0;
  const temVirg = v.includes(",");
  const temPonto = v.includes(".");
  let n = v;
  if (temVirg && temPonto) {
    n = v.lastIndexOf(",") > v.lastIndexOf(".")
      ? v.replace(/\./g, "").replace(",", ".")
      : v.replace(/,/g, "");
  } else if (temVirg) {
    n = v.replace(",", ".");
  }
  const d = Number(n);
  return Number.isFinite(d) ? d : 0;
}

function arredondar(v: number): number { return Math.round(v * 100) / 100; }

function moeda(v: number): string {
  return v.toLocaleString("pt-BR", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}
