package mx.ipn.mcpserver.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Actualizacion parcial: un campo null conserva el valor actual. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActualizarEstudianteDTO {

    @Pattern(regexp = Patrones.NO_VACIO, message = "El dato nombre no puede estar vacío.")
    @Size(max = 150, message = "El dato nombre no puede exceder 150 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato nombre contiene caracteres de control no válidos.")
    private String nombre;

    @Pattern(regexp = Patrones.NO_VACIO, message = "El dato correo no puede estar vacío.")
    @Email(message = "El correo electrónico no tiene un formato válido.")
    @Size(max = 100, message = "El dato correo no puede exceder 100 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato correo contiene caracteres de control no válidos.")
    private String correo;

    @Pattern(regexp = Patrones.NO_VACIO, message = "El dato telefono no puede estar vacío.")
    @Size(max = 20, message = "El dato telefono no puede exceder 20 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato telefono contiene caracteres de control no válidos.")
    private String telefono;

    @Pattern(regexp = Patrones.NO_VACIO, message = "El dato programaAcademico no puede estar vacío.")
    @Size(max = 150, message = "El dato programaAcademico no puede exceder 150 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato programaAcademico contiene caracteres de control no válidos.")
    private String programaAcademico; //clave o nombre exacto
}
