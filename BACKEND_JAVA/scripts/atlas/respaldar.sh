#!/usr/bin/env bash
# Respaldo completo de la base "escuela" del contenedor mcp-mongodb.
# Solo lee MongoDB. La copia queda fuera del contenedor y del repositorio.
# Uso: ./respaldar.sh            (destino: ~/Documentos/RespaldosAsistenteMCP/mongodb_<fecha>)
set -euo pipefail
umask 077

AQUI=$(cd "$(dirname "$0")" && pwd)
REPO=$(git -C "$AQUI" rev-parse --show-toplevel)
ORIGEN=mcp-mongodb
MARCA=$(date +%Y%m%d_%H%M%S)
DESTINO=${RESPALDOS_DIR:-$HOME/Documentos/RespaldosAsistenteMCP}/mongodb_$MARCA
TEMPORAL=/tmp/respaldo_escuela_$MARCA

alto() { echo "ERROR: $*" >&2; exit 1; }

[ "$(docker inspect -f '{{.State.Running}}' "$ORIGEN" 2>/dev/null)" = true ] || alto "$ORIGEN no está encendido"
ENCENDIDOS=$(docker ps --format '{{.Names}}' | grep -E 'mcp-server|agent' || true)
[ -z "$ENCENDIDOS" ] || alto "apaga la aplicación antes de respaldar: $ENCENDIDOS"
if ss -ltnH | awk '{print $4}' | grep -qE ':(5000|5062)$'; then
    alto "hay un servicio en el puerto 5000 o 5062: apaga la aplicación antes de respaldar"
fi
case "$(realpath -m "$DESTINO")/" in "$REPO"/*) alto "el destino está dentro del repositorio" ;; esac
mkdir -p "$DESTINO"

# La contraseña se toma de las variables del propio contenedor: nunca va en un comando.
en_origen() {
    { echo 'const admin = connect("mongodb://127.0.0.1/admin");'
      echo 'admin.auth(process.env.MONGO_INITDB_ROOT_USERNAME, process.env.MONGO_INITDB_ROOT_PASSWORD);'
      echo 'const base = admin.getSiblingDB("escuela");'
      cat
    } | docker exec -i "$ORIGEN" mongosh --quiet --nodb --file /dev/stdin
}

huella() {
    en_origen <<'JS'
const h = base.runCommand({dbHash: 1});
const escrituras = admin.currentOp({active: true}).inprog
    .filter(o => (o.ns || "").startsWith("escuela.") && ["insert", "update", "remove"].includes(o.op)).length;
const salida = {version: base.version(),
    fcv: admin.adminCommand({getParameter: 1, featureCompatibilityVersion: 1}).featureCompatibilityVersion.version,
    escriturasActivas: escrituras, colecciones: {}};
Object.keys(h.collections).sort().forEach(n => salida.colecciones[n] =
    {documentos: base[n].countDocuments(), indices: base[n].getIndexes().length, dbHash: h.collections[n]});
print(JSON.stringify(salida, null, 2));
JS
}

echo "== Huella del origen antes del volcado"
huella > "$DESTINO/huella_antes.json"
cat "$DESTINO/huella_antes.json"
grep -q '"escriturasActivas": 0' "$DESTINO/huella_antes.json" || alto "hay escrituras en curso"

echo "== Exportando validadores e índices"
en_origen > "$DESTINO/esquema_mongodb.json" <<'JS'
const colecciones = base.getCollectionInfos().sort((a, b) => a.name.localeCompare(b.name)).map(c => ({
    nombre: c.name, tipo: c.type, opciones: c.options,
    indices: base[c.name].getIndexes().sort((a, b) => a.name.localeCompare(b.name))}));
print(EJSON.stringify({base: "escuela", colecciones}, null, 2, {relaxed: false}));
JS

echo "== mongodump"
trap 'docker exec "$ORIGEN" rm -rf "$TEMPORAL"' EXIT
docker exec "$ORIGEN" sh -c 'printf "%s\n" "$MONGO_INITDB_ROOT_PASSWORD" |
    mongodump --host 127.0.0.1 --port 27017 --username "$MONGO_INITDB_ROOT_USERNAME" \
              --authenticationDatabase admin --db escuela --out "$1"' sh "$TEMPORAL"
docker exec "$ORIGEN" sh -c 'cd "$1" && find . -type f | sort | xargs sha256sum' sh "$TEMPORAL" > "$DESTINO/sha256_en_contenedor.txt"
docker cp -q "$ORIGEN:$TEMPORAL" "$DESTINO/volcado"
(cd "$DESTINO/volcado" && sha256sum --quiet -c ../sha256_en_contenedor.txt) || alto "la copia no coincide con el volcado"

echo "== Huella del origen después del volcado"
huella > "$DESTINO/huella_despues.json"
cmp -s "$DESTINO/huella_antes.json" "$DESTINO/huella_despues.json" ||
    alto "la base cambió durante el volcado: este respaldo no es válido"
echo "Sin cambios en el origen."

echo "== Inventario del volcado"
python3 -I "$AQUI/comparar_bson.py" inventario "$DESTINO/volcado/escuela" --huella "$DESTINO/huella_antes.json" |
    tee "$DESTINO/inventario.txt"

if [ -f "$AQUI/esquema_mongodb.json" ]; then
    cmp -s "$AQUI/esquema_mongodb.json" "$DESTINO/esquema_mongodb.json" ||
        alto "el esquema actual difiere de scripts/atlas/esquema_mongodb.json: revísalo"
else
    install -m 644 "$DESTINO/esquema_mongodb.json" "$AQUI/esquema_mongodb.json"
fi

(cd "$DESTINO" && find . -type f ! -name SHA256SUMS | sort | xargs sha256sum > SHA256SUMS)
find "$DESTINO" -type f -exec chmod 400 {} +
find "$DESTINO" -type d -exec chmod 700 {} +
echo "Respaldo terminado: $DESTINO"
