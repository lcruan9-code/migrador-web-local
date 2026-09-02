# -*- coding: utf-8 -*-
"""
Varre a pasta de scripts de migracao (SOMENTE LEITURA) e monta um catalogo com,
para cada sistema: banco de origem, cobertura por grupo de dados, evidencias,
data do script mais novo e se o sistema ja esta implementado no worker.

Saida: catalogo_scripts.json + resumo no stdout.
"""
import io, json, os, re, time
from collections import Counter

RAIZ = r"D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script"
AQUI = os.path.dirname(os.path.abspath(__file__))
SAIDA = os.path.join(AQUI, "catalogo_scripts.json")
CATALOGO_PORTAL = r"C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\portal\src\lib\catalogoSistemas.ts"

IGNORAR = {"## BANCO MIGRAÇÃO ##", "## IMAGENS ##", "## SCRIPTS ##"}

GRUPO_POR_TABELA = {
    "produto": "produto", "unidade": "produto", "categoria": "produto",
    "subcategoria": "produto", "fabricante": "produto", "cst": "produto",
    "ncm": "produto", "cest": "produto", "grupotributacao": "produto",
    "fornecedor": "fornecedores",
    "cliente": "cliente",
    "estoquesaldo": "estoque", "ajusteestoque": "estoque",
    "receber": "receber",
    "pagar": "pagar",
}
GRUPOS = ["produto", "fornecedores", "cliente", "estoque", "receber", "pagar"]

RE_DESTINO = re.compile(r"into\s+`?lc_sistemas`?\s*\.\s*`?([a-z_]+)`?", re.I)
RE_ORIGEM = re.compile(r"from\s+`?([a-z][a-z0-9_]{2,})`?\s*\.\s*`?[a-z0-9_]+`?", re.I)
# colunas do insert de produto — o estoque do sistema entra como COLUNA daqui
RE_COLS_PRODUTO = re.compile(r"into\s+`?lc_sistemas`?\s*\.\s*`?produto`?\s*\(([^)]{0,3000})\)", re.I)
RE_ENGINE_RAR = re.compile(r"MIGRA..O\s*-\s*([A-Z0-9 ._]+?)\s*-\s", re.I)

ENGINES_NOME = [
    ("FIREBIRD", "firebird"), ("INTERBASE", "firebird"),
    ("POSTGRESQL", "postgres"), ("POSTGRES", "postgres"),
    ("SQL SERVER", "sqlserver"), ("SQLSERVER", "sqlserver"), ("MSSQL", "sqlserver"),
    ("MYSQL", "mysql"), ("MARIADB", "mysql"),
    ("ACCESS", "access"), ("SQLITE", "sqlite"), ("ORACLE", "oracle"),
    ("PARADOX", "paradox"), ("DBF", "dbf"), ("MONGODB", "mongo"), ("MONGO", "mongo"),
    ("EXCEL", "excel"), ("CSV", "excel"), ("TXT", "texto"),
]
# pistas tecnicas dentro do script (mais confiaveis que citar o nome do banco)
PISTAS_TEXTO = [
    (r"\.fdb\b|\.gdb\b|firebirdsql|jdbc:firebird", "firebird"),
    (r"\.mdb\b|\.accdb\b|msaccess", "access"),
    (r"\.bak\b|\.mdf\b|jdbc:sqlserver|dbo\.", "sqlserver"),
    (r"pg_dump|pg_restore|\.backup\b|jdbc:postgresql", "postgres"),
    (r"\.dbf\b", "dbf"),
    (r"\.db3\b|sqlite", "sqlite"),
]


def ler(caminho, limite=4 * 1024 * 1024):
    try:
        with open(caminho, "rb") as f:
            bruto = f.read(limite)
    except OSError:
        return ""
    for cod in ("utf-8-sig", "utf-8", "cp1252", "latin-1"):
        try:
            return bruto.decode(cod)
        except UnicodeDecodeError:
            continue
    return bruto.decode("latin-1", "replace")


def engine_do_pacote(nome):
    """Le o engine do nome do .rar: 'MIGRACAO - FIREBIRD - SISTEMA - CLIENTE.rar'."""
    m = RE_ENGINE_RAR.search(nome)
    alvo = (m.group(1) if m else nome).strip().upper()
    for chave, valor in ENGINES_NOME:
        if chave in alvo:
            return valor
    return None


def normalizar(s):
    s = s.upper().replace("_", " ")
    s = re.sub(r"[^A-Z0-9 ]", " ", s)
    return re.sub(r"\s+", " ", s).strip()


def nomes_do_folder(pasta):
    partes = re.split(r"\s+(?:ou|OU|Ou)\s+|\s*/\s*", pasta)
    return [p.strip() for p in partes if p.strip()]


def implementados():
    """Sistemas que JA existem no worker (contrato) — para nao duplicar/ofuscar."""
    txt = ler(CATALOGO_PORTAL)
    out = {}
    for value, label in re.findall(r'\{\s*value:\s*"([^"]+)",[^}]*?label:\s*"([^"]+)"', txt):
        out[value] = label
    return out


