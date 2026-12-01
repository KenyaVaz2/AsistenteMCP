package mx.ipn.mcpserver.service;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.Patrones;
import mx.ipn.mcpserver.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Ejecuta Bean Validation desde los Services, para que las reglas apliquen igual
 * a las llamadas REST y MCP. Reporta un solo mensaje con un orden estable:
 * primero la estructura de cada campo (en el orden indicado) y al final el
 * formato del correo.
 */
@Component
@RequiredArgsConstructor
public class ValidadorDTO {

    private final Validator validator;

    public <T> void validar(T dto, List<String> ordenCampos) {
        Set<ConstraintViolation<T>> violaciones = validator.validate(dto);
        if (violaciones.isEmpty()) {
            return;
        }
        Comparator<ConstraintViolation<T>> orden = Comparator
                .<ConstraintViolation<T>>comparingInt(v -> anotacion(v) instanceof Email ? 1 : 0)
                .thenComparingInt(v -> posicionCampo(v, ordenCampos))
                .thenComparingInt(this::indiceElemento)
                .thenComparingInt(v -> prioridad(anotacion(v)))
                .thenComparing(ConstraintViolation::getMessage);

        throw new BadRequestException(violaciones.stream().min(orden).orElseThrow().getMessage());
    }

    private Annotation anotacion(ConstraintViolation<?> violacion) {
        return violacion.getConstraintDescriptor().getAnnotation();
    }

    private int posicionCampo(ConstraintViolation<?> violacion, List<String> ordenCampos) {
        String campo = violacion.getPropertyPath().iterator().next().getName();
        return ordenCampos.indexOf(campo);
    }

    private int indiceElemento(ConstraintViolation<?> violacion) {
        Iterator<Path.Node> nodos = violacion.getPropertyPath().iterator();
        while (nodos.hasNext()) {
            Integer indice = nodos.next().getIndex();
            if (indice != null) {
                return indice;
            }
        }
        return -1;
    }

    private int prioridad(Annotation anotacion) {
        if (anotacion instanceof NotNull || anotacion instanceof NotBlank || anotacion instanceof NotEmpty) {
            return 0;
        }
        if (anotacion instanceof Pattern patron && patron.regexp().equals(Patrones.NO_VACIO)) {
            return 1;
        }
        return anotacion instanceof Size ? 2 : 3;
    }
}
