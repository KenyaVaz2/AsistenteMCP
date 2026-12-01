package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.ExpedienteDTO;
import org.springframework.stereotype.Service;

/** Consulta hibrida: datos del estudiante (MySQL) + historial (MongoDB). */
@Service
@RequiredArgsConstructor
public class ExpedienteService {

    private final EstudianteService estudianteService;
    private final HistorialService historialService;

    public ExpedienteDTO findByBoleta(String boleta) {
        EstudianteDTO estudiante = estudianteService.findByBoleta(boleta);
        return new ExpedienteDTO(estudiante,
                historialService.buscarPorEstudianteId(estudiante.getId()).orElse(null));
    }
}
