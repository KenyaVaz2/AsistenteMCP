#!/usr/bin/env python3
"""Genera la configuracion de Azure App Service fuera del repositorio. No se conecta a nada.

Crea en ~/Documentos/RespaldosAsistenteMCP/azure/ (permisos 600):
  credenciales_azure.properties  tokens NUEVOS para la aplicacion publicada (se conservan si ya existen)
  appsettings.json               variables para "Environment variables > Advanced edit" o az CLI
Los valores de las bases y de Gmail salen de mcp-server/secretos.properties. No imprime valores.
"""
import json
import os
import secrets
import sys
from pathlib import Path

os.umask(0o077)
backend = Path(__file__).resolve().parents[2]


def leer(ruta):
    pares = (l.split("=", 1) for l in ruta.read_text(encoding="utf-8").splitlines()
             if "=" in l and not l.lstrip().startswith("#"))
    return {c.strip(): v.strip() for c, v in pares}


locales = leer(backend / "mcp-server" / "secretos.properties")
de_secretos = ["YB_HOST", "YB_USER", "YB_PASSWORD", "ATLAS_HOST", "ATLAS_USER", "ATLAS_PASSWORD",
               "GMAIL_USER", "GMAIL_APP_PASSWORD"]
faltan = [c for c in de_secretos if not locales.get(c)]
if faltan:
    sys.exit("Faltan en secretos.properties: " + ", ".join(faltan))

destino = Path.home() / "Documentos" / "RespaldosAsistenteMCP" / "azure"
destino.mkdir(parents=True, exist_ok=True)
tokens = destino / "credenciales_azure.properties"
if not tokens.exists():
    tokens.write_text(f"API_AUTH_TOKEN={secrets.token_hex(32)}\nMCP_AUTH_TOKEN={secrets.token_hex(32)}\n",
                      encoding="utf-8")
publicos = leer(tokens)
assert len(publicos["API_AUTH_TOKEN"]) >= 32 and publicos["API_AUTH_TOKEN"] != publicos["MCP_AUTH_TOKEN"]
assert publicos["API_AUTH_TOKEN"] != locales.get("API_AUTH_TOKEN"), "usa tokens distintos a los locales"

variables = {
    "SPRING_PROFILES_ACTIVE": "cloud",
    "JAVA_OPTS": "-Dserver.port=80 -Xms128m -Xmx384m -XX:MaxMetaspaceSize=192m -XX:+UseSerialGC",
    "WEBSITES_CONTAINER_START_TIME_LIMIT": "600",
    "SERVER_FORWARD_HEADERS_STRATEGY": "framework",
    "JPA_SHOW_SQL": "false",
    "YB_SSLROOTCERT": "/home/site/certs/root.crt",
    **{c: locales[c] for c in de_secretos},
    **publicos,
}
(destino / "appsettings.json").write_text(
    json.dumps([{"name": c, "value": v, "slotSetting": False} for c, v in variables.items()], indent=2),
    encoding="utf-8")
for f in (tokens, destino / "appsettings.json"):
    f.chmod(0o600)
print(f"{len(variables)} variables en {destino / 'appsettings.json'}")
print("Nombres:", ", ".join(variables))
print(f"Tokens de la aplicacion publicada: {tokens}")
