package mx.ipn.mcpserver.dto;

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
public class EntregableDTO {

    static final String ENTREGABLE_INVALIDO = "Cada entregable requiere nombre y tipo no vacíos.";

    @NotBlank(message = ENTREGABLE_INVALIDO)
    private String nombre;

    @NotBlank(message = ENTREGABLE_INVALIDO)
    private String tipo;

    private String referencia;

    @JsonAnySetter
    private Map<String, Object> camposAdicionales = new LinkedHashMap<>();
}
