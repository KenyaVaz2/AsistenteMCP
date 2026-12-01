-- OPCIONAL. MODIFICA DATOS: haz un respaldo antes (ver README.md).
--
-- Los datos cargados por seed.sql quedaron doblemente codificados
-- ("IngenierÃ­a" en lugar de "Ingeniería") porque el cliente mysql del
-- contenedor leyo el archivo UTF-8 como latin1.
--
-- Solo toca filas que contienen la secuencia erronea (bytes C382 o C383), por lo
-- que no altera registros bien codificados y puede ejecutarse mas de una vez.

SET NAMES utf8mb4;
START TRANSACTION;

UPDATE programas_academicos
SET nombre = CONVERT(CAST(CONVERT(nombre USING latin1) AS BINARY) USING utf8mb4)
WHERE HEX(nombre) REGEXP '^(..)*(C382|C383)';

UPDATE estudiantes
SET nombre = CONVERT(CAST(CONVERT(nombre USING latin1) AS BINARY) USING utf8mb4)
WHERE HEX(nombre) REGEXP '^(..)*(C382|C383)';

UPDATE materias
SET nombre = CONVERT(CAST(CONVERT(nombre USING latin1) AS BINARY) USING utf8mb4)
WHERE HEX(nombre) REGEXP '^(..)*(C382|C383)';

UPDATE profesores
SET nombre = CONVERT(CAST(CONVERT(nombre USING latin1) AS BINARY) USING utf8mb4)
WHERE HEX(nombre) REGEXP '^(..)*(C382|C383)';

COMMIT;
