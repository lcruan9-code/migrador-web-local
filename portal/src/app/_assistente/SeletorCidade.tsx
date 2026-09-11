"use client";

/**
 * Campo de cidade com busca por digitação.
 *
 * O `<select>` que existia aqui listava as cidades da UF em ordem alfabética — em
 * Minas Gerais são 853. Achar "Nova Lima" significava rolar a lista inteira, e o
 * `<select>` nativo só busca por prefixo, uma tecla de cada vez, sem tolerar
 * acento. Aqui o operador digita e a lista filtra.
 *
 * Duas regras que o `<select>` garantia de graça e que este componente precisa
 * garantir na mão:
 *
 * 1. **Nunca commitar cidade pela metade.** O worker recebe o NOME da cidade
 *    (não o id), e a validação da etapa só checa se o campo está preenchido. Se o
 *    texto digitado virasse o valor, "nova li" seria aceito e migraria assim. Por
 *    isso o que é digitado vive em `busca`, separado do valor commitado, e só uma
 *    escolha explícita (clique ou Enter) commita.
 *
 * 2. **Modo offline continua funcionando.** Quando o worker está fora, a lista
 *    chega vazia e o campo tem de aceitar texto livre — era o comportamento do
 *    `<input>` de fallback. Com a lista vazia este componente escreve direto no
 *    valor, sem dropdown.
 *
 * O texto exibido é derivado (`aberto ? busca : valor`), nunca sincronizado por
 * efeito: `set-state-in-effect` é erro no React Compiler deste projeto.
 */

import { useEffect, useMemo, useRef, useState } from "react";
import { normalizarTexto } from "@/lib/catalogoSistemas";
import type { Cidade } from "@/lib/migracaoApi";

/** Teto de linhas desenhadas. MG tem 853 cidades; 853 botões travam a abertura. */
const MAX_VISIVEL = 50;

type Props = {
  /** Cidades da UF escolhida. Vazia = worker offline; o campo vira texto livre. */
  cidades: Cidade[];
  /** Nome da cidade já commitada (é isto que vai para o worker). */
  valor: string;
  onChange: (nome: string) => void;
  /** Ligado enquanto nenhuma UF foi escolhida. */
  disabled?: boolean;
  /** Só para as mensagens de placeholder. */
  uf: string;
  id?: string;
};

/**
 * Ordena os candidatos: quem começa com o que foi digitado vem antes de quem só
 * contém. Digitando "sao", "SAO PAULO" aparece acima de "BOM JESUS DOS SAO"; sem
 * isso a ordem alfabética enterraria o caso comum.
 */
function filtrar(cidades: Cidade[], termo: string): Cidade[] {
  const t = normalizarTexto(termo);
  if (!t) return cidades;

  const comeca: Cidade[] = [];
  const contem: Cidade[] = [];
  for (const c of cidades) {
    const n = normalizarTexto(c.nome);
    if (n.startsWith(t)) comeca.push(c);
    else if (n.includes(t)) contem.push(c);
  }
  return comeca.concat(contem);
}

