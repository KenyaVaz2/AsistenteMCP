#!/usr/bin/env bash
# Vuelve a volcar el destino y lo compara con el respaldo: documentos byte por byte,
# validadores e índices con sus tipos BSON, y referencias contra YugabyteDB. Solo lectura.
#
#   CREDENCIALES=<archivo> ./comparar.sh <respaldo> ensayo
#   ./comparar.sh <respaldo> atlas
#   Con SIN_REFERENCIAS=SI se omite la consulta a YugabyteDB.
set -euo pipefail
umask 077
. "$(dirname "$0")/comun.sh"

[ $# -eq 2 ] || alto "uso: comparar.sh <respaldo> ensayo|atlas"
preparar "$1" "$2"
SALIDA=$(dirname "$RESPALDO")/comparacion_${TIPO}_$(date +%Y%m%d_%H%M%S)

echo "== Volcando el destino en $SALIDA"
volcar_destino "$SALIDA" > "$PRIVADO/volcado.log" 2>&1 || { tail -n 5 "$PRIVADO/volcado.log"; alto "falló mongodump"; }
(cd "$SALIDA" && find . -type f ! -name SHA256SUMS | sort | xargs sha256sum > SHA256SUMS)

codigo=0
{
    echo "== Documentos (byte por byte)"
    python3 -I "$AQUI/comparar_bson.py" comparar "$RESPALDO/volcado/escuela" "$SALIDA/escuela" || codigo=1
    echo "== Validadores e índices (metadatos de ambos volcados, con tipos BSON)"
    python3 -I "$AQUI/comparar_metadatos.py" "$RESPALDO/volcado/escuela" "$SALIDA/escuela" || codigo=1
    if [ "${SIN_REFERENCIAS:-}" != SI ]; then
        echo "== Referencias contra YugabyteDB"
        python3 -I "$AQUI/verificar_referencias.py" "$SALIDA/escuela" || codigo=1
    fi
    echo "RESULTADO: $([ $codigo -eq 0 ] && echo CORRECTO || echo CON DIFERENCIAS)"
} 2>&1 | tee "$SALIDA/resultado.txt"
grep -q '^RESULTADO: CORRECTO' "$SALIDA/resultado.txt"
