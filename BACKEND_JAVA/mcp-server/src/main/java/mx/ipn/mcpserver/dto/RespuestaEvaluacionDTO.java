package mx.ipn.mcpserver.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Contrato de respuesta de la tool registrar_evaluacion. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"exito", "codigo", "mensaje", "evaluacion"})
public class RespuestaEvaluacionDTO {

    private boolean exito;
    private String codigo;
    private String mensaje;
    private EvaluacionesDTO evaluacion;
}
