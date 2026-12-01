package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.ProfesorDAO;
import mx.ipn.mcpserver.dto.ProfesorDTO;
import mx.ipn.mcpserver.entity.Profesor;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfesorService {

    private final ProfesorDAO profesorDAO;

    @Transactional(readOnly = true)
    public ProfesorDTO findByNumeroEmpleado(String numeroEmpleado) {
        return profesorDAO.findByNumeroEmpleado(numeroEmpleado)
                .map(this::convertirADTO)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un profesor con el número de empleado " + numeroEmpleado));
    }

    private ProfesorDTO convertirADTO(Profesor profesor) {
        return new ProfesorDTO(
                profesor.getId(),
                profesor.getNumeroEmpleado(),
                profesor.getNombre(),
                profesor.getCorreo(),
                profesor.getTelefono());
    }
}
