-- Permisos de escritura de mcp_user. NO ejecutar en la nube sin autorizacion.
-- Son solo los que usa la aplicacion: alta, cambio y baja de las cinco entidades con CRUD
-- (estudiantes, profesores, materias, grupos y programas academicos) y subir y borrar archivos.
-- UPDATE tambien es necesario para el bloqueo SELECT ... FOR UPDATE previo a cada cambio o baja.
-- No se conceden permisos sobre las secuencias: insertar en una columna IDENTITY no los requiere
-- (comprobado en YugabyteDB temporal).
-- Ejecutar como admin conectado a asistente_mcp, despues de crear_mcp_user.sql.
--
-- Para retirarlos:
--   REVOKE INSERT, UPDATE, DELETE ON estudiantes, profesores, materias, grupos, programas_academicos FROM mcp_user;
--   REVOKE INSERT, DELETE ON archivos FROM mcp_user;

\set ON_ERROR_STOP on

DO $$
BEGIN
    IF current_database() <> 'asistente_mcp' THEN
        RAISE EXCEPTION 'Conectate a la base asistente_mcp (actual: %)', current_database();
    END IF;
END $$;

GRANT INSERT, UPDATE, DELETE ON estudiantes, profesores, materias, grupos, programas_academicos TO mcp_user;
GRANT INSERT, DELETE ON archivos TO mcp_user;
