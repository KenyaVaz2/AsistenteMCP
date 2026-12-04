-- VERIFICACION DE LA MIGRACION (no modifica las tablas)
-- Generado por generar_seed.py el 2026-12-02 22:40 a partir de MySQL. No editar a mano.

\set ON_ERROR_STOP on
SET client_encoding = 'UTF8';
SET datestyle = 'ISO, YMD';

DO $$ BEGIN
    IF current_database() <> 'asistente_mcp' THEN
        RAISE EXCEPTION 'Conectate a la base asistente_mcp (actual: %)', current_database();
    END IF;
END $$;

-- Ejecutar despues de secuencias_yugabyte.sql y antes de usar la aplicacion: la seccion
-- "proximo id" deja de coincidir en cuanto se insertan registros nuevos.

CREATE TEMP TABLE verificacion AS
SELECT 1 AS n, 'base'::text AS seccion, 'colocada'::text AS revision,
       'true'::text AS esperado, (SELECT yb_is_database_colocated())::text AS obtenido
UNION ALL
SELECT 2 AS n, 'conteo'::text AS seccion, 'programas_academicos'::text AS revision,
       '3'::text AS esperado, (SELECT count(*) FROM programas_academicos)::text AS obtenido
UNION ALL
SELECT 3 AS n, 'conteo'::text AS seccion, 'estudiantes'::text AS revision,
       '10001'::text AS esperado, (SELECT count(*) FROM estudiantes)::text AS obtenido
UNION ALL
SELECT 4 AS n, 'conteo'::text AS seccion, 'materias'::text AS revision,
       '162'::text AS esperado, (SELECT count(*) FROM materias)::text AS obtenido
UNION ALL
SELECT 5 AS n, 'conteo'::text AS seccion, 'profesores'::text AS revision,
       '180'::text AS esperado, (SELECT count(*) FROM profesores)::text AS obtenido
UNION ALL
SELECT 6 AS n, 'conteo'::text AS seccion, 'salones'::text AS revision,
       '70'::text AS esperado, (SELECT count(*) FROM salones)::text AS obtenido
UNION ALL
SELECT 7 AS n, 'conteo'::text AS seccion, 'grupos'::text AS revision,
       '907'::text AS esperado, (SELECT count(*) FROM grupos)::text AS obtenido
UNION ALL
SELECT 8 AS n, 'conteo'::text AS seccion, 'grupos_materia'::text AS revision,
       '5832'::text AS esperado, (SELECT count(*) FROM grupos_materia)::text AS obtenido
UNION ALL
SELECT 9 AS n, 'conteo'::text AS seccion, 'horarios'::text AS revision,
       '10367'::text AS esperado, (SELECT count(*) FROM horarios)::text AS obtenido
UNION ALL
SELECT 10 AS n, 'conteo'::text AS seccion, 'inscripciones'::text AS revision,
       '173887'::text AS esperado, (SELECT count(*) FROM inscripciones)::text AS obtenido
UNION ALL
SELECT 11 AS n, 'conteo'::text AS seccion, 'archivos'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM archivos)::text AS obtenido
UNION ALL
SELECT 12 AS n, 'conteo'::text AS seccion, 'total'::text AS revision,
       '201409'::text AS esperado, (SELECT (SELECT count(*) FROM programas_academicos) + (SELECT count(*) FROM estudiantes) + (SELECT count(*) FROM materias) + (SELECT count(*) FROM profesores) + (SELECT count(*) FROM salones) + (SELECT count(*) FROM grupos) + (SELECT count(*) FROM grupos_materia) + (SELECT count(*) FROM horarios) + (SELECT count(*) FROM inscripciones) + (SELECT count(*) FROM archivos))::text AS obtenido
UNION ALL
SELECT 13 AS n, 'ids'::text AS seccion, 'programas_academicos'::text AS revision,
       '1..3'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM programas_academicos)::text AS obtenido
UNION ALL
SELECT 14 AS n, 'ids'::text AS seccion, 'estudiantes'::text AS revision,
       '1..10001'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM estudiantes)::text AS obtenido
UNION ALL
SELECT 15 AS n, 'ids'::text AS seccion, 'materias'::text AS revision,
       '1..162'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM materias)::text AS obtenido
UNION ALL
SELECT 16 AS n, 'ids'::text AS seccion, 'profesores'::text AS revision,
       '1..180'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM profesores)::text AS obtenido
