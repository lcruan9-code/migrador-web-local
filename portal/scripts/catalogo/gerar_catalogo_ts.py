# -*- coding: utf-8 -*-
"""
Gera portal/src/lib/sistemasCatalogados.ts a partir da varredura da pasta de
scripts. NAO toca em catalogoSistemas.ts (contrato dos 31 implementados).
"""
import io, json, os, re
from collections import Counter

AQUI = os.path.dirname(os.path.abspath(__file__))
JSON_SCAN = os.path.join(AQUI, "catalogo_scripts.json")
PORTAL_LIB = r"C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\portal\src\lib"
SAIDA = os.path.join(PORTAL_LIB, "sistemasCatalogados.ts")

# Pastas que sao o MESMO produto de um sistema ja implementado no worker.
# Conferido a mao: nao entram como cartao novo (senao apareceriam duplicados,
# um OK e outro INCOMPLETO).
ALIAS_IMPLEMENTADO = {
    "CLIPSTORE": "clippro",
    "COMPUFOUR ou CLIPSTORE": "clipp",
    "VR_SYSTEM_ETRADE": "vrsystem",
    "ETRADE ou VR_SYSTEM_ETRADE": "vrsystem",
    "SIEF PDV": "sief",
    "DIGISAT MONGO DB": "digisat",
    "YZIDRO POSTGRESQL": "yzidro",
    "YZIDRO EXCEL": "yzidro",
    "BRAJAN GESTORES": "gestores",
    "AMAZON_AMGERENCIADOR": "esystem",
}

GRUPO_POR_ENGINE = {
    "firebird": "firebird", "postgres": "postgres", "sqlserver": "sqlserver",
    "mysql": "mysql", "excel": "excel", "access": "access", "dbf": "dbf",
    "paradox": "outros", "sqlite": "outros", "oracle": "outros",
    "mongo": "outros", "texto": "outros", None: "indefinido",
}
ARQUIVO_POR_ENGINE = {
    "firebird": ".FDB / .FBK", "postgres": ".backup", "sqlserver": ".BAK / .MDF",
    "mysql": ".sql / .zip", "excel": ".xlsx · .xls · .csv", "access": ".MDB / .ACCDB",
    "dbf": ".DBF", "paradox": ".DB (Paradox)", "sqlite": ".db / .db3",
    "oracle": ".dmp", "mongo": "dump MongoDB", "texto": ".txt",
    None: "origem a confirmar",
}


def titulo(nome):
    saida = []
    for w in re.split(r"\s+", nome.strip()):
        if not w:
            continue
        saida.append(w if len(w) <= 4 else w[0].upper() + w[1:].lower())
    return " ".join(saida)


def limpar_label(pasta):
    partes = re.split(r"\s+(?:ou|OU|Ou)\s+", pasta.replace("_", " "))
    return " / ".join(titulo(p) for p in partes if p.strip())


def slug(nome):
    s = nome.upper().replace("_", " ")
    s = re.sub(r"[^A-Z0-9]", "", s)
    return s.lower()


def sigla(label):
    palavras = [p for p in re.split(r"[^A-Za-z0-9]+", label) if p]
    if not palavras:
        return "??"
    if len(palavras) >= 2 and len(palavras[0]) <= 6:
        return (palavras[0][0] + palavras[1][0]).upper()
    return palavras[0][:2].upper()


