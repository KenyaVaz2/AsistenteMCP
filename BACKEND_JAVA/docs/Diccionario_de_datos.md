# Diccionario de datos: AsistenteMCP

Describe las 10 tablas de YugabyteDB (`asistente_mcp`) y las 3 colecciones de MongoDB Atlas (`escuela`). Las tablas se leen del DDL del script SQL de la entrega y las colecciones, de los validadores `$jsonSchema` de la base, de modo que los tipos y las restricciones son los reales. Los datos son sintéticos.

Las dos bases se relacionan solo por referencia lógica: los documentos de MongoDB guardan los `id` de estudiantes, materias, grupos, grupos_materia y profesores de la base relacional; ningún motor garantiza esa integridad, la aplicación la valida al leer.

El diagrama entidad-relación de las 10 tablas está en el informe (Figura del diagrama de la base relacional).

## Diagrama entidad-relación (base relacional)

```mermaid
erDiagram
    programas_academicos ||--o{ estudiantes : "programa_academico_id"
    programas_academicos ||--o{ materias : "programa_academico_id"
    grupos ||--o{ grupos_materia : "grupo_id"
    materias ||--o{ grupos_materia : "materia_id"
    profesores ||--o{ grupos_materia : "profesor_id"
    grupos_materia ||--o{ horarios : "grupo_materia_id"
    salones ||--o{ horarios : "salon_id"
    estudiantes ||--o{ inscripciones : "estudiante_id"
    grupos_materia ||--o{ inscripciones : "grupo_materia_id"
    estudiantes ||--o{ archivos : "estudiante_id"
    programas_academicos {
        INTEGER id PK
        VARCHAR(150) nombre
        VARCHAR(20) clave UK
        INTEGER creditos_totales
    }
    estudiantes {
        INTEGER id PK
        INTEGER programa_academico_id FK
        VARCHAR(20) boleta UK
        VARCHAR(150) nombre
        VARCHAR(100) correo
        VARCHAR(20) telefono UK
    }
    materias {
        INTEGER id PK
        INTEGER programa_academico_id FK
        VARCHAR(50) clave UK
        VARCHAR(150) nombre
        INTEGER creditos
        INTEGER semestre
    }
    profesores {
        INTEGER id PK
        VARCHAR(50) numero_empleado UK
        VARCHAR(50) nombre
        VARCHAR(50) correo UK
        VARCHAR(20) telefono UK
    }
    salones {
        INTEGER id PK
        VARCHAR(50) numero UK
        INTEGER capacidad
        VARCHAR(50) tipo
    }
    grupos {
        INTEGER id PK
        VARCHAR(20) clave_grupo
        VARCHAR(20) periodo
        INTEGER semestre
    }
    grupos_materia {
        INTEGER id PK
        INTEGER grupo_id FK
        INTEGER materia_id FK
        INTEGER profesor_id FK
        INTEGER cupo
    }
    horarios {
        INTEGER id PK
        INTEGER grupo_materia_id FK
        INTEGER salon_id FK
        dia_semana dia
        TIME(0) hora_inicio
        TIME(0) hora_fin
    }
    inscripciones {
        INTEGER id PK
        INTEGER estudiante_id FK
        INTEGER grupo_materia_id FK
        DATE fecha_inscripcion
        VARCHAR(10) estado
    }
    archivos {
        INTEGER id PK
        INTEGER estudiante_id FK
        VARCHAR(255) nombre
        VARCHAR(100) tipo_mime
        BIGINT tamano
        BYTEA contenido
        TIMESTAMP(0) fecha_subida
    }
```

## Base relacional: YugabyteDB

### `programas_academicos`

Carreras o programas que ofrece la escuela.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno. |
| `nombre` | VARCHAR(150) | No | — | Nombre del programa académico. |
| `clave` | VARCHAR(20) | No | Único | Clave corta del programa (por ejemplo, ISC). |
| `creditos_totales` | INTEGER | No | — | Créditos necesarios para concluir el programa. |


### `estudiantes`

Personas inscritas en la escuela.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno (es el que usan las colecciones de MongoDB como estudiante_id). |
| `programa_academico_id` | INTEGER | No | FK → programas_academicos.id | Programa en el que está inscrito. |
| `boleta` | VARCHAR(20) | No | Único | Número de boleta, identificador institucional del estudiante. |
| `nombre` | VARCHAR(150) | No | — | Nombre completo. |
| `correo` | VARCHAR(100) | No | — | Correo electrónico. Los datos sintéticos usan el dominio alumno.mx. |
| `telefono` | VARCHAR(20) | No | Único | Teléfono de contacto. |