UNION ALL
SELECT 17 AS n, 'ids'::text AS seccion, 'salones'::text AS revision,
       '1..70'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM salones)::text AS obtenido
UNION ALL
SELECT 18 AS n, 'ids'::text AS seccion, 'grupos'::text AS revision,
       '1..1659'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM grupos)::text AS obtenido
UNION ALL
SELECT 19 AS n, 'ids'::text AS seccion, 'grupos_materia'::text AS revision,
       '1..11919'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM grupos_materia)::text AS obtenido
UNION ALL
SELECT 20 AS n, 'ids'::text AS seccion, 'horarios'::text AS revision,
       '2..23839'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM horarios)::text AS obtenido
UNION ALL
SELECT 21 AS n, 'ids'::text AS seccion, 'inscripciones'::text AS revision,
       '1..359999'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM inscripciones)::text AS obtenido
UNION ALL
SELECT 22 AS n, 'ids'::text AS seccion, 'archivos'::text AS revision,
       'sin filas'::text AS esperado, (SELECT COALESCE(min(id) || '..' || max(id), 'sin filas') FROM archivos)::text AS obtenido
UNION ALL
SELECT 23 AS n, 'contenido'::text AS seccion, 'programas_academicos'::text AS revision,
       '26c5e3adabb986f4870d6af17d70fb4b'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, nombre::text, clave::text, creditos_totales::text)), '' ORDER BY id), '')) FROM programas_academicos)::text AS obtenido
UNION ALL
SELECT 24 AS n, 'contenido'::text AS seccion, 'estudiantes'::text AS revision,
       '22781fa9ce8242ee99d160d201b989a5'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, programa_academico_id::text, boleta::text, nombre::text, correo::text, telefono::text)), '' ORDER BY id), '')) FROM estudiantes)::text AS obtenido
UNION ALL
SELECT 25 AS n, 'contenido'::text AS seccion, 'materias'::text AS revision,
       '9544ad16b1ad49c987d379aa1d627f35'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, programa_academico_id::text, clave::text, nombre::text, creditos::text, semestre::text)), '' ORDER BY id), '')) FROM materias)::text AS obtenido
UNION ALL
SELECT 26 AS n, 'contenido'::text AS seccion, 'profesores'::text AS revision,
       '98d15eeebfc328d4303f79bcfbddf177'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, numero_empleado::text, nombre::text, correo::text, telefono::text)), '' ORDER BY id), '')) FROM profesores)::text AS obtenido
UNION ALL
SELECT 27 AS n, 'contenido'::text AS seccion, 'salones'::text AS revision,
       '33014f86f67174abd5814e83bf28f404'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, numero::text, capacidad::text, tipo::text)), '' ORDER BY id), '')) FROM salones)::text AS obtenido
UNION ALL
SELECT 28 AS n, 'contenido'::text AS seccion, 'grupos'::text AS revision,
       '1ab7094a196df980e3f26683e90135fb'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, clave_grupo::text, periodo::text, semestre::text)), '' ORDER BY id), '')) FROM grupos)::text AS obtenido
UNION ALL
SELECT 29 AS n, 'contenido'::text AS seccion, 'grupos_materia'::text AS revision,
       'ada9b0a38fe236edfb457ae941c02a4f'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, grupo_id::text, materia_id::text, profesor_id::text, cupo::text)), '' ORDER BY id), '')) FROM grupos_materia)::text AS obtenido
UNION ALL
SELECT 30 AS n, 'contenido'::text AS seccion, 'horarios'::text AS revision,
       '383e2ff8c29f092261460a5d1c1312c7'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, grupo_materia_id::text, salon_id::text, dia::text, hora_inicio::text, hora_fin::text)), '' ORDER BY id), '')) FROM horarios)::text AS obtenido
UNION ALL
SELECT 31 AS n, 'contenido'::text AS seccion, 'inscripciones'::text AS revision,
       '9dce7333573cdd5eee1af3d73a6ba852'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, estudiante_id::text, grupo_materia_id::text, fecha_inscripcion::text, estado::text)), '' ORDER BY id), '')) FROM inscripciones)::text AS obtenido
UNION ALL
SELECT 32 AS n, 'contenido'::text AS seccion, 'archivos'::text AS revision,
       'd41d8cd98f00b204e9800998ecf8427e'::text AS esperado, (SELECT md5(COALESCE(string_agg(md5(concat_ws(chr(31), id::text, estudiante_id::text, nombre::text, tipo_mime::text, tamano::text, encode(contenido, 'hex'), to_char(fecha_subida, 'YYYY-MM-DD HH24:MI:SS'))), '' ORDER BY id), '')) FROM archivos)::text AS obtenido
