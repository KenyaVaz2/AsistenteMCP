#!/usr/bin/env python3
"""Pruebas de SOLO LECTURA contra la aplicacion publicada.

Uso:  python3 scripts/azure/probar_publico.py https://NOMBRE.azurewebsites.net [carpeta_evidencias]
Los tokens se leen de ~/Documentos/RespaldosAsistenteMCP/azure/credenciales_azure.properties y no se
escriben en la salida ni en las evidencias.
"""
import datetime
import json
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

if len(sys.argv) < 2:
    sys.exit(__doc__)
BASE = sys.argv[1].rstrip("/")
RAIZ = Path.home() / "Documentos" / "RespaldosAsistenteMCP" / "azure"
SALIDA = Path(sys.argv[2]) if len(sys.argv) > 2 else RAIZ / ("pruebas_" + datetime.datetime.now().strftime("%Y%m%d_%H%M%S"))
SALIDA.mkdir(parents=True, exist_ok=True)
TOKENS = dict(l.split("=", 1) for l in (RAIZ / "credenciales_azure.properties").read_text().splitlines() if "=" in l)
API, MCP = TOKENS["API_AUTH_TOKEN"], TOKENS["MCP_AUTH_TOKEN"]
LISTAS = ["estudiantes", "profesores", "materias", "grupos", "programas-academicos"]
lineas, fallas = [], 0


class SinRedireccion(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def pedir(ruta, token=None, cuerpo=None, url=None):
    cabeceras = {"Authorization": "Bearer " + token} if token else {}
    if cuerpo is not None:
        cabeceras.update({"Content-Type": "application/json", "Accept": "application/json, text/event-stream"})
    peticion = urllib.request.Request(url or BASE + ruta, headers=cabeceras,
                                      data=None if cuerpo is None else json.dumps(cuerpo).encode())
    try:
        with urllib.request.build_opener(SinRedireccion).open(peticion, timeout=120) as r:
            return r.status, r.read(), r.headers
    except urllib.error.HTTPError as e:
        return e.code, e.read(), e.headers


def comprobar(nombre, condicion, detalle=""):
    global fallas
    fallas += not condicion
    lineas.append(f"{'OK   ' if condicion else 'FALLA'} {nombre:55} {detalle}")
    print(lineas[-1])


inicio = time.time()
estado, cuerpo, _ = pedir("/v3/api-docs")
comprobar("OpenAPI publico", estado == 200, f"{estado} en {time.time() - inicio:.1f} s")
documento = json.loads(cuerpo)
servidores = [s["url"] for s in documento.get("servers", [])]
if BASE.startswith("https://"):
    comprobar("Swagger usa la URL https", all(u.startswith("https://") for u in servidores), servidores)
    estado, _, cab = pedir("", url="http://" + BASE[len("https://"):] + "/v3/api-docs")
    comprobar("HTTP redirige a HTTPS", estado in (301, 302, 307, 308) and cab.get("Location", "").startswith("https://"), estado)
estado, cuerpo, _ = pedir("/swagger-ui/index.html")
comprobar("Swagger UI", estado == 200, estado)

ruta = "/estudiantes?pagina=0&tamano=1"
for nombre, token, esperado in [("sin token", None, 401), ("token incorrecto", "0" * 64, 401), ("token MCP en REST", MCP, 403)]:
    estado = pedir(ruta, token)[0]
    comprobar(f"REST {nombre}", estado == esperado, estado)
lista_tools = {"jsonrpc": "2.0", "id": 1, "method": "tools/list"}
for nombre, token, esperado in [("sin token", None, 401), ("token de la API", API, 403)]:
    estado = pedir("/mcp", token, lista_tools)[0]
    comprobar(f"/mcp {nombre}", estado == esperado, estado)

boleta = None
for entidad in LISTAS:
    estado, cuerpo, _ = pedir(f"/{entidad}?pagina=0&tamano=1", API)
    datos = json.loads(cuerpo) if estado == 200 else {}
    total = datos.get("page", {}).get("totalElements", datos.get("totalElements"))
    comprobar(f"listado de {entidad}", estado == 200 and bool(total), f"{estado} total={total}")
    if entidad == "estudiantes" and estado == 200:
        boleta = datos["content"][0]["boleta"]
estado, cuerpo, _ = pedir("/mcp", MCP, lista_tools)
tools = json.loads(cuerpo)["result"]["tools"] if estado == 200 else []
comprobar("/mcp lista de tools", len(tools) == 13, f"{estado} tools={len(tools)}")
if boleta:
    estado, cuerpo, _ = pedir(f"/estudiantes/{boleta}/reporte", API)
    comprobar("expediente PDF", estado == 200 and cuerpo.startswith(b"%PDF"), f"{estado} {len(cuerpo)} bytes")

resumen = f"{datetime.datetime.now().astimezone():%Y-%m-%d %H:%M %Z}  {BASE}  comprobaciones={len(lineas)} fallas={fallas}"
print(resumen)
(SALIDA / "resumen.txt").write_text("\n".join(lineas + [resumen]) + "\n", encoding="utf-8")
(SALIDA / "tools.json").write_text(json.dumps(tools, ensure_ascii=False, indent=1), encoding="utf-8")
print("Evidencias:", SALIDA)
sys.exit(1 if fallas else 0)
