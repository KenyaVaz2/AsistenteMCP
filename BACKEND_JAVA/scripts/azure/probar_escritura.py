#!/usr/bin/env python3
"""Prueba de ESCRITURA controlada contra la aplicacion publicada.

Uso:  python3 scripts/azure/probar_escritura.py https://NOMBRE.azurewebsites.net DIRECCION_DE_CORREO

Crea un estudiante identificable (PRUEBA...), envia UN solo correo con el expediente a DIRECCION_DE_CORREO,
sube, descarga y elimina archivos, y al final elimina todo lo creado. No toca MongoDB (la aplicacion solo
puede insertar ahi y no podria limpiar). El correo nunca se reintenta. Los tokens se leen de
~/Documentos/RespaldosAsistenteMCP/azure/credenciales_azure.properties; ni ellos ni la direccion de destino
se escriben en la salida o en las evidencias.
"""
import base64
import datetime
import hashlib
import json
import random
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

if len(sys.argv) != 3:
    sys.exit(__doc__)
BASE, DESTINO = sys.argv[1].rstrip("/"), sys.argv[2].strip()
RAIZ = Path.home() / "Documentos" / "RespaldosAsistenteMCP" / "azure"
SALIDA = RAIZ / ("escritura_" + datetime.datetime.now().strftime("%Y%m%d_%H%M%S"))
SALIDA.mkdir(parents=True, exist_ok=True)
SALIDA.chmod(0o700)
TOKENS = dict(l.split("=", 1) for l in (RAIZ / "credenciales_azure.properties").read_text().splitlines() if "=" in l)
API = TOKENS["API_AUTH_TOKEN"]
BOLETA = "PRUEBA" + datetime.datetime.now().strftime("%m%d%H%M")
TELEFONO = "55" + "".join(random.choice("0123456789") for _ in range(8))
PNG_NOMBRE = "prueba.png"
PNG = base64.b64decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==")
lineas, fallas = [], 0


def pedir(metodo, ruta, cuerpo=None, tipo=None):
    cabeceras = {"Authorization": "Bearer " + API}
    if tipo:
        cabeceras["Content-Type"] = tipo
    peticion = urllib.request.Request(BASE + ruta, headers=cabeceras, method=metodo, data=cuerpo)
    try:
        with urllib.request.urlopen(peticion, timeout=120) as r:
            return r.status, r.read()
    except urllib.error.HTTPError as e:
        return e.code, e.read()


def json_de(cuerpo):
    try:
        return json.loads(cuerpo)
    except ValueError:
        return {}


def comprobar(nombre, condicion, detalle=""):
    global fallas
    fallas += not condicion
    lineas.append(f"{'OK   ' if condicion else 'FALLA'} {nombre:58} {detalle}")
    print(lineas[-1])


def total_estudiantes():
    estado, cuerpo = pedir("GET", "/estudiantes?pagina=0&tamano=1")
    return json_de(cuerpo).get("page", {}).get("totalElements") if estado == 200 else None


def subir(nombre, tipo_mime, contenido):
    limite = uuid.uuid4().hex
    cuerpo = (f"--{limite}\r\nContent-Disposition: form-data; name=\"archivo\"; filename=\"{nombre}\"\r\n"
              f"Content-Type: {tipo_mime}\r\n\r\n").encode() + contenido + f"\r\n--{limite}--\r\n".encode()
    return pedir("POST", f"/estudiantes/{BOLETA}/archivos", cuerpo, f"multipart/form-data; boundary={limite}")


ruta = f"/estudiantes/{BOLETA}"
estado, _ = pedir("GET", ruta)
if estado != 404:
    sys.exit(f"Aborto: la boleta {BOLETA} ya existe o el servicio no responde ({estado}).")
