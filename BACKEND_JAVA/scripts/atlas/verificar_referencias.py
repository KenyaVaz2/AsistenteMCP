#!/usr/bin/env python3
"""Comprueba que cada referencia de los documentos exista en YugabyteDB (solo lectura).

  verificar_referencias.py CARPETA_BSON [secretos.properties]

Usa YB_HOST, YB_USER y YB_PASSWORD; la contraseña se entrega a psql por el entorno y no se
imprime. La sesión se abre en modo de solo lectura.
"""
import os
import struct
import subprocess
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from comparar_bson import COLECCIONES, documentos  # noqa: E402

TABLAS = {"estudiante_id": "estudiantes", "grupo_materia_id": "grupos_materia", "materia_id": "materias",
          "grupo_id": "grupos", "profesor_id": "profesores"}
COMBINACION = ("grupo_materia_id", "materia_id", "grupo_id", "profesor_id")


def decodificar(datos, inicio=0):
    """Decodifica un documento BSON con los tipos que usa la base; falla ante cualquier otro."""
    fin = inicio + struct.unpack_from("<i", datos, inicio)[0] - 1
    pos, campos = inicio + 4, []
    while pos < fin:
        tipo = datos[pos]
        corte = datos.index(0, pos + 1)
        nombre = datos[pos + 1:corte].decode()
        pos = corte + 1
        if tipo in (3, 4):
            largo = struct.unpack_from("<i", datos, pos)[0]
            valor = decodificar(datos, pos)
            if tipo == 4:
                valor = [v for _, _, v in valor]
        elif tipo == 2:
            largo = 4 + struct.unpack_from("<i", datos, pos)[0]
            valor = None
        else:
            largo = {1: 8, 7: 12, 8: 1, 9: 8, 10: 0, 16: 4, 18: 8}[tipo]
            valor = struct.unpack_from("<i", datos, pos)[0] if tipo == 16 else None
        campos.append((nombre, tipo, valor))
        pos += largo
    return campos


def recorrer(valor, estado):
    if isinstance(valor, list) and valor and isinstance(valor[0], tuple):
        presentes = {}
        for nombre, tipo, v in valor:
            if nombre.endswith("_id") and nombre != "_id":
                if nombre not in TABLAS:
                    estado["otros"].add(nombre)
                elif tipo != 16:
                    estado["no_int"] += 1
                else:
                    presentes[nombre] = v
                    estado["ids"][nombre][v] += 1
            recorrer(v, estado)
        if all(c in presentes for c in COMBINACION):
            estado["combinaciones"][tuple(presentes[c] for c in COMBINACION)] += 1
    elif isinstance(valor, list):
        for v in valor:
            recorrer(v, estado)


def consultar(secretos):
    v = {}
    for linea in Path(secretos).read_text(encoding="utf-8").splitlines():
        if linea.strip() and not linea.lstrip().startswith("#") and "=" in linea:
            k, x = linea.split("=", 1)
            v[k.strip()] = x.strip()
    faltan = [k for k in ("YB_HOST", "YB_USER", "YB_PASSWORD") if not v.get(k)]
    if faltan:
        sys.exit(f"ERROR: faltan {', '.join(faltan)} en {secretos}")
    entorno = dict(os.environ, PGPASSWORD=v["YB_PASSWORD"], PGOPTIONS="-c default_transaction_read_only=on",
                   PGHOST=v["YB_HOST"], PGPORT=v.get("YB_PORT", "5433"), PGUSER=v["YB_USER"],
                   PGDATABASE=v.get("YB_DATABASE", "asistente_mcp"), PGSSLMODE=v.get("YB_SSLMODE", "verify-full"),
                   PGSSLROOTCERT=v.get("YB_SSLROOTCERT", os.path.expanduser("~/.postgresql/root.crt")),
                   PGCONNECT_TIMEOUT="20")
    consulta = " UNION ALL ".join(f"SELECT '{c}', id::text FROM {t}" for c, t in TABLAS.items())
    consulta += (" UNION ALL SELECT 'combinacion', concat_ws(',', id, materia_id, grupo_id, profesor_id)"
                 " FROM grupos_materia")
    r = subprocess.run(["psql", "-X", "-A", "-t", "-F", "|", "-v", "ON_ERROR_STOP=1", "-c", consulta],
                       env=entorno, capture_output=True, text=True, timeout=180)
    if r.returncode:
        sys.exit("ERROR al consultar YugabyteDB:\n" + r.stderr.strip())
    ids, combinaciones = {c: set() for c in TABLAS}, set()
    for linea in r.stdout.splitlines():
        campo, valor = linea.split("|", 1)
        if campo == "combinacion":
            combinaciones.add(tuple(int(x) for x in valor.split(",")))
        else:
            ids[campo].add(int(valor))
    return ids, combinaciones


def main():
    carpeta = Path(sys.argv[1])
    secretos = sys.argv[2] if len(sys.argv) > 2 else Path(__file__).resolve().parents[2] / "mcp-server/secretos.properties"
    estado = {"ids": {c: Counter() for c in TABLAS}, "combinaciones": Counter(), "otros": set(), "no_int": 0}
    total = 0
    for nombre in COLECCIONES:
        for _, doc in documentos(carpeta / f"{nombre}.bson"):
            total += 1
            recorrer(decodificar(doc), estado)
    ids, combinaciones = consultar(secretos)

    fallas = 0
    print(f"Documentos revisados: {total}")
    for campo, tabla in TABLAS.items():
        usados = estado["ids"][campo]
        huerfanos = usados.keys() - ids[campo]
        fallas += len(huerfanos)
        print(f"  {campo:17} -> {tabla:15} referencias {sum(usados.values()):>7}  distintas {len(usados):>6}  "
              f"sin registro {len(huerfanos)}")
        if huerfanos:
            print("      ejemplos:", sorted(huerfanos)[:5])
    malas = estado["combinaciones"].keys() - combinaciones
    fallas += len(malas) + estado["no_int"] + len(estado["otros"])
    print(f"  combinaciones grupo_materia/materia/grupo/profesor: {sum(estado['combinaciones'].values())} "
          f"(distintas {len(estado['combinaciones'])}), que no coinciden con grupos_materia: {len(malas)}")
    print(f"  referencias que no son int32: {estado['no_int']}   campos *_id desconocidos: {sorted(estado['otros'])}")
    print("REFERENCIAS CORRECTAS" if not fallas else "HAY REFERENCIAS INCORRECTAS")
    sys.exit(1 if fallas else 0)


if __name__ == "__main__":
    main()
