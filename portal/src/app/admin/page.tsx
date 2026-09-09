"use client";

import { useCallback, useEffect, useState } from "react";
import "../_assistente/assistente.css";   // design do portal (tudo escopado em .lcw)
import "./admin.css";
import Historico from "./_partes/Historico";
import Painel from "./_partes/Painel";
import PortalApi from "./_partes/PortalApi";
import Relatorios from "./_partes/Relatorios";
import { Metrics } from "./_partes/comum";

/* Portal ADMIN — separado do portal do cliente, protegido pela senha ADMIN_SENHA.
   Segue o mesmo desenho da tela principal (tema claro LC): o CSS do assistente é reaproveitado
   e o específico do admin fica em admin.css, sempre sob o escopo .lcw. */

type Aba = "painel" | "relatorios" | "historico" | "api";

const ABAS: { id: Aba; label: string; desc: string }[] = [
  { id: "painel",     label: "Painel",     desc: "servidor, fila e configurações" },
  { id: "relatorios", label: "Relatórios", desc: "indicadores, gráficos e exportação" },
  { id: "historico",  label: "Histórico",  desc: "logs completos de cada migração" },
  { id: "api",        label: "Portal de API", desc: "tokens e documentação" },
];

export default function Admin() {
  const [senha, setSenha] = useState("");
  const [auth, setAuth] = useState(false);
  const [erro, setErro] = useState("");
  const [aba, setAba] = useState<Aba>("painel");
  const [metrics, setMetrics] = useState<Metrics | null>(null);
  const [online, setOnline] = useState<boolean | null>(null);

  useEffect(() => {
    // Lê a senha salva só após o mount — no SSR não há sessionStorage e ler no render
    // provocaria divergência de hidratação.
    const s = sessionStorage.getItem("lc_admin_senha");
    // eslint-disable-next-line react-hooks/set-state-in-effect
    if (s) { setSenha(s); setAuth(true); }
  }, []);

  const carregarMetrics = useCallback(async (s: string) => {
    try {
      const r = await fetch("/api/metrics", { headers: { "X-Admin-Senha": s } });
      if (r.status === 401) {
        setAuth(false);
        sessionStorage.removeItem("lc_admin_senha");
        setErro("Senha inválida ou sessão expirada.");
        return;
      }
      if (r.ok) { setMetrics(await r.json()); setOnline(true); } else setOnline(false);
    } catch { setOnline(false); }
  }, []);

  useEffect(() => {
    if (!auth || !senha) return;
    // eslint-disable-next-line react-hooks/set-state-in-effect
    carregarMetrics(senha);
    const t = setInterval(() => carregarMetrics(senha), 5000);
    return () => clearInterval(t);
  }, [auth, senha, carregarMetrics]);

  const entrar = async () => {
    setErro("");
    try {
      const r = await fetch("/api/metrics", { headers: { "X-Admin-Senha": senha } });
      if (r.ok) { sessionStorage.setItem("lc_admin_senha", senha); setAuth(true); }
      else setErro(r.status === 502 ? "Worker indisponível — o servidor de migração não respondeu." : "Senha inválida.");
    } catch { setErro("Worker indisponível — o servidor de migração não respondeu."); }
  };

  const sair = () => {
    sessionStorage.removeItem("lc_admin_senha");
    setAuth(false);
    setSenha("");
    setMetrics(null);
  };

  /* ─── Login ─── */
  if (!auth) {
    return (
      <div className="lcw lcw-admin">
        <Marca />
        <div className="login-area">
          <div className="card login">
            <h1>Área administrativa</h1>
            <p>Acesso restrito à equipe de migração. Informe a senha de administrador.</p>
            <input type="password" value={senha} placeholder="Senha admin" autoFocus
              onChange={(e) => setSenha(e.target.value)}
              onKeyDown={(e) => e.key === "Enter" && entrar()} />
            {erro && <div className="alerta erro">{erro}</div>}
            <button className="btn btn-primary" onClick={entrar} disabled={senha === ""}>Entrar</button>
          </div>
        </div>
      </div>
    );
  }

  /* ─── Painel ─── */
  return (
    <div className="lcw lcw-admin">
      <Marca online={online} onSair={sair} />
      <div className="wrap">
        <div className="page-head">
          <h1>Administração do Migrador</h1>
          <p>{ABAS.find((a) => a.id === aba)?.desc} · atualiza a cada 5 segundos</p>
        </div>

        <div className="abas">
          {ABAS.map((a) => (
            <button key={a.id} className={`aba ${aba === a.id ? "on" : ""}`} onClick={() => setAba(a.id)}>
              {a.label}
            </button>
          ))}
        </div>

        {aba === "painel" && <Painel senha={senha} metrics={metrics} />}
        {aba === "relatorios" && <Relatorios senha={senha} />}
        {aba === "historico" && <Historico senha={senha} />}
        {aba === "api" && <PortalApi senha={senha} />}
      </div>
    </div>
  );
}

/** Topbar igual à do portal do cliente, com o selo de admin. */
function Marca({ online, onSair }: { online?: boolean | null; onSair?: () => void }) {
  return (
    <header className="topbar">
      <div className="brand">
        <svg className="logo" viewBox="0 0 40 40" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#F6A21E" />
          <path d="M12 25.5c-2.4 0-4.3-1.9-4.3-4.2 0-2.1 1.5-3.8 3.5-4.1.5-2.7 2.9-4.7 5.7-4.7 2.3 0 4.3 1.3 5.2 3.3.4-.1.8-.2 1.2-.2 2.6 0 4.7 2.1 4.7 4.7s-2.1 4.7-4.7 4.7H12z" fill="#fff" />
          <path d="M27 13.5c1.8-.6 3.4.9 3 2.8-.3 1.6-2 2.9-3.9 2.6.3-2 .5-4 .9-5.4z" fill="#7E4FBC" />
        </svg>
        <div>
          <div className="name">LC<b>sistemas</b></div>
          <div className="sub">Migrador Web · Admin</div>
        </div>
      </div>
      <div className="vdiv" />
      {online === undefined ? null
        : online === null ? <span className="pill">⏳ Verificando servidor…</span>
        : online ? <span className="pill on">● Servidor online</span>
        : <span className="pill off">● Servidor offline</span>}
      <div className="spacer" />
      {onSair && <button className="btn-sm ghost" onClick={onSair}>Sair</button>}
    </header>
  );
}
