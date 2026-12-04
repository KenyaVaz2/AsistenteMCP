#!/usr/bin/env python3
"""Genera, a partir de la base MySQL, los scripts de datos para YugabyteDB.

Solo LEE MySQL (una transaccion de solo lectura con instantanea consistente), usando el cliente
mysql que ya trae el contenedor. No requiere instalar nada.

Uso (desde BACKEND_JAVA, con el contenedor de MySQL encendido):
    python3 scripts/yugabyte/generar_seed.py [contenedor]      # por defecto: mcp-mysql

Escribe junto a este archivo:
    seed_yugabyte.sql        datos con sus IDs originales (NO se sube a git)
    secuencias_yugabyte.sql  proximos valores de las columnas IDENTITY
    verificar_yugabyte.sql   verificacion con los valores esperados (solo lee)
"""
import hashlib
import os
import re
import subprocess
import sys
from datetime import datetime
from pathlib import Path

CONTENEDOR = sys.argv[1] if len(sys.argv) > 1 else "mcp-mysql"
DESTINO = Path(__file__).resolve().parent

# Orden de insercion segun las llaves foraneas
TABLAS = ["programas_academicos", "estudiantes", "materias", "profesores", "salones",
          "grupos", "grupos_materia", "horarios", "inscripciones", "archivos"]

TEXTO = {"varchar", "char", "text", "enum"}
BINARIO = {"blob", "longblob", "mediumblob", "tinyblob", "binary", "varbinary"}

# Datos que se exportan con su valor sintetico original (proyectoBackend, seed.sql) porque en MySQL
# se modificaron durante pruebas. MySQL no se toca. (tabla, id) -> (columnas de control, valores)
CORRECCIONES = {
    ("estudiantes", "3"): ({"boleta": "2025000003"},
                           {"nombre": "Sofía Ramírez Torres", "correo": "sofia.ramirez@alumno.mx"}),
}

# Llaves foraneas: (restriccion, tabla, columna, tabla referida)
FORANEAS = [
    ("fk_estudiantes_programas", "estudiantes", "programa_academico_id", "programas_academicos"),
    ("fk_materias_programas", "materias", "programa_academico_id", "programas_academicos"),
    ("fk_grupos_materias_grupos", "grupos_materia", "grupo_id", "grupos"),
    ("fk_grupo_materias_materias", "grupos_materia", "materia_id", "materias"),
    ("fk_grupo_materias_profesores", "grupos_materia", "profesor_id", "profesores"),
    ("fk_horario_grupo_materia", "horarios", "grupo_materia_id", "grupos_materia"),
    ("fk_horarios_salones", "horarios", "salon_id", "salones"),
    ("fk_inscripciones_estudiantes", "inscripciones", "estudiante_id", "estudiantes"),
    ("fk_inscripciones_grupo_materias", "inscripciones", "grupo_materia_id", "grupos_materia"),
    ("fk_archivos_estudiantes", "archivos", "estudiante_id", "estudiantes"),
]

UNICAS = [
    ("uq_programas_clave", "programas_academicos", "clave"),
    ("uq_estudiantes_boleta", "estudiantes", "boleta"),
    ("uq_estudiantes_telefono", "estudiantes", "telefono"),
    ("uq_materias_clave", "materias", "clave"),
    ("uq_profesores_numero_empleado", "profesores", "numero_empleado"),
    ("uq_profesores_correo", "profesores", "correo"),
    ("uq_profesores_telefono", "profesores", "telefono"),
    ("uq_salones_numero", "salones", "numero"),
    ("uq_grupos_clave_periodo", "grupos", "clave_grupo, periodo"),
    ("uq_grupo_materia", "grupos_materia", "grupo_id, materia_id"),
    ("uq_inscripciones_estudiante_materia", "inscripciones", "estudiante_id, grupo_materia_id"),
]

INDICES = ["idx_estudiantes_programa", "idx_materias_programa", "idx_grupos_materia_materia",
           "idx_grupos_materia_profesor", "idx_horarios_grupo_materia", "idx_horarios_salon",
           "idx_inscripciones_grupo_materia", "idx_archivos_estudiante"]

INDICES_CI = ["ux_programas_clave_ci", "ux_estudiantes_boleta_ci", "ux_estudiantes_telefono_ci",
              "ux_materias_clave_ci", "ux_profesores_numero_empleado_ci", "ux_profesores_correo_ci",
              "ux_profesores_telefono_ci", "ux_salones_numero_ci", "ux_grupos_clave_periodo_ci"]


