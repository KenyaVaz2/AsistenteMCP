package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CargaAcademicaDTO {

    private Integer id;
    private String boleta;
    private String nombre;
    private String periodo;
    private List<MateriaCargaAcademicaDTO> materias;
}