def scan(impl):
    idx_impl = {}
    for value, label in impl.items():
        idx_impl[normalizar(value)] = value
        idx_impl[normalizar(label)] = value
        for parte in re.split(r"[/—-]", label):
            if len(parte.strip()) >= 3:
                idx_impl.setdefault(normalizar(parte), value)

    sistemas = []
    for pasta in sorted(os.listdir(RAIZ)):
        caminho = os.path.join(RAIZ, pasta)
        if not os.path.isdir(caminho) or pasta in IGNORAR:
            continue

        tabelas, schemas = Counter(), Counter()
        eng_pacote, eng_texto = Counter(), Counter()
        scripts, rars, projetos = [], [], []
        mtime_max = 0
        tem_estoque = False

        for base, _d, arqs in os.walk(caminho):
            for a in arqs:
                full = os.path.join(base, a)
                rel = os.path.relpath(full, caminho)
                ext = os.path.splitext(a)[1].lower()
                try:
                    st = os.stat(full)
                except OSError:
                    continue

                if ext in (".txt", ".sql"):
                    scripts.append(rel)
                    mtime_max = max(mtime_max, int(st.st_mtime))
                    txt = ler(full)
                    for t in RE_DESTINO.findall(txt):
                        tabelas[t.lower()] += 1
                    for cols in RE_COLS_PRODUTO.findall(txt):
                        campos = {c.strip().strip("`").lower() for c in cols.split(",")}
                        if "estoque" in campos:
                            tem_estoque = True
                    for sc in RE_ORIGEM.findall(txt):
                        s = sc.lower()
                        if s not in ("lc_sistemas", "information_schema", "mysql", "dual"):
                            schemas[s] += 1
                    for padrao, valor in PISTAS_TEXTO:
                        if re.search(padrao, txt, re.I):
                            eng_texto[valor] += 1
                elif ext in (".rar", ".zip", ".7z"):
                    rars.append(rel)
                    e = engine_do_pacote(a)
                    if e:
                        eng_pacote[e] += 1
                elif ext in (".fcs", ".fcpx"):
                    projetos.append(rel)

        cobertos = {GRUPO_POR_TABELA[t] for t in tabelas if t in GRUPO_POR_TABELA}
        if tem_estoque and "produto" in cobertos:
            cobertos.add("estoque")
        cobertos = [g for g in GRUPOS if g in cobertos]
        faltando = [g for g in GRUPOS if g not in cobertos]

        if not scripts:
            situacao = "sem_script"
        elif not cobertos:
            situacao = "script_sem_destino"
        elif not faltando:
            situacao = "completo"
        elif cobertos == ["produto"] or cobertos == ["produto", "estoque"]:
            situacao = "so_produto"
        else:
            situacao = "parcial"

        engine = (eng_pacote.most_common(1)[0][0] if eng_pacote
                  else eng_texto.most_common(1)[0][0] if eng_texto else None)

        nomes = nomes_do_folder(pasta)
        ja_no_worker = None
        for n in nomes:
            if normalizar(n) in idx_impl:
                ja_no_worker = idx_impl[normalizar(n)]
                break

        sistemas.append({
            "pasta": pasta,
            "nomes": nomes,
            "engine": engine,
            "engine_pacote": dict(eng_pacote.most_common(3)),
            "engine_texto": dict(eng_texto.most_common(3)),
            "schema_origem": schemas.most_common(1)[0][0] if schemas else None,
            "cobertura": cobertos,
            "faltando": faltando,
            "situacao": situacao,
            "tem_estoque_no_produto": tem_estoque,
            "tabelas_destino": dict(tabelas.most_common()),
            "qtd_scripts": len(scripts),
            "qtd_migracoes_feitas": len(rars),
            "qtd_projetos_fullconvert": len(projetos),
            "scripts": scripts[:12],
            "atualizado_em": mtime_max,
            "ano_script": time.strftime("%Y", time.localtime(mtime_max)) if mtime_max else None,
            "ja_no_worker": ja_no_worker,
        })
    return sistemas


def main():
    impl = implementados()
    sistemas = scan(impl)
    with io.open(SAIDA, "w", encoding="utf-8") as f:
        json.dump(sistemas, f, ensure_ascii=False, indent=1)

    print("sistemas no catalogo:", len(sistemas), "| implementados no worker:", len(impl))

    print("\n-- situacao --")
    for k, v in Counter(s["situacao"] for s in sistemas).most_common():
        print("  %-20s %d" % (k, v))

    print("\n-- banco de origem --")
    for k, v in Counter(str(s["engine"]) for s in sistemas).most_common():
        print("  %-12s %d" % (k, v))

    print("\n-- cobertura por grupo --")
    for g in GRUPOS:
        print("  %-14s %d" % (g, sum(1 for s in sistemas if g in s["cobertura"])))

    print("\n-- ano do script mais novo --")
    for k, v in sorted(Counter(str(s["ano_script"]) for s in sistemas).items()):
        print("  %-6s %d" % (k, v))

    casados = [s for s in sistemas if s["ja_no_worker"]]
    print("\n-- pastas que batem com sistema JA implementado (%d) --" % len(casados))
    for s in casados:
        print("  %-34s -> %s (%s)" % (s["pasta"][:34], s["ja_no_worker"], s["situacao"]))

    faltam_impl = set(impl) - {s["ja_no_worker"] for s in casados}
    print("\n-- implementados sem pasta correspondente --")
    print("  " + (", ".join(sorted(faltam_impl)) or "(nenhum)"))

    print("\n-- 12 mais usados (nº de migracoes entregues) --")
    for s in sorted(sistemas, key=lambda x: -x["qtd_migracoes_feitas"])[:12]:
        print("  %-30s rars=%-4d %-12s falta: %s" % (
            s["pasta"][:30], s["qtd_migracoes_feitas"], s["situacao"],
            ",".join(s["faltando"]) or "-"))

    print("\nJSON:", SAIDA)


if __name__ == "__main__":
    main()
