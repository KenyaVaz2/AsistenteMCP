#!/usr/bin/env python3
"""Ejecuta un archivo .sql como administrador de asistente_mcp en YugabyteDB.

Uso (desde BACKEND_JAVA):  python3 scripts/yugabyte/administrar.py scripts/yugabyte/ARCHIVO.sql
Lee YB_HOST y las lineas comentadas "# YB_ADMIN_USER=" y "# YB_ADMIN_PASSWORD=" de
mcp-server/secretos.properties. La contrasena nunca se imprime ni va en la linea de comandos.
Requiere psql y el certificado ~/.postgresql/root.crt.
"""
import os
import re
import subprocess
import sys
from pathlib import Path

if len(sys.argv) != 2:
    sys.exit(__doc__)
secretos = Path(__file__).resolve().parents[2] / "mcp-server" / "secretos.properties"
valores = {}
for linea in secretos.read_text(encoding="utf-8").splitlines():
    m = re.match(r"^\s*(?:#\s*(?=YB_ADMIN_))?(YB_HOST|YB_ADMIN_USER|YB_ADMIN_PASSWORD)\s*=(.*)$", linea)
    if m:
        valores[m[1]] = m[2].strip()
faltan = [c for c in ("YB_HOST", "YB_ADMIN_USER", "YB_ADMIN_PASSWORD") if not valores.get(c)]
if faltan:
    sys.exit("Faltan en secretos.properties: " + ", ".join(faltan))
certificado = os.path.expanduser("~/.postgresql/root.crt")
conexion = (f"host={valores['YB_HOST']} port=5433 user={valores['YB_ADMIN_USER']} dbname=asistente_mcp "
            f"sslmode=verify-full sslrootcert={certificado}")
r = subprocess.run(["psql", "-X", "-v", "ON_ERROR_STOP=1", conexion, "-f", sys.argv[1]],
                   env=dict(os.environ, PGPASSWORD=valores["YB_ADMIN_PASSWORD"], PGCONNECT_TIMEOUT="20"),
                   capture_output=True, text=True, timeout=180)
print((r.stdout + r.stderr).replace(valores["YB_ADMIN_PASSWORD"], "********").replace(valores["YB_HOST"], "<host>"))
sys.exit(r.returncode)
