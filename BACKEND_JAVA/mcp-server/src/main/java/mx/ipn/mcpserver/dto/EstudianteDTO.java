package mx.ipn.mcpserver.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"id", "boleta", "nombre", "correo", "telefono", "programaAcademico"})
public class EstudianteDTO {

    private Integer id; //ID interno, lo usan consultar_historial y consultar_evaluaciones
    private String nombre;
    private String boleta;
    private String correo;
    private String telefono;
    private String programaAcademico; //nombre exacto
}
