package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.GrupoDAO;
import mx.ipn.mcpserver.dao.GrupoMateriaDAO;
import mx.ipn.mcpserver.dto.GrupoDTO;
import mx.ipn.mcpserver.dto.MateriaGrupoDTO;
import mx.ipn.mcpserver.entity.Grupo;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GrupoService {

    private final GrupoDAO grupoDAO;
    private final GrupoMateriaDAO grupoMateriaDAO;

    @Transactional(readOnly = true)
    public GrupoDTO findByClaveGrupoAndPeriodo(String claveGrupo, String periodo) {
        Grupo grupo = grupoDAO.findByClaveGrupoAndPeriodo(claveGrupo, periodo)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el grupo " + claveGrupo + " en el periodo " + periodo));
        return convertirADTO(grupo, grupoMateriaDAO.findMateriasByGrupoId(grupo.getId()));
    }

    private GrupoDTO convertirADTO(Grupo grupo, List<MateriaGrupoDTO> materias) {
        return new GrupoDTO(
                grupo.getId(),
                grupo.getClaveGrupo(),
                grupo.getPeriodo(),
                grupo.getSemestre(),
                materias);
    }
}
