package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MateriaGrupoDTO {

    private Integer grupoMateriaId;
    private String clave;
    private String nombre;
    private int creditos;
    private String numeroEmpleadoProfesor;
    private String profesor;
    private int cupo;
}
