package foro.hub.api.infra.errores;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.quarkus.security.ForbiddenException;
import io.quarkus.security.UnauthorizedException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import jakarta.validation.ValidationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.List;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class TratadorDeErrores {

    @ServerExceptionMapper(EntityNotFoundException.class)
    public RestResponse<Void> tratarError404() {
        return RestResponse.notFound();
    }

    @ServerExceptionMapper(ConstraintViolationException.class)
    public RestResponse<List<DatosErrorValidacion>> tratarError400(ConstraintViolationException e) {
        List<DatosErrorValidacion> errores = e.getConstraintViolations().stream()
                .map(DatosErrorValidacion::from)
                .toList();
        return RestResponse.status(RestResponse.Status.BAD_REQUEST, errores);
    }

    @ServerExceptionMapper(ValidacionDeIntegridad.class)
    public RestResponse<DatosMensajeError> tratarValidacionIntegridad(ValidacionDeIntegridad e) {
        return RestResponse.status(RestResponse.Status.BAD_REQUEST, new DatosMensajeError(e.getMessage()));
    }

    @ServerExceptionMapper(ValidationException.class)
    public RestResponse<DatosMensajeError> tratarValidacionDeNegocio(ValidationException e) {
        return RestResponse.status(RestResponse.Status.BAD_REQUEST, new DatosMensajeError(e.getMessage()));
    }

    @ServerExceptionMapper(AuthorizationException.class)
    public RestResponse<DatosMensajeError> tratarAuthorizationException(AuthorizationException e) {
        return RestResponse.status(RestResponse.Status.FORBIDDEN, new DatosMensajeError(e.getMessage()));
    }

    @ServerExceptionMapper(AuthenticationFailedException.class)
    public RestResponse<DatosMensajeError> tratarAuthenticationException(AuthenticationFailedException e) {
        return RestResponse.status(RestResponse.Status.UNAUTHORIZED, new DatosMensajeError(e.getMessage()));
    }

    @ServerExceptionMapper(JsonProcessingException.class)
    public RestResponse<DatosMensajeError> tratarJsonInvalido(JsonProcessingException e) {
        return RestResponse.status(
                RestResponse.Status.BAD_REQUEST,
                new DatosMensajeError("JSON mal formado o estructura invalida.")
        );
    }

    @ServerExceptionMapper(UnauthorizedException.class)
    public RestResponse<Void> tratarQuarkusUnauthorized(UnauthorizedException e) {
        return RestResponse.status(RestResponse.Status.UNAUTHORIZED);
    }

    @ServerExceptionMapper(ForbiddenException.class)
    public RestResponse<Void> tratarQuarkusForbidden(ForbiddenException e) {
        return RestResponse.status(RestResponse.Status.FORBIDDEN);
    }

    @ServerExceptionMapper(WebApplicationException.class)
    public Response tratarWebApplicationException(WebApplicationException e) {
        if (e.getCause() instanceof JsonProcessingException) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(new DatosMensajeError("JSON mal formado o estructura invalida."))
                    .build();
        }
        return e.getResponse();
    }

    @ServerExceptionMapper(Exception.class)
    public RestResponse<DatosMensajeError> tratarErrorInterno(Exception e) {
        return RestResponse.status(
                RestResponse.Status.INTERNAL_SERVER_ERROR,
                new DatosMensajeError("Error inesperado, intenta mas tarde.")
        );
    }

    public record DatosErrorValidacion(String campo, String error) {
        public static DatosErrorValidacion from(ConstraintViolation<?> violation) {
            List<String> nodos = new ArrayList<>();
            for (Path.Node node : violation.getPropertyPath()) {
                if (node.getKind() == ElementKind.PROPERTY || node.getKind() == ElementKind.CONTAINER_ELEMENT) {
                    if (node.getName() != null) {
                        nodos.add(node.getName());
                    }
                }
            }
            String campo = nodos.isEmpty() ? violation.getPropertyPath().toString() : String.join(".", nodos);
            return new DatosErrorValidacion(campo, violation.getMessage());
        }
    }

    public record DatosMensajeError(String mensaje) {
    }
}
