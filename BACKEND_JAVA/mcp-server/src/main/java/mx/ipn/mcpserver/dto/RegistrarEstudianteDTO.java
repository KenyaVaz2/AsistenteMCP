package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para registrar un estudiante. Todos los campos son obligatorios.")
public class RegistrarEstudianteDTO {

    @NotBlank(message = "El dato nombre es obligatorio.")
    @Size(max = 150, message = "El dato nombre no puede exceder 150 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato nombre contiene caracteres de control no válidos.")
    @Schema(description = "Nombre completo (máx. 150 caracteres)", example = "Ana López García")
    private String nombre;

    @NotBlank(message = "El dato boleta es obligatorio.")
    @Size(max = 20, message = "El dato boleta no puede exceder 20 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato boleta contiene caracteres de control no válidos.")
    @Schema(description = "Boleta única (máx. 20 caracteres)", example = "2025000099")
    private String boleta;

    @NotBlank(message = "El dato correo es obligatorio.")
    @Email(message = "El correo electrónico no tiene un formato válido.")
    @Size(max = 100, message = "El dato correo no puede exceder 100 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato correo contiene caracteres de control no válidos.")
    @Schema(description = "Correo electrónico (máx. 100 caracteres)", example = "ana.lopez@alumno.ipn.mx")
    private String correo;

    @NotBlank(message = "El dato telefono es obligatorio.")
    @Size(max = 20, message = "El dato telefono no puede exceder 20 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato telefono contiene caracteres de control no válidos.")
    @Schema(description = "Teléfono único (máx. 20 caracteres)", example = "5598765432")
    private String telefono;

    @NotBlank(message = "El dato programaAcademico es obligatorio.")
    @Size(max = 150, message = "El dato programaAcademico no puede exceder 150 caracteres.")
    @Pattern(regexp = Patrones.SIN_CONTROL, message = "El dato programaAcademico contiene caracteres de control no válidos.")
    @Schema(description = "Clave o nombre exacto del programa académico", example = "ISC")
    private String programaAcademico; //clave o nombre exacto

}
