package foro.hub.api.infra.security;

import foro.hub.api.domain.usuarios.DTOAuthUsuario;
import foro.hub.api.domain.usuarios.IntentosLoginService;
import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.domain.usuarios.UsuarioRepository;
import foro.hub.api.infra.errores.AuthenticationFailedException;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class AuthLoginService {

    private final IntentosLoginService intentosLoginService;
    private final UsuarioRepository usuarioRepository;
    private final TokenService tokenService;

    @Inject
    public AuthLoginService(
            IntentosLoginService intentosLoginService,
            UsuarioRepository usuarioRepository,
            TokenService tokenService
    ) {
        this.intentosLoginService = intentosLoginService;
        this.usuarioRepository = usuarioRepository;
        this.tokenService = tokenService;
    }

    public DTOJWTToken autenticarUsuario(DTOAuthUsuario datosAutenticacionUsuario) {
        String key = datosAutenticacionUsuario.login();

        if (intentosLoginService.estaBloqueado(key)) {
            throw new AuthenticationFailedException("Se han superado la cantidad de intentos permitidos.");
        }

        Usuario usuario = usuarioRepository.findByLogin(datosAutenticacionUsuario.login())
                .orElseGet(() -> {
                    intentosLoginService.inicioDeSesionFallido(key);
                    throw new AuthenticationFailedException("Intento de autenticacion fallido, razón: Usuario o credenciales invalidas");
                });

        boolean claveValida;
        try {
            claveValida = BcryptUtil.matches(datosAutenticacionUsuario.clave(), usuario.getClave());
        } catch (RuntimeException e) {
            claveValida = false;
        }

        if (!claveValida) {
            intentosLoginService.inicioDeSesionFallido(key);
            throw new AuthenticationFailedException("Intento de autenticacion fallido, razón: Credenciales invalidas");
        }

        intentosLoginService.inicioDeSesionExitoso(key);
        String jwtToken = tokenService.generarToken(usuario);
        return new DTOJWTToken(jwtToken);
    }
}
