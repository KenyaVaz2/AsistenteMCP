package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.service.ReporteService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/estudiantes/{boleta}/reporte")
@RequiredArgsConstructor
@Tag(name = "Reportes", description = "Expediente académico de un estudiante en PDF.")
public class ReporteController {

    private final ReporteService reporteService;

    @Operation(summary = "Descargar el expediente académico en PDF",
            description = "Genera el PDF al momento con datos del estudiante, historial, promedio informativo y "
                    + "materias en curso. No lo guarda en la base de datos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Documento PDF",
                    content = @Content(mediaType = "application/pdf",
                            schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping
    public ResponseEntity<byte[]> descargarExpediente(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta) {
        ArchivoContenidoDTO pdf = reporteService.generarExpediente(boleta);

        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(pdf.getNombre(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.getContenido().length)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(pdf.getContenido());
    }

    @Operation(summary = "Generar y guardar el expediente académico en PDF",
            description = "Genera el PDF y lo guarda como un archivo nuevo del estudiante. Cada llamada crea un "
                    + "archivo; se consulta, descarga y elimina con los endpoints de Archivos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "PDF guardado; devuelve sus metadatos",
                    content = @Content(schema = @Schema(implementation = ArchivoDTO.class))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "413", description = "El PDF supera el tamaño máximo de archivo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping("/guardar")
    public ResponseEntity<ArchivoDTO> guardarExpediente(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reporteService.guardarExpediente(boleta));
    }
}
