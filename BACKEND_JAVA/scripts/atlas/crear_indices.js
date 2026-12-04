// Crea los 16 índices adicionales con sus nombres y opciones originales (los 3 _id_ ya existen).
load("/trabajo/conectar_destino.js");

let creados = 0;
for (const c of esquema.colecciones) {
    // Se usa el comando createIndexes con la definición original completa:
    // el atajo createIndex() de mongosh no conserva el nombre en esta forma.
    const indices = c.indices.filter(i => i.name !== "_id_").map(i => sin(i, ["ns"]));
    const r = base.runCommand({createIndexes: c.nombre, indexes: indices});
    if (r.ok !== 1) throw new Error("No se pudieron crear los índices de " + c.nombre + ": " + texto(r));
    creados += indices.length;
    indices.forEach(i => print(c.nombre + ": " + i.name));
}
print("Índices adicionales: " + creados);