antes = total_estudiantes()
comprobar("punto de partida", antes is not None, f"estudiantes={antes}")
creado, archivos = False, []
try:
    datos = {"boleta": BOLETA, "nombre": "PRUEBA Estudiante Temporal", "correo": "prueba@alumno.mx",
             "telefono": TELEFONO, "programaAcademico": "ISC"}
    estado, cuerpo = pedir("POST", "/estudiantes/registrarEstudiante", json.dumps(datos).encode(), "application/json")
    creado = estado == 201
    comprobar("registrar estudiante (sin correo de bienvenida)", creado, estado)
    if not creado:
        raise SystemExit(f"No se pudo registrar: {estado} {cuerpo[:200]!r}")
    estado, _ = pedir("POST", "/estudiantes/registrarEstudiante", json.dumps(datos).encode(), "application/json")
    comprobar("alta duplicada rechazada", estado == 409, estado)
    estado, cuerpo = pedir("PATCH", f"/estudiantes/actualizarEstudiante/{BOLETA}",
                           json.dumps({"correo": DESTINO}).encode(), "application/json")
    comprobar("actualizar correo", estado == 200 and json_de(cuerpo).get("correo") == DESTINO, estado)

    estado, cuerpo = pedir("POST", f"{ruta}/enviarExpediente")  # UN solo envio; nunca se reintenta
    respuesta = json_de(cuerpo)
    comprobar("enviar expediente por correo (Gmail desde Azure)", estado == 200 and respuesta.get("destinatario") == DESTINO,
              f"{estado} {respuesta.get('codigo', '')}")

    estado, cuerpo = subir(PNG_NOMBRE, "image/png", PNG)
    archivo = json_de(cuerpo)
    if estado == 201:
        archivos.append(archivo["id"])
    comprobar("subir archivo PNG", estado == 201, estado)
    estado, cuerpo = pedir("GET", f"{ruta}/archivos")
    comprobar("listar archivos", estado == 200 and PNG_NOMBRE in cuerpo.decode("utf-8", "replace"), estado)
    if archivos:
        estado, cuerpo = pedir("GET", f"{ruta}/archivos/{archivos[0]}/descargar")
        comprobar("descargar archivo (SHA-256 igual)", estado == 200 and hashlib.sha256(cuerpo).digest() == hashlib.sha256(PNG).digest(), estado)
    estado, _ = subir("malo.txt", "text/plain", b"no permitido")
    comprobar("archivo de tipo no permitido rechazado", estado == 400, estado)

    estado, cuerpo = pedir("POST", f"{ruta}/reporte/guardar")
    guardado = json_de(cuerpo)
    if estado == 201:
        archivos.append(guardado["id"])
    comprobar("generar y guardar expediente PDF", estado == 201, estado)
    estado, cuerpo = pedir("DELETE", f"/estudiantes/eliminarEstudiante/{BOLETA}")
    comprobar("baja rechazada mientras tenga archivos (409)", estado == 409, estado)
finally:
    for id_archivo in archivos:
        estado, _ = pedir("DELETE", f"{ruta}/archivos/{id_archivo}")
        comprobar(f"eliminar archivo {id_archivo}", estado == 200, estado)
    if creado:
        estado, _ = pedir("DELETE", f"/estudiantes/eliminarEstudiante/{BOLETA}")
        comprobar("eliminar estudiante de prueba", estado == 200, estado)
        estado, _ = pedir("GET", ruta)
        comprobar("el estudiante ya no existe", estado == 404, estado)
    despues = total_estudiantes()
    comprobar("total de estudiantes igual que al inicio", despues == antes, f"{antes} -> {despues}")
    resumen = (f"{datetime.datetime.now().astimezone():%Y-%m-%d %H:%M %Z}  {BASE}  boleta={BOLETA}  "
               f"comprobaciones={len(lineas)} fallas={fallas}")
    print(resumen)
    (SALIDA / "resumen.txt").write_text("\n".join(lineas + [resumen]) + "\n", encoding="utf-8")
    print("Evidencias:", SALIDA)
sys.exit(1 if fallas else 0)
