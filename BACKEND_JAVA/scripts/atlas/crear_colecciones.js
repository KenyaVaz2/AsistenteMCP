// Crea en el destino las 3 colecciones vacías con sus validadores originales.
// Con MODO=nuevo exige que "escuela" no exista; con MODO=reanudar acepta las ya creadas
// si sus opciones son idénticas.
load("/trabajo/conectar_destino.js");

const actuales = existentes();
const nombres = esquema.colecciones.map(c => c.nombre);
if (process.env.MODO !== "reanudar" && actuales.length > 0) {
    throw new Error("La base escuela del destino ya tiene colecciones: " + actuales.map(c => c.name).join(", "));
}
const ajenas = actuales.filter(c => !nombres.includes(c.name));
if (ajenas.length > 0) {
    throw new Error("Hay colecciones desconocidas en el destino: " + ajenas.map(c => c.name).join(", "));
}

for (const c of esquema.colecciones) {
    const actual = actuales.find(a => a.name === c.nombre);
    if (actual) {
        if (texto(actual.options) !== texto(c.opciones)) {
            throw new Error(c.nombre + " ya existe con otras opciones o validador");
        }
        print(c.nombre + ": ya existe con el mismo validador");
    } else {
        const r = base.createCollection(c.nombre, c.opciones);
        if (r.ok !== 1) throw new Error("No se pudo crear " + c.nombre + ": " + texto(r));
        const creado = base.getCollectionInfos({name: c.nombre})[0].options;
        if (texto(creado) !== texto(c.opciones)) throw new Error(c.nombre + ": el validador creado difiere del original");
        print(c.nombre + ": creada (" + creado.validationLevel + " / " + creado.validationAction + ")");
    }
}
