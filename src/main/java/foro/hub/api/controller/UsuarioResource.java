package foro.hub.api.controller;

import foro.hub.api.domain.usuarios.DTORegistroUsuario;
import foro.hub.api.domain.usuarios.DTOResponseUsuario;
import foro.hub.api.domain.usuarios.UsuarioService;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.UriInfo;
import java.net.URI;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/usuarios")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@PermitAll
public class UsuarioResource {

    private final UsuarioService usuarioService;

    @Inject
    public UsuarioResource(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @POST
    public RestResponse<DTOResponseUsuario> registrarUsuario(
            @NotNull @Valid DTORegistroUsuario dtoRegistroUsuario,
            @Context UriInfo uriInfo
    ) {
        DTOResponseUsuario nuevoUsuario = usuarioService.registrarUsuario(dtoRegistroUsuario);
        URI url = uriInfo.getBaseUriBuilder()
                .path("usuarios")
                .path(String.valueOf(nuevoUsuario.id()))
                .build();

        return RestResponse.ResponseBuilder
                .create(RestResponse.Status.CREATED, nuevoUsuario)
                .location(url)
                .build();
    }
}
