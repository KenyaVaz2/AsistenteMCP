package mx.ipn.mcpserver.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BloqueHorarioDTO {

    private Integer grupoMateriaId;
    private String claveMateria;
    private String materia;
    private String claveGrupo;
    private String numeroEmpleadoProfesor;
    private String profesor;
    private String dia;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime horaInicio;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime horaFin;

    private String salon;
    private String tipoSalon;
}
