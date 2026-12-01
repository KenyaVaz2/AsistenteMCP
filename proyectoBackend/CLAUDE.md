# Reglas de trabajo

- No ejecutar, crear, editar ni borrar nada hasta que el usuario lo pida explícitamente.
- Por defecto: solo analizar y explicar.
- Antes de cualquier cambio, mostrar qué se va a hacer y esperar confirmación.

# Contexto del proyecto

- La carpeta contiene dos proyectos independientes: `poc-mpc/` (C#/.NET 10) y `proyecto_snmp/` (Python/Flask).
- Alcance de la migración: solo `poc-mpc`, de C#/.NET a Java + Spring Boot por capas, manteniendo el protocolo MCP.
- `proyecto_snmp` queda fuera del alcance.
- Conservar el contrato del chat: `POST /chat` con `{message}` y respuesta `{response, toolUsed}`.
- El frontend React (`poc-mpc/frontend`) y los scripts de `poc-mpc/db/` se conservan.
