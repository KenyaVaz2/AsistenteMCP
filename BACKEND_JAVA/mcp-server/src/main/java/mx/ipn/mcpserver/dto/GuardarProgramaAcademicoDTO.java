package mx.ipn.mcpserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record GuardarProgramaAcademicoDTO(
        @NotBlank(message = "El campo clave es obligatorio.")
        @Size(max = 20, message = "El campo clave no debe exceder 20 caracteres.")
        @Pattern(regexp = Patrones.CLAVE, message = "El campo clave solo admite letras, números, guiones y guiones bajos.")
        String clave,

        @NotBlank(message = "El campo nombre es obligatorio.")
        @Size(max = 150, message = "El campo nombre no debe exceder 150 caracteres.")
        @Pattern(regexp = Patrones.SIN_CONTROL, message = "El campo nombre contiene caracteres de control.")
        String nombre,

        @NotNull(message = "El campo creditosTotales es obligatorio.")
        @Positive(message = "El campo creditosTotales debe ser mayor que cero.")
        Integer creditosTotales
) {

    public GuardarProgramaAcademicoDTO {
        clave = Patrones.limpiar(clave);
        nombre = Patrones.limpiar(nombre);
    }
}
