package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"id", "boleta", "nombre", "correo", "telefono", "programaAcademico"})
@Schema(description = "Datos de un estudiante.")
public class EstudianteDTO {

    @Schema(description = "ID interno; lo usan las consultas de historial y evaluaciones", example = "3")
    private Integer id; //ID interno, lo usan consultar_historial y consultar_evaluaciones
    @Schema(description = "Nombre completo", example = "Ana López García")
    private String nombre;
    @Schema(description = "Boleta del estudiante", example = "2025000003")
    private String boleta;
    @Schema(description = "Correo electrónico", example = "ana.lopez@alumno.ipn.mx")
    private String correo;
    @Schema(description = "Teléfono", example = "5512345678")
    private String telefono;
    @Schema(description = "Nombre exacto del programa académico", example = "Ingeniería en Sistemas Computacionales")
    private String programaAcademico; //nombre exacto
}
