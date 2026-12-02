package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.service.ArchivoService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/estudiantes/{boleta}/archivos")
@RequiredArgsConstructor
@Tag(name = "Archivos", description = "Subida, consulta, descarga y eliminación de archivos (PDF, JPG y PNG, máximo 10 MB) de un estudiante.")
public class ArchivoController {

    private static final String ERROR_SPRING = "{\"timestamp\":\"2026-12-02T10:15:30Z\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/estudiantes/2025000003/archivos\"}";

    private final ArchivoService archivoService;

    @Operation(summary = "Subir un archivo de un estudiante",
            description = "Guarda un archivo PDF, JPG o PNG (máximo 10 MB) en la base de datos y lo asocia al estudiante. "
                    + "En Swagger UI, pulsa \"Choose File\" en el campo archivo. Un estudiante puede tener cero, uno o varios archivos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Archivo guardado; devuelve sus metadatos",
                    content = @Content(schema = @Schema(implementation = ArchivoDTO.class))),
            @ApiResponse(responseCode = "400", description = "El archivo está vacío, no se envió o su tipo no es PDF, JPG ni PNG. Si es una regla de negocio, el cuerpo es problem+json con el campo codigo; si falta la parte archivo, es el error estándar de Spring",
                    content = {
                            @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)),
                            @Content(mediaType = "application/json",
                                    examples = @ExampleObject(value = ERROR_SPRING))}),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "413", description = "El archivo supera el tamaño máximo permitido",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ArchivoDTO> subirArchivo(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta,
            @Parameter(description = "Archivo PDF, JPG o PNG de hasta 10 MB")
            @RequestPart("archivo") MultipartFile archivo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(archivoService.subir(boleta, archivo));
    }

    @Operation(summary = "Listar los archivos de un estudiante",
            description = "Devuelve solo los metadatos (sin el contenido), del más reciente al más antiguo. "
                    + "Si el estudiante no tiene archivos, devuelve una lista vacía.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Metadatos de los archivos",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = ArchivoDTO.class)))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping
    public ResponseEntity<List<ArchivoDTO>> listarArchivos(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta) {
        return ok(archivoService.listar(boleta));
    }

    @Operation(summary = "Descargar un archivo de un estudiante",
            description = "Devuelve el contenido del archivo con su tipo MIME y la cabecera Content-Disposition: attachment.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contenido del archivo",
                    content = {
                            @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary")),
                            @Content(mediaType = "image/jpeg", schema = @Schema(type = "string", format = "binary")),
                            @Content(mediaType = "image/png", schema = @Schema(type = "string", format = "binary"))}),
            @ApiResponse(responseCode = "404", description = "No existe el estudiante o el archivo no existe o no pertenece a ese estudiante",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{id}/descargar")
    public ResponseEntity<byte[]> descargarArchivo(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta,
            @Parameter(description = "ID del archivo", example = "1")
            @PathVariable("id") Integer id) {
        ArchivoContenidoDTO archivo = archivoService.descargar(boleta, id);

        //Con acentos, Spring envia filename (respaldo ASCII) y filename* (UTF-8)
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(archivo.getNombre(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.getTipoMime()))
                .contentLength(archivo.getContenido().length)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(archivo.getContenido());
    }

    @Operation(summary = "Eliminar un archivo de un estudiante",
            description = "Elimina el archivo si pertenece al estudiante indicado. Devuelve los metadatos del archivo eliminado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Archivo eliminado",
                    content = @Content(schema = @Schema(implementation = ArchivoDTO.class))),
            @ApiResponse(responseCode = "404", description = "No existe el estudiante o el archivo no existe o no pertenece a ese estudiante",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<ArchivoDTO> eliminarArchivo(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta,
            @Parameter(description = "ID del archivo", example = "1")
            @PathVariable("id") Integer id) {
        return ok(archivoService.eliminar(boleta, id));
    }
}
