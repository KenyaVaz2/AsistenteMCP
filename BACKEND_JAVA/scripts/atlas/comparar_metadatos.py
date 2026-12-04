#!/usr/bin/env python3
"""Compara validadores, opciones e índices de dos volcados (JSON extendido canónico).

  comparar_metadatos.py ORIGEN DESTINO
"""
import json
import sys
from pathlib import Path

from_dir = Path(__file__).resolve().parent
sys.path.insert(0, str(from_dir))
from comparar_bson import COLECCIONES  # noqa: E402


def leer(carpeta, nombre):
    m = json.loads((Path(carpeta) / f"{nombre}.metadata.json").read_text(encoding="utf-8"))
    # Texto sin reordenar: el orden de las llaves de un índice es significativo.
    indices = {i["name"]: json.dumps({k: v for k, v in i.items() if k != "ns"}) for i in m["indexes"]}
    return json.dumps(m.get("options", {})), indices, m.get("type", "collection")


fallas = total = 0
for nombre in COLECCIONES:
    opciones_a, indices_a, tipo_a = leer(sys.argv[1], nombre)
    opciones_b, indices_b, tipo_b = leer(sys.argv[2], nombre)
    malos = sorted(k for k in indices_a.keys() | indices_b.keys() if indices_a.get(k) != indices_b.get(k))
    iguales = opciones_a == opciones_b and tipo_a == tipo_b
    fallas += (not iguales) + len(malos)
    total += len(indices_b)
    print(f"{nombre:24} validador y opciones {'idénticos' if iguales else 'DISTINTOS'}  "
          f"índices {len(indices_b)}/{len(indices_a)}  distintos: {malos or 'ninguno'}")
print(f"Índices en el destino: {total}")
print("METADATOS IDÉNTICOS" if not fallas else "LOS METADATOS DIFIEREN")
sys.exit(1 if fallas else 0)