UNION ALL
SELECT 33 AS n, 'proximo id'::text AS seccion, 'programas_academicos'::text AS revision,
       '4'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM programas_academicos_id_seq)::text AS obtenido
UNION ALL
SELECT 34 AS n, 'proximo id'::text AS seccion, 'estudiantes'::text AS revision,
       '10004'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM estudiantes_id_seq)::text AS obtenido
UNION ALL
SELECT 35 AS n, 'proximo id'::text AS seccion, 'materias'::text AS revision,
       '163'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM materias_id_seq)::text AS obtenido
UNION ALL
SELECT 36 AS n, 'proximo id'::text AS seccion, 'profesores'::text AS revision,
       '181'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM profesores_id_seq)::text AS obtenido
UNION ALL
SELECT 37 AS n, 'proximo id'::text AS seccion, 'salones'::text AS revision,
       '71'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM salones_id_seq)::text AS obtenido
UNION ALL
SELECT 38 AS n, 'proximo id'::text AS seccion, 'grupos'::text AS revision,
       '1660'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM grupos_id_seq)::text AS obtenido
UNION ALL
SELECT 39 AS n, 'proximo id'::text AS seccion, 'grupos_materia'::text AS revision,
       '11920'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM grupos_materia_id_seq)::text AS obtenido
UNION ALL
SELECT 40 AS n, 'proximo id'::text AS seccion, 'horarios'::text AS revision,
       '23840'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM horarios_id_seq)::text AS obtenido
UNION ALL
SELECT 41 AS n, 'proximo id'::text AS seccion, 'inscripciones'::text AS revision,
       '360000'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM inscripciones_id_seq)::text AS obtenido
UNION ALL
SELECT 42 AS n, 'proximo id'::text AS seccion, 'archivos'::text AS revision,
       '4'::text AS esperado, (SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM archivos_id_seq)::text AS obtenido
UNION ALL
SELECT 43 AS n, 'restricciones'::text AS seccion, 'primarias'::text AS revision,
       '10'::text AS esperado, (SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND convalidated AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 44 AS n, 'restricciones'::text AS seccion, 'foraneas'::text AS revision,
       '10'::text AS esperado, (SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND convalidated AND contype = 'f')::text AS obtenido
UNION ALL
SELECT 45 AS n, 'restricciones'::text AS seccion, 'unicas'::text AS revision,
       '11'::text AS esperado, (SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND convalidated AND contype = 'u')::text AS obtenido
UNION ALL
SELECT 46 AS n, 'restricciones'::text AS seccion, 'check'::text AS revision,
       '2'::text AS esperado, (SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND convalidated AND contype = 'c')::text AS obtenido
UNION ALL
SELECT 47 AS n, 'llave primaria'::text AS seccion, 'programas_academicos'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'programas_academicos'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 48 AS n, 'llave primaria'::text AS seccion, 'estudiantes'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'estudiantes'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 49 AS n, 'llave primaria'::text AS seccion, 'materias'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'materias'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 50 AS n, 'llave primaria'::text AS seccion, 'profesores'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'profesores'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 51 AS n, 'llave primaria'::text AS seccion, 'salones'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'salones'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 52 AS n, 'llave primaria'::text AS seccion, 'grupos'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'grupos'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 53 AS n, 'llave primaria'::text AS seccion, 'grupos_materia'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'grupos_materia'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 54 AS n, 'llave primaria'::text AS seccion, 'horarios'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'horarios'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 55 AS n, 'llave primaria'::text AS seccion, 'inscripciones'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'inscripciones'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 56 AS n, 'llave primaria'::text AS seccion, 'archivos'::text AS revision,
       'PRIMARY KEY (id)'::text AS esperado, (SELECT regexp_replace(pg_get_constraintdef(oid), ' (ASC|HASH)', '') FROM pg_constraint WHERE conrelid = 'archivos'::regclass AND contype = 'p')::text AS obtenido
UNION ALL
SELECT 57 AS n, 'llave foranea'::text AS seccion, 'fk_estudiantes_programas'::text AS revision,
       'FOREIGN KEY (programa_academico_id) REFERENCES programas_academicos(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_estudiantes_programas')::text AS obtenido
