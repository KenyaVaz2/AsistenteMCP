// Verificación de solo lectura del destino contra el esquema y los conteos del respaldo.
load("/trabajo/conectar_destino.js");

const origen = JSON.parse(fs.readFileSync("/respaldo/huella_antes.json", "utf8")).colecciones;
let revisiones = 0, fallas = 0;
function revisar(nombre, correcto, detalle) {
    revisiones++;
    if (!correcto) fallas++;
    print((correcto ? "  OK     " : "  FALLA  ") + nombre + (detalle ? "  [" + detalle + "]" : ""));
}

print("Servidor: MongoDB " + base.version() + " | base: " + base.getName());
const actuales = existentes();
revisar("la base tiene exactamente las 3 colecciones",
    texto(actuales.map(c => c.name).sort()) === texto(esquema.colecciones.map(c => c.nombre).sort()),
    actuales.map(c => c.name).sort().join(", "));

let documentos = 0, indices = 0;
for (const c of esquema.colecciones) {
    print(c.nombre);
    const coleccion = base.getCollection(c.nombre);
    const info = actuales.find(a => a.name === c.nombre);
    revisar("validador y opciones idénticos al origen", !!info && texto(info.options) === texto(c.opciones),
        info ? info.options.validationLevel + " / " + info.options.validationAction : "no existe");

    const n = coleccion.countDocuments();
    documentos += n;
    revisar("número de documentos", n === origen[c.nombre].documentos, n + " de " + origen[c.nombre].documentos);

    const invalidos = coleccion.countDocuments({$nor: [c.opciones.validator]});
    revisar("documentos que incumplen el validador", invalidos === 0, String(invalidos));

    const reales = coleccion.getIndexes();
    indices += reales.length;
    revisar("número de índices", reales.length === c.indices.length, reales.length + " de " + c.indices.length);
    for (const esperado of c.indices) {
        const real = reales.find(i => i.name === esperado.name);
        revisar("índice " + esperado.name, !!real && firma(real) === firma(esperado),
            real ? JSON.stringify(real.key) + (real.unique ? " único" : "") : "no existe");
    }
}

revisar("total de documentos = 179702", documentos === 179702, String(documentos));
revisar("total de índices = 19", indices === 19, String(indices));
print("Revisiones: " + revisiones + " | fallas: " + fallas);
print(fallas === 0 ? "VERIFICACION CORRECTA" : "VERIFICACION CON FALLAS");
if (fallas > 0) quit(1);
