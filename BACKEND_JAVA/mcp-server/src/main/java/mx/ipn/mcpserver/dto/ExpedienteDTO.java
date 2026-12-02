package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Expediente: datos del estudiante y su historial.")
public class ExpedienteDTO {

    @Schema(description = "Datos del estudiante")
    private EstudianteDTO estudiante;
    @Schema(description = "Historial académico; se omite si aún no existe")
    private HistorialDTO historial; //null si el estudiante aun no tiene historial
}
