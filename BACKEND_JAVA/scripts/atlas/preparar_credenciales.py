#!/usr/bin/env python3
"""Convierte un archivo MONGODB_USERNAME / MONGODB_PASSWORD / MONGODB_URI en los dos
archivos privados que usan las herramientas, para que la contraseña nunca vaya en un comando.
No imprime credenciales.

  preparar_credenciales.py ARCHIVO CARPETA_SALIDA atlas|ensayo
"""
import json
import os
import re
import sys
from urllib.parse import parse_qsl, quote, urlencode

# Solo se aceptan el clúster AsistenteMCP de Atlas o el contenedor temporal de ensayo.
PERMITIDOS = {"atlas": ("mongodb+srv", r"asistentemcp\.[a-z0-9]+\.mongodb\.net"),
              "ensayo": ("mongodb", r"127\.0\.0\.1:27017")}


def leer(ruta):
    valores = {}
    with open(ruta, encoding="utf-8") as f:
        for linea in f:
            linea = linea.strip()
            if not linea or linea.startswith("#") or "=" not in linea:
                continue
            clave, valor = linea.split("=", 1)
            valor = valor.strip()
            if len(valor) > 1 and valor[0] == valor[-1] and valor[0] in "\"'":
                valor = valor[1:-1]
            valores[clave.replace("export ", "").strip()] = valor
    faltan = [k for k in ("MONGODB_USERNAME", "MONGODB_PASSWORD", "MONGODB_URI") if not valores.get(k)]
    if faltan:
        sys.exit(f"ERROR: faltan valores en {ruta}: {', '.join(faltan)}")
    return valores


def privado(ruta, texto):
    with os.fdopen(os.open(ruta, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600), "w") as f:
        f.write(texto)


def main():
    archivo, salida, tipo = sys.argv[1:4]
    v = leer(archivo)
    esquema, _, resto = v["MONGODB_URI"].partition("://")
    resto = resto.rsplit("@", 1)[-1]                      # sin usuario ni contraseña
    resto, _, consulta = resto.partition("?")
    servidor = resto.split("/", 1)[0]
    protocolo, patron = PERMITIDOS[tipo]
    if esquema != protocolo or not re.fullmatch(patron, servidor.lower()):
        sys.exit(f"ERROR: MONGODB_URI no apunta al destino '{tipo}' permitido")
    opciones = [(k, x) for k, x in parse_qsl(consulta) if k.lower() != "authsource"]
    opciones.append(("authSource", "admin"))
    sin_clave = f"{esquema}://{servidor}/?{urlencode(opciones)}"
    usuario, clave = v["MONGODB_USERNAME"], v["MONGODB_PASSWORD"]
    con_clave = sin_clave.replace("://", f"://{quote(usuario, safe='')}:{quote(clave, safe='')}@", 1)

    privado(os.path.join(salida, "entorno"),
            f"DESTINO_URI={sin_clave}\nDESTINO_USUARIO={usuario}\nDESTINO_CLAVE={clave}\nHOME=/tmp\n")
    privado(os.path.join(salida, "herramientas.yaml"), f"uri: {json.dumps(con_clave)}\n")
    print(f"Destino: {tipo} ({servidor})")


if __name__ == "__main__":
    main()
