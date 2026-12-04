-- Deja a mcp_user otra vez en solo lectura: retira lo concedido por permisos_escritura_mcp_user.sql.
-- Ejecutar como admin conectado a asistente_mcp.

\set ON_ERROR_STOP on

DO $$
BEGIN
    IF current_database() <> 'asistente_mcp' THEN
        RAISE EXCEPTION 'Conectate a la base asistente_mcp (actual: %)', current_database();
    END IF;
END $$;

REVOKE INSERT, UPDATE, DELETE ON estudiantes, profesores, materias, grupos, programas_academicos FROM mcp_user;
REVOKE INSERT, DELETE ON archivos FROM mcp_user;
