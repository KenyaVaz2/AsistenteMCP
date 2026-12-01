package mx.ipn.mcpserver.document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PeriodoAcademico {

    private String periodo;
    private Integer semestre;
    private List<MateriaCursada> materias = new ArrayList<>();
}