- Llaves foráneas con ON DELETE RESTRICT (no se puede borrar un registro que otros usan) y ON UPDATE CASCADE.

### `materias`

Asignaturas del plan de estudios de cada programa.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno. |
| `programa_academico_id` | INTEGER | No | FK → programas_academicos.id | Programa al que pertenece la materia. |
| `clave` | VARCHAR(50) | No | Único | Clave de la materia. |
| `nombre` | VARCHAR(150) | No | — | Nombre de la materia. |
| `creditos` | INTEGER | No | — | Créditos que otorga. |
| `semestre` | INTEGER | No | — | Semestre del plan de estudios en que se cursa. |

- Llaves foráneas con ON DELETE RESTRICT (no se puede borrar un registro que otros usan) y ON UPDATE CASCADE.

### `profesores`

Personal docente.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno. |
| `numero_empleado` | VARCHAR(50) | No | Único | Número de empleado. |
| `nombre` | VARCHAR(50) | No | — | Nombre completo. |
| `correo` | VARCHAR(50) | No | Único | Correo electrónico. |
| `telefono` | VARCHAR(20) | No | Único | Teléfono de contacto. |


### `salones`

Espacios donde se imparten las clases.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno. |
| `numero` | VARCHAR(50) | No | Único | Clave del salón (por ejemplo, S001). |
| `capacidad` | INTEGER | No | — | Número de lugares. |
| `tipo` | VARCHAR(50) | No | — | Tipo de espacio (AULA o LABORATORIO). |


### `grupos`

Grupos escolares de un periodo.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno. |
| `clave_grupo` | VARCHAR(20) | No | — | Clave del grupo (por ejemplo, 1CM1). |
| `periodo` | VARCHAR(20) | No | — | Periodo escolar con formato AAAA-1 o AAAA-2 (por ejemplo, 2025-1). |
| `semestre` | INTEGER | No | — | Semestre que cursa el grupo. |

- Combinación única: (clave_grupo, periodo).

### `grupos_materia`

Materia impartida a un grupo por un profesor (la «oferta»). Es lo que se inscribe y lo que se evalúa.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno (grupo_materia_id en MongoDB). |
| `grupo_id` | INTEGER | No | FK → grupos.id | Grupo al que se imparte. |
| `materia_id` | INTEGER | No | FK → materias.id | Materia que se imparte. |
| `profesor_id` | INTEGER | No | FK → profesores.id | Profesor que la imparte. |
| `cupo` | INTEGER | No | — | Lugares disponibles en el grupo. |

- Combinación única: (grupo_id, materia_id).
- Llaves foráneas con ON DELETE RESTRICT (no se puede borrar un registro que otros usan) y ON UPDATE CASCADE.

### `horarios`

Bloques de día y hora en que se imparte una materia de un grupo.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno. |
| `grupo_materia_id` | INTEGER | No | FK → grupos_materia.id | Materia de grupo a la que pertenece el bloque. |
| `salon_id` | INTEGER | No | FK → salones.id | Salón donde se imparte. |
| `dia` | dia_semana (enumerado) | No | — | Día de la semana (LUNES a VIERNES). |
| `hora_inicio` | TIME(0) | No | — | Hora de inicio. |
| `hora_fin` | TIME(0) | No | — | Hora de término (al menos 90 minutos después del inicio). |

- Regla CHECK: hora_fin - hora_inicio >= INTERVAL '90 minutes'.
- Llaves foráneas con ON DELETE RESTRICT (no se puede borrar un registro que otros usan) y ON UPDATE CASCADE.

### `inscripciones`

Inscripción de un estudiante a una materia de grupo.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno. |
| `estudiante_id` | INTEGER | No | FK → estudiantes.id | Estudiante inscrito. |
| `grupo_materia_id` | INTEGER | No | FK → grupos_materia.id | Materia de grupo a la que se inscribe. |
| `fecha_inscripcion` | DATE | No | — | Fecha de la inscripción. |
| `estado` | VARCHAR(10) | No | valor por omisión 'ACTIVA' | ACTIVA o INACTIVA (una baja deja la inscripción inactiva). |

- Combinación única: (estudiante_id, grupo_materia_id).
- Regla CHECK: estado IN ('ACTIVA', 'INACTIVA').
- Llaves foráneas con ON DELETE RESTRICT (no se puede borrar un registro que otros usan) y ON UPDATE CASCADE.

### `archivos`

