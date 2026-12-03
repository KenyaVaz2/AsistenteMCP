package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.MateriaDAO;
import mx.ipn.mcpserver.dao.ProgramaAcademicoDAO;
import mx.ipn.mcpserver.dto.GuardarMateriaDTO;
import mx.ipn.mcpserver.dto.MateriaDTO;
import mx.ipn.mcpserver.entity.Materia;
import mx.ipn.mcpserver.entity.ProgramaAcademico;
import mx.ipn.mcpserver.exception.BadRequestException;
import mx.ipn.mcpserver.exception.DuplicateResourceException;
import mx.ipn.mcpserver.exception.IntegridadReferencialException;
import mx.ipn.mcpserver.exception.ProgramaAcademicoNoEncontradoException;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MateriaService {

    private static final List<String> CAMPOS = List.of("clave", "nombre", "creditos", "semestre", "programaAcademicoId");

    private final MateriaDAO materiaDAO;
    private final ProgramaAcademicoDAO programaAcademicoDAO;
    private final ValidadorDTO validador;

    @Transactional(readOnly = true)
    public Page<MateriaDTO> listar(Pageable pageable) {
        return materiaDAO.listar(pageable);
    }

    @Transactional(readOnly = true)
    public MateriaDTO findByClave(String clave) {
        Materia materia = materiaDAO.findByClave(clave)
                .orElseThrow(() -> new ResourceNotFoundException("No existe una materia con la clave " + clave));
        return convertirADTO(materia, buscarPrograma(materia.getProgramaAcademicoId()));
    }

    @Transactional
    public MateriaDTO registrar(GuardarMateriaDTO datos) {
        validador.validar(datos, CAMPOS);
        ProgramaAcademico programa = buscarPrograma(datos.programaAcademicoId());
        Materia materia = new Materia();
        materia.setClave(datos.clave());
        aplicarDatos(materia, datos);

        try {
            materiaDAO.saveAndFlush(materia);
        } catch (DataIntegrityViolationException ex) {
            throw conflictoAlGuardar();
        }
        return convertirADTO(materia, programa);
    }

    @Transactional
    public MateriaDTO actualizar(String clave, GuardarMateriaDTO datos) {
        validador.validar(datos, CAMPOS);
        if (!datos.clave().equals(clave)) {
            throw new BadRequestException("IDENTIFICADOR_INMUTABLE",
                    "La clave de la materia debe coincidir con el valor de la URL.");
        }

        Materia materia = buscarParaModificar(clave);
        ProgramaAcademico programa = buscarPrograma(datos.programaAcademicoId());
        aplicarDatos(materia, datos);

        try {
            materiaDAO.flush();
        } catch (DataIntegrityViolationException ex) {
            throw conflictoAlGuardar();
        }
        return convertirADTO(materia, programa);
    }

    @Transactional
    public void eliminar(String clave) {
        Materia materia = buscarParaModificar(clave);
        try {
            materiaDAO.delete(materia);
            materiaDAO.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IntegridadReferencialException("MATERIA_CON_DEPENDENCIAS", "La materia está asignada a uno o más grupos.");
        }
    }

    private Materia buscarParaModificar(String clave) {
        return materiaDAO.findParaModificar(clave)
                .orElseThrow(() -> new ResourceNotFoundException("No existe una materia con la clave " + clave));
    }

    private ProgramaAcademico buscarPrograma(Integer id) {
        return programaAcademicoDAO.findById(id).orElseThrow(ProgramaAcademicoNoEncontradoException::new);
    }

    private void aplicarDatos(Materia materia, GuardarMateriaDTO datos) {
        materia.setNombre(datos.nombre());
        materia.setCreditos(datos.creditos());
        materia.setSemestre(datos.semestre());
        materia.setProgramaAcademicoId(datos.programaAcademicoId());
    }

    private DuplicateResourceException conflictoAlGuardar() {
        return new DuplicateResourceException("CONFLICTO_MATERIA", "La clave de materia ya existe o el programa académico cambió durante la operación.");
    }

    private MateriaDTO convertirADTO(Materia materia, ProgramaAcademico programa) {
        return new MateriaDTO(materia.getId(), materia.getClave(), materia.getNombre(), materia.getCreditos(),
                materia.getSemestre(), programa.getNombre(), programa.getId());
    }
}