UNION ALL
SELECT 58 AS n, 'huerfanos'::text AS seccion, 'estudiantes.programa_academico_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM estudiantes h LEFT JOIN programas_academicos p ON p.id = h.programa_academico_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 59 AS n, 'llave foranea'::text AS seccion, 'fk_materias_programas'::text AS revision,
       'FOREIGN KEY (programa_academico_id) REFERENCES programas_academicos(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_materias_programas')::text AS obtenido
UNION ALL
SELECT 60 AS n, 'huerfanos'::text AS seccion, 'materias.programa_academico_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM materias h LEFT JOIN programas_academicos p ON p.id = h.programa_academico_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 61 AS n, 'llave foranea'::text AS seccion, 'fk_grupos_materias_grupos'::text AS revision,
       'FOREIGN KEY (grupo_id) REFERENCES grupos(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_grupos_materias_grupos')::text AS obtenido
UNION ALL
SELECT 62 AS n, 'huerfanos'::text AS seccion, 'grupos_materia.grupo_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM grupos_materia h LEFT JOIN grupos p ON p.id = h.grupo_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 63 AS n, 'llave foranea'::text AS seccion, 'fk_grupo_materias_materias'::text AS revision,
       'FOREIGN KEY (materia_id) REFERENCES materias(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_grupo_materias_materias')::text AS obtenido
UNION ALL
SELECT 64 AS n, 'huerfanos'::text AS seccion, 'grupos_materia.materia_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM grupos_materia h LEFT JOIN materias p ON p.id = h.materia_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 65 AS n, 'llave foranea'::text AS seccion, 'fk_grupo_materias_profesores'::text AS revision,
       'FOREIGN KEY (profesor_id) REFERENCES profesores(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_grupo_materias_profesores')::text AS obtenido
UNION ALL
SELECT 66 AS n, 'huerfanos'::text AS seccion, 'grupos_materia.profesor_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM grupos_materia h LEFT JOIN profesores p ON p.id = h.profesor_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 67 AS n, 'llave foranea'::text AS seccion, 'fk_horario_grupo_materia'::text AS revision,
       'FOREIGN KEY (grupo_materia_id) REFERENCES grupos_materia(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_horario_grupo_materia')::text AS obtenido
UNION ALL
SELECT 68 AS n, 'huerfanos'::text AS seccion, 'horarios.grupo_materia_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM horarios h LEFT JOIN grupos_materia p ON p.id = h.grupo_materia_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 69 AS n, 'llave foranea'::text AS seccion, 'fk_horarios_salones'::text AS revision,
       'FOREIGN KEY (salon_id) REFERENCES salones(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_horarios_salones')::text AS obtenido
UNION ALL
SELECT 70 AS n, 'huerfanos'::text AS seccion, 'horarios.salon_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM horarios h LEFT JOIN salones p ON p.id = h.salon_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 71 AS n, 'llave foranea'::text AS seccion, 'fk_inscripciones_estudiantes'::text AS revision,
       'FOREIGN KEY (estudiante_id) REFERENCES estudiantes(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_inscripciones_estudiantes')::text AS obtenido
UNION ALL
SELECT 72 AS n, 'huerfanos'::text AS seccion, 'inscripciones.estudiante_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM inscripciones h LEFT JOIN estudiantes p ON p.id = h.estudiante_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 73 AS n, 'llave foranea'::text AS seccion, 'fk_inscripciones_grupo_materias'::text AS revision,
       'FOREIGN KEY (grupo_materia_id) REFERENCES grupos_materia(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_inscripciones_grupo_materias')::text AS obtenido
UNION ALL
SELECT 74 AS n, 'huerfanos'::text AS seccion, 'inscripciones.grupo_materia_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM inscripciones h LEFT JOIN grupos_materia p ON p.id = h.grupo_materia_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 75 AS n, 'llave foranea'::text AS seccion, 'fk_archivos_estudiantes'::text AS revision,
       'FOREIGN KEY (estudiante_id) REFERENCES estudiantes(id) ON UPDATE CASCADE ON DELETE RESTRICT'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'fk_archivos_estudiantes')::text AS obtenido
UNION ALL
SELECT 76 AS n, 'huerfanos'::text AS seccion, 'archivos.estudiante_id'::text AS revision,
       '0'::text AS esperado, (SELECT count(*) FROM archivos h LEFT JOIN estudiantes p ON p.id = h.estudiante_id WHERE p.id IS NULL)::text AS obtenido
