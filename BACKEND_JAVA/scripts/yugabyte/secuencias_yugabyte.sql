-- PROXIMOS VALORES DE LAS COLUMNAS IDENTITY (mismos que el AUTO_INCREMENT de MySQL)
-- Generado por generar_seed.py el 2026-12-02 22:40 a partir de MySQL. No editar a mano.

\set ON_ERROR_STOP on
SET client_encoding = 'UTF8';
SET datestyle = 'ISO, YMD';

DO $$ BEGIN
    IF current_database() <> 'asistente_mcp' THEN
        RAISE EXCEPTION 'Conectate a la base asistente_mcp (actual: %)', current_database();
    END IF;
END $$;

SELECT 'programas_academicos' AS tabla, setval(pg_get_serial_sequence('programas_academicos', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM programas_academicos), 4), false) AS proximo_id;
SELECT 'estudiantes' AS tabla, setval(pg_get_serial_sequence('estudiantes', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM estudiantes), 10004), false) AS proximo_id;
SELECT 'materias' AS tabla, setval(pg_get_serial_sequence('materias', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM materias), 163), false) AS proximo_id;
SELECT 'profesores' AS tabla, setval(pg_get_serial_sequence('profesores', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM profesores), 181), false) AS proximo_id;
SELECT 'salones' AS tabla, setval(pg_get_serial_sequence('salones', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM salones), 71), false) AS proximo_id;
SELECT 'grupos' AS tabla, setval(pg_get_serial_sequence('grupos', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM grupos), 1660), false) AS proximo_id;
SELECT 'grupos_materia' AS tabla, setval(pg_get_serial_sequence('grupos_materia', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM grupos_materia), 11920), false) AS proximo_id;
SELECT 'horarios' AS tabla, setval(pg_get_serial_sequence('horarios', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM horarios), 23840), false) AS proximo_id;
SELECT 'inscripciones' AS tabla, setval(pg_get_serial_sequence('inscripciones', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM inscripciones), 360000), false) AS proximo_id;
SELECT 'archivos' AS tabla, setval(pg_get_serial_sequence('archivos', 'id'),
       GREATEST((SELECT COALESCE(MAX(id), 0) + 1 FROM archivos), 4), false) AS proximo_id;
