package mx.ipn.mcpserver.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Contrato de respuesta de las tools de escritura sobre estudiantes.
 * registrar_estudiante no incluye codigo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"exito", "codigo", "mensaje", "estudiante"})
public class RespuestaEstudianteDTO {

    private boolean exito;
    private String codigo;
    private String mensaje;
    private EstudianteDTO estudiante;
}
