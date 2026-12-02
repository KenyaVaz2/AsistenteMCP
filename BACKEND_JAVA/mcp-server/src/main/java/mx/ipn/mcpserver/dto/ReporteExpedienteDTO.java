package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** Datos del expediente en PDF. No se expone como JSON. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReporteExpedienteDTO {

    private EstudianteDTO estudiante;
    private List<MateriaReporteDTO> historial; //vacio si no tiene historial
    private BigDecimal promedio; //null si no hay calificaciones
    private int materiasAprobadas;
    private int creditosAprobados;
    private List<CargaAcademicaDTO> materiasEnCurso; //una por periodo con inscripciones activas
}
