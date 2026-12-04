#!/usr/bin/env python3
"""Compara volcados .bson documento por documento, byte por byte (solo biblioteca estándar).

Dos documentos con los mismos bytes tienen los mismos valores, tipos BSON, ObjectId y
orden de campos. El orden de los documentos dentro del archivo no importa.

  comparar_bson.py inventario CARPETA [--huella huella.json]
  comparar_bson.py comparar ORIGEN DESTINO [--faltantes CARPETA]
"""
import argparse
import hashlib
import json
import struct
import sys
from pathlib import Path

COLECCIONES = ("evaluaciones", "historial_academico", "trayectoria_academica")


def documentos(ruta):
    """Entrega (ObjectId, bytes) de cada documento de un archivo .bson."""
    with open(ruta, "rb") as f:
        while True:
            cabecera = f.read(4)
            if not cabecera:
                return
            largo = struct.unpack("<i", cabecera)[0]
            doc = cabecera + f.read(largo - 4)
            if len(doc) != largo or doc[-1] != 0:
                sys.exit(f"ERROR: {ruta} está truncado o dañado")
            if doc[4:9] != b"\x07_id\x00":
                sys.exit(f"ERROR: {ruta}: hay un documento cuyo primer campo no es un _id ObjectId")
            yield doc[9:21], doc


def leer(carpeta, nombre):
    ruta = Path(carpeta) / f"{nombre}.bson"
    resumen = {}
    if ruta.exists():
        for oid, doc in documentos(ruta):
            if oid in resumen:
                sys.exit(f"ERROR: _id repetido en {ruta}: {oid.hex()}")
            resumen[oid] = hashlib.sha256(doc).digest()
    return resumen


def huella(resumen):
    total = hashlib.sha256()
    for oid in sorted(resumen):
        total.update(oid + resumen[oid])
    return total.hexdigest()[:16]


def comprobar_archivos(carpeta):
    extra = sorted(p.stem for p in Path(carpeta).glob("*.bson") if p.stem not in COLECCIONES)
    if extra:
        sys.exit(f"ERROR: colecciones inesperadas en {carpeta}: {extra}")


def inventario(args):
    comprobar_archivos(args.carpeta)
    esperado = json.loads(Path(args.huella).read_text())["colecciones"] if args.huella else None
    total, fallas = 0, 0
    for nombre in COLECCIONES:
        r = leer(args.carpeta, nombre)
        total += len(r)
        nota = ""
        if esperado is not None:
            ok = len(r) == esperado[nombre]["documentos"]
            fallas += not ok
            nota = "coincide con el origen" if ok else f"ERROR: en el origen hay {esperado[nombre]['documentos']}"
        print(f"{nombre:24} {len(r):>8} documentos  huella {huella(r)}  {nota}")
    print(f"{'TOTAL':24} {total:>8} documentos")
    return 1 if fallas else 0


def comparar(args):
    comprobar_archivos(args.origen)
    comprobar_archivos(args.destino)
    totales = [0, 0, 0, 0, 0]
    pendientes = {}
    for nombre in COLECCIONES:
        a, b = leer(args.origen, nombre), leer(args.destino, nombre)
        faltan = a.keys() - b.keys()
        sobran = b.keys() - a.keys()
        distintos = [k for k in a.keys() & b.keys() if a[k] != b[k]]
        iguales = len(a.keys() & b.keys()) - len(distintos)
        for i, v in enumerate((len(a), iguales, len(faltan), len(sobran), len(distintos))):
            totales[i] += v
        print(f"{nombre:24} origen {len(a):>7}  idénticos {iguales:>7}  faltan {len(faltan):>6}  "
              f"sobran {len(sobran):>3}  distintos {len(distintos):>3}  huellas {huella(a)} / {huella(b)}")
        for k in sorted(distintos)[:5] + sorted(sobran)[:5]:
            print(f"    revisar _id {k.hex()}")
        pendientes[nombre] = faltan
    origen, iguales, faltan, sobran, distintos = totales
    print(f"{'TOTAL':24} origen {origen:>7}  idénticos {iguales:>7}  faltan {faltan:>6}  "
          f"sobran {sobran:>3}  distintos {distintos:>3}")

    if args.faltantes:
        if sobran or distintos:
            print("NO SE PUEDE REANUDAR: el destino tiene documentos que no son los del respaldo.")
            return 1
        salida = Path(args.faltantes)
        salida.mkdir(parents=True, exist_ok=True)
        for nombre, ids in pendientes.items():
            if ids:
                with open(salida / f"{nombre}.bson", "wb") as f:
                    for oid, doc in documentos(Path(args.origen) / f"{nombre}.bson"):
                        if oid in ids:
                            f.write(doc)
        print(f"Documentos pendientes escritos: {faltan}")
        return 0
    correcto = not (faltan or sobran or distintos)
    print("CONTENIDO IDÉNTICO" if correcto else "HAY DIFERENCIAS")
    return 0 if correcto else 1


def main():
    p = argparse.ArgumentParser()
    sub = p.add_subparsers(dest="orden", required=True)
    i = sub.add_parser("inventario")
    i.add_argument("carpeta")
    i.add_argument("--huella")
    c = sub.add_parser("comparar")
    c.add_argument("origen")
    c.add_argument("destino")
    c.add_argument("--faltantes")
    args = p.parse_args()
    sys.exit(inventario(args) if args.orden == "inventario" else comparar(args))


if __name__ == "__main__":
    main()