UNION ALL
SELECT 77 AS n, 'unica'::text AS seccion, 'uq_programas_clave'::text AS revision,
       'UNIQUE (clave)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_programas_clave')::text AS obtenido
UNION ALL
SELECT 78 AS n, 'unica'::text AS seccion, 'uq_estudiantes_boleta'::text AS revision,
       'UNIQUE (boleta)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_estudiantes_boleta')::text AS obtenido
UNION ALL
SELECT 79 AS n, 'unica'::text AS seccion, 'uq_estudiantes_telefono'::text AS revision,
       'UNIQUE (telefono)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_estudiantes_telefono')::text AS obtenido
UNION ALL
SELECT 80 AS n, 'unica'::text AS seccion, 'uq_materias_clave'::text AS revision,
       'UNIQUE (clave)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_materias_clave')::text AS obtenido
UNION ALL
SELECT 81 AS n, 'unica'::text AS seccion, 'uq_profesores_numero_empleado'::text AS revision,
       'UNIQUE (numero_empleado)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_profesores_numero_empleado')::text AS obtenido
UNION ALL
SELECT 82 AS n, 'unica'::text AS seccion, 'uq_profesores_correo'::text AS revision,
       'UNIQUE (correo)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_profesores_correo')::text AS obtenido
UNION ALL
SELECT 83 AS n, 'unica'::text AS seccion, 'uq_profesores_telefono'::text AS revision,
       'UNIQUE (telefono)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_profesores_telefono')::text AS obtenido
UNION ALL
SELECT 84 AS n, 'unica'::text AS seccion, 'uq_salones_numero'::text AS revision,
       'UNIQUE (numero)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_salones_numero')::text AS obtenido
UNION ALL
SELECT 85 AS n, 'unica'::text AS seccion, 'uq_grupos_clave_periodo'::text AS revision,
       'UNIQUE (clave_grupo, periodo)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_grupos_clave_periodo')::text AS obtenido
UNION ALL
SELECT 86 AS n, 'unica'::text AS seccion, 'uq_grupo_materia'::text AS revision,
       'UNIQUE (grupo_id, materia_id)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_grupo_materia')::text AS obtenido
UNION ALL
SELECT 87 AS n, 'unica'::text AS seccion, 'uq_inscripciones_estudiante_materia'::text AS revision,
       'UNIQUE (estudiante_id, grupo_materia_id)'::text AS esperado, (SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND conname = 'uq_inscripciones_estudiante_materia')::text AS obtenido
UNION ALL
SELECT 88 AS n, 'indice'::text AS seccion, 'idx_estudiantes_programa'::text AS revision,
       'valido, unico=false'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.idx_estudiantes_programa'))::text AS obtenido
UNION ALL
SELECT 89 AS n, 'indice'::text AS seccion, 'idx_materias_programa'::text AS revision,
       'valido, unico=false'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.idx_materias_programa'))::text AS obtenido
UNION ALL
SELECT 90 AS n, 'indice'::text AS seccion, 'idx_grupos_materia_materia'::text AS revision,
       'valido, unico=false'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.idx_grupos_materia_materia'))::text AS obtenido
UNION ALL
SELECT 91 AS n, 'indice'::text AS seccion, 'idx_grupos_materia_profesor'::text AS revision,
       'valido, unico=false'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.idx_grupos_materia_profesor'))::text AS obtenido
UNION ALL
SELECT 92 AS n, 'indice'::text AS seccion, 'idx_horarios_grupo_materia'::text AS revision,
       'valido, unico=false'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.idx_horarios_grupo_materia'))::text AS obtenido
UNION ALL
SELECT 93 AS n, 'indice'::text AS seccion, 'idx_horarios_salon'::text AS revision,
       'valido, unico=false'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.idx_horarios_salon'))::text AS obtenido
UNION ALL
SELECT 94 AS n, 'indice'::text AS seccion, 'idx_inscripciones_grupo_materia'::text AS revision,
       'valido, unico=false'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.idx_inscripciones_grupo_materia'))::text AS obtenido
UNION ALL
SELECT 95 AS n, 'indice'::text AS seccion, 'idx_archivos_estudiante'::text AS revision,
       'valido, unico=false'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.idx_archivos_estudiante'))::text AS obtenido
