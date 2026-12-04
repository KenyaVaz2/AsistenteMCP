#!/usr/bin/env bash
# Carga el respaldo en un MongoDB 8.0 vacío: colecciones -> documentos -> índices -> verificación.
#
#   CREDENCIALES=<archivo> ./restaurar.sh <respaldo> ensayo
#   AUTORIZADO_ATLAS=SI    ./restaurar.sh <respaldo> atlas
#
# Con --reanudar (después de revisar la causa de un error) carga SOLO los documentos que faltan,
# y únicamente si todo lo que ya hay en el destino es idéntico al respaldo. Nunca usa --drop.
set -euo pipefail
umask 077
. "$(dirname "$0")/comun.sh"

[ $# -ge 2 ] || alto "uso: restaurar.sh <respaldo> ensayo|atlas [--reanudar]"
MODO=nuevo
[ "${3:-}" = --reanudar ] && MODO=reanudar
if [ "$2" = atlas ] && [ "${AUTORIZADO_ATLAS:-}" != SI ]; then
    alto "la importación en Atlas requiere autorización explícita: AUTORIZADO_ATLAS=SI"
fi
preparar "$1" "$2"
BITACORA=$(dirname "$RESPALDO")/bitacora_${TIPO}_$(date +%Y%m%d_%H%M%S)

echo "== Colecciones y validadores (modo $MODO)"
guion crear_colecciones.js MODO=$MODO

CARGA=$RESPALDO/volcado
if [ "$MODO" = reanudar ]; then
    echo "== Comparando lo que ya hay en el destino"
    volcar_destino "$BITACORA/destino_previo" > "$PRIVADO/volcado_previo.log" 2>&1 || {
        tail -n 5 "$PRIVADO/volcado_previo.log"; alto "no se pudo leer el destino"; }
    python3 -I "$AQUI/comparar_bson.py" comparar "$RESPALDO/volcado/escuela" "$BITACORA/destino_previo/escuela" \
        --faltantes "$BITACORA/pendientes/escuela" || alto "no es seguro reanudar"
    CARGA=$BITACORA/pendientes
fi

SECONDS=0
for nombre in historial_academico trayectoria_academica evaluaciones; do
    archivo=$CARGA/escuela/$nombre.bson
    [ -f "$archivo" ] || { echo "== $nombre: nada pendiente"; continue; }
    restaurar_coleccion "$nombre" "$CARGA" "$(documentos_en "$archivo")"
done
echo "Carga de documentos: ${SECONDS} s"

SECONDS=0
echo "== Índices"
guion crear_indices.js
echo "Creación de índices: ${SECONDS} s"

echo "== Verificación"
guion verificar.js
echo "Siguiente paso: ./comparar.sh $RESPALDO $TIPO"
