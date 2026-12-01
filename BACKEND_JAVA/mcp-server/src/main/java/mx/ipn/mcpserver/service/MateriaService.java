package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.MateriaDAO;
import mx.ipn.mcpserver.dao.ProgramaAcademicoDAO;
import mx.ipn.mcpserver.dto.MateriaDTO;
import mx.ipn.mcpserver.entity.Materia;
import mx.ipn.mcpserver.entity.ProgramaAcademico;
import mx.ipn.mcpserver.exception.ProgramaAcademicoNoEncontradoException;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MateriaService {

    private final MateriaDAO materiaDAO;
    private final ProgramaAcademicoDAO programaAcademicoDAO;

    @Transactional(readOnly = true)
    public MateriaDTO findByClave(String clave) {
        Materia materia = materiaDAO.findByClave(clave)
                .orElseThrow(() -> new ResourceNotFoundException("No existe una materia con la clave " + clave));
        ProgramaAcademico programa = programaAcademicoDAO.findById(materia.getProgramaAcademicoId())
                .orElseThrow(ProgramaAcademicoNoEncontradoException::new);
        return convertirADTO(materia, programa);
    }

    private MateriaDTO convertirADTO(Materia materia, ProgramaAcademico programa) {
        return new MateriaDTO(
                materia.getId(),
                materia.getClave(),
                materia.getNombre(),
                materia.getCreditos(),
                materia.getSemestre(),
                programa.getNombre());
    }
}