UNION ALL
SELECT 96 AS n, 'indice'::text AS seccion, 'ux_programas_clave_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_programas_clave_ci'))::text AS obtenido
UNION ALL
SELECT 97 AS n, 'indice'::text AS seccion, 'ux_estudiantes_boleta_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_estudiantes_boleta_ci'))::text AS obtenido
UNION ALL
SELECT 98 AS n, 'indice'::text AS seccion, 'ux_estudiantes_telefono_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_estudiantes_telefono_ci'))::text AS obtenido
UNION ALL
SELECT 99 AS n, 'indice'::text AS seccion, 'ux_materias_clave_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_materias_clave_ci'))::text AS obtenido
UNION ALL
SELECT 100 AS n, 'indice'::text AS seccion, 'ux_profesores_numero_empleado_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_profesores_numero_empleado_ci'))::text AS obtenido
UNION ALL
SELECT 101 AS n, 'indice'::text AS seccion, 'ux_profesores_correo_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_profesores_correo_ci'))::text AS obtenido
UNION ALL
SELECT 102 AS n, 'indice'::text AS seccion, 'ux_profesores_telefono_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_profesores_telefono_ci'))::text AS obtenido
UNION ALL
SELECT 103 AS n, 'indice'::text AS seccion, 'ux_salones_numero_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_salones_numero_ci'))::text AS obtenido
UNION ALL
SELECT 104 AS n, 'indice'::text AS seccion, 'ux_grupos_clave_periodo_ci'::text AS revision,
       'valido, unico=true'::text AS esperado, (SELECT CASE WHEN indisvalid THEN 'valido' ELSE 'invalido' END || ', unico=' || indisunique::text FROM pg_index WHERE indexrelid = to_regclass('public.ux_grupos_clave_periodo_ci'))::text AS obtenido
UNION ALL
SELECT 105 AS n, 'columna'::text AS seccion, 'programas_academicos.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'programas_academicos'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 106 AS n, 'columna'::text AS seccion, 'programas_academicos.nombre'::text AS revision,
       'character varying(150) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'programas_academicos'::regclass AND attname = 'nombre')::text AS obtenido
UNION ALL
SELECT 107 AS n, 'columna'::text AS seccion, 'programas_academicos.clave'::text AS revision,
       'character varying(20) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'programas_academicos'::regclass AND attname = 'clave')::text AS obtenido
UNION ALL
SELECT 108 AS n, 'columna'::text AS seccion, 'programas_academicos.creditos_totales'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'programas_academicos'::regclass AND attname = 'creditos_totales')::text AS obtenido
UNION ALL
SELECT 109 AS n, 'columna'::text AS seccion, 'estudiantes.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'estudiantes'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 110 AS n, 'columna'::text AS seccion, 'estudiantes.programa_academico_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'estudiantes'::regclass AND attname = 'programa_academico_id')::text AS obtenido
UNION ALL
SELECT 111 AS n, 'columna'::text AS seccion, 'estudiantes.boleta'::text AS revision,
       'character varying(20) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'estudiantes'::regclass AND attname = 'boleta')::text AS obtenido
UNION ALL
SELECT 112 AS n, 'columna'::text AS seccion, 'estudiantes.nombre'::text AS revision,
       'character varying(150) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'estudiantes'::regclass AND attname = 'nombre')::text AS obtenido
UNION ALL
SELECT 113 AS n, 'columna'::text AS seccion, 'estudiantes.correo'::text AS revision,
       'character varying(100) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'estudiantes'::regclass AND attname = 'correo')::text AS obtenido
UNION ALL
SELECT 114 AS n, 'columna'::text AS seccion, 'estudiantes.telefono'::text AS revision,
       'character varying(20) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'estudiantes'::regclass AND attname = 'telefono')::text AS obtenido
UNION ALL
SELECT 115 AS n, 'columna'::text AS seccion, 'materias.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'materias'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 116 AS n, 'columna'::text AS seccion, 'materias.programa_academico_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'materias'::regclass AND attname = 'programa_academico_id')::text AS obtenido
UNION ALL
SELECT 117 AS n, 'columna'::text AS seccion, 'materias.clave'::text AS revision,
       'character varying(50) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'materias'::regclass AND attname = 'clave')::text AS obtenido
UNION ALL
SELECT 118 AS n, 'columna'::text AS seccion, 'materias.nombre'::text AS revision,
       'character varying(150) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'materias'::regclass AND attname = 'nombre')::text AS obtenido
