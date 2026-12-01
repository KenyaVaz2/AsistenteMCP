package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GrupoDTO {

    private Integer id;
    private String claveGrupo;
    private String periodo;
    private int semestre;
    private List<MateriaGrupoDTO> materias;
}
