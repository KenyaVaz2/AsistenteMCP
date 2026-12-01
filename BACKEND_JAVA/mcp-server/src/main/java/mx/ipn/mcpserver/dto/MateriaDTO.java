package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MateriaDTO {

    private Integer id;
    private String clave;
    private String nombre;
    private int creditos;
    private int semestre;
    private String programaAcademico;
}
