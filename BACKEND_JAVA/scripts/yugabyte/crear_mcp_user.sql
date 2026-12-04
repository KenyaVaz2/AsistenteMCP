-- Usuario de la aplicacion (perfil cloud), INICIALMENTE DE SOLO LECTURA sobre asistente_mcp.
-- Ejecutar como admin conectado a asistente_mcp. Se puede repetir. No asigna contrasena:
-- ponerla despues, sin que quede escrita en ningun archivo ni comando, con
--   \password mcp_user
-- No modifica otras bases de datos ni otros usuarios.

\set ON_ERROR_STOP on

DO $$
BEGIN
    IF current_database() <> 'asistente_mcp' THEN
        RAISE EXCEPTION 'Conectate a la base asistente_mcp (actual: %)', current_database();
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'mcp_user') THEN
        CREATE ROLE mcp_user LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE CONNECTION LIMIT 10;
    END IF;
END $$;

GRANT CONNECT ON DATABASE asistente_mcp TO mcp_user;
GRANT USAGE ON SCHEMA public TO mcp_user;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO mcp_user;
