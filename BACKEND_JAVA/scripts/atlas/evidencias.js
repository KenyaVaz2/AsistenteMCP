// CONSULTAS DE EVIDENCIA (solo lectura). Se ejecuta con un mongosh ya conectado al destino:
// ver README.md. No contiene credenciales.
const base = db.getSiblingDB("escuela");
const MiB = n => (n / 1048576).toFixed(2) + " MiB";
const titulo = t => print("\n=== " + t);

titulo("1. Servidor y base");
print("MongoDB " + base.version() + " | base: " + base.getName());

titulo("2. Documentos por colección");
let total = 0;
["evaluaciones", "historial_academico", "trayectoria_academica"].forEach(n => {
    const c = base.getCollection(n).countDocuments();
    total += c;
    print(n.padEnd(24) + c);
});
print("TOTAL".padEnd(24) + total);

titulo("3. Índices");
let indices = 0;
base.getCollectionNames().sort().forEach(n => base.getCollection(n).getIndexes().forEach(i => {
    indices++;
    print(n.padEnd(24) + i.name.padEnd(52) + JSON.stringify(i.key) + (i.unique ? "  único" : ""));
}));
print("TOTAL de índices: " + indices);

titulo("4. Validadores");
base.getCollectionInfos().sort((a, b) => a.name.localeCompare(b.name)).forEach(c => {
    const o = c.options;
    const invalidos = base.getCollection(c.name).countDocuments({$nor: [o.validator]});
    print(c.name.padEnd(24) + o.validationLevel + " / " + o.validationAction +
        "  obligatorios: " + o.validator.$jsonSchema.required.join(", ") + "  | incumplen: " + invalidos);
});

titulo("5. Identificadores y tipos BSON de un documento");
printjson(base.evaluaciones.aggregate([{$sort: {_id: 1}}, {$limit: 1}, {$project: {
    _id: 1, tipo_id: {$type: "$_id"}, estudiante_id: 1, tipo_estudiante_id: {$type: "$estudiante_id"},
    grupo_materia_id: 1, materia_id: 1, grupo_id: 1, profesor_id: 1,
    fecha_creacion: 1, tipo_fecha: {$type: "$fecha_creacion"}}}]).toArray()[0]);

titulo("6. Consulta por estudiante usando índice");
printjson(base.historial_academico.findOne({estudiante_id: 3}, {_id: 1, estudiante_id: 1, "periodos.periodo": 1}));
print("índice usado: " + (JSON.stringify(base.historial_academico.find({estudiante_id: 3}).explain().queryPlanner.winningPlan)
    .match(/"indexName":"([^"]+)"|EXPRESS[A-Z_]*/) || ["", "no identificado"]).slice(0, 2).filter(Boolean).pop());

titulo("7. Espacio ocupado (límite del plan gratuito: 512 MB entre datos e índices)");
const s = base.stats();
// Number(): Atlas puede devolver estos valores en un tipo que, al sumar, se concatena.
const datos = Number(s.dataSize), enIndices = Number(s.indexSize);
print("datos sin comprimir: " + MiB(datos) + " | índices: " + MiB(enIndices) +
    " | suma: " + MiB(datos + enIndices) + " (" + (100 * (datos + enIndices) / 512e6).toFixed(1) + " % de 512 MB)");
