package foro.hub.api.infra.security;

import foro.hub.api.domain.usuarios.Usuario;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import io.smallrye.jwt.build.Jwt;
import io.smallrye.jwt.build.JwtSignatureException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.Set;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;

@ApplicationScoped
public class TokenService {

    private final JWTParser jwtParser;
    private final String issuer;

    @Inject
    public TokenService(
            JWTParser jwtParser,
            @ConfigProperty(name = "mp.jwt.verify.issuer", defaultValue = "foro hub") String issuer
    ) {
        this.jwtParser = jwtParser;
        this.issuer = issuer;
    }

    public String generarToken(Usuario usuario) {
        if (usuario == null || usuario.getLogin() == null) {
            throw new IllegalArgumentException("El usuario para generar el token es invalido.");
        }
        try {
            var builder = Jwt.issuer(issuer)
                    .upn(usuario.getLogin())
                    .subject(usuario.getLogin())
                    .groups(Set.of("USER"))
                    .expiresIn(Duration.ofHours(2));

            if (usuario.getId() != null) {
                builder.claim("id", usuario.getId());
            }

            return builder.sign();
        } catch (JwtSignatureException e) {
            throw new RuntimeException("Error al firmar el token JWT", e);
        }
    }

    public String getSubject(String token) {
        if (token == null || token.isBlank()) {
            throw new RuntimeException("Token JWT nulo o vacio");
        }
        try {
            JsonWebToken jwt = jwtParser.parse(token);
            if (jwt.getSubject() == null) {
                throw new RuntimeException("Verifier invalido: Subject nulo");
            }
            return jwt.getSubject();
        } catch (ParseException e) {
            throw new RuntimeException("Token JWT invalido o expirado: " + e.getMessage(), e);
        }
    }
}
