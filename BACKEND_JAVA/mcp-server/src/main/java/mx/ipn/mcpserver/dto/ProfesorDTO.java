package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos de un profesor.")
public class ProfesorDTO {

    @Schema(description = "ID interno")
    private Integer id;
    @Schema(description = "Número de empleado", example = "EMP001")
    private String numeroEmpleado;
    @Schema(description = "Nombre completo", example = "Carlos Ramírez")
    private String nombre;
    @Schema(description = "Correo electrónico")
    private String correo;
    @Schema(description = "Teléfono")
    private String telefono;
}
