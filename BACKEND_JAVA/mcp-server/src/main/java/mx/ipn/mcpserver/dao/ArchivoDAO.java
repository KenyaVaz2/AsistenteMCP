package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.entity.Archivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArchivoDAO extends JpaRepository<Archivo, Integer> {

    //Proyecta solo los metadatos: no lee la columna contenido
    @Query("select new mx.ipn.mcpserver.dto.ArchivoDTO(a.id, a.nombre, a.tipoMime, a.tamano, a.fechaSubida) "
            + "from Archivo a where a.estudiante.id = :estudianteId order by a.fechaSubida desc, a.id desc")
    List<ArchivoDTO> listarMetadatos(@Param("estudianteId") Integer estudianteId);

    //Solo devuelve el archivo si pertenece al estudiante indicado
    Optional<Archivo> findByIdAndEstudianteId(Integer id, Integer estudianteId);
}
