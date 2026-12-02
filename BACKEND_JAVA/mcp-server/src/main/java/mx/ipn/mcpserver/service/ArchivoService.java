package mx.ipn.mcpserver.service;

import mx.ipn.mcpserver.dao.ArchivoDAO;
import mx.ipn.mcpserver.dao.EstudianteDAO;
import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.entity.Archivo;
import mx.ipn.mcpserver.entity.Estudiante;
import mx.ipn.mcpserver.exception.ArchivoDemasiadoGrandeException;
import mx.ipn.mcpserver.exception.BadRequestException;
import mx.ipn.mcpserver.exception.PersistenciaException;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Archivos (PDF, JPG y PNG) de un estudiante, guardados en la base de datos relacional. */
@Service
public class ArchivoService {

    private static final Set<String> TIPOS_PERMITIDOS = Set.of("application/pdf", "image/jpeg", "image/png");
    private static final int MAX_NOMBRE = 255;

    private final ArchivoDAO archivoDAO;
    private final EstudianteDAO estudianteDAO;
    private final long tamanoMaximo; //bytes

    public ArchivoService(ArchivoDAO archivoDAO, EstudianteDAO estudianteDAO,
                          @Value("${archivos.tamano-maximo:10MB}") DataSize tamanoMaximo) {
        this.archivoDAO = archivoDAO;
        this.estudianteDAO = estudianteDAO;
        this.tamanoMaximo = tamanoMaximo.toBytes();
    }

    @Transactional
    public ArchivoDTO subir(String boleta, MultipartFile archivo) {
        Estudiante estudiante = buscarEstudiante(boleta);

        if (archivo == null || archivo.isEmpty()) {
            throw new BadRequestException("ARCHIVO_VACIO", "El archivo está vacío o no se envió.");
        }
        if (archivo.getSize() > tamanoMaximo) {
            throw new ArchivoDemasiadoGrandeException("El archivo excede el tamaño máximo de "
                    + DataSize.ofBytes(tamanoMaximo).toMegabytes() + " MB.");
        }
        String tipo = tipoMime(archivo.getContentType());
        if (!TIPOS_PERMITIDOS.contains(tipo)) {
            throw new BadRequestException("TIPO_NO_PERMITIDO",
                    "Tipo de archivo no permitido. Solo se aceptan PDF (application/pdf), JPG (image/jpeg) y PNG (image/png).");
        }

        Archivo nuevo = new Archivo();
        nuevo.setEstudiante(estudiante);
        nuevo.setNombre(limpiarNombre(archivo.getOriginalFilename()));
        nuevo.setTipoMime(tipo);
        nuevo.setTamano(archivo.getSize());
        try {
            nuevo.setContenido(archivo.getBytes());
        } catch (IOException ex) {
            throw new PersistenciaException("ERROR_LECTURA_ARCHIVO", "No fue posible leer el archivo recibido.", ex);
        }
        nuevo.setFechaSubida(LocalDateTime.now());

        return convertirADTO(archivoDAO.save(nuevo));
    }

    /** Solo metadatos; el contenido binario no se lee. */
    @Transactional(readOnly = true)
    public List<ArchivoDTO> listar(String boleta) {
        Estudiante estudiante = buscarEstudiante(boleta);
        return archivoDAO.listarMetadatos(estudiante.getId());
    }

    @Transactional(readOnly = true)
    public ArchivoContenidoDTO descargar(String boleta, Integer archivoId) {
        Archivo archivo = buscarArchivo(boleta, archivoId);
        return new ArchivoContenidoDTO(archivo.getNombre(), archivo.getTipoMime(), archivo.getContenido());
    }

    @Transactional
    public ArchivoDTO eliminar(String boleta, Integer archivoId) {
        Archivo archivo = buscarArchivo(boleta, archivoId);
        ArchivoDTO eliminado = convertirADTO(archivo);
        archivoDAO.delete(archivo);
        return eliminado;
    }

    //Un archivo de otro estudiante se trata igual que uno inexistente
    private Archivo buscarArchivo(String boleta, Integer archivoId) {
        Estudiante estudiante = buscarEstudiante(boleta);
        return archivoDAO.findByIdAndEstudianteId(archivoId, estudiante.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ARCHIVO_NO_ENCONTRADO",
                        "No existe un archivo con ese ID para el estudiante indicado."));
    }

    private Estudiante buscarEstudiante(String boleta) {
        if (boleta == null || boleta.isBlank()) {
            throw new BadRequestException("El dato boleta es obligatorio.");
        }
        String boletaBuscada = boleta.strip();
        if (boletaBuscada.length() > 20) {
            throw new BadRequestException("El dato boleta no puede exceder 20 caracteres.");
        }
        return estudianteDAO.findByBoleta(boletaBuscada)
                .orElseThrow(() -> new ResourceNotFoundException("ESTUDIANTE_NO_ENCONTRADO",
                        "No existe un estudiante con esa boleta."));
    }

    //"image/png; charset=x" -> "image/png"
    private String tipoMime(String contentType) {
        if (contentType == null) {
            return "";
        }
        int fin = contentType.indexOf(';');
        String tipo = fin >= 0 ? contentType.substring(0, fin) : contentType;
        return tipo.strip().toLowerCase(Locale.ROOT);
    }

    //Quita la ruta que algunos navegadores envian, los caracteres de control y limita la longitud
    private String limpiarNombre(String original) {
        String nombre = original == null ? "" : original;
        nombre = nombre.substring(Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\')) + 1);
        nombre = nombre.replaceAll("\\p{Cc}", "").strip();
        if (nombre.isEmpty()) {
            nombre = "archivo";
        }
        return nombre.length() > MAX_NOMBRE ? nombre.substring(0, MAX_NOMBRE) : nombre;
    }

    private ArchivoDTO convertirADTO(Archivo archivo) {
        return new ArchivoDTO(archivo.getId(), archivo.getNombre(), archivo.getTipoMime(),
                archivo.getTamano(), archivo.getFechaSubida());
    }
}
