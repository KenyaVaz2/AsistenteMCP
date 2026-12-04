# Funciones compartidas por restaurar.sh y comparar.sh. No se ejecuta solo.
# Las herramientas corren en un contenedor desechable (mongo:8.0.38): no tocan mcp-mongodb.

IMAGEN=mongo:8.0.38
AQUI=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
REPO=$(git -C "$AQUI" rev-parse --show-toplevel)

alto() { echo "ERROR: $*" >&2; exit 1; }

# preparar CARPETA_RESPALDO atlas|ensayo
preparar() {
    RESPALDO=$(realpath "$1")
    TIPO=$2
    case "$TIPO" in
        atlas)
            CREDENCIALES=${CREDENCIALES:-$REPO/BACKEND_JAVA/atlas-credentials.env}
            RED=() ;;
        ensayo)
            [ -n "${CREDENCIALES:-}" ] || alto "para el ensayo indica CREDENCIALES=<archivo>"
            RED=(--network "container:${CONTENEDOR_ENSAYO:-atlas-ensayo-80}") ;;
        *) alto "destino desconocido: $TIPO (usa atlas o ensayo)" ;;
    esac
    [ -d "$RESPALDO/volcado/escuela" ] || alto "$RESPALDO no es una carpeta de respaldo"
    echo "== Comprobando sumas SHA-256 del respaldo"
    (cd "$RESPALDO" && sha256sum --quiet -c SHA256SUMS) || alto "el respaldo está alterado"
    cmp -s "$AQUI/esquema_mongodb.json" "$RESPALDO/esquema_mongodb.json" ||
        alto "scripts/atlas/esquema_mongodb.json difiere del esquema del respaldo"
    PRIVADO=$(mktemp -d)
    trap 'rm -rf "$PRIVADO"' EXIT
    python3 -I "$AQUI/preparar_credenciales.py" "$CREDENCIALES" "$PRIVADO" "$TIPO"
}

# cliente [opciones de docker run ...] -- comando
cliente() {
    local extra=()
    while [ "$1" != -- ]; do extra+=("$1"); shift; done
    shift
    docker run --rm "${RED[@]}" --user "$(id -u):$(id -g)" -e HOME=/tmp \
        -v "$AQUI:/trabajo:ro" -v "$RESPALDO:/respaldo:ro" -v "$PRIVADO:/privado:ro" \
        "${extra[@]}" "$IMAGEN" "$@"
}

# guion ARCHIVO.js [VARIABLE=valor ...]
guion() {
    local archivo=$1; shift
    local variables=()
    for v in "$@"; do variables+=(-e "$v"); done
    cliente --env-file "$PRIVADO/entorno" "${variables[@]}" -- mongosh --quiet --nodb --file "/trabajo/$archivo"
}

# volcar_destino CARPETA_SALIDA
volcar_destino() {
    mkdir -p "$1"
    cliente -v "$(realpath "$1"):/salida" -- \
        mongodump --config=/privado/herramientas.yaml --db=escuela --out=/salida --numParallelCollections=1
}

# restaurar_coleccion NOMBRE CARPETA_CON_BSON ESPERADOS
# Sin --drop. La validación de documentos queda activa y se detiene al primer error.
restaurar_coleccion() {
    local nombre=$1 carpeta=$2 esperados=$3 registro="$PRIVADO/restauracion_$1.log" codigo=0
    echo "== Restaurando $nombre ($esperados documentos)"
    cliente -v "$(realpath "$carpeta"):/carga:ro" -- \
        mongorestore --config=/privado/herramientas.yaml --nsInclude="escuela.$nombre" \
            --noOptionsRestore --noIndexRestore --stopOnError \
            --numParallelCollections=1 --numInsertionWorkersPerCollection=1 \
            /carga > "$registro" 2>&1 || codigo=$?
    grep -vE '^\S+\s+\[[#.]+\]' "$registro" | tail -n 8
    mkdir -p "$BITACORA"
    cp "$registro" "$BITACORA/"
    [ "$codigo" -eq 0 ] || alto "mongorestore terminó con código $codigo en $nombre. Revisa $BITACORA antes de reintentar."
    grep -q "$esperados document(s) restored successfully. 0 document(s) failed to restore." "$registro" ||
        alto "el resultado de $nombre no es el esperado. Revisa $BITACORA antes de reintentar."
}

documentos_en() {   # documentos_en ARCHIVO.bson
    python3 -I -c '
import sys; sys.path.insert(0, sys.argv[2])
from comparar_bson import documentos
print(sum(1 for _ in documentos(sys.argv[1])))' "$1" "$AQUI"
}
