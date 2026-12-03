package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.ProgramaAcademicoDAO;
import mx.ipn.mcpserver.dto.GuardarProgramaAcademicoDTO;
import mx.ipn.mcpserver.dto.ProgramaAcademicoDTO;
import mx.ipn.mcpserver.entity.ProgramaAcademico;
import mx.ipn.mcpserver.exception.BadRequestException;
import mx.ipn.mcpserver.exception.DuplicateResourceException;
import mx.ipn.mcpserver.exception.IntegridadReferencialException;
import mx.ipn.mcpserver.exception.ProgramaAcademicoNoEncontradoException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProgramaAcademicoService {

    private static final List<String> CAMPOS = List.of("clave", "nombre", "creditosTotales");

    private final ProgramaAcademicoDAO programaAcademicoDAO;
    private final ValidadorDTO validador;

    @Transactional(readOnly = true)
    public Page<ProgramaAcademicoDTO> listar(Pageable pageable) {
        return programaAcademicoDAO.findAll(pageable).map(this::convertirADTO);
    }

    @Transactional(readOnly = true)
    public ProgramaAcademicoDTO findByClave(String clave) {
        ProgramaAcademico programaAcademico = programaAcademicoDAO.findByClave(clave)
                .orElseThrow(ProgramaAcademicoNoEncontradoException::new);
        return convertirADTO(programaAcademico);
    }

    @Transactional
    public ProgramaAcademicoDTO registrar(GuardarProgramaAcademicoDTO datos) {
        validador.validar(datos, CAMPOS);
        ProgramaAcademico programaAcademico = new ProgramaAcademico();
        programaAcademico.setClave(datos.clave());
        aplicarDatos(programaAcademico, datos);

        try {
            programaAcademicoDAO.saveAndFlush(programaAcademico);
        } catch (DataIntegrityViolationException ex) {
            throw conflictoAlGuardar();
        }
        return convertirADTO(programaAcademico);
    }

    @Transactional
    public ProgramaAcademicoDTO actualizar(String clave, GuardarProgramaAcademicoDTO datos) {
        validador.validar(datos, CAMPOS);
        if (!datos.clave().equals(clave)) {
            throw new BadRequestException("IDENTIFICADOR_INMUTABLE",
                    "La clave del programa académico debe coincidir con el valor de la URL.");
        }

        ProgramaAcademico programaAcademico = buscarParaModificar(clave);
        aplicarDatos(programaAcademico, datos);
        return convertirADTO(programaAcademico);
    }

    @Transactional
    public void eliminar(String clave) {
        ProgramaAcademico programaAcademico = buscarParaModificar(clave);
        try {
            programaAcademicoDAO.delete(programaAcademico);
            programaAcademicoDAO.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IntegridadReferencialException("PROGRAMA_ACADEMICO_CON_DEPENDENCIAS", "El programa académico tiene estudiantes o materias asociados.");
        }
    }

    private ProgramaAcademico buscarParaModificar(String clave) {
        return programaAcademicoDAO.findParaModificar(clave)
                .orElseThrow(ProgramaAcademicoNoEncontradoException::new);
    }

    private void aplicarDatos(ProgramaAcademico programaAcademico, GuardarProgramaAcademicoDTO datos) {
        programaAcademico.setNombre(datos.nombre());
        programaAcademico.setCreditosTotales(datos.creditosTotales());
    }

    private DuplicateResourceException conflictoAlGuardar() {
        return new DuplicateResourceException("CLAVE_PROGRAMA_DUPLICADA", "Ya existe un programa académico con esa clave.");
    }

    private ProgramaAcademicoDTO convertirADTO(ProgramaAcademico programaAcademico) {
        return new ProgramaAcademicoDTO(programaAcademico.getId(), programaAcademico.getClave(),
                programaAcademico.getNombre(), programaAcademico.getCreditosTotales());
    }
}
