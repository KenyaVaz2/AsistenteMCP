package mx.ipn.mcpserver.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExpedienteDTO {

    private EstudianteDTO estudiante;
    private HistorialDTO historial; //null si el estudiante aun no tiene historial
}
