#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
Gera a FICHA (gabarito) de cada sistema a partir da migração já entregue.

Para cada sistema com tarja "mapeado" no catálogo do portal, procura a pasta
correspondente no arquivo de migrações, extrai o .rar (que contém o mysqldump do
lc_sistemas final) e produz docs/gabaritos/<sistema>.md com:

  - quantos registros cada tabela de destino recebeu
  - quais colunas foram REALMENTE preenchidas e quais ficaram sempre vazias
  - amostras de valores por coluna (revelam a transformação aplicada)
  - o caminho do .txt de mapeamento

Isso é o oráculo: mostra o que a migração deve produzir. Serve para escrever o
step com o gabarito ao lado, em vez de adivinhar o que o .txt quis dizer.

Uso:
    python tools/gerar_gabaritos.py [--limite N] [--todos]

--todos processa qualquer sistema com pasta, não só os de tarja "mapeado".
"""

import io
import os
import re
import shutil
import subprocess
import sys
import tempfile
import unicodedata

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CATALOGO = os.path.join(RAIZ, "portal", "src", "lib", "sistemasCatalogados.ts")
ARQUIVO_MIGRACOES = r"D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script"
SAIDA = os.path.join(RAIZ, "docs", "gabaritos")

UNRAR_CANDIDATOS = [
    r"C:\Program Files\WinRAR\UnRAR.exe",
    r"C:\Program Files\WinRAR\Rar.exe",
    r"C:\Program Files (x86)\WinRAR\UnRAR.exe",
    r"C:\Program Files\7-Zip\7z.exe",
]

# Quantas amostras de valor guardar por coluna.
AMOSTRAS = 3
# Colunas com mais de X% de vazio entram na lista de "não preenchidas".
LIMIAR_VAZIO = 0.995


def normalizar(texto):
    """Reduz um nome a letras e dígitos maiúsculos, sem acento — para casar pastas."""
    t = unicodedata.normalize("NFKD", texto)
    t = "".join(c for c in t if not unicodedata.combining(c))
    return re.sub(r"[^A-Za-z0-9]", "", t).upper()


def ler_catalogo(somente_mapeados=True):
    """Devolve [(value, label, grupo, status)] do catálogo do portal."""
    src = io.open(CATALOGO, encoding="utf-8").read()
    saida = []
    for m in re.finditer(
        r'\{\s*value:\s*"([^"]+)",\s*grupo:\s*"([^"]+)",\s*label:\s*"([^"]+)"'
        r'[^}]*?status:\s*"([^"]+)"', src):
        value, grupo, label, status = m.group(1), m.group(2), m.group(3), m.group(4)
        if somente_mapeados and status != "mapeado":
            continue
        saida.append((value, label, grupo, status))
    return saida


def indexar_pastas():
    """Mapa nome-normalizado -> caminho da pasta no arquivo de migrações."""
    idx = {}
    if not os.path.isdir(ARQUIVO_MIGRACOES):
        return idx
    for nome in os.listdir(ARQUIVO_MIGRACOES):
        caminho = os.path.join(ARQUIVO_MIGRACOES, nome)
        if os.path.isdir(caminho) and not nome.startswith("##"):
            idx[normalizar(nome)] = caminho
    return idx


def achar_unrar():
    for c in UNRAR_CANDIDATOS:
        if os.path.isfile(c):
            return c
    return None


def extrair_rar(rar, destino, unrar):
    """Extrai e devolve a lista de .sql do pacote (alguns trazem um por tabela)."""
    if unrar.lower().endswith("7z.exe"):
        cmd = [unrar, "x", "-y", "-o" + destino, rar]
    else:
        cmd = [unrar, "x", "-y", "-inul", rar, destino + os.sep]
    try:
        subprocess.run(cmd, capture_output=True, timeout=900)
    except Exception:
        return None
    achados = []
    for r, _, fs in os.walk(destino):
        for f in fs:
            if f.lower().endswith(".sql"):
                achados.append(os.path.join(r, f))
    return achados


def dividir_tupla(txt):
    """Separa os valores de uma tupla de INSERT respeitando aspas e escapes."""
    out, cur, q, esc = [], [], False, False
    for c in txt:
        if esc:
            cur.append(c); esc = False; continue
        if c == "\\":
            cur.append(c); esc = True; continue
        if c == "'":
            q = not q; cur.append(c); continue
        if c == "," and not q:
            out.append("".join(cur).strip()); cur = []; continue
        cur.append(c)
    if cur:
        out.append("".join(cur).strip())
    return out


def analisar_dumps(caminhos):
    """Analisa varios .sql e junta o resultado (pacote com um arquivo por tabela)."""
    total = {}
    for c in caminhos:
        for tab, d in analisar_dump(c).items():
            alvo = total.setdefault(tab, {"linhas": 0, "preenchidas": {}, "amostras": {},
                                          "colunas": d.get("colunas", [])})
            alvo["linhas"] += d["linhas"]
            if d.get("colunas"):
                alvo["colunas"] = d["colunas"]
            for k, v in d["preenchidas"].items():
                alvo["preenchidas"][k] = alvo["preenchidas"].get(k, 0) + v
            for k, v in d["amostras"].items():
                am = alvo["amostras"].setdefault(k, [])
                for x in v:
                    if len(am) < AMOSTRAS and x not in am:
                        am.append(x)
    return total


def analisar_dump(caminho):
    """
    Lê o mysqldump e devolve {tabela: {'linhas': n, 'colunas': [...],
    'preenchidas': {col: qtd}, 'amostras': {col: [v1,v2,v3]}}}.
    """
    dados = {}
    colunas_por_tabela = {}

    with io.open(caminho, encoding="latin-1", errors="replace") as fh:
        conteudo = fh.read()

    # Nomes das colunas vêm do CREATE TABLE
    for m in re.finditer(r"CREATE TABLE `(\w+)` \((.*?)\n\) ENGINE", conteudo, re.S):
        tab, corpo = m.group(1), m.group(2)
        cols = re.findall(r"^\s*`?(\w+)`?\s+\w", corpo, re.M)
        if cols:
            colunas_por_tabela[tab] = cols

    for m in re.finditer(r"INSERT INTO `?(\w+)`?(?:\s*\([^)]*\))? VALUES ", conteudo):
        tab = m.group(1)
        ini = m.end()
        fim = conteudo.find(");\n", ini)
        if fim < 0:
            continue
        bloco = conteudo[ini:fim + 1]

        d = dados.setdefault(tab, {"linhas": 0, "preenchidas": {}, "amostras": {}})
        cols = colunas_por_tabela.get(tab, [])

        # cada tupla do extended insert
        for t in re.finditer(r"\(((?:[^()']|'(?:[^'\\]|\\.)*')*)\)", bloco):
            valores = dividir_tupla(t.group(1))
            d["linhas"] += 1
            if not cols or len(valores) != len(cols):
                continue
            for nome, v in zip(cols, valores):
                vazio = v in ("NULL", "''", "0", "0.000", "'0'", "")
                if not vazio:
                    d["preenchidas"][nome] = d["preenchidas"].get(nome, 0) + 1
                    am = d["amostras"].setdefault(nome, [])
                    if len(am) < AMOSTRAS and v not in am:
                        am.append(v[:60])
        dados[tab]["colunas"] = cols
    return dados


def escrever_ficha(value, label, grupo, pasta, txts, dados, destino):
    L = []
    L.append("# Gabarito — %s" % label)
    L.append("")
    L.append("> Extraído de uma migração real já entregue. Mostra **o que a migração deve")
    L.append("> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for")
    L.append("> ambíguo, o gabarito mostra o que foi de fato gravado.")
    L.append("")
    L.append("| | |")
    L.append("|---|---|")
    L.append("| Sistema (catálogo) | `%s` |" % value)
    L.append("| Grupo / origem | %s |" % grupo)
    L.append("| Pasta do arquivo | `%s` |" % pasta)
    for t in txts:
        L.append("| Script de mapeamento | `%s` |" % t)
    L.append("")

    if not dados:
        L.append("**Nenhum dado extraído** — o pacote não trazia um dump reconhecível.")
        io.open(destino, "w", encoding="utf-8").write("\n".join(L) + "\n")
        return 0

    total = sum(d["linhas"] for d in dados.values())
    L.append("## Volume por tabela")
    L.append("")
    L.append("| Tabela de destino | Registros |")
    L.append("|---|---:|")
    for tab, d in sorted(dados.items(), key=lambda x: -x[1]["linhas"]):
        if d["linhas"]:
            L.append("| `%s` | %s |" % (tab, "{:,}".format(d["linhas"]).replace(",", ".")))
    L.append("| **TOTAL** | **%s** |" % "{:,}".format(total).replace(",", "."))
    L.append("")

    L.append("## Colunas preenchidas, por tabela")
    L.append("")
    L.append("Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —")
    L.append("não perca tempo mapeando o que o sistema de origem não tem.")
    L.append("")
    for tab, d in sorted(dados.items(), key=lambda x: -x[1]["linhas"]):
        if not d["linhas"]:
            continue
        L.append("### `%s` — %s registros" % (tab, "{:,}".format(d["linhas"]).replace(",", ".")))
        L.append("")
        preench = sorted(d["preenchidas"].items(), key=lambda x: -x[1])
        if not preench:
            L.append("_(nenhuma coluna com valor)_")
            L.append("")
            continue
        L.append("| Coluna | Com valor | Amostras |")
        L.append("|---|---:|---|")
        for col, qtd in preench:
            pct = 100.0 * qtd / d["linhas"]
            am = " · ".join(a.replace("|", "\\|") for a in d["amostras"].get(col, []))
            L.append("| `%s` | %d (%.0f%%) | %s |" % (col, qtd, pct, am))
        vazias = [c for c in d.get("colunas", []) if c not in d["preenchidas"]]
        if vazias:
            L.append("")
            L.append("_Sempre vazias:_ " + ", ".join("`%s`" % c for c in vazias[:40]))
            if len(vazias) > 40:
                L.append(" _(+%d)_" % (len(vazias) - 40))
        L.append("")

    io.open(destino, "w", encoding="utf-8").write("\n".join(L) + "\n")
    return total


def main():
    limite = None
    somente_mapeados = True
    for i, a in enumerate(sys.argv[1:]):
        if a == "--limite":
            limite = int(sys.argv[i + 2])
        if a == "--todos":
            somente_mapeados = False

    unrar = achar_unrar()
    if not unrar:
        print("ERRO: nenhum extrator de .rar encontrado (WinRAR ou 7-Zip).")
        return 1

    if not os.path.isdir(ARQUIVO_MIGRACOES):
        print("ERRO: arquivo de migracoes nao acessivel: %s" % ARQUIVO_MIGRACOES)
        return 1

    os.makedirs(SAIDA, exist_ok=True)
    sistemas = ler_catalogo(somente_mapeados)
    pastas = indexar_pastas()

    feitos, sem_pasta, sem_rar, falhou = [], [], [], []
    n = 0
    for value, label, grupo, _status in sistemas:
        if limite and n >= limite:
            break
        pasta = pastas.get(normalizar(label)) or pastas.get(normalizar(value))
        if not pasta:
            sem_pasta.append(label)
            continue
        arquivos = os.listdir(pasta)
        rars = [os.path.join(pasta, f) for f in arquivos if f.lower().endswith(".rar")]
        txts = [f for f in arquivos if f.lower().endswith(".txt")]
        if not rars:
            sem_rar.append(label)
            continue

        n += 1
        tmp = tempfile.mkdtemp(prefix="gab_")
        try:
            dumps = extrair_rar(max(rars, key=os.path.getsize), tmp, unrar)
            dados = analisar_dumps(dumps) if dumps else {}
            destino = os.path.join(SAIDA, "%s.md" % value)
            total = escrever_ficha(value, label, grupo, pasta, txts, dados, destino)
            if total:
                feitos.append((value, label, total))
                print("[%3d] %-30s %10s registros" % (n, label[:30],
                      "{:,}".format(total).replace(",", ".")))
            else:
                falhou.append(label)
                print("[%3d] %-30s SEM DADOS" % (n, label[:30]))
        except Exception as e:
            falhou.append("%s (%s)" % (label, e))
            print("[%3d] %-30s ERRO: %s" % (n, label[:30], e))
        finally:
            shutil.rmtree(tmp, ignore_errors=True)

    # Índice geral
    idx = ["# Gabaritos disponíveis", "",
           "Extraídos de migrações reais já entregues. Cada ficha mostra o que aquele",
           "sistema deve produzir no `lc_sistemas`.", "",
           "| Sistema | Nome | Registros na migração de referência |", "|---|---|---:|"]
    for value, label, total in sorted(feitos, key=lambda x: -x[2]):
        idx.append("| [`%s`](%s.md) | %s | %s |" %
                   (value, value, label, "{:,}".format(total).replace(",", ".")))
    idx.append("")
    if sem_pasta:
        idx.append("## Sem pasta no arquivo de migrações (%d)" % len(sem_pasta))
        idx.append("")
        idx.append(", ".join(sem_pasta))
        idx.append("")
    if sem_rar:
        idx.append("## Com pasta, sem .rar de resultado (%d)" % len(sem_rar))
        idx.append("")
        idx.append(", ".join(sem_rar))
        idx.append("")
    if falhou:
        idx.append("## Não foi possível extrair (%d)" % len(falhou))
        idx.append("")
        idx.append(", ".join(falhou))
    io.open(os.path.join(SAIDA, "README.md"), "w", encoding="utf-8").write("\n".join(idx) + "\n")

    print("")
    print("fichas: %d | sem pasta: %d | sem rar: %d | falhou: %d"
          % (len(feitos), len(sem_pasta), len(sem_rar), len(falhou)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
