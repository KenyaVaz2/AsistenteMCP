package mx.ipn.mcpserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record GuardarGrupoDTO(
        @NotBlank(message = "El campo claveGrupo es obligatorio.")
        @Size(max = 20, message = "El campo claveGrupo no debe exceder 20 caracteres.")
        @Pattern(regexp = Patrones.CLAVE, message = "El campo claveGrupo solo admite letras, números, guiones y guiones bajos.")
        String claveGrupo,

        @NotBlank(message = "El campo periodo es obligatorio.")
        @Size(max = 20, message = "El campo periodo no debe exceder 20 caracteres.")
        @Pattern(regexp = Patrones.PERIODO, message = "El periodo debe tener formato AAAA-1 o AAAA-2.")
        String periodo,

        @NotNull(message = "El campo semestre es obligatorio.")
        @Positive(message = "El campo semestre debe ser mayor que cero.")
        Integer semestre
) {

    public GuardarGrupoDTO {
        claveGrupo = Patrones.limpiar(claveGrupo);
        periodo = Patrones.limpiar(periodo);
    }
}
