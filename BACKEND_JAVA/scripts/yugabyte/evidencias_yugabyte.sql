-- CONSULTAS DE EVIDENCIA DE LA MIGRACION (solo lectura)
-- Se pueden copiar una por una en psql, conectado a asistente_mcp, para tomar las capturas.

\pset pager off

-- 1. Conexion segura, version y colocacion
\conninfo
SELECT current_database() AS base, current_user AS usuario, version() AS version;
SELECT yb_is_database_colocated() AS colocada;

-- 2. Tablas creadas
\dt

-- 3. Registros por tabla y total
SELECT tabla, filas FROM (
    SELECT 1 AS n, 'programas_academicos' AS tabla, count(*) AS filas FROM programas_academicos
    UNION ALL SELECT 2, 'estudiantes', count(*) FROM estudiantes
    UNION ALL SELECT 3, 'materias', count(*) FROM materias
    UNION ALL SELECT 4, 'profesores', count(*) FROM profesores
    UNION ALL SELECT 5, 'salones', count(*) FROM salones
    UNION ALL SELECT 6, 'grupos', count(*) FROM grupos
    UNION ALL SELECT 7, 'grupos_materia', count(*) FROM grupos_materia
    UNION ALL SELECT 8, 'horarios', count(*) FROM horarios
    UNION ALL SELECT 9, 'inscripciones', count(*) FROM inscripciones
    UNION ALL SELECT 10, 'archivos', count(*) FROM archivos
) t ORDER BY n;

SELECT (SELECT count(*) FROM programas_academicos) + (SELECT count(*) FROM estudiantes)
     + (SELECT count(*) FROM materias)             + (SELECT count(*) FROM profesores)
     + (SELECT count(*) FROM salones)              + (SELECT count(*) FROM grupos)
     + (SELECT count(*) FROM grupos_materia)       + (SELECT count(*) FROM horarios)
     + (SELECT count(*) FROM inscripciones)        + (SELECT count(*) FROM archivos) AS total_registros;

-- 4. Estructura de dos tablas (IDENTITY, BYTEA, TIMESTAMP, llaves e indices)
\d estudiantes
\d archivos

-- 5. Llaves foraneas
SELECT conrelid::regclass AS tabla, conname AS restriccion, pg_get_constraintdef(oid) AS definicion
FROM pg_constraint
WHERE connamespace = 'public'::regnamespace AND contype = 'f'
ORDER BY 1, 2;

-- 6. Resumen de restricciones
SELECT CASE contype WHEN 'p' THEN 'llave primaria' WHEN 'f' THEN 'llave foranea'
                    WHEN 'u' THEN 'unica' WHEN 'c' THEN 'check' END AS tipo, count(*) AS cantidad
FROM pg_constraint WHERE connamespace = 'public'::regnamespace
GROUP BY contype ORDER BY 1;

-- 7. Indices
SELECT tablename AS tabla, indexname AS indice FROM pg_indexes
WHERE schemaname = 'public' ORDER BY 1, 2;

-- 8. Secuencias (valido como proximo ID mientras no se inserten registros)
SELECT 'programas_academicos' AS tabla, last_value AS proximo_id FROM programas_academicos_id_seq
UNION ALL SELECT 'estudiantes', last_value FROM estudiantes_id_seq
UNION ALL SELECT 'materias', last_value FROM materias_id_seq
UNION ALL SELECT 'profesores', last_value FROM profesores_id_seq
UNION ALL SELECT 'salones', last_value FROM salones_id_seq
UNION ALL SELECT 'grupos', last_value FROM grupos_id_seq
UNION ALL SELECT 'grupos_materia', last_value FROM grupos_materia_id_seq
UNION ALL SELECT 'horarios', last_value FROM horarios_id_seq
UNION ALL SELECT 'inscripciones', last_value FROM inscripciones_id_seq
UNION ALL SELECT 'archivos', last_value FROM archivos_id_seq;

-- 9. Orden de los dias de la semana
SELECT dia, count(*) AS horarios FROM horarios GROUP BY dia ORDER BY dia;

-- 10. Relaciones: materias inscritas de un estudiante
SELECT e.boleta, e.nombre, g.periodo, g.clave_grupo, m.clave, m.nombre AS materia, i.estado
FROM estudiantes e
JOIN inscripciones i   ON i.estudiante_id = e.id
JOIN grupos_materia gm ON gm.id = i.grupo_materia_id
JOIN grupos g          ON g.id = gm.grupo_id
JOIN materias m        ON m.id = gm.materia_id
WHERE e.boleta = '2025000003'
ORDER BY g.periodo, m.clave;
