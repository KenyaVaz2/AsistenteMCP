package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.ProfesorDAO;
import mx.ipn.mcpserver.dto.GuardarProfesorDTO;
import mx.ipn.mcpserver.dto.ProfesorDTO;
import mx.ipn.mcpserver.entity.Profesor;
import mx.ipn.mcpserver.exception.BadRequestException;
import mx.ipn.mcpserver.exception.DuplicateResourceException;
import mx.ipn.mcpserver.exception.IntegridadReferencialException;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProfesorService {

    private static final List<String> CAMPOS = List.of("numeroEmpleado", "nombre", "correo", "telefono");

    private final ProfesorDAO profesorDAO;
    private final ValidadorDTO validador;

    @Transactional(readOnly = true)
    public Page<ProfesorDTO> listar(Pageable pageable) {
        return profesorDAO.findAll(pageable).map(this::convertirADTO);
    }

    @Transactional(readOnly = true)
    public ProfesorDTO findByNumeroEmpleado(String numeroEmpleado) {
        Profesor profesor = profesorDAO.findByNumeroEmpleado(numeroEmpleado)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un profesor con el número de empleado " + numeroEmpleado));
        return convertirADTO(profesor);
    }

    @Transactional
    public ProfesorDTO registrar(GuardarProfesorDTO datos) {
        validador.validar(datos, CAMPOS);
        Profesor profesor = new Profesor();
        profesor.setNumeroEmpleado(datos.numeroEmpleado());
        aplicarDatos(profesor, datos);

        try {
            profesorDAO.saveAndFlush(profesor);
        } catch (DataIntegrityViolationException ex) {
            throw conflictoAlGuardar();
        }
        return convertirADTO(profesor);
    }

    @Transactional
    public ProfesorDTO actualizar(String numeroEmpleado, GuardarProfesorDTO datos) {
        validador.validar(datos, CAMPOS);
        if (!datos.numeroEmpleado().equals(numeroEmpleado)) {
            throw new BadRequestException("IDENTIFICADOR_INMUTABLE",
                    "El número de empleado debe coincidir con el valor de la URL.");
        }

        Profesor profesor = buscarParaModificar(numeroEmpleado);
        aplicarDatos(profesor, datos);

        try {
            profesorDAO.flush();
        } catch (DataIntegrityViolationException ex) {
            throw conflictoAlGuardar();
        }
        return convertirADTO(profesor);
    }

    @Transactional
    public void eliminar(String numeroEmpleado) {
        Profesor profesor = buscarParaModificar(numeroEmpleado);
        try {
            profesorDAO.delete(profesor);
            profesorDAO.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IntegridadReferencialException("PROFESOR_CON_DEPENDENCIAS", "El profesor está asignado a materias de un grupo.");
        }
    }

    private Profesor buscarParaModificar(String numeroEmpleado) {
        return profesorDAO.findParaModificar(numeroEmpleado)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un profesor con el número de empleado " + numeroEmpleado));
    }

    private void aplicarDatos(Profesor profesor, GuardarProfesorDTO datos) {
        profesor.setNombre(datos.nombre());
        profesor.setCorreo(datos.correo());
        profesor.setTelefono(datos.telefono());
    }

    private DuplicateResourceException conflictoAlGuardar() {
        return new DuplicateResourceException("PROFESOR_DUPLICADO", "El número de empleado, el correo o el teléfono ya pertenece a un profesor.");
    }

    private ProfesorDTO convertirADTO(Profesor profesor) {
        return new ProfesorDTO(profesor.getId(), profesor.getNumeroEmpleado(), profesor.getNombre(),
                profesor.getCorreo(), profesor.getTelefono());
    }
}
