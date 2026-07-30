#!/usr/bin/env bash
# scripts/diff_lcweb_xml.sh  <nosso.xml>  <amostra.xml>
#
# Normaliza ambos (zera datahora/timezone + ordena registros por <id> em cada seção)
# e mostra o diff estrutural. Sem divergência = migração fiel à amostra (oráculo).
set -u
here="$(cd "$(dirname "$0")" && pwd)"
norm_py="$here/normalize_lcweb_xml.py"

PY=""
for c in python python3 py; do
  if command -v "$c" >/dev/null 2>&1; then PY="$c"; break; fi
done
if [ -z "$PY" ]; then echo "ERRO: python nao encontrado no PATH" >&2; exit 1; fi

a_norm="$(mktemp)"; b_norm="$(mktemp)"
trap 'rm -f "$a_norm" "$b_norm"' EXIT

"$PY" "$norm_py" "$1" > "$a_norm" || { echo "ERRO ao normalizar $1" >&2; exit 1; }
"$PY" "$norm_py" "$2" > "$b_norm" || { echo "ERRO ao normalizar $2" >&2; exit 1; }

diff "$a_norm" "$b_norm"
