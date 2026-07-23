# -*- coding: utf-8 -*-
"""
Gera o PDF do Roadmap de Segurança — Migrador Web LC Sistemas.

REGRA DE OURO PRA NÃO QUEBRAR A UI DO PDF:
  ▸ NUNCA passe `str` cru pra uma célula de Table.
    ReportLab só faz word-wrap dentro de Paragraph — string crua sai pela borda.
  ▸ Use sempre o helper `P(texto, estilo)` que envolve em Paragraph.
  ▸ Em strings de Paragraph, use markup do ReportLab:
      <b>, <i>, <u>, <font name="Courier" size="9">, <br/>, &amp;
      NÃO use <code> (não existe em ReportLab) — use <font name="Courier">

Saída: roadmap_seguranca_online.pdf
"""
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.units import cm
from reportlab.lib.colors import HexColor, white
from reportlab.lib.enums import TA_JUSTIFY, TA_LEFT, TA_CENTER
from reportlab.platypus import (
    SimpleDocTemplate, Paragraph, Spacer, PageBreak, Table, TableStyle,
    ListFlowable, ListItem,
)

# ── Paleta ───────────────────────────────────────────────────────────────
VIOLET = HexColor("#7c3aed")
INDIGO = HexColor("#6366f1")
CYAN   = HexColor("#22d3ee")
DARK   = HexColor("#1b1736")
LINE   = HexColor("#2a2446")
RED    = HexColor("#ef4444")
GREEN  = HexColor("#16a34a")
AMBER  = HexColor("#f59e0b")
GREY   = HexColor("#4b5563")
LIGHT  = HexColor("#f3f4f6")

# ── Geometria base ───────────────────────────────────────────────────────
PAGE_W, PAGE_H = A4
MARGIN_LR      = 2 * cm
CONTENT_W      = PAGE_W - 2 * MARGIN_LR   # ≈ 17 cm em A4

# ── Estilos ──────────────────────────────────────────────────────────────
styles = getSampleStyleSheet()
H1 = ParagraphStyle("H1", parent=styles["Heading1"],
                    fontSize=20, textColor=VIOLET, spaceAfter=12, spaceBefore=4,
                    leading=24, fontName="Helvetica-Bold")
H2 = ParagraphStyle("H2", parent=styles["Heading2"],
                    fontSize=14, textColor=INDIGO, spaceAfter=8, spaceBefore=14,
                    leading=18, fontName="Helvetica-Bold")
H3 = ParagraphStyle("H3", parent=styles["Heading3"],
                    fontSize=11.5, textColor=DARK, spaceAfter=4, spaceBefore=10,
                    leading=14, fontName="Helvetica-Bold")
BODY  = ParagraphStyle("Body", parent=styles["BodyText"],
                       fontSize=10, leading=14, alignment=TA_JUSTIFY,
                       textColor=HexColor("#1f2937"))
SMALL = ParagraphStyle("Small", parent=BODY, fontSize=8.5, leading=11,
                       textColor=GREY)
COVER_T = ParagraphStyle("CoverT", parent=H1, fontSize=28, alignment=TA_CENTER,
                         textColor=VIOLET, spaceAfter=10, leading=32)
COVER_S = ParagraphStyle("CoverS", parent=BODY, fontSize=12, alignment=TA_CENTER,
                         textColor=GREY, spaceAfter=24)

# Estilos específicos para células de tabela (com word-wrap)
CELL = ParagraphStyle("Cell", parent=BODY, fontSize=9, leading=12,
                      alignment=TA_LEFT, spaceBefore=0, spaceAfter=0)
CELL_HEADER = ParagraphStyle("CellH", parent=CELL,
                             fontName="Helvetica-Bold", textColor=white)
CELL_BANNER_WHITE = ParagraphStyle("CellBW", parent=CELL,
                                    fontName="Helvetica-Bold",
                                    fontSize=10.5, alignment=TA_CENTER,
                                    textColor=white)
CELL_DIAGRAM = ParagraphStyle("CellDg", parent=CELL,
                              alignment=TA_CENTER, fontSize=10.5,
                              fontName="Helvetica-Bold", textColor=white)
CELL_DIAGRAM_ARROW = ParagraphStyle("CellAr", parent=CELL,
                                    alignment=TA_CENTER, fontSize=9,
                                    textColor=GREY)

