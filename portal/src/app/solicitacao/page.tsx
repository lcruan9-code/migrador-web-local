"use client";

import { useState } from "react";
import { RESPOSTA_PADRAO } from "@/lib/respostaPadrao";

interface Solicitacao {
  id: number;
  nomeCliente: string;
  cnpjCliente: string;
  cidadeCliente: string;
  estadoCliente: string;
  regimeEmpresa: string;
  nomeSistemaAntigo: string;
  tipoSistema: string;
  tipoBaseAntiga: string;
  tabelasMigrar: string;
  status: string;
  tipoRecebimentoBase: string;
  linkRecebimentoBase: string;
  isAnexo: boolean;
}

const campoLabels: Array<[keyof Solicitacao, string]> = [
  ["nomeCliente", "Cliente"],
  ["cnpjCliente", "CNPJ"],
  ["cidadeCliente", "Cidade"],
  ["estadoCliente", "UF"],
  ["regimeEmpresa", "Regime"],
  ["nomeSistemaAntigo", "Sistema de origem"],
  ["tipoBaseAntiga", "Banco de origem"],
  ["status", "Status"],
];

export default function SolicitacaoPage() {
  const [id, setId] = useState("");
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState("");
  const [dados, setDados] = useState<Solicitacao | null>(null);

  const [mensagem, setMensagem] = useState(RESPOSTA_PADRAO);
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [postando, setPostando] = useState(false);
  const [resultadoPost, setResultadoPost] = useState("");

  async function puxar() {
    const alvo = id.trim();
    if (!alvo) return;
    setCarregando(true);
    setErro("");
    setDados(null);
    setResultadoPost("");
    try {
      const resp = await fetch(`/api/solicitacao/${encodeURIComponent(alvo)}`);
      const json = await resp.json();
      if (!resp.ok) throw new Error(json.error || `Erro ${resp.status}`);
      setDados(json as Solicitacao);
    } catch (e: unknown) {
      setErro(e instanceof Error ? e.message : "Falha ao puxar a solicitação");
    } finally {
      setCarregando(false);
    }
  }

  async function postar() {
    if (!dados) return;
    setPostando(true);
    setResultadoPost("");
    try {
      const fd = new FormData();
      fd.append("mensagem", mensagem);
      if (arquivo) fd.append("arquivo", arquivo);
      const resp = await fetch(`/api/solicitacao/${dados.id}/mensagem`, { method: "POST", body: fd });
      const json = await resp.json();
      if (!resp.ok) throw new Error(json.error || `Erro ${resp.status}`);
      setResultadoPost("✓ Mensagem postada no chat da solicitação.");
    } catch (e: unknown) {
      setResultadoPost(e instanceof Error ? `✗ ${e.message}` : "✗ Falha ao postar");
    } finally {
      setPostando(false);
    }
  }

  return (
    <main className="mx-auto max-w-3xl p-6">
      <h1 className="text-2xl font-semibold">Puxar solicitação do Portal LC</h1>
      <p className="mt-1 text-sm text-gray-500">
        Digite o ID da solicitação de migração e clique em Puxar.
      </p>

      <div className="mt-4 flex gap-2">
        <input
          type="text"
          inputMode="numeric"
          value={id}
          onChange={(e) => setId(e.target.value)}
          onKeyDown={(e) => e.key === "Enter" && puxar()}
          placeholder="ID da solicitação (ex: 5228)"
          className="flex-1 rounded border border-gray-300 px-3 py-2"
        />
        <button
          onClick={puxar}
          disabled={carregando || !id.trim()}
          className="rounded bg-blue-600 px-4 py-2 font-medium text-white disabled:opacity-50"
        >
          {carregando ? "Puxando…" : "Puxar"}
        </button>
      </div>

      {erro && <p className="mt-3 rounded bg-red-50 p-3 text-sm text-red-700">{erro}</p>}

      {dados && (
        <section className="mt-6 rounded-lg border border-gray-200 p-4">
          <h2 className="text-lg font-medium">Solicitação #{dados.id}</h2>
          <dl className="mt-3 grid grid-cols-1 gap-x-6 gap-y-2 sm:grid-cols-2">
            {campoLabels.map(([chave, label]) => (
              <div key={chave} className="flex flex-col">
                <dt className="text-xs uppercase tracking-wide text-gray-400">{label}</dt>
                <dd className="text-sm text-gray-800">{String(dados[chave]) || "—"}</dd>
              </div>
            ))}
          </dl>

          <div className="mt-4">
            <dt className="text-xs uppercase tracking-wide text-gray-400">Tabelas a migrar</dt>
            <dd className="mt-1 text-sm text-gray-700">{dados.tabelasMigrar || "—"}</dd>
          </div>

          <div className="mt-4 border-t border-gray-100 pt-4">
            <dt className="text-xs uppercase tracking-wide text-gray-400">Base enviada</dt>
            {dados.isAnexo ? (
              <a
                href={`/api/solicitacao/${dados.id}/base`}
                className="mt-1 inline-block rounded bg-green-600 px-4 py-2 text-sm font-medium text-white"
              >
                ⬇ Baixar base anexada
              </a>
            ) : (
              <dd className="mt-1 text-sm">
                Enviada por LINK externo —{" "}
                {dados.linkRecebimentoBase ? (
                  <a
                    href={dados.linkRecebimentoBase}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="text-blue-600 underline"
                  >
                    abrir link
                  </a>
                ) : (
                  "sem link"
                )}{" "}
                (download automático só para anexos nesta versão)
              </dd>
            )}
          </div>
        </section>
      )}

      {dados && (
        <section className="mt-6 rounded-lg border border-gray-200 p-4">
          <h2 className="text-lg font-medium">Postar no chat da solicitação</h2>
          <p className="mt-1 text-xs text-gray-500">
            Anexe o <code>exportacaoTabelas.zip</code> gerado pelo migrador. A resposta padrão já vem preenchida.
          </p>

          <label className="mt-3 block text-sm">
            <span className="text-gray-600">Arquivo de migração (.zip)</span>
            <input
              type="file"
              accept=".zip,.xml"
              onChange={(e) => setArquivo(e.target.files?.[0] ?? null)}
              className="mt-1 block w-full text-sm"
            />
          </label>

          <label className="mt-3 block text-sm">
            <span className="text-gray-600">Mensagem</span>
            <textarea
              value={mensagem}
              onChange={(e) => setMensagem(e.target.value)}
              rows={10}
              className="mt-1 w-full rounded border border-gray-300 p-2 font-mono text-xs"
            />
          </label>

          <button
            onClick={postar}
            disabled={postando || !mensagem.trim()}
            className="mt-3 rounded bg-blue-600 px-4 py-2 font-medium text-white disabled:opacity-50"
          >
            {postando ? "Postando…" : "Postar no chat"}
          </button>

          {resultadoPost && <p className="mt-3 text-sm">{resultadoPost}</p>}
        </section>
      )}
    </main>
  );
}