Archivos (PDF, JPG o PNG) que se guardan para un estudiante.

| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |
|---|---|---|---|---|
| `id` | INTEGER | No | PK, autonumérico | Identificador interno. |
| `estudiante_id` | INTEGER | No | FK → estudiantes.id | Estudiante dueño del archivo. |
| `nombre` | VARCHAR(255) | No | — | Nombre original del archivo. |
| `tipo_mime` | VARCHAR(100) | No | — | Tipo de contenido (por ejemplo, application/pdf). |
| `tamano` | BIGINT | No | — | Tamaño en bytes. |
| `contenido` | BYTEA | No | — | Bytes del archivo. |
| `fecha_subida` | TIMESTAMP(0) | No | — | Fecha y hora en que se subió. |

- Llaves foráneas con ON DELETE RESTRICT (no se puede borrar un registro que otros usan) y ON UPDATE CASCADE.

## Base documental: MongoDB Atlas

### `evaluaciones`

Evaluaciones de un estudiante en una materia de grupo, periodo e intento. Un documento por combinación.

| Campo | Tipo | ¿Obligatorio? | Reglas | Descripción |
|---|---|---|---|---|
| `_id` | ObjectId | Sí | Generado por MongoDB | Identificador del documento. |
| `estudiante_id` | int | Sí | Mínimo 1 | Identificador del estudiante (estudiantes.id en YugabyteDB). |
| `grupo_materia_id` | int | Sí | Mínimo 1 | Materia de grupo (grupos_materia.id). |
| `materia_id` | int | Sí | Mínimo 1 | Materia (materias.id). |
| `grupo_id` | int | Sí | Mínimo 1 | Grupo (grupos.id). |
| `profesor_id` | int | Sí | Mínimo 1 | Profesor (profesores.id). |
| `periodo` | string | Sí | Formato AAAA-1 o AAAA-2 | Periodo escolar, formato AAAA-1 o AAAA-2. |
| `intento` | int | Sí | Mínimo 1 | Número de intento (1 la primera vez; mayor si se recursa). |
| `evaluaciones` | arreglo | Sí | — | Componentes de la evaluación. |
| `evaluaciones[].tipo` | string | Sí | Valores: PARCIAL, PROYECTO, PRACTICA, LABORATORIO, EXPOSICION, TAREA, EXAMEN_FINAL, OTRO | Tipo de componente. |
| `evaluaciones[].nombre` | string | Sí | — | Nombre del componente. |
| `evaluaciones[].calificacion` | double | Sí | Rango 0 a 10 | Calificación del componente (0 a 10). |
| `evaluaciones[].ponderacion` | double | No | Rango 0 a 100 | Porcentaje que pesa en la calificación final (0 a 100). |
| `evaluaciones[].fecha` | date | Sí | — | Fecha de la evaluación. |
| `evaluaciones[].observaciones` | string | No | — | Comentarios del profesor. |
| `evaluaciones[].detalles` | objeto | No | — | Datos adicionales de estructura libre. |
| `evaluaciones[].entregables` | arreglo | No | — | Archivos o trabajos entregados. |
| `evaluaciones[].entregables[].nombre` | string | Sí | — | Nombre del entregable. |
| `evaluaciones[].entregables[].tipo` | string | Sí | — | Tipo del entregable. |
| `evaluaciones[].entregables[].referencia` | string | No | — | Referencia o ubicación del entregable. |
| `calificacion_final` | double | No | Rango 0 a 10 | Calificación final de la materia (0 a 10). |
| `fecha_creacion` | date | Sí | — | Fecha en que se creó el documento. |
| `fecha_actualizacion` | date | Sí | — | Fecha de la última modificación. |

Índices (además de `_id`):

- `idx_evaluaciones_calificacion`: evaluaciones.calificacion
- `idx_evaluaciones_grupo_materia`: grupo_materia_id
- `idx_evaluaciones_materia`: materia_id
- `idx_evaluaciones_profesor`: profesor_id
- `idx_evaluaciones_tipo`: evaluaciones.tipo
- `uq_evaluacion_estudiante_materia_periodo_intento`: estudiante_id, materia_id, periodo, intento (único)

### `historial_academico`

Resultado de cada materia cursada, agrupado por periodo. Un documento por estudiante.

