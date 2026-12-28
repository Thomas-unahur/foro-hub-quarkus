package foro.hub.api.infra.security;

import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.domain.usuarios.UsuarioRepository;
import foro.hub.api.infra.errores.AuthenticationFailedException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;

@ApplicationScoped
public class AuthenticatedUserProvider {

    private final JsonWebToken jwt;
    private final UsuarioRepository usuarioRepository;

    @Inject
    public AuthenticatedUserProvider(JsonWebToken jwt, UsuarioRepository usuarioRepository) {
        this.jwt = jwt;
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario obtenerUsuarioActual() {
        String subject = jwt != null ? jwt.getSubject() : null;
        if (subject == null || subject.isBlank()) {
            throw new AuthenticationFailedException("Token JWT sin identidad de usuario valida.");
        }
        return usuarioRepository.findByLogin(subject)
                .orElseThrow(() -> new AuthenticationFailedException("El usuario autenticado no existe."));
    }
}
