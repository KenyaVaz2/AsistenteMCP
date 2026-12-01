package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfesorDTO {

    private Integer id;
    private String numeroEmpleado;
    private String nombre;
    private String correo;
    private String telefono;
}
