package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.GrupoDAO;
import mx.ipn.mcpserver.dao.GrupoMateriaDAO;
import mx.ipn.mcpserver.dto.GuardarGrupoDTO;
import mx.ipn.mcpserver.dto.GrupoDTO;
import mx.ipn.mcpserver.dto.MateriaGrupoDTO;
import mx.ipn.mcpserver.dto.ResumenGrupoDTO;
import mx.ipn.mcpserver.entity.Grupo;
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
public class GrupoService {

    private static final List<String> CAMPOS = List.of("claveGrupo", "periodo", "semestre");

    private final GrupoDAO grupoDAO;
    private final GrupoMateriaDAO grupoMateriaDAO;
    private final ValidadorDTO validador;

    @Transactional(readOnly = true)
    public Page<ResumenGrupoDTO> listar(Pageable pageable) {
        return grupoDAO.findAll(pageable).map(grupo -> new ResumenGrupoDTO(
                grupo.getId(), grupo.getClaveGrupo(), grupo.getPeriodo(), grupo.getSemestre()));
    }

    @Transactional(readOnly = true)
    public GrupoDTO findByClaveGrupoAndPeriodo(String claveGrupo, String periodo) {
        Grupo grupo = grupoDAO.findByClaveGrupoAndPeriodo(claveGrupo, periodo)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el grupo " + claveGrupo + " en el periodo " + periodo));
        return convertirADTO(grupo, grupoMateriaDAO.findMateriasByGrupoId(grupo.getId()));
    }

    @Transactional
    public GrupoDTO registrar(GuardarGrupoDTO datos) {
        validador.validar(datos, CAMPOS);
        Grupo grupo = new Grupo();
        grupo.setClaveGrupo(datos.claveGrupo());
        grupo.setPeriodo(datos.periodo());
        aplicarDatos(grupo, datos);

        try {
            grupoDAO.saveAndFlush(grupo);
        } catch (DataIntegrityViolationException ex) {
            throw conflictoAlGuardar();
        }
        return convertirADTO(grupo, List.of());
    }

    @Transactional
    public GrupoDTO actualizar(String claveGrupo, String periodo, GuardarGrupoDTO datos) {
        validador.validar(datos, CAMPOS);
        if (!datos.claveGrupo().equals(claveGrupo) || !datos.periodo().equals(periodo)) {
            throw new BadRequestException("IDENTIFICADOR_INMUTABLE",
                    "La clave y el periodo del grupo deben coincidir con los valores de la URL.");
        }

        Grupo grupo = buscarParaModificar(claveGrupo, periodo);
        aplicarDatos(grupo, datos);

        grupoDAO.flush();
        return convertirADTO(grupo, grupoMateriaDAO.findMateriasByGrupoId(grupo.getId()));
    }

    @Transactional
    public void eliminar(String claveGrupo, String periodo) {
        Grupo grupo = buscarParaModificar(claveGrupo, periodo);
        try {
            grupoDAO.delete(grupo);
            grupoDAO.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IntegridadReferencialException("GRUPO_CON_DEPENDENCIAS", "El grupo tiene materias asignadas.");
        }
    }

    private Grupo buscarParaModificar(String claveGrupo, String periodo) {
        return grupoDAO.findParaModificar(claveGrupo, periodo)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el grupo " + claveGrupo + " en el periodo " + periodo));
    }

    private void aplicarDatos(Grupo grupo, GuardarGrupoDTO datos) {
        grupo.setSemestre(datos.semestre());
    }

    private DuplicateResourceException conflictoAlGuardar() {
        return new DuplicateResourceException("GRUPO_DUPLICADO", "Ya existe un grupo con esa clave en el periodo.");
    }

    private GrupoDTO convertirADTO(Grupo grupo, List<MateriaGrupoDTO> materias) {
        return new GrupoDTO(grupo.getId(), grupo.getClaveGrupo(), grupo.getPeriodo(), grupo.getSemestre(), materias);
    }
}
