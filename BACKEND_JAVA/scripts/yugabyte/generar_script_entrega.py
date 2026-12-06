#!/usr/bin/env python3
"""Genera el script SQL unico de la entrega (DDL + DML con INSERT) a partir de los scripts existentes.

Uso, desde BACKEND_JAVA:  python3 scripts/yugabyte/generar_script_entrega.py [archivo_de_salida]

Lee init_yugabyte.sql (tablas), seed_yugabyte.sql (datos en formato COPY, fuera de git) y
secuencias_yugabyte.sql, y escribe un solo .sql que se puede ejecutar con psql/ysqlsh o desde un cliente
grafico (DBeaver, pgAdmin): sin comandos de psql ni COPY. Funciona en YugabyteDB y en PostgreSQL.
Solo lee archivos locales; no se conecta a ninguna base.
"""
import re
import sys
from datetime import datetime
from pathlib import Path

AQUI = Path(__file__).resolve().parent
SALIDA = Path(sys.argv[1]) if len(sys.argv) > 1 else AQUI.parents[1] / "entrega" / "script_asistente_mcp.sql"
LOTE = 500
ESCAPES = {"b": "\b", "f": "\f", "n": "\n", "r": "\r", "t": "\t", "v": "\v", "\\": "\\"}


def sin_guardas(texto):
    """Quita los comandos de psql y las protecciones propias del procedimiento de migracion."""
    texto = re.sub(r"^\\.*\n", "", texto, flags=re.M)                       # \set, \echo
    texto = re.sub(r"^DO \$\$.*?END \$\$;\n", "", texto, flags=re.M | re.S)  # guardas
    texto = re.sub(r"^SET yb_default_copy.*\n", "", texto, flags=re.M)
    return texto


def valor(campo):
    if campo == r"\N":
        return "NULL"
    campo = re.sub(r"\\(.)", lambda m: ESCAPES.get(m.group(1), m.group(1)), campo)
    return "'" + campo.replace("'", "''") + "'"


def inserts(semilla):
    bloques = re.findall(r"^COPY (\w+) \(([^)]*)\) FROM stdin;\n(.*?)^\\\.$", semilla, flags=re.M | re.S)
    salida, total = [], 0
    for tabla, columnas, cuerpo in bloques:
        filas = [f for f in cuerpo.split("\n") if f != ""]
        total += len(filas)
        if not filas:
            salida.append(f"-- {tabla}: sin filas\n")
            continue
        salida.append(f"-- {tabla}: {len(filas)} filas")
        for i in range(0, len(filas), LOTE):
            valores = ",\n".join("  (" + ", ".join(valor(c) for c in f.split("\t")) + ")" for f in filas[i:i + LOTE])
            salida.append(f"INSERT INTO {tabla} ({columnas}) VALUES\n{valores};")
        salida.append("")
    return "\n".join(salida), len(bloques), total


ddl = sin_guardas((AQUI / "init_yugabyte.sql").read_text(encoding="utf-8"))
ddl = ddl[ddl.index("-- TIPOS"):]  # sin el encabezado de uso del procedimiento de migracion
dml, tablas, filas = inserts((AQUI / "seed_yugabyte.sql").read_text(encoding="utf-8"))
secuencias = sin_guardas((AQUI / "secuencias_yugabyte.sql").read_text(encoding="utf-8"))
cabecera = f"""-- =====================================================================================
-- AsistenteMCP: script SQL de la entrega (DDL + DML)         Generado el {datetime.now():%Y-%m-%d}
-- Motor: YugabyteDB (YSQL), compatible con PostgreSQL.  {tablas} tablas, {filas:,} registros de prueba.
--
-- Uso:
--   1) Crear una base vacia (en YugabyteDB se recomienda con colocacion):
--        CREATE DATABASE asistente_mcp WITH COLOCATION = true;      -- en PostgreSQL: CREATE DATABASE asistente_mcp;
--   2) Conectarse a ella y ejecutar este archivo completo (psql -f, ysqlsh -f, DBeaver, pgAdmin...).
--   No usa DROP: si las tablas ya existen, se detiene.
--   Los datos son sinteticos. La carga de datos va en una sola transaccion.
-- =====================================================================================

SET client_encoding = 'UTF8';
SET datestyle = 'ISO, YMD';

-- ------------------------------------------------------------------ 1. DDL: tablas, indices y restricciones
"""
contenido = (cabecera + ddl.strip() + "\n\n-- ------------------------------------------------------------------ 2. DML: datos de prueba\nBEGIN;\n\n"
             + dml + "\nCOMMIT;\n\n-- ------------------------------------------------------------------ 3. Siguiente valor de cada ID\n"
             + secuencias.replace("SET client_encoding = 'UTF8';\n", "").replace("SET datestyle = 'ISO, YMD';\n", "").strip() + "\n")
SALIDA.parent.mkdir(parents=True, exist_ok=True)
SALIDA.write_text(contenido, encoding="utf-8")
SALIDA.chmod(0o600)
print(f"{SALIDA}  ({SALIDA.stat().st_size / 1e6:.1f} MB, {tablas} tablas con datos, {filas:,} filas)")
