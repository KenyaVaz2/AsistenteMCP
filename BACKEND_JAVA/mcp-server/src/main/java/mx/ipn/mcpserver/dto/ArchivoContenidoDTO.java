package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Lo necesario para descargar un archivo. Solo lo usan el Service y el Controller; no se expone como JSON. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArchivoContenidoDTO {

    private String nombre;
    private String tipoMime;
    private byte[] contenido;
}
