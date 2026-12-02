package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Entregable de un componente de evaluación.")
public class EntregableDTO {

    static final String ENTREGABLE_INVALIDO = "Cada entregable requiere nombre y tipo no vacíos.";

    @NotBlank(message = ENTREGABLE_INVALIDO)
    @Schema(description = "Nombre del entregable")
    private String nombre;

    @NotBlank(message = ENTREGABLE_INVALIDO)
    @Schema(description = "Tipo de entregable")
    private String tipo;

    @Schema(description = "Referencia al entregable")
    private String referencia;

    @JsonAnySetter
    private Map<String, Object> camposAdicionales = new LinkedHashMap<>();
}