UNION ALL
SELECT 119 AS n, 'columna'::text AS seccion, 'materias.creditos'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'materias'::regclass AND attname = 'creditos')::text AS obtenido
UNION ALL
SELECT 120 AS n, 'columna'::text AS seccion, 'materias.semestre'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'materias'::regclass AND attname = 'semestre')::text AS obtenido
UNION ALL
SELECT 121 AS n, 'columna'::text AS seccion, 'profesores.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'profesores'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 122 AS n, 'columna'::text AS seccion, 'profesores.numero_empleado'::text AS revision,
       'character varying(50) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'profesores'::regclass AND attname = 'numero_empleado')::text AS obtenido
UNION ALL
SELECT 123 AS n, 'columna'::text AS seccion, 'profesores.nombre'::text AS revision,
       'character varying(50) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'profesores'::regclass AND attname = 'nombre')::text AS obtenido
UNION ALL
SELECT 124 AS n, 'columna'::text AS seccion, 'profesores.correo'::text AS revision,
       'character varying(50) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'profesores'::regclass AND attname = 'correo')::text AS obtenido
UNION ALL
SELECT 125 AS n, 'columna'::text AS seccion, 'profesores.telefono'::text AS revision,
       'character varying(20) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'profesores'::regclass AND attname = 'telefono')::text AS obtenido
UNION ALL
SELECT 126 AS n, 'columna'::text AS seccion, 'salones.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'salones'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 127 AS n, 'columna'::text AS seccion, 'salones.numero'::text AS revision,
       'character varying(50) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'salones'::regclass AND attname = 'numero')::text AS obtenido
UNION ALL
SELECT 128 AS n, 'columna'::text AS seccion, 'salones.capacidad'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'salones'::regclass AND attname = 'capacidad')::text AS obtenido
UNION ALL
SELECT 129 AS n, 'columna'::text AS seccion, 'salones.tipo'::text AS revision,
       'character varying(50) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'salones'::regclass AND attname = 'tipo')::text AS obtenido
UNION ALL
SELECT 130 AS n, 'columna'::text AS seccion, 'grupos.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 131 AS n, 'columna'::text AS seccion, 'grupos.clave_grupo'::text AS revision,
       'character varying(20) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos'::regclass AND attname = 'clave_grupo')::text AS obtenido
UNION ALL
SELECT 132 AS n, 'columna'::text AS seccion, 'grupos.periodo'::text AS revision,
       'character varying(20) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos'::regclass AND attname = 'periodo')::text AS obtenido
UNION ALL
SELECT 133 AS n, 'columna'::text AS seccion, 'grupos.semestre'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos'::regclass AND attname = 'semestre')::text AS obtenido
UNION ALL
SELECT 134 AS n, 'columna'::text AS seccion, 'grupos_materia.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos_materia'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 135 AS n, 'columna'::text AS seccion, 'grupos_materia.grupo_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos_materia'::regclass AND attname = 'grupo_id')::text AS obtenido
UNION ALL
SELECT 136 AS n, 'columna'::text AS seccion, 'grupos_materia.materia_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos_materia'::regclass AND attname = 'materia_id')::text AS obtenido
UNION ALL
SELECT 137 AS n, 'columna'::text AS seccion, 'grupos_materia.profesor_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos_materia'::regclass AND attname = 'profesor_id')::text AS obtenido
UNION ALL
SELECT 138 AS n, 'columna'::text AS seccion, 'grupos_materia.cupo'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'grupos_materia'::regclass AND attname = 'cupo')::text AS obtenido
UNION ALL
SELECT 139 AS n, 'columna'::text AS seccion, 'horarios.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'horarios'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 140 AS n, 'columna'::text AS seccion, 'horarios.grupo_materia_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'horarios'::regclass AND attname = 'grupo_materia_id')::text AS obtenido
UNION ALL
SELECT 141 AS n, 'columna'::text AS seccion, 'horarios.salon_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'horarios'::regclass AND attname = 'salon_id')::text AS obtenido
UNION ALL
SELECT 142 AS n, 'columna'::text AS seccion, 'horarios.dia'::text AS revision,
       'dia_semana not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'horarios'::regclass AND attname = 'dia')::text AS obtenido
UNION ALL
SELECT 143 AS n, 'columna'::text AS seccion, 'horarios.hora_inicio'::text AS revision,
       'time(0) without time zone not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'horarios'::regclass AND attname = 'hora_inicio')::text AS obtenido
