package foro.hub.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.infra.security.TokenService;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TokenServiceTest {

    @Inject
    TokenService tokenService;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setId(42L);
        usuario.setLogin("usuario_prueba");
    }

    @Test
    @DisplayName("Deberia obtener el subject (login) correcto a partir de un token valido firmado con SmallRye JWT")
    void testGetSubjectExitoso() {
        String token = tokenService.generarToken(usuario);

        String subject = tokenService.getSubject(token);

        assertEquals("usuario_prueba", subject);
    }

    @Test
    @DisplayName("Deberia lanzar RuntimeException cuando el token recibido es null")
    void testGetSubjectTokenNull() {
        assertThrows(RuntimeException.class, () -> tokenService.getSubject(null));
    }

    @Test
    @DisplayName("Deberia lanzar una excepcion cuando el token es invalido o adulterado")
    void testGetSubjectTokenInvalido() {
        assertThrows(RuntimeException.class, () -> tokenService.getSubject("12345679ASDF.invalido.token"));
    }
}
