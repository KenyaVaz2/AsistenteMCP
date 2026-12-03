package mx.ipn.mcpserver.service;


import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.EstudianteDAO;
import mx.ipn.mcpserver.dao.InscripcionDAO;
import mx.ipn.mcpserver.dao.ProgramaAcademicoDAO;
import mx.ipn.mcpserver.dto.ActualizarEstudianteDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.Patrones;
import mx.ipn.mcpserver.dto.RegistrarEstudianteDTO;
import mx.ipn.mcpserver.entity.Estudiante;
import mx.ipn.mcpserver.entity.ProgramaAcademico;
import mx.ipn.mcpserver.exception.*;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class EstudianteService {

    private static final Pattern CARACTER_DE_CONTROL = Pattern.compile("\\p{Cc}");
    private static final List<String> ORDEN_CAMPOS =
            List.of("boleta", "nombre", "correo", "telefono", "programaAcademico");

    private final EstudianteDAO estudianteDAO;
    private final ProgramaAcademicoDAO programaAcademicoDAO;
    private final InscripcionDAO inscripcionDAO;
    private final ValidadorDTO validador;

    @Transactional(readOnly = true)
    public Page<EstudianteDTO> listar(Pageable pageable) {
        return estudianteDAO.listar(pageable);
    }

    @Transactional(readOnly = true)
    public EstudianteDTO findByBoleta(String boleta){
        Optional<Estudiante> respuesta = estudianteDAO.findByBoleta(boleta);

        if(respuesta.isEmpty()){
            throw  new ResourceNotFoundException("No existe un estudiante con la boleta " + boleta);
        }

        return convertirADTO(respuesta.get());
    }

    @Transactional //registrar, actualizar, eliminar
    public EstudianteDTO registrarEstudiante(RegistrarEstudianteDTO dto){

        RegistrarEstudianteDTO datos = new RegistrarEstudianteDTO(
                Patrones.limpiar(dto.getNombre()),
                Patrones.limpiar(dto.getBoleta()),
                Patrones.limpiar(dto.getCorreo()),
                Patrones.limpiar(dto.getTelefono()),
                Patrones.limpiar(dto.getProgramaAcademico()));
        validador.validar(datos, ORDEN_CAMPOS);

        //Buscar el programa academico
        ProgramaAcademico programa = resolverPrograma(datos.getProgramaAcademico());

        //Que no este registrada ya boleta ni numero
        if(estudianteDAO.existsByBoleta(datos.getBoleta()))
            throw new DuplicateResourceException("BOLETA_DUPLICADA", "Ya existe un estudiante con esa boleta.");

        if(estudianteDAO.existsByTelefono(datos.getTelefono()))
            throw new DuplicateResourceException("TELEFONO_DUPLICADO", "Ya existe un estudiante con ese teléfono.");

        //Crear la identidad
        Estudiante estudiante = new Estudiante();

        estudiante.setNombre(datos.getNombre());
        estudiante.setBoleta(datos.getBoleta());
        estudiante.setCorreo(datos.getCorreo());
        estudiante.setTelefono(datos.getTelefono());
        estudiante.setProgramaAcademicoId(programa.getId());

        try {
            Estudiante estudianteGuardado = estudianteDAO.saveAndFlush(estudiante);
            return convertirADTO(estudianteGuardado, programa);
        } catch (DataIntegrityViolationException ex) {
            //Las restricciones UNIQUE protegen contra registros concurrentes
            throw new DuplicateResourceException("BOLETA_O_TELEFONO_DUPLICADO",
                    "Ya existe un estudiante con esa boleta o teléfono.");
        }
    }

    @Transactional
    public EstudianteDTO actualizarEstudiante(String boleta, ActualizarEstudianteDTO dto){

        String boletaBuscada = validarBoleta(boleta);

        ActualizarEstudianteDTO datos = new ActualizarEstudianteDTO(
                Patrones.limpiar(dto.getNombre()),
                Patrones.limpiar(dto.getCorreo()),
                Patrones.limpiar(dto.getTelefono()),
                Patrones.limpiar(dto.getProgramaAcademico()));
        validador.validar(datos, ORDEN_CAMPOS);

        if(datos.getNombre() == null && datos.getCorreo() == null
                && datos.getTelefono() == null && datos.getProgramaAcademico() == null){
            throw new BadRequestException("SIN_CAMPOS",
                    "Proporciona al menos un campo para actualizar además de la boleta.");
        }

        Estudiante estudiante = estudianteDAO.findByBoletaParaModificar(boletaBuscada)
                .orElseThrow(this::estudianteNoEncontrado);

        ProgramaAcademico programa = datos.getProgramaAcademico() == null
                ? null
                : resolverPrograma(datos.getProgramaAcademico());

        if(datos.getTelefono() != null
                && estudianteDAO.existsByTelefonoAndIdNot(datos.getTelefono(), estudiante.getId())){
            throw telefonoDeOtroEstudiante();
        }

        //Solo se modifican los atributos proporcionados; boleta e id no cambian
        if(datos.getNombre() != null) estudiante.setNombre(datos.getNombre());
        if(datos.getCorreo() != null) estudiante.setCorreo(datos.getCorreo());
        if(datos.getTelefono() != null) estudiante.setTelefono(datos.getTelefono());
        if(programa != null) estudiante.setProgramaAcademicoId(programa.getId());

        try {
            estudianteDAO.flush();
        } catch (DataIntegrityViolationException ex) {
            throw telefonoDeOtroEstudiante();
        }

        return programa == null ? convertirADTO(estudiante) : convertirADTO(estudiante, programa);
    }

    /**
     * Elimina de MySQL un estudiante sin informacion relacionada. No borra
     * inscripciones ni documentos de MongoDB.
     */
    @Transactional
    public EstudianteDTO eliminarEstudiante(String boleta){

        String boletaBuscada = validarBoleta(boleta);

        try {
            Estudiante estudiante = estudianteDAO.findByBoletaParaModificar(boletaBuscada)
                    .orElseThrow(this::estudianteNoEncontrado);

            if(inscripcionDAO.existsByEstudianteId(estudiante.getId())){
                throw estudianteConDependencias();
            }

            EstudianteDTO eliminado = convertirADTO(estudiante);
            estudianteDAO.delete(estudiante);
            estudianteDAO.flush();
            return eliminado;
        } catch (DataIntegrityViolationException ex) {
            //La llave foranea es la ultima proteccion ante referencias concurrentes
            throw estudianteConDependencias();
        } catch (DataAccessException ex) {
            throw new PersistenciaException("ERROR_ELIMINACION",
                    "No fue posible confirmar la eliminación. Consulta el estado del estudiante antes de reintentar.", ex);
        }
    }

    //Busca primero por clave y despues por nombre exacto
    private ProgramaAcademico resolverPrograma(String programaBuscado){
        Optional<ProgramaAcademico> resultadoClave = programaAcademicoDAO.findByClave(programaBuscado);

        if(resultadoClave.isPresent()){
            return resultadoClave.get();
        }

        //Como nombre no esta declarado como unique es un List
        List<ProgramaAcademico> resultadosNombre = programaAcademicoDAO.findByNombre(programaBuscado);

        if (resultadosNombre.isEmpty()){
            throw new ProgramaAcademicoNoEncontradoException();
        }

        if(resultadosNombre.size() > 1){
            throw new ProgramaAcademicoAmbiguoException();
        }

        return resultadosNombre.get(0);
    }

    private String validarBoleta(String boleta){
        if(boleta == null || boleta.isBlank()){
            throw new BadRequestException("El dato boleta es obligatorio.");
        }
        if(boleta.strip().length() > 20){
            throw new BadRequestException("El dato boleta no puede exceder 20 caracteres.");
        }
        if(CARACTER_DE_CONTROL.matcher(boleta).find()){
            throw new BadRequestException("El dato boleta contiene caracteres de control no válidos.");
        }
        return boleta.strip();
    }

    private EstudianteDTO convertirADTO(Estudiante estudiante){
        ProgramaAcademico programa = programaAcademicoDAO.findById(estudiante.getProgramaAcademicoId())
                .orElseThrow(() -> new ProgramaAcademicoNoEncontradoException());
        return convertirADTO(estudiante, programa);
    }

    private EstudianteDTO convertirADTO(Estudiante estudiante, ProgramaAcademico programa){
        EstudianteDTO dto = new EstudianteDTO();
        dto.setId(estudiante.getId());
        dto.setNombre(estudiante.getNombre());
        dto.setBoleta(estudiante.getBoleta());
        dto.setCorreo(estudiante.getCorreo());
        dto.setTelefono(estudiante.getTelefono());
        dto.setProgramaAcademico(programa.getNombre());
        return dto;
    }

    private ResourceNotFoundException estudianteNoEncontrado(){
        return new ResourceNotFoundException("ESTUDIANTE_NO_ENCONTRADO", "No existe un estudiante con esa boleta.");
    }

    private DuplicateResourceException telefonoDeOtroEstudiante(){
        return new DuplicateResourceException("TELEFONO_DUPLICADO", "Ya existe otro estudiante con ese teléfono.");
    }

    private IntegridadReferencialException estudianteConDependencias(){
        return new IntegridadReferencialException("ESTUDIANTE_CON_DEPENDENCIAS",
                "El estudiante posee información relacionada y no puede eliminarse mediante esta operación.");
    }
}
