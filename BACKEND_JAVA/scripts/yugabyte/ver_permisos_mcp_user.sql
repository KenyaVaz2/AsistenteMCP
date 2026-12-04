-- Permisos de mcp_user sobre las tablas de asistente_mcp (solo lectura).
SELECT table_name AS tabla, string_agg(privilege_type, ', ' ORDER BY privilege_type) AS permisos
FROM information_schema.role_table_grants
WHERE grantee = 'mcp_user' AND table_schema = 'public'
GROUP BY table_name
ORDER BY table_name;