# ── Helpers ──────────────────────────────────────────────────────────────
def P(text, style=BODY):
    """Envolve string em Paragraph — SEMPRE use isso em células de tabela."""
    return Paragraph(text, style)

def hr():
    """Linha horizontal fina."""
    t = Table([[""]], colWidths=[CONTENT_W], rowHeights=[0.6])
    t.setStyle(TableStyle([("LINEBELOW", (0, 0), (-1, -1), 0.6, LINE)]))
    return t

def callout(title, body, color=AMBER):
    """Caixa de destaque (warning/info/success)."""
    header_p = P(f"<b>{title}</b>",
                 ParagraphStyle("ct", parent=BODY, fontSize=10.5,
                                textColor=white, fontName="Helvetica-Bold"))
    body_p = P(body,
               ParagraphStyle("cb", parent=BODY, fontSize=9.5, leading=13,
                              textColor=HexColor("#1f2937")))
    inner = Table([[header_p], [body_p]], colWidths=[CONTENT_W])
    inner.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), color),
        ("BACKGROUND", (0, 1), (-1, 1), LIGHT),
        ("BOX",        (0, 0), (-1, -1), 0.5, color),
        ("LEFTPADDING",   (0, 0), (-1, -1), 10),
        ("RIGHTPADDING",  (0, 0), (-1, -1), 10),
        ("TOPPADDING",    (0, 0), (-1, -1), 6),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
    ]))
    return inner

def table_risco(rows):
    """
    Tabela de riscos com header colorido e word-wrap garantido.
    `rows` é uma lista de [Risco, Impacto, Onde está hoje] em string —
    converte cada célula em Paragraph para evitar overflow.
    """
    # Larguras somam exatamente CONTENT_W
    col_widths = [4.8 * cm, 3.7 * cm, CONTENT_W - 4.8 * cm - 3.7 * cm]

    header = [
        P("Risco",          CELL_HEADER),
        P("Impacto",        CELL_HEADER),
        P("Onde está hoje", CELL_HEADER),
    ]
    data = [header] + [[P(c, CELL) for c in row] for row in rows]

    t = Table(data, colWidths=col_widths, repeatRows=1)
    t.setStyle(TableStyle([
        ("BACKGROUND",     (0, 0), (-1, 0), DARK),
        ("FONTSIZE",       (0, 0), (-1, -1), 9),
        ("VALIGN",         (0, 0), (-1, -1), "TOP"),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [white, LIGHT]),
        ("GRID",           (0, 0), (-1, -1), 0.3, LINE),
        ("LEFTPADDING",    (0, 0), (-1, -1), 6),
        ("RIGHTPADDING",   (0, 0), (-1, -1), 6),
        ("TOPPADDING",     (0, 0), (-1, -1), 6),
        ("BOTTOMPADDING",  (0, 0), (-1, -1), 6),
    ]))
    return t

def bullets(items, style=BODY):
    """Lista com bullets — items é lista de strings."""
    return ListFlowable(
        [ListItem(P(x, style), leftIndent=4) for x in items],
        bulletType="bullet", leftIndent=14,
    )

def checklist(items):
    """Lista com [ ] no início — funciona em qualquer fonte (sem Unicode)."""
    return ListFlowable(
        [ListItem(P("[&nbsp;&nbsp;] " + x, BODY), leftIndent=4, bulletColor=None)
         for x in items],
        bulletType="bullet",
        start="",          # sem bullet — o "[  ]" já vai no texto
        leftIndent=14,
    )

def fase_block(titulo, cor, etapas):
    """Cabeçalho colorido + bullets da fase."""
    title_table = Table(
        [[P(f"<b>{titulo}</b>",
            ParagraphStyle("bt", parent=BODY, fontSize=11.5,
                           textColor=white, fontName="Helvetica-Bold"))]],
        colWidths=[CONTENT_W],
    )
    title_table.setStyle(TableStyle([
        ("BACKGROUND",    (0, 0), (-1, -1), cor),
        ("LEFTPADDING",   (0, 0), (-1, -1), 10),
        ("RIGHTPADDING",  (0, 0), (-1, -1), 10),
        ("TOPPADDING",    (0, 0), (-1, -1), 5),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 5),
    ]))
    return [title_table, Spacer(1, 4), bullets(etapas), Spacer(1, 10)]

