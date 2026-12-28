package foro.hub.api.infra.paginacion;

import io.quarkus.panache.common.Sort;
import jakarta.validation.ValidationException;
import java.util.Set;

public record PaginacionRequest(
        int page,
        int size,
        String sortField,
        Sort.Direction direction
) {
    public static PaginacionRequest of(
            int page,
            int size,
            String sortParam,
            String defaultField,
            Sort.Direction defaultDirection,
            Set<String> allowedFields
    ) {
        if (page < 0) {
            throw new ValidationException("El numero de pagina no puede ser negativo.");
        }
        if (size <= 0 || size > 100) {
            throw new ValidationException("El tamano de pagina debe estar entre 1 y 100.");
        }

        String field = defaultField;
        Sort.Direction dir = defaultDirection;

        if (sortParam != null && !sortParam.isBlank()) {
            String[] parts = sortParam.split(",");
            field = parts[0].trim();
            if (parts.length > 1) {
                dir = "asc".equalsIgnoreCase(parts[1].trim())
                        ? Sort.Direction.Ascending
                        : Sort.Direction.Descending;
            }
        }

        if (!allowedFields.contains(field)) {
            throw new ValidationException("Campo de ordenamiento no permitido: " + field);
        }

        return new PaginacionRequest(page, size, field, dir);
    }
}
