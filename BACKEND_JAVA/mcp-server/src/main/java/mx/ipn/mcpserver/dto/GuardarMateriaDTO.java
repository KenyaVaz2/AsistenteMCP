package mx.ipn.mcpserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record GuardarMateriaDTO(
        @NotBlank(message = "El campo clave es obligatorio.")
        @Size(max = 50, message = "El campo clave no debe exceder 50 caracteres.")
        @Pattern(regexp = Patrones.CLAVE, message = "El campo clave solo admite letras, números, guiones y guiones bajos.")
        String clave,

        @NotBlank(message = "El campo nombre es obligatorio.")
        @Size(max = 150, message = "El campo nombre no debe exceder 150 caracteres.")
        @Pattern(regexp = Patrones.SIN_CONTROL, message = "El campo nombre contiene caracteres de control.")
        String nombre,

        @NotNull(message = "El campo creditos es obligatorio.")
        @Positive(message = "El campo creditos debe ser mayor que cero.")
        Integer creditos,

        @NotNull(message = "El campo semestre es obligatorio.")
        @Positive(message = "El campo semestre debe ser mayor que cero.")
        Integer semestre,

        @NotNull(message = "El campo programaAcademicoId es obligatorio.")
        @Positive(message = "El campo programaAcademicoId debe ser mayor que cero.")
        Integer programaAcademicoId
) {

    public GuardarMateriaDTO {
        clave = Patrones.limpiar(clave);
        nombre = Patrones.limpiar(nombre);
    }
}