def diagrama():
    """Diagrama de arquitetura em camadas (uma coluna, linhas alternadas)."""
    rows = [
        ("Internet",                                       DARK),
        ("↓ HTTPS 443",                                     None),
        ("NGINX (TLS, WAF, rate limit)",                   VIOLET),
        ("↓ HTTP 3000 (localhost)",                         None),
        ("Next.js (proxy + auth)",                         INDIGO),
        ("↓ HTTP 8080 (127.0.0.1)",                         None),
        ("Worker Java (jobs de migração)",                 CYAN),
        ("↓",                                               None),
        ("H2 / MySQL staging + Firebird embarcado",        GREEN),
    ]
    data, styles_rows = [], []
    for i, (txt, bg) in enumerate(rows):
        if bg is None:
            data.append([P(txt, CELL_DIAGRAM_ARROW)])
        else:
            data.append([P(txt, CELL_DIAGRAM)])
            styles_rows.append(("BACKGROUND", (0, i), (-1, i), bg))

    t = Table(data, colWidths=[12 * cm])
    style = [
        ("ALIGN",         (0, 0), (-1, -1), "CENTER"),
        ("LEFTPADDING",   (0, 0), (-1, -1), 8),
        ("RIGHTPADDING",  (0, 0), (-1, -1), 8),
        ("TOPPADDING",    (0, 0), (-1, -1), 6),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
        ("BOX",           (0, 0), (-1, -1), 0.4, LINE),
    ] + styles_rows
    t.setStyle(TableStyle(style))
    return t

# Atalho para texto monospaced em Paragraph (substituiu o falso <code>)
def code(txt):
    """Inline-code em Paragraph. Use code('foo') dentro de f-strings."""
    return f'<font name="Courier" size="9">{txt}</font>'

# ── Conteúdo ─────────────────────────────────────────────────────────────
story = []

# ── CAPA ────────────────────────────────────────────────────────────────
story.append(Spacer(1, 6 * cm))
story.append(P("Roadmap de Segurança", COVER_T))
story.append(P("Migrador Web LC Sistemas — Migração para Servidor Online", COVER_S))
story.append(Spacer(1, 1 * cm))

cover_inner = P(
    "<b>Status atual</b><br/>"
    "Ambiente de testes em rede interna isolada<br/>"
    "(LAN privada · sem exposição pública)",
    ParagraphStyle("cv", parent=BODY, fontSize=10, leading=14,
                   alignment=TA_CENTER, textColor=DARK),
)
cover_box = Table([[cover_inner]], colWidths=[12 * cm])
cover_box.setStyle(TableStyle([
    ("BACKGROUND",    (0, 0), (-1, -1), LIGHT),
    ("BOX",           (0, 0), (-1, -1), 0.8, VIOLET),
    ("ALIGN",         (0, 0), (-1, -1), "CENTER"),
    ("LEFTPADDING",   (0, 0), (-1, -1), 16),
    ("RIGHTPADDING",  (0, 0), (-1, -1), 16),
    ("TOPPADDING",    (0, 0), (-1, -1), 12),
    ("BOTTOMPADDING", (0, 0), (-1, -1), 12),
]))
story.append(cover_box)
story.append(Spacer(1, 4 * cm))
story.append(P(
    "Documento de referência · uso interno LC Sistemas<br/>"
    "Nenhuma alteração de código necessária nesta fase",
    ParagraphStyle("ft", parent=SMALL, alignment=TA_CENTER),
))
story.append(PageBreak())

