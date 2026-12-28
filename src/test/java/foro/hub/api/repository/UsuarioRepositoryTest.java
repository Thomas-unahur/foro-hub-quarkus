package foro.hub.api.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.domain.usuarios.UsuarioRepository;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@QuarkusTest
class UsuarioRepositoryTest {

    @Inject
    UsuarioRepository usuarioRepository;

    @Test
    @TestTransaction
    @DisplayName("Deberia retornar el usuario cuando existe en la base de datos por login")
    void testFindByLoginExitoso() {
        inicializarDatos();

        var usuarioEncontrado = usuarioRepository.findByLogin("usuarioPrueba");

        assertTrue(usuarioEncontrado.isPresent());
        assertEquals("usuarioPrueba", usuarioEncontrado.get().getLogin());
    }

    @Test
    @TestTransaction
    @DisplayName("Deberia retornar un optional vacio si no encuentra al usuario por login")
    void testFindByLoginFallido() {
        inicializarDatos();

        var usuarioEncontrado = usuarioRepository.findByLogin("usuarioErroneo");

        assertTrue(usuarioEncontrado.isEmpty());
    }

    @Test
    @TestTransaction
    @DisplayName("Deberia retornar el usuario cuando existe en la base de datos por su email")
    void testFindByEmailExitoso() {
        inicializarDatos();

        var usuarioEncontrado = usuarioRepository.findByEmail("ricardo@gmail.com");

        assertTrue(usuarioEncontrado.isPresent());
        assertEquals("ricardo@gmail.com", usuarioEncontrado.get().getEmail());
    }

    @Test
    @TestTransaction
    @DisplayName("Deberia retornar un optional vacio si no encuentra al usuario por su email")
    void testFindByEmailFallido() {
        inicializarDatos();

        var usuarioEncontrado = usuarioRepository.findByEmail("jose@gmail.com");

        assertTrue(usuarioEncontrado.isEmpty());
    }

    private void inicializarDatos() {
        registrarUsuario("usuarioPrueba", "123456", "ricardo@gmail.com");
    }

    private Usuario registrarUsuario(String login, String clave, String email) {
        Usuario usuario = new Usuario();
        usuario.setLogin(login);
        usuario.setClave(clave);
        usuario.setEmail(email);
        usuarioRepository.persistAndFlush(usuario);
        return usuario;
    }
}
