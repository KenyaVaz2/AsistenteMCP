package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PeriodoHistorialDTO {

    private String periodo;
    private Integer semestre;
    private List<MateriaHistorialDTO> materias;
}