export default function SeletorCidade({
  cidades, valor, onChange, disabled, uf, id = "cidade",
}: Props) {
  const [aberto, setAberto] = useState(false);
  const [busca, setBusca] = useState("");
  const [marcado, setMarcado] = useState(0);
  const caixaRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);
  const listaRef = useRef<HTMLDivElement>(null);

  const temLista = cidades.length > 0;
  const achados = useMemo(() => filtrar(cidades, busca), [cidades, busca]);
  const visiveis = achados.slice(0, MAX_VISIVEL);
  const escondidos = achados.length - visiveis.length;

  // Fecha ao clicar fora ou apertar Escape — mesmo padrão do seletor de sistema
  // do /classico. Só registra os listeners enquanto está aberto.
  useEffect(() => {
    if (!aberto) return;
    const foraDaCaixa = (e: MouseEvent) => {
      if (caixaRef.current && !caixaRef.current.contains(e.target as Node)) setAberto(false);
    };
    const tecla = (e: KeyboardEvent) => { if (e.key === "Escape") setAberto(false); };
    document.addEventListener("mousedown", foraDaCaixa);
    document.addEventListener("keydown", tecla);
    return () => {
      document.removeEventListener("mousedown", foraDaCaixa);
      document.removeEventListener("keydown", tecla);
    };
  }, [aberto]);

  /* ── Modo offline: sem lista, o campo é um input comum de texto livre ────── */
  if (!temLista) {
    return (
      <input
        id={id} className="control" value={valor} disabled={disabled}
        placeholder={uf ? "Digite a cidade" : "Escolha a UF primeiro"}
        onChange={(e) => onChange(e.target.value)}
      />
    );
  }

  function abrir() {
    if (disabled) return;
    setBusca("");        // abre mostrando tudo, para quem não sabe o nome exato
    setMarcado(0);
    setAberto(true);
  }

  function escolher(nome: string) {
    onChange(nome);
    setAberto(false);
    setBusca("");
    inputRef.current?.blur();
  }

  /** Rola a linha destacada para dentro da caixa quando se navega pelo teclado. */
  function revelar(indice: number) {
    const linha = listaRef.current?.children[indice] as HTMLElement | undefined;
    linha?.scrollIntoView({ block: "nearest" });
  }

  function aoDigitar(texto: string) {
    setBusca(texto);
    setMarcado(0);
    if (!aberto) setAberto(true);
  }

  function aoTeclar(e: React.KeyboardEvent<HTMLInputElement>) {
    if (!aberto && (e.key === "ArrowDown" || e.key === "Enter")) { abrir(); return; }
    if (e.key === "ArrowDown") {
      e.preventDefault();
      const i = Math.min(marcado + 1, visiveis.length - 1);
      setMarcado(i); revelar(i);
    } else if (e.key === "ArrowUp") {
      e.preventDefault();
      const i = Math.max(marcado - 1, 0);
      setMarcado(i); revelar(i);
    } else if (e.key === "Enter") {
      e.preventDefault();
      // Enter só commita se houver uma linha de fato destacada. Texto digitado
      // que não casou com ninguém não vira cidade (regra 1 do topo do arquivo).
      const alvo = visiveis[marcado];
      if (alvo) escolher(alvo.nome);
    } else if (e.key === "Tab") {
      setAberto(false);   // sair do campo descarta o que foi digitado e volta ao valor
    }
  }

  return (
    <div ref={caixaRef} className="cid-box">
      <input
        ref={inputRef}
        id={id}
        className="control"
        // Fechado mostra a cidade escolhida; aberto mostra o que está sendo buscado.
        // Derivado de propósito: sincronizar por efeito é erro no React Compiler.
        value={aberto ? busca : valor}
        disabled={disabled}
        placeholder={uf ? (valor ? valor : "Digite para buscar a cidade…") : "Escolha a UF primeiro"}
        autoComplete="off"
        role="combobox"
        aria-expanded={aberto}
        aria-controls={`${id}-lista`}
        aria-autocomplete="list"
        onFocus={abrir}
        onClick={abrir}
        onChange={(e) => aoDigitar(e.target.value)}
        onKeyDown={aoTeclar}
      />
      <span className="cid-seta" aria-hidden="true">{aberto ? "▴" : "▾"}</span>

      {aberto && (
        <div className="cid-pop" id={`${id}-lista`} role="listbox">
          {visiveis.length === 0 ? (
            <div className="cid-vazio">
              Nenhuma cidade com “{busca}” em {uf}.
            </div>
          ) : (
            <div ref={listaRef}>
              {visiveis.map((c, i) => (
                <button
                  key={c.id}
                  type="button"
                  role="option"
                  aria-selected={c.nome === valor}
                  className={`cid-item${i === marcado ? " marcado" : ""}${c.nome === valor ? " atual" : ""}`}
                  // mousedown em vez de click: o mousedown do document fecharia a
                  // caixa antes do click disparar, e a escolha se perderia.
                  onMouseDown={(e) => { e.preventDefault(); escolher(c.nome); }}
                  onMouseEnter={() => setMarcado(i)}
                >
                  <span className="cid-nome">{c.nome}</span>
                  {c.nome === valor && <span className="cid-check">✓</span>}
                </button>
              ))}
            </div>
          )}
          {escondidos > 0 && (
            <div className="cid-mais">
              +{escondidos} cidade(s) — continue digitando para refinar
            </div>
          )}
        </div>
      )}
    </div>
  );
}
