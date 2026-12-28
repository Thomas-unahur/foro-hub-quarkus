package foro.hub.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import foro.hub.api.domain.usuarios.DTOAuthUsuario;
import foro.hub.api.domain.usuarios.IntentosLoginService;
import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.domain.usuarios.UsuarioRepository;
import foro.hub.api.infra.errores.AuthenticationFailedException;
import foro.hub.api.infra.security.AuthLoginService;
import foro.hub.api.infra.security.TokenService;
import io.quarkus.elytron.security.common.BcryptUtil;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthLoginServiceTest {

    @Mock
    private IntentosLoginService intentosLoginService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TokenService tokenService;

    @InjectMocks
    private AuthLoginService authLoginService;

    @Test
    @DisplayName("Deberia retornar un DTOJWTToken cuando la autenticacion BCrypt es exitosa")
    void testAutenticarUsuarioExitoso() {
        var datos = new DTOAuthUsuario("usuarioValido", "Clave1234");
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setLogin("usuarioValido");
        usuario.setClave(BcryptUtil.bcryptHash("Clave1234"));

        when(intentosLoginService.estaBloqueado("usuarioValido")).thenReturn(false);
        when(usuarioRepository.findByLogin("usuarioValido")).thenReturn(Optional.of(usuario));
        when(tokenService.generarToken(usuario)).thenReturn("token_jwt_firmado");

        var resultado = authLoginService.autenticarUsuario(datos);

        assertNotNull(resultado);
        assertEquals("token_jwt_firmado", resultado.jwtToken());
        verify(intentosLoginService, times(1)).inicioDeSesionExitoso("usuarioValido");
    }

    @Test
    @DisplayName("Deberia lanzar AuthenticationFailedException si el usuario esta bloqueado")
    void testAutenticarUsuarioBloqueado() {
        var datos = new DTOAuthUsuario("usuarioValido", "Clave1234");
        when(intentosLoginService.estaBloqueado("usuarioValido")).thenReturn(true);

        assertThrows(AuthenticationFailedException.class, () -> authLoginService.autenticarUsuario(datos));
        verify(usuarioRepository, never()).findByLogin(any());
    }

    @Test
    @DisplayName("Deberia registrar el intento fallido y lanzar AuthenticationFailedException con clave incorrecta")
    void testAutenticarUsuarioCredencialesIncorrectas() {
        var datos = new DTOAuthUsuario("usuarioValido", "ClaveErronea");
        Usuario usuario = new Usuario();
        usuario.setLogin("usuarioValido");
        usuario.setClave(BcryptUtil.bcryptHash("Clave1234"));

        when(intentosLoginService.estaBloqueado("usuarioValido")).thenReturn(false);
        when(usuarioRepository.findByLogin("usuarioValido")).thenReturn(Optional.of(usuario));

        assertThrows(AuthenticationFailedException.class, () -> authLoginService.autenticarUsuario(datos));
        verify(intentosLoginService, times(1)).inicioDeSesionFallido("usuarioValido");
    }

    @Test
    @DisplayName("Deberia registrar el intento fallido y lanzar AuthenticationFailedException si el usuario no existe")
    void testAutenticarUsuarioInexistente() {
        var datos = new DTOAuthUsuario("noExiste", "Clave1234");
        when(intentosLoginService.estaBloqueado("noExiste")).thenReturn(false);
        when(usuarioRepository.findByLogin("noExiste")).thenReturn(Optional.empty());

        assertThrows(AuthenticationFailedException.class, () -> authLoginService.autenticarUsuario(datos));
        verify(intentosLoginService, times(1)).inicioDeSesionFallido("noExiste");
    }
}