def mysql(sql):
    """Ejecuta SQL en el contenedor; la contrasena se toma del propio contenedor."""
    orden = ('MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot -N -B --raw '
             '--default-character-set=utf8mb4 --max-allowed-packet=1G "$MYSQL_DATABASE"')
    proceso = subprocess.run(["docker", "exec", "-i", CONTENEDOR, "sh", "-c", orden],
                             input=sql.encode(), capture_output=True)
    if proceso.returncode != 0:
        sys.exit("Error de MySQL: " + proceso.stderr.decode(errors="replace"))
    return proceso.stdout.decode("utf-8")


def leer_columnas():
    salida = mysql("SELECT table_name, column_name, data_type FROM information_schema.columns "
                   "WHERE table_schema = DATABASE() ORDER BY table_name, ordinal_position;")
    columnas = {}
    for linea in salida.splitlines():
        tabla, columna, tipo = linea.split("\t")
        columnas.setdefault(tabla, []).append((columna, tipo.lower()))
    if set(columnas) != set(TABLAS):
        sys.exit("Las tablas de MySQL no son las esperadas: " + ", ".join(sorted(columnas)))
    return columnas


def leer_datos(columnas):
    sql = ["SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;",
           "START TRANSACTION WITH CONSISTENT SNAPSHOT, READ ONLY;"]
    for tabla in TABLAS:
        # Texto y binarios viajan en hexadecimal: no hay ambiguedad con tabuladores ni saltos
        expresiones = [f"HEX(`{c}`)" if t in TEXTO | BINARIO else f"`{c}`" for c, t in columnas[tabla]]
        sql.append(f"SELECT '#TABLA', '{tabla}';")
        sql.append(f"SELECT 'F', {', '.join(expresiones)} FROM `{tabla}` ORDER BY id;")
    sql.append("COMMIT;")

    datos, actual = {}, None
    for linea in mysql("\n".join(sql)).split("\n"):
        if not linea:
            continue
        partes = linea.split("\t")
        if partes[0] == "#TABLA":
            actual = partes[1]
            datos[actual] = []
            continue
        fila = []
        for valor, (columna, tipo) in zip(partes[1:], columnas[actual], strict=True):
            if valor == "NULL":
                sys.exit(f"NULL inesperado en {actual}.{columna}")
            if tipo in TEXTO:
                texto = bytes.fromhex(valor).decode("utf-8")
                if "\x00" in texto or "\x1f" in texto:
                    sys.exit(f"Caracter no admitido en {actual}.{columna}")
                fila.append(texto)
            elif tipo in BINARIO:
                fila.append(bytes.fromhex(valor))
            else:
                fila.append(valor)
        datos[actual].append(fila)
    return datos


def corregir(columnas, datos):
    for (tabla, identificador), (control, valores) in CORRECCIONES.items():
        nombres = [c for c, _ in columnas[tabla]]
        filas = [f for f in datos[tabla] if f[nombres.index("id")] == identificador]
        if len(filas) != 1 or any(filas[0][nombres.index(c)] != v for c, v in control.items()):
            sys.exit(f"No se encontro el registro a corregir: {tabla} id {identificador}")
        for columna, valor in valores.items():
            filas[0][nombres.index(columna)] = valor
        print(f"Correccion aplicada solo a los scripts: {tabla} id {identificador} ({', '.join(valores)})")


def leer_contadores():
    """Proximo AUTO_INCREMENT de cada tabla, tal como lo declara SHOW CREATE TABLE."""
    contadores = {}
    for tabla in TABLAS:
        encontrado = re.search(r"\) ENGINE=.*?\bAUTO_INCREMENT=(\d+)", mysql(f"SHOW CREATE TABLE `{tabla}`;"))
        contadores[tabla] = int(encontrado.group(1)) if encontrado else 1
    return contadores


def para_copy(valor):
    """Formato de texto de COPY."""
    if isinstance(valor, bytes):
        return "\\\\x" + valor.hex()
    return valor.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r")


def huella(filas):
    """md5 de los md5 de cada fila (columnas separadas por chr(31)), en orden de id."""
    resumen = hashlib.md5()
    for fila in filas:
        linea = "\x1f".join(v.hex() if isinstance(v, bytes) else v for v in fila)
        resumen.update(hashlib.md5(linea.encode("utf-8")).hexdigest().encode())
    return resumen.hexdigest()


def expresion_yb(columna, tipo):
    if tipo in BINARIO:
        return f"encode({columna}, 'hex')"
    if tipo == "datetime":
        return f"to_char({columna}, 'YYYY-MM-DD HH24:MI:SS')"
    return f"{columna}::text"


