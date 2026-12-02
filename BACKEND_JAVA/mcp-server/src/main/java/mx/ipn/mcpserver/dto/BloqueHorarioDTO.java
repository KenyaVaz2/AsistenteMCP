package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Bloque de horario de una materia.")
public class BloqueHorarioDTO {

    @Schema(description = "ID de la oferta de la materia en el grupo")
    private Integer grupoMateriaId;
    @Schema(description = "Clave de la materia")
    private String claveMateria;
    @Schema(description = "Nombre de la materia")
    private String materia;
    @Schema(description = "Clave del grupo")
    private String claveGrupo;
    @Schema(description = "Número de empleado del profesor")
    private String numeroEmpleadoProfesor;
    @Schema(description = "Nombre del profesor")
    private String profesor;
    @Schema(description = "Día de la semana", example = "Lunes")
    private String dia;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    @Schema(description = "Hora de inicio (HH:mm:ss)", example = "07:00:00")
    private LocalTime horaInicio;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    @Schema(description = "Hora de fin (HH:mm:ss)", example = "08:30:00")
    private LocalTime horaFin;

    @Schema(description = "Salón")
    private String salon;
    @Schema(description = "Tipo de salón")
    private String tipoSalon;
}
