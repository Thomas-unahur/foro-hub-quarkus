package foro.hub.api.controller;

import foro.hub.api.domain.usuarios.DTOAuthUsuario;
import foro.hub.api.infra.security.AuthLoginService;
import foro.hub.api.infra.security.DTOJWTToken;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/login")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@PermitAll
public class AutenticacionResource {

    private final AuthLoginService authLoginService;

    @Inject
    public AutenticacionResource(AuthLoginService authLoginService) {
        this.authLoginService = authLoginService;
    }

    @POST
    public RestResponse<DTOJWTToken> autenticarUsuario(@NotNull @Valid DTOAuthUsuario datosAutenticacionUsuario) {
        DTOJWTToken dtoJwtToken = authLoginService.autenticarUsuario(datosAutenticacionUsuario);
        return RestResponse.ok(dtoJwtToken);
    }
}
