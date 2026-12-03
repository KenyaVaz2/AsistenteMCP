package mx.ipn.mcpserver.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GuardarProfesorDTO(
        @NotBlank(message = "El campo numeroEmpleado es obligatorio.")
        @Size(max = 50, message = "El campo numeroEmpleado no debe exceder 50 caracteres.")
        @Pattern(regexp = Patrones.CLAVE, message = "El campo numeroEmpleado solo admite letras, números, guiones y guiones bajos.")
        String numeroEmpleado,

        @NotBlank(message = "El campo nombre es obligatorio.")
        @Size(max = 50, message = "El campo nombre no debe exceder 50 caracteres.")
        @Pattern(regexp = Patrones.SIN_CONTROL, message = "El campo nombre contiene caracteres de control.")
        String nombre,

        @NotBlank(message = "El campo correo es obligatorio.")
        @Size(max = 50, message = "El campo correo no debe exceder 50 caracteres.")
        @Pattern(regexp = Patrones.SIN_CONTROL, message = "El campo correo contiene caracteres de control.")
        @Email(message = "El correo electrónico no tiene un formato válido.")
        String correo,

        @NotBlank(message = "El campo telefono es obligatorio.")
        @Size(max = 20, message = "El campo telefono no debe exceder 20 caracteres.")
        @Pattern(regexp = Patrones.SIN_CONTROL, message = "El campo telefono contiene caracteres de control.")
        String telefono
) {

    public GuardarProfesorDTO {
        numeroEmpleado = Patrones.limpiar(numeroEmpleado);
        nombre = Patrones.limpiar(nombre);
        correo = Patrones.limpiar(correo);
        telefono = Patrones.limpiar(telefono);
    }
}
