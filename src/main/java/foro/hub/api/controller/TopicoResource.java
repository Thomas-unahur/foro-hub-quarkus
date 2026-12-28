package foro.hub.api.controller;

import foro.hub.api.domain.topico.DTOActualizarTopico;
import foro.hub.api.domain.topico.DTOListadoTopico;
import foro.hub.api.domain.topico.DTORegistroTopico;
import foro.hub.api.domain.topico.DTOResponseTopic;
import foro.hub.api.domain.topico.DTOTopicoYRespuestas;
import foro.hub.api.domain.topico.TopicoService;
import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.infra.paginacion.PageResponse;
import foro.hub.api.infra.paginacion.PaginacionRequest;
import foro.hub.api.infra.security.AuthenticatedUserProvider;
import io.quarkus.panache.common.Sort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.UriInfo;
import java.net.URI;
import java.util.Set;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/topicos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("USER")
public class TopicoResource {

    private static final Set<String> CAMPOS_ORDEN_TOPICO = Set.of(
            "id", "titulo", "fechaCreacion", "status", "numRespuestas"
    );
    private static final Set<String> CAMPOS_ORDEN_RESPUESTA = Set.of(
            "id", "fechaCreacion", "solucion"
    );

    private final TopicoService topicoService;
    private final AuthenticatedUserProvider authenticatedUserProvider;

    @Inject
    public TopicoResource(TopicoService topicoService, AuthenticatedUserProvider authenticatedUserProvider) {
        this.topicoService = topicoService;
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    @POST
    public RestResponse<DTOResponseTopic> registrarTopico(
            @NotNull @Valid DTORegistroTopico dtoRegistroTopico,
            @Context UriInfo uriInfo
    ) {
        Usuario usuarioAutenticado = authenticatedUserProvider.obtenerUsuarioActual();
        DTOResponseTopic topicoRegistrado = topicoService.registrarTopico(dtoRegistroTopico, usuarioAutenticado);

        URI url = uriInfo.getBaseUriBuilder()
                .path("topicos")
                .path(String.valueOf(topicoRegistrado.id()))
                .build();

        return RestResponse.ResponseBuilder
                .create(RestResponse.Status.CREATED, topicoRegistrado)
                .location(url)
                .build();
    }

    @GET
    public RestResponse<PageResponse<DTOListadoTopico>> listadoTopicos(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("2") int size,
            @QueryParam("sort") @DefaultValue("fechaCreacion,desc") String sort
    ) {
        PaginacionRequest paginacion = PaginacionRequest.of(
                page, size, sort, "fechaCreacion", Sort.Direction.Descending, CAMPOS_ORDEN_TOPICO
        );
        return RestResponse.ok(topicoService.listar(paginacion));
    }

    @GET
    @Path("/{id}")
    public RestResponse<DTOTopicoYRespuestas> retornarDatosTopico(
            @PathParam("id") Long id,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("2") int size,
            @QueryParam("sort") @DefaultValue("solucion,desc") String sort
    ) {
        PaginacionRequest paginacion = PaginacionRequest.of(
                page, size, sort, "solucion", Sort.Direction.Descending, CAMPOS_ORDEN_RESPUESTA
        );
        return RestResponse.ok(topicoService.retornarDatosTopico(id, paginacion));
    }

    @PUT
    public RestResponse<DTOResponseTopic> actualizarTopico(
            @NotNull @Valid DTOActualizarTopico dtoActualizarTopico
    ) {
        Usuario usuarioAutenticado = authenticatedUserProvider.obtenerUsuarioActual();
        DTOResponseTopic topicoActualizado = topicoService.actualizarTopico(dtoActualizarTopico, usuarioAutenticado);
        return RestResponse.ok(topicoActualizado);
    }

    @DELETE
    @Path("/{id}")
    public RestResponse<Void> eliminarTopico(@PathParam("id") Long id) {
        Usuario usuarioAutenticado = authenticatedUserProvider.obtenerUsuarioActual();
        topicoService.eliminarTopico(id, usuarioAutenticado);
        return RestResponse.noContent();
    }
}