UNION ALL
SELECT 144 AS n, 'columna'::text AS seccion, 'horarios.hora_fin'::text AS revision,
       'time(0) without time zone not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'horarios'::regclass AND attname = 'hora_fin')::text AS obtenido
UNION ALL
SELECT 145 AS n, 'columna'::text AS seccion, 'inscripciones.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'inscripciones'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 146 AS n, 'columna'::text AS seccion, 'inscripciones.estudiante_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'inscripciones'::regclass AND attname = 'estudiante_id')::text AS obtenido
UNION ALL
SELECT 147 AS n, 'columna'::text AS seccion, 'inscripciones.grupo_materia_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'inscripciones'::regclass AND attname = 'grupo_materia_id')::text AS obtenido
UNION ALL
SELECT 148 AS n, 'columna'::text AS seccion, 'inscripciones.fecha_inscripcion'::text AS revision,
       'date not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'inscripciones'::regclass AND attname = 'fecha_inscripcion')::text AS obtenido
UNION ALL
SELECT 149 AS n, 'columna'::text AS seccion, 'inscripciones.estado'::text AS revision,
       'character varying(10) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'inscripciones'::regclass AND attname = 'estado')::text AS obtenido
UNION ALL
SELECT 150 AS n, 'columna'::text AS seccion, 'archivos.id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'archivos'::regclass AND attname = 'id')::text AS obtenido
UNION ALL
SELECT 151 AS n, 'columna'::text AS seccion, 'archivos.estudiante_id'::text AS revision,
       'integer not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'archivos'::regclass AND attname = 'estudiante_id')::text AS obtenido
UNION ALL
SELECT 152 AS n, 'columna'::text AS seccion, 'archivos.nombre'::text AS revision,
       'character varying(255) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'archivos'::regclass AND attname = 'nombre')::text AS obtenido
UNION ALL
SELECT 153 AS n, 'columna'::text AS seccion, 'archivos.tipo_mime'::text AS revision,
       'character varying(100) not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'archivos'::regclass AND attname = 'tipo_mime')::text AS obtenido
UNION ALL
SELECT 154 AS n, 'columna'::text AS seccion, 'archivos.tamano'::text AS revision,
       'bigint not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'archivos'::regclass AND attname = 'tamano')::text AS obtenido
UNION ALL
SELECT 155 AS n, 'columna'::text AS seccion, 'archivos.contenido'::text AS revision,
       'bytea not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'archivos'::regclass AND attname = 'contenido')::text AS obtenido
UNION ALL
SELECT 156 AS n, 'columna'::text AS seccion, 'archivos.fecha_subida'::text AS revision,
       'timestamp(0) without time zone not null'::text AS esperado, (SELECT format_type(atttypid, atttypmod) || CASE WHEN attnotnull THEN ' not null' ELSE ' null' END FROM pg_attribute WHERE attrelid = 'archivos'::regclass AND attname = 'fecha_subida')::text AS obtenido
UNION ALL
SELECT 157 AS n, 'enum'::text AS seccion, 'orden de dia_semana'::text AS revision,
       'LUNES,MARTES,MIERCOLES,JUEVES,VIERNES'::text AS esperado, (SELECT string_agg(enumlabel, ',' ORDER BY enumsortorder) FROM pg_enum WHERE enumtypid = 'dia_semana'::regtype)::text AS obtenido
UNION ALL
SELECT 158 AS n, 'enum'::text AS seccion, 'ORDER BY dia'::text AS revision,
       'LUNES,MARTES,MIERCOLES,JUEVES,VIERNES'::text AS esperado, (SELECT string_agg(dia::text, ',' ORDER BY dia) FROM (SELECT DISTINCT dia FROM horarios) d)::text AS obtenido;

\pset pager off
SELECT seccion, revision, esperado, obtenido,
       CASE WHEN esperado IS NOT DISTINCT FROM obtenido THEN 'OK' ELSE 'FALLA' END AS resultado
FROM verificacion ORDER BY n;

SELECT count(*) AS revisiones,
       count(*) FILTER (WHERE esperado IS DISTINCT FROM obtenido) AS fallas
FROM verificacion;

DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM verificacion WHERE esperado IS DISTINCT FROM obtenido) THEN
        RAISE EXCEPTION 'La verificacion encontro diferencias';
    END IF;
END $$;
\echo VERIFICACION CORRECTA
