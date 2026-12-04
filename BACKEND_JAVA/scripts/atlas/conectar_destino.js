// Conexión al destino y utilidades. Lo cargan los demás guiones con load().
// Las credenciales llegan por variables de entorno (ver preparar_credenciales.py).
globalThis.fs = require("fs");
globalThis.base = connect(process.env.DESTINO_URI, process.env.DESTINO_USUARIO, process.env.DESTINO_CLAVE)
    .getSiblingDB("escuela");

if (!base.version().startsWith("8.0.")) {
    throw new Error("El destino debe ser MongoDB 8.0 (es " + base.version() + ")");
}

globalThis.esquema = EJSON.parse(fs.readFileSync("/trabajo/esquema_mongodb.json", "utf8"), {relaxed: false});
globalThis.texto = valor => EJSON.stringify(valor, {relaxed: false});

// Copia de un índice sin las propiedades indicadas. No usar "...resto" en estos guiones:
// con una conexión abierta, mongosh devuelve un objeto vacío.
globalThis.sin = (objeto, omitir) => {
    const copia = Object.assign({}, objeto);
    omitir.forEach(k => delete copia[k]);
    return copia;
};

// Índice en forma comparable: se conserva el orden de las llaves.
globalThis.firma = indice => {
    const opciones = Object.keys(indice).filter(k => !["v", "key", "name", "ns"].includes(k)).sort();
    return texto({name: indice.name, v: indice.v, key: indice.key}) + texto(opciones.map(k => [k, indice[k]]));
};

globalThis.existentes = () => base.getCollectionInfos();
