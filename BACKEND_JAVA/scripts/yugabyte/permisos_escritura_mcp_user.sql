-- Permisos de escritura de mcp_user. NO ejecutar en la nube sin autorizacion.
-- Son solo los que usa la aplicacion: alta, cambio y baja de estudiantes; subir y borrar archivos.
-- Ejecutar como admin conectado a asistente_mcp, despues de crear_mcp_user.sql.

\set ON_ERROR_STOP on

DO $$
BEGIN
    IF current_database() <> 'asistente_mcp' THEN
        RAISE EXCEPTION 'Conectate a la base asistente_mcp (actual: %)', current_database();
    END IF;
END $$;

GRANT INSERT, UPDATE, DELETE ON estudiantes TO mcp_user;
GRANT INSERT, DELETE ON archivos TO mcp_user;

-- Secuencias de las columnas IDENTITY de las dos tablas donde se insertan registros
GRANT USAGE ON SEQUENCE estudiantes_id_seq, archivos_id_seq TO mcp_user;
