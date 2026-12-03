package mx.ipn.mcpserver.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import mx.ipn.mcpserver.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public record PaginaConsulta(@Min(0) Integer pagina, @Min(1) @Max(100) Integer tamano) {

    public PaginaConsulta {
        pagina = pagina == null ? 0 : pagina;
        tamano = tamano == null ? 20 : tamano;
    }

    public Pageable pageable() {
        if ((long) pagina * tamano > Integer.MAX_VALUE) {
            throw new BadRequestException("PAGINA_FUERA_DE_RANGO", "La página solicitada excede el rango permitido.");
        }
        return PageRequest.of(pagina, tamano, Sort.by("id"));
    }
}