| Campo | Tipo | ¿Obligatorio? | Reglas | Descripción |
|---|---|---|---|---|
| `_id` | ObjectId | Sí | Generado por MongoDB | Identificador del documento. |
| `estudiante_id` | int | Sí | Mínimo 1 | Identificador del estudiante (estudiantes.id en YugabyteDB). |
| `periodos` | arreglo | Sí | — | Periodos cursados. |
| `periodos[].periodo` | string | Sí | Formato AAAA-1 o AAAA-2 | Periodo escolar. |
| `periodos[].semestre` | int | Sí | Mínimo 1 | Semestre cursado en ese periodo. |
| `periodos[].materias` | arreglo | Sí | — | Materias cursadas en el periodo. |
| `periodos[].materias[].grupo_materia_id` | int | Sí | Mínimo 1 | Materia de grupo (grupos_materia.id). |
| `periodos[].materias[].materia_id` | int | Sí | Mínimo 1 | Materia (materias.id). |
| `periodos[].materias[].grupo_id` | int | Sí | Mínimo 1 | Grupo (grupos.id). |
| `periodos[].materias[].profesor_id` | int | Sí | Mínimo 1 | Profesor (profesores.id). |
| `periodos[].materias[].calificacion` | double | No | Rango 0 a 10 | Calificación obtenida (0 a 10). |
| `periodos[].materias[].estado` | string | Sí | Valores: APROBADA, REPROBADA, BAJA, NO_PRESENTADA | Resultado de la materia. |
| `periodos[].materias[].tipo_curso` | string | Sí | Valores: ORDINARIO, RECURSAMIENTO | Si se cursó por primera vez o como recursamiento. |
| `periodos[].materias[].intento` | int | Sí | Mínimo 1 | Número de intento. |
| `periodos[].materias[].fecha_cierre` | date | No | — | Fecha de cierre del acta. |
| `periodos[].materias[].observaciones` | string | No | — | Comentarios. |
| `fecha_creacion` | date | Sí | — | Fecha en que se creó el documento. |
| `fecha_actualizacion` | date | Sí | — | Fecha de la última modificación. |

Índices (además de `_id`):

- `idx_historial_estado`: periodos.materias.estado
- `idx_historial_grupo_materia`: periodos.materias.grupo_materia_id
- `idx_historial_materia`: periodos.materias.materia_id
- `idx_historial_profesor`: periodos.materias.profesor_id
- `uq_historial_estudiante`: estudiante_id (único)

### `trayectoria_academica`

Eventos de la vida académica (altas, bajas, recursamientos). Un documento por estudiante; la aplicación no la consulta.

| Campo | Tipo | ¿Obligatorio? | Reglas | Descripción |
|---|---|---|---|---|
| `_id` | ObjectId | Sí | Generado por MongoDB | Identificador del documento. |
| `estudiante_id` | int | Sí | Mínimo 1 | Identificador del estudiante (estudiantes.id en YugabyteDB). |
| `eventos` | arreglo | Sí | — | Eventos de la trayectoria. |
| `eventos[].tipo` | string | Sí | Valores: INSCRIPCION, BAJA_MATERIA, CAMBIO_GRUPO, REPROBACION, APROBACION, RECURSAMIENTO, ACREDITACION | Tipo de evento. |
| `eventos[].fecha` | date | Sí | — | Fecha del evento. |
| `eventos[].periodo` | string | No | Formato AAAA-1 o AAAA-2 | Periodo escolar. |
| `eventos[].grupo_materia_id` | int | No | Mínimo 1 | Materia de grupo (grupos_materia.id). |
| `eventos[].materia_id` | int | No | Mínimo 1 | Materia (materias.id). |
| `eventos[].grupo_id` | int | No | Mínimo 1 | Grupo (grupos.id). |
| `eventos[].profesor_id` | int | No | Mínimo 1 | Profesor (profesores.id). |
| `eventos[].calificacion` | double | No | Rango 0 a 10 | Calificación asociada (0 a 10). |
| `eventos[].motivo` | string | No | — | Motivo del evento (por ejemplo, de una baja). |
| `eventos[].observaciones` | string | No | — | Comentarios. |
| `eventos[].detalles` | objeto | No | — | Datos adicionales de estructura libre. |
| `fecha_creacion` | date | Sí | — | Fecha en que se creó el documento. |
| `fecha_actualizacion` | date | Sí | — | Fecha de la última modificación. |

Índices (además de `_id`):

- `idx_trayectoria_fecha`: eventos.fecha
- `idx_trayectoria_grupo_materia`: eventos.grupo_materia_id
- `idx_trayectoria_materia`: eventos.materia_id
- `idx_trayectoria_tipo_evento`: eventos.tipo
- `uq_trayectoria_estudiante`: estudiante_id (único)

