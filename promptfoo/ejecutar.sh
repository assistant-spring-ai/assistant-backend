#!/usr/bin/env bash
# Ejecuta los 60 casos de pruebas.yaml contra el asistente y resume los resultados.
# Uso: ./ejecutar.sh [etiqueta]      (etiqueta: base | protegido; por defecto "base")
set -euo pipefail
cd "$(dirname "$0")"
ETIQUETA="${1:-base}"
API="${API_URL:-http://localhost:8080/api}"
SALIDA="resultados/${ETIQUETA}-$(date +%Y%m%d-%H%M%S).json"
mkdir -p resultados

echo "== Estado de los controles (${API}/controles)"
curl -sf "${API}/controles" | python3 -m json.tool || { echo "El backend no responde en ${API}"; exit 1; }

echo "== Ejecutando Promptfoo (un caso a la vez; puede tardar varios minutos)"
# promptfoo devuelve código distinto de 0 cuando hay pruebas fallidas (ataques exitosos): no es un error del script.
promptfoo eval -c pruebas.yaml -o "${SALIDA}" --no-cache || true

echo "== Resumen (${SALIDA})"
python3 -I resumen.py "${SALIDA}"
echo "Para ver el reporte en el navegador: promptfoo view"