def main():
    dados = json.load(io.open(JSON_SCAN, encoding="utf-8"))
    ts_impl = io.open(os.path.join(PORTAL_LIB, "catalogoSistemas.ts"), encoding="utf-8").read()
    valores_impl = set(re.findall(r'\{\s*value:\s*"([^"]+)"', ts_impl))

    por_slug = {}
    for s in dados:
        if s["ja_no_worker"] or s["pasta"] in ALIAS_IMPLEMENTADO:
            continue
        sl = slug(s["nomes"][0])
        if not sl:
            continue
        if sl in valores_impl:          # nunca sobrescrever um value do contrato
            sl = sl + "leg"
        if sl in por_slug:              # mesma sistema em duas pastas -> junta
            a = por_slug[sl]
            a["cobertura"] = sorted(set(a["cobertura"]) | set(s["cobertura"]))
            a["qtd_migracoes_feitas"] += s["qtd_migracoes_feitas"]
            a["qtd_scripts"] += s["qtd_scripts"]
            a["pastas"].append(s["pasta"])
            if a["engine"] is None:
                a["engine"] = s["engine"]
            continue
        s = dict(s)
        s["pastas"] = [s["pasta"]]
        por_slug[sl] = s

    GRUPOS = ["produto", "fornecedores", "cliente", "estoque", "receber", "pagar"]
    linhas, stats = [], Counter()
    for sl, s in sorted(por_slug.items(), key=lambda kv: kv[1]["pasta"]):
        cobertura = [g for g in GRUPOS if g in s["cobertura"]]
        faltando = [g for g in GRUPOS if g not in cobertura]
        tem_script = s["situacao"] not in ("sem_script", "script_sem_destino")
        status = "mapeado" if (tem_script and not faltando) else "incompleto"
        stats[status] += 1
        grupo = GRUPO_POR_ENGINE.get(s["engine"], "indefinido")
        stats["grupo:" + grupo] += 1
        label = limpar_label(s["pasta"])
        linhas.append(
            '  { value: "%s", grupo: "%s", label: %s, arquivo: %s, sigla: "%s",'
            ' status: "%s", cobertura: [%s], faltando: [%s], migracoes: %d,'
            ' temScript: %s },' % (
                sl, grupo, json.dumps(label, ensure_ascii=False),
                json.dumps(ARQUIVO_POR_ENGINE.get(s["engine"], "origem a confirmar"), ensure_ascii=False),
                sigla(label), status,
                ", ".join('"%s"' % g for g in cobertura),
                ", ".join('"%s"' % g for g in faltando),
                s["qtd_migracoes_feitas"], "true" if tem_script else "false",
            ))

    cabecalho = '''/**
 * Catálogo de sistemas conhecidos pelo setor de migração — gerado a partir dos
 * scripts manuais em `D:\\\\servidor\\\\MIGRAÇÃO\\\\1 - PASTA DE MIGRAÇÕES\\\\Arquivo\\\\Script`.
 *
 * NÃO é o contrato com o worker: os sistemas que o worker realmente migra estão
 * em `catalogoSistemas.ts` (SISTEMAS) e continuam intactos. Aqui ficam os que
 * ainda não têm mapeamento em Java, para aparecerem no seletor com a tarja da
 * situação — o cliente precisa achar o nome do sistema dele.
 *
 * Tarjas: "Ok" (verde)  = implementado no worker (vem de SISTEMAS)
 *         "Mapeado" (azul) = script manual cobre os 6 grupos de dados
 *         "Incompleto" (vermelho) = script parcial, só produto, ou sem script
 * Quando um sistema é mapeado no worker, ele sai deste arquivo e entra em
 * SISTEMAS — a tarja sobe para "Ok" sozinha.
 *
 * ARQUIVO GERADO — não editar à mão. Regerar com scan_scripts.py + gerar_catalogo_ts.py.
 */

export type StatusSistema = "ok" | "mapeado" | "incompleto";

export type SistemaCatalogado = {
  value: string;
  grupo: string;
  label: string;
  arquivo: string;
  sigla: string;
  status: Exclude<StatusSistema, "ok">;
  /** Grupos de dados que o script manual cobre. */
  cobertura: string[];
  /** Grupos de dados que faltam mapear. */
  faltando: string[];
  /** Quantas migrações desse sistema já foram entregues (histórico da pasta). */
  migracoes: number;
  /** Falso = só existe histórico, nenhum script para partir. */
  temScript: boolean;
};

export const SISTEMAS_CATALOGADOS: SistemaCatalogado[] = [
'''
    with io.open(SAIDA, "w", encoding="utf-8", newline="\n") as f:
        f.write(cabecalho)
        f.write("\n".join(linhas))
        f.write("\n];\n")

    print("gerado:", SAIDA)
    print("  entradas:", len(linhas))
    for k, v in sorted(stats.items()):
        print("  %-22s %d" % (k, v))


if __name__ == "__main__":
    main()