def cabecera(titulo, ahora):
    return [f"-- {titulo}", f"-- Generado por generar_seed.py el {ahora} a partir de MySQL. No editar a mano.",
            "", "\\set ON_ERROR_STOP on", "SET client_encoding = 'UTF8';", "SET datestyle = 'ISO, YMD';", "",
            "DO $$ BEGIN",
            "    IF current_database() <> 'asistente_mcp' THEN",
            "        RAISE EXCEPTION 'Conectate a la base asistente_mcp (actual: %)', current_database();",
            "    END IF;",
            "END $$;", ""]


def escribir_seed(columnas, datos, ahora):
    ruta = DESTINO / "seed_yugabyte.sql"
    descriptor = os.open(ruta, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    os.fchmod(descriptor, 0o600)
    with os.fdopen(descriptor, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(cabecera("DATOS (contiene datos de la base: NO subir a git)", ahora)) + "\n")
        f.write("-- Solo carga sobre tablas vacias\nDO $$ BEGIN\n    IF ")
        f.write("\n       OR ".join(f"EXISTS (SELECT 1 FROM {t})" for t in TABLAS))
        f.write(" THEN\n        RAISE EXCEPTION 'Las tablas ya tienen datos';\n    END IF;\nEND $$;\n\n")
        f.write("-- Una sola transaccion: si algo falla no queda una carga a medias\n"
                "SET yb_default_copy_from_rows_per_transaction = 0;\nBEGIN;\n")
        for tabla in TABLAS:
            f.write(f"\n\\echo Cargando {tabla}: {len(datos[tabla])} filas\n")
            if datos[tabla]:
                f.write(f"COPY {tabla} ({', '.join(c for c, _ in columnas[tabla])}) FROM stdin;\n")
                for fila in datos[tabla]:
                    f.write("\t".join(map(para_copy, fila)) + "\n")
                f.write("\\.\n")
        f.write("\nCOMMIT;\n\\echo Carga completa\n")


def escribir_secuencias(datos, contadores, ahora):
    lineas = cabecera("PROXIMOS VALORES DE LAS COLUMNAS IDENTITY (mismos que el AUTO_INCREMENT de MySQL)", ahora)
    for tabla in TABLAS:
        siguiente = proximo(datos, contadores, tabla)
        lineas.append(f"SELECT '{tabla}' AS tabla, setval(pg_get_serial_sequence('{tabla}', 'id'),\n"
                      f"       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM {tabla}), {siguiente}), false) AS proximo_id;")
    (DESTINO / "secuencias_yugabyte.sql").write_text("\n".join(lineas) + "\n", encoding="utf-8")


def proximo(datos, contadores, tabla):
    maximo = max((int(f[0]) for f in datos[tabla]), default=0)
    return max(maximo + 1, contadores[tabla])


def escribir_verificacion(columnas, datos, contadores, ahora):
    consultas = []

    def revisar(seccion, nombre, esperado, consulta):
        consultas.append(f"SELECT {len(consultas) + 1} AS n, '{seccion}'::text AS seccion, '{nombre}'::text AS revision,\n"
                         f"       '{esperado}'::text AS esperado, ({consulta})::text AS obtenido")

    revisar("base", "colocada", "true", "SELECT yb_is_database_colocated()")
    for t in TABLAS:
        revisar("conteo", t, len(datos[t]), f"SELECT count(*) FROM {t}")
    revisar("conteo", "total", sum(map(len, datos.values())),
            "SELECT " + " + ".join(f"(SELECT count(*) FROM {t})" for t in TABLAS))
    for t in TABLAS:
        ids = [int(f[0]) for f in datos[t]]
        rango = f"{min(ids)}..{max(ids)}" if ids else "sin filas"
        revisar("ids", t, rango, f"SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM {t}")
    for t in TABLAS:
        campos = ", ".join(expresion_yb(c, tipo) for c, tipo in columnas[t])
        revisar("contenido", t, huella(datos[t]),
                f"SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), {campos})), '' ORDER BY id), '')) FROM {t}")
    for t in TABLAS:
        revisar("proximo id", t, proximo(datos, contadores, t),
                f"SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM {t}_id_seq")

    restricciones = "SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND convalidated AND contype = "
    for tipo, nombre, cantidad in (("p", "primarias", 10), ("f", "foraneas", 10), ("u", "unicas", 11), ("c", "check", 2)):
        revisar("restricciones", nombre, cantidad, restricciones + f"'{tipo}'")
    definicion = "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = "
    for t in TABLAS:
        revisar("llave primaria", t, "PRIMARY KEY (id)",
                f"SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint "
                f"WHERE conrelid = '{t}'::regclass AND contype = 'p'")
    for nombre, tabla, columna, referida in FORANEAS:
        revisar("llave foranea", nombre,
                f"FOREIGN KEY ({columna}) REFERENCES {referida}(id) ON UPDATE CASCADE ON DELETE RESTRICT",
                definicion + f"'{nombre}'")
        revisar("huerfanos", f"{tabla}.{columna}", 0,
                f"SELECT count(*) FROM {tabla} h LEFT JOIN {referida} p ON p.id = h.{columna} WHERE p.id IS NULL")
    for nombre, tabla, cols in UNICAS:
        revisar("unica", nombre, f"UNIQUE ({cols})", definicion + f"'{nombre}'")
    for nombre in INDICES + INDICES_CI:
        unico = "true" if nombre in INDICES_CI else "false"
        revisar("indice", nombre, f"valido, unico={unico}",
                "SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text "
                f"FROM pg_index WHERE indexrelid = to_regclass('public.{nombre}')")

    tipos = {"int": "integer", "bigint": "bigint", "date": "date", "time": "time(0) without time zone",
             "datetime": "timestamp(0) without time zone", "longblob": "bytea"}
    longitudes = dict(re.findall(r"(\S+)\t(\d+)", mysql(
        "SELECT CONCAT(table_name,'.',column_name), character_maximum_length FROM information_schema.columns "
        "WHERE table_schema = DATABASE() AND data_type = 'varchar';")))
    for t in TABLAS:
        for c, tipo in columnas[t]:
            if tipo == "varchar":
                esperado = f"character varying({longitudes[f'{t}.{c}']})"
            elif tipo == "enum":
                esperado = "dia_semana" if c == "dia" else "character varying(10)"
            else:
                esperado = tipos[tipo]
            revisar("columna", f"{t}.{c}", f"{esperado} not null",
                    "SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END "
                    f"FROM pg_attribute WHERE attrelid = '{t}'::regclass AND attname = '{c}'")

    revisar("enum", "orden de dia_semana", "LUNES,MARTES,MIERCOLES,JUEVES,VIERNES",
            "SELECT string_agg(enumlabel, ',' ORDER BY enumsortorder) FROM pg_enum WHERE enumtypid = 'dia_semana'::regtype")
    dias = ["LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES"]
    columnas_horarios = [c for c, _ in columnas["horarios"]]
    presentes = {f[columnas_horarios.index("dia")] for f in datos["horarios"]}
    revisar("enum", "ORDER BY dia", ",".join(d for d in dias if d in presentes),
            "SELECT string_agg(dia::text, ',' ORDER BY dia) FROM (SELECT DISTINCT dia FROM horarios) d")

    lineas = cabecera("VERIFICACION DE LA MIGRACION (no modifica las tablas)", ahora)
    lineas += ["-- Ejecutar despues de secuencias_yugabyte.sql y antes de usar la aplicacion: la seccion",
               "-- \"proximo id\" deja de coincidir en cuanto se insertan registros nuevos.", "",
               "CREATE TEMP TABLE verificacion AS", "\nUNION ALL\n".join(consultas) + ";", "",
               "\\pset pager off",
               "SELECT seccion, revision, esperado, obtenido,",
               "       CASE WHEN esperado IS NOT DISTINCT FROM obtenido THEN 'OK' ELSE 'FALLA' END AS resultado",
               "FROM verificacion ORDER BY n;", "",
               "SELECT count(*) AS revisiones,",
               "       count(*) FILTER (WHERE esperado IS DISTINCT FROM obtenido) AS fallas",
               "FROM verificacion;", "",
               "DO $$ BEGIN",
               "    IF EXISTS (SELECT 1 FROM verificacion WHERE esperado IS DISTINCT FROM obtenido) THEN",
               "        RAISE EXCEPTION 'La verificacion encontro diferencias';",
               "    END IF;",
               "END $$;",
               "\\echo VERIFICACION CORRECTA"]
    (DESTINO / "verificar_yugabyte.sql").write_text("\n".join(lineas) + "\n", encoding="utf-8")


def main():
    ahora = datetime.now().strftime("%Y-%m-%d %H:%M")
    columnas = leer_columnas()
    datos = leer_datos(columnas)
    corregir(columnas, datos)
    contadores = leer_contadores()
    escribir_seed(columnas, datos, ahora)
    escribir_secuencias(datos, contadores, ahora)
    escribir_verificacion(columnas, datos, contadores, ahora)
    for tabla in TABLAS:
        print(f"{tabla:22} filas={len(datos[tabla]):7}  proximo_id={proximo(datos, contadores, tabla)}")
    print(f"{'TOTAL':22} filas={sum(map(len, datos.values())):7}")


if __name__ == "__main__":
    main()