# ── 1. CONTEXTO ──────────────────────────────────────────────────────────
story.append(P("1. Contexto atual e ponto de partida", H1))
story.append(hr())
story.append(Spacer(1, 6))
story.append(P(
    "O Migrador Web LC Sistemas é composto por dois processos rodando na mesma "
    "máquina: o <b>Portal Next.js</b> (porta 3000) que serve a interface web, "
    "e o <b>Worker Java</b> (porta 8080) que executa as migrações de banco. "
    "Hoje o sistema opera em uma rede LAN interna, atrás do firewall da empresa, "
    "sem qualquer roteamento externo. Esta condição cria uma camada natural de "
    "proteção que <i>desaparece completamente</i> ao colocar o servidor online."
))
story.append(Spacer(1, 8))
story.append(P("Decisões já tomadas na fase atual:", H3))
story.append(bullets([
    f"Todo tráfego do browser passa pelo proxy Next.js (rotas {code('/api/*')}); "
    f"o worker Java na porta 8080 não precisa mais ser exposto.",
    f"O acesso de rede usa {code('0.0.0.0')} + {code('allowedDevOrigins')} apenas "
    f"porque é dev local — <b>esta configuração não deve ir para produção</b>.",
    "Upload em chunks (50 MB) e timeouts configurados em cada rota proxy.",
    f"Worker e portal compartilham a mesma máquina, comunicando-se por "
    f"{code('127.0.0.1')}.",
]))
story.append(Spacer(1, 12))
story.append(callout(
    "Importante",
    "Este documento descreve o caminho conceitual da rede interna para uma "
    "implantação online segura. Nenhuma instrução aqui requer mudança de código "
    "imediata — o objetivo é apenas alinhar os próximos passos.",
    color=AMBER,
))
story.append(PageBreak())

# ── 2. RISCOS ────────────────────────────────────────────────────────────
story.append(P("2. Principais riscos ao expor o servidor à internet", H1))
story.append(hr())
story.append(Spacer(1, 6))
story.append(P(
    "A configuração atual foi otimizada para uma rede confiável. Ao mover para "
    "um servidor online (VPS, cloud, etc.) sem ajustes, os seguintes vetores "
    "de ataque ficam expostos:"
))
story.append(Spacer(1, 8))

riscos = [
    ["Worker Java sem autenticação",
     "Acesso irrestrito",
     "Porta 8080 hoje aceita qualquer chamada sem token; em LAN é tolerável, "
     "em internet é crítico."],
    ["Sem HTTPS / TLS",
     "Interceptação",
     "HTTP cleartext expõe arquivos .FDB e credenciais durante o upload."],
    ["Banco origem trafega em claro",
     "Vazamento de dados",
     "Arquivos .FDB/.FBK contêm dados fiscais sensíveis (CPF, CNPJ, valores)."],
    ["Upload sem limite por sessão",
     "Esgotamento de disco",
     "Atacante pode encher o disco enviando arquivos de 80+ MB repetidamente."],
    ["Sem rate limit / WAF",
     "DoS / brute force",
     "Qualquer endpoint pode ser martelado sem bloqueio (status, processar, "
     "finalize)."],
    ["CORS amplo em dev",
     "CSRF",
     f"{code('allowedDevOrigins')} em produção viraria {code('cors: *')} "
     "indevido."],
    ["Logs com dados sensíveis",
     "Exposição de PII",
     "Stack traces e logs do worker podem conter nomes de clientes / valores."],
    ["Java worker em porta TCP aberta",
     "Pivot lateral",
     "Se a porta 8080 escapar do firewall, vira backdoor direto ao JVM."],
    ["Sem isolamento de jobs",
     "Concorrência insegura",
     "Sem fila/locking, dois uploads simultâneos podem corromper o estado do "
     "migrador."],
    ["Sem atualização automática",
     "CVEs acumulando",
     "Node.js, JDK, Jaybird e drivers precisam de patch contínuo."],
]
story.append(table_risco(riscos))
story.append(PageBreak())

# ── 3. CHECKLIST ─────────────────────────────────────────────────────────
story.append(P("3. Checklist antes de subir online", H1))
story.append(hr())
story.append(Spacer(1, 6))
story.append(P(
    "Itens organizados em três blocos: <b>infraestrutura</b>, <b>aplicação</b> "
    "e <b>operação</b>. Cada item deve estar marcado antes de abrir a porta 443 "
    "ao público."
))
story.append(Spacer(1, 10))

# 3.1
story.append(P("3.1 Infraestrutura", H2))
story.append(checklist([
    "Servidor em VPS / cloud confiável (DigitalOcean, AWS, Azure) — não a "
    "máquina pessoal.",
    "Sistema operacional Linux atualizado (Ubuntu LTS, Debian stable ou Alpine).",
    f"Usuário não-root para rodar a aplicação; {code('sudo')} sob demanda.",
    "Firewall UFW/iptables liberando apenas 22 (SSH), 80 e 443.",
    "Porta 22 com chave SSH (não senha) e fail2ban ativo.",
    "SSL/TLS via Let's Encrypt (certbot) renovando automaticamente.",
    "Reverse proxy (NGINX ou Caddy) na frente do Next.js — TLS termina aqui.",
    f"Worker Java escuta apenas em {code('127.0.0.1:8080')} — nunca em "
    f"{code('0.0.0.0')}.",
    "DNS apontando para o servidor com registro A + AAAA (se IPv6).",
    "Backup automatizado do diretório de jobs (S3, B2, ou cron + rsync remoto).",
]))

