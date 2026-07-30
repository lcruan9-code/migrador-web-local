#!/usr/bin/env python3
"""Normaliza um XML do LC WEB para diff estrutural:
  - zera <datahora...>...</...> e <timezone>...</...> (viram X);
  - ordena os blocos de registro por <id> (top-level, 12 espaços) dentro de cada seção,
    pois o LC ordena por nome e o writer faz SELECT * sem ORDER BY.
Uso: python normalize_lcweb_xml.py <arquivo.xml>  > arquivo.norm
"""
import sys
import re

RE_DATAHORA = re.compile(r'(<datahora[^>]*>)[^<]*')
RE_TIMEZONE = re.compile(r'(<timezone>)[^<]*')
RE_REC_OPEN = re.compile(r'^        <([a-zA-Z0-9_]+)>$')          # registro (8 espaços)
RE_SEC_OPEN = re.compile(r'^    <([A-Z][a-zA-Z0-9_]*)>$')         # wrapper de seção (4 espaços)
RE_SEC_CLOSE = re.compile(r'^    </([A-Za-z0-9_]+)>$')
RE_TOP_ID = re.compile(r'^            <id>(-?\d+)</id>$')          # id top-level (12 espaços)


def blank(line):
    line = RE_DATAHORA.sub(r'\1X', line)
    line = RE_TIMEZONE.sub(r'\1X', line)
    return line


def normalize(path):
    with open(path, encoding='latin-1') as fh:
        lines = fh.read().split('\n')
    out = []
    section = None   # None ou lista de (id, texto) enquanto dentro de uma seção
    i, n = 0, len(lines)
    while i < n:
        line = lines[i]

        if section is not None:
            m_rec = RE_REC_OPEN.match(line)
            if m_rec:
                name = m_rec.group(1)
                rec = [line]
                i += 1
                closer = '        </' + name + '>'
                while i < n and lines[i] != closer:
                    rec.append(lines[i])
                    i += 1
                if i < n:
                    rec.append(lines[i])  # linha de fechamento
                    i += 1
                rid = 0
                for rl in rec:
                    mi = RE_TOP_ID.match(rl)
                    if mi:
                        rid = int(mi.group(1))
                        break
                section.append((rid, '\n'.join(blank(x) for x in rec)))
                continue
            if RE_SEC_CLOSE.match(line):
                section.sort(key=lambda t: t[0])
                for _, txt in section:
                    out.append(txt)
                section = None
                out.append(line)
                i += 1
                continue
            # linha solta dentro da seção (não deveria ocorrer): passa adiante
            out.append(blank(line))
            i += 1
            continue

        m_sec = RE_SEC_OPEN.match(line)
        if m_sec:
            out.append(line)
            section = []
            i += 1
            continue

        out.append(blank(line))
        i += 1
    return '\n'.join(out)


if __name__ == '__main__':
    if len(sys.argv) < 2:
        sys.stderr.write('Uso: normalize_lcweb_xml.py <arquivo.xml>\n')
        sys.exit(2)
    sys.stdout.write(normalize(sys.argv[1]))