# 3.2
story.append(P("3.2 Aplicação", H2))
story.append(checklist([
    f"Build do Next.js em modo produção ({code('npm run build')} + "
    f"{code('npm start')}), nunca {code('npm run dev')}.",
    f"Remover {code('allowedDevOrigins')} e {code('--hostname 0.0.0.0')} do bat "
    "de produção.",
    "Worker Java atrás de autenticação: token JWT, API key ou OAuth básico.",
    f"Variáveis sensíveis em {code('.env')} com permissão 600, fora do Git.",
    f"CORS configurado com origem exata (ex.: {code('https://migrador.empresa.com.br')}).",
    f"Cabeçalhos de segurança: {code('HSTS')}, {code('X-Frame-Options')}, "
    f"{code('Content-Security-Policy')}.",
    f"Rate limit por IP em {code('/api/processar')} e {code('/api/chunk/*')} "
    "(ex.: 5 uploads/min).",
    f"Validação de extensão e magic bytes no upload (apenas {code('.fdb')} / "
    f"{code('.fbk')} reais).",
    "Limite máximo de tamanho por arquivo (ex.: 2 GB) configurado no NGINX "
    "<i>e</i> no worker.",
    "Limpeza automática de arquivos de jobs antigos (cron diário removendo "
    "&gt; 24h).",
    "Logs sem dados sensíveis: redação de CPF/CNPJ antes de gravar.",
    "Health endpoint protegido ou em rota não pública.",
]))

# 3.3
story.append(P("3.3 Operação contínua", H2))
story.append(checklist([
    "Monitoramento ativo: Uptime Robot, Better Stack ou Grafana Cloud.",
    "Alerta de disco cheio, CPU &gt; 90%, processo morto.",
    f"Logs centralizados (Loki, Datadog, ou pelo menos rotacionados com "
    f"{code('logrotate')}).",
    f"Atualização semanal de pacotes ({code('apt upgrade')} + auto-restart "
    "agendado).",
    "Plano de resposta a incidente documentado (contato, isolamento, rollback).",
    "Auditoria mensal: quem acessou? quais migrações foram feitas?",
    "Política de retenção de arquivos (ex.: deletar .FDB de upload após X dias).",
    "Termo de responsabilidade do cliente sobre os dados enviados.",
]))
story.append(PageBreak())

# ── 4. ARQUITETURA ───────────────────────────────────────────────────────
story.append(P("4. Arquitetura recomendada para produção", H1))
story.append(hr())
story.append(Spacer(1, 8))
story.append(P(
    "A topologia abaixo isola o worker Java atrás do Next.js e do NGINX, "
    "expondo apenas a porta 443 ao mundo:"
))
story.append(Spacer(1, 10))
story.append(diagrama())
story.append(Spacer(1, 14))
story.append(P("Principais decisões do diagrama:", H3))
story.append(bullets([
    "<b>TLS termina no NGINX</b>: o resto do tráfego é HTTP local, mais "
    "simples de operar.",
    f"<b>Next.js permanece o único cliente do worker</b>: a porta 8080 só "
    f"recebe conexões de {code('127.0.0.1')}, eliminando a superfície externa "
    "do JVM.",
    f"<b>Autenticação no Next.js</b>: middleware de sessão antes das rotas "
    f"{code('/api/*')} (NextAuth ou JWT próprio).",
    "<b>Rate limiting no NGINX</b>: limita req/s por IP antes mesmo de chegar "
    "ao Next.",
    "<b>WAF / fail2ban</b>: regras genéricas contra SQL injection, path "
    "traversal, bots.",
]))
story.append(PageBreak())

# ── 5. PLANO EM FASES ────────────────────────────────────────────────────
story.append(P("5. Plano sugerido em 4 fases", H1))
story.append(hr())
story.append(Spacer(1, 8))

fases = [
    ("Fase 1 — Hardening local (1–2 dias)", VIOLET, [
        "Build do Next em modo produção e remoção dos flags de dev.",
        f"Worker Java passa a vincular apenas em {code('127.0.0.1:8080')}.",
        f"Variáveis de ambiente movidas para {code('.env')} seguro.",
        "Adicionar autenticação simples (API key) no worker.",
        "Validação de upload (magic bytes + tamanho máximo).",
    ]),
    ("Fase 2 — Servidor provisionado (1 dia)", INDIGO, [
        "Criar VPS com Ubuntu LTS atualizado.",
        "Configurar SSH com chave + fail2ban + UFW.",
        "Instalar Node.js 20+, JDK 17+, NGINX, certbot.",
        "Apontar DNS (subdomínio + registro A).",
        "Provisionar Let's Encrypt para o domínio.",
    ]),
    ("Fase 3 — Deploy assistido (1 dia)", CYAN, [
        "Copiar build do Next + classes do worker para o servidor.",
        "Configurar systemd unit para o worker Java (auto-restart).",
        "Configurar systemd unit para o Next.js em modo produção.",
        f"NGINX com {code('proxy_pass')} para {code('localhost:3000')} + "
        "headers de segurança.",
        "Teste interno: acesso via HTTPS + upload de arquivo pequeno.",
    ]),
    ("Fase 4 — Operação (contínuo)", GREEN, [
        "Ativar monitoramento (Uptime Robot ou similar).",
        "Configurar backup automático do diretório de jobs.",
        "Definir janela semanal de patching.",
        "Documentar runbook: como reiniciar serviços, ver logs, isolar incidente.",
        f"Revisão trimestral de dependências ({code('npm audit')}, Snyk, OWASP).",
    ]),
]
for titulo, cor, etapas in fases:
    for fl in fase_block(titulo, cor, etapas):
        story.append(fl)

story.append(PageBreak())

# ── 6. RESUMO EXECUTIVO ──────────────────────────────────────────────────
story.append(P("6. Resumo executivo", H1))
story.append(hr())
story.append(Spacer(1, 8))
story.append(callout(
    "Mensagem-chave",
    "A configuração atual está adequada para um <b>ambiente de laboratório "
    "interno</b>. Antes de qualquer exposição externa, o servidor precisa de "
    f"TLS, autenticação no worker, isolamento do JVM em {code('127.0.0.1')}, "
    "rate limit, e remoção de todos os flags de desenvolvimento. Estimativa: "
    "4–5 dias úteis de trabalho focado para sair do dev seguro e chegar a uma "
    "produção mínima segura.",
    color=VIOLET,
))
story.append(Spacer(1, 14))
story.append(P("Princípios que guiam todo o roadmap:", H3))
story.append(bullets([
    "<b>Mínimo privilégio</b>: o worker só fala com quem precisa (Next.js "
    "local).",
    "<b>Defesa em profundidade</b>: NGINX + Next.js + worker, cada camada "
    "filtra algo.",
    "<b>Falha segura</b>: timeouts, limites, alertas — sistema cai para "
    "fechado, não aberto.",
    "<b>Visibilidade</b>: tudo o que acontece é logado e monitorado.",
    "<b>Atualização contínua</b>: dependências, SO, certificados — todos "
    "com calendário.",
]))
story.append(Spacer(1, 18))
story.append(hr())
story.append(Spacer(1, 6))
story.append(P(
    "Documento elaborado para o projeto Migrador Web LC Sistemas.<br/>"
    "Versão 1.1 · Uso interno · Nenhuma alteração de código foi solicitada "
    "nesta fase.",
    ParagraphStyle("ft", parent=SMALL, alignment=TA_CENTER),
))

# ── Build ────────────────────────────────────────────────────────────────
OUT = "roadmap_seguranca_online.pdf"
doc = SimpleDocTemplate(
    OUT, pagesize=A4,
    leftMargin=MARGIN_LR, rightMargin=MARGIN_LR,
    topMargin=1.5 * cm, bottomMargin=1.5 * cm,
    title="Roadmap de Segurança — Migrador Web LC",
    author="LC Sistemas",
)
doc.build(story)
print(f"OK: {OUT}")
