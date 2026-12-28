package foro.hub.api.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import foro.hub.api.domain.curso.Curso;
import foro.hub.api.domain.topico.TopicStatus;
import foro.hub.api.domain.topico.Topico;
import foro.hub.api.domain.topico.TopicoRepository;
import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.domain.usuarios.UsuarioRepository;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.Date;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TopicoRepositoryTest {

    @Inject
    TopicoRepository topicoRepository;

    @Inject
    UsuarioRepository usuarioRepository;

    @Test
    @TestTransaction
    @DisplayName("Deberia retornar el topico si existe en la base de datos")
    void testFindByIdExitoso() {
        Topico topicoPrueba = crearTopicoBase();

        var topicoEncontrado = topicoRepository.findByIdOptional(topicoPrueba.getId());

        assertFalse(topicoEncontrado.isEmpty());
        assertEquals("Pensadores", topicoEncontrado.get().getTitulo());
    }

    @Test
    @TestTransaction
    @DisplayName("Deberia retornar un optional vacio si el topico no existe en la base de datos")
    void testFindByIdFallido() {
        Topico topicoPrueba = crearTopicoBase();

        var topicoEncontrado = topicoRepository.findByIdOptional(topicoPrueba.getId() + 999);

        assertTrue(topicoEncontrado.isEmpty());
    }

    @Test
    @TestTransaction
    @DisplayName("Deberia retornar el topico si existe en la base de datos por su titulo y contenido")
    void testFindByTituloAndMensajeExitoso() {
        crearTopicoBase();

        var topicoEncontrado = topicoRepository.findByTituloAndMensaje(
                "Pensadores",
                "Que pasa cuando dejamos de pensar en lo importante? Podemos analizarlo desde diferentes perspectivas, empezando por....etc."
        );

        assertTrue(topicoEncontrado.isPresent());
        assertEquals("Pensadores", topicoEncontrado.get().getTitulo());
    }

    @Test
    @TestTransaction
    @DisplayName("Deberia retornar un optional vacio si el topico no existe por su titulo y contenido")
    void testFindByTituloAndMensajeFallido() {
        crearTopicoBase();

        var topicoEncontrado = topicoRepository.findByTituloAndMensaje(
                "Pensadores",
                "Que pasa cuando dejamos de pensar en lo importante? Podemos analizarlo desde diferentes perspectivas."
        );

        assertTrue(topicoEncontrado.isEmpty());
    }

    @Test
    @TestTransaction
    @DisplayName("Deberia incrementar correctamente el numero de respuestas del topico")
    void testIncrementarNumeroDeRespuestasExitoso() {
        Topico topicoPrueba = crearTopicoBase();
        Long idBuscado = topicoPrueba.getId();

        int filasAfectadas = topicoRepository.incrementarNumeroDeRespuestas(idBuscado);
        var topicoEncontrado = topicoRepository.findByIdOptional(idBuscado);

        assertTrue(topicoEncontrado.isPresent());
        assertEquals(1, filasAfectadas);
        assertEquals(1, topicoEncontrado.get().getNumRespuestas());
    }

    @Test
    @TestTransaction
    @DisplayName("La cantidad de filas afectadas deberia ser 0 al incrementar si el topico no existe")
    void testIncrementarNumeroDeRespuestasFallido() {
        Topico topicoPrueba = crearTopicoBase();

        int filasAfectadas = topicoRepository.incrementarNumeroDeRespuestas(topicoPrueba.getId() + 999);

        assertEquals(0, filasAfectadas);
    }

    @Test
    @TestTransaction
    @DisplayName("Deberia decrementar correctamente el numero de respuestas del topico")
    void testDecrementarNumeroDeRespuestasExitoso() {
        Topico topicoPrueba = crearTopicoBase();
        Long idBuscado = topicoPrueba.getId();
        topicoRepository.incrementarNumeroDeRespuestas(idBuscado);

        int filasAfectadas = topicoRepository.decrementarNumeroDeRespuestas(idBuscado);
        var topicoEncontrado = topicoRepository.findByIdOptional(idBuscado);

        assertTrue(topicoEncontrado.isPresent());
        assertEquals(1, filasAfectadas);
        assertEquals(0, topicoEncontrado.get().getNumRespuestas());
    }

    @Test
    @TestTransaction
    @DisplayName("La cantidad de filas afectadas deberia ser 0 al decrementar si el topico no existe")
    void testDecrementarNumeroDeRespuestasFallido() {
        Topico topicoPrueba = crearTopicoBase();

        int filasAfectadas = topicoRepository.decrementarNumeroDeRespuestas(topicoPrueba.getId() + 999);

        assertEquals(0, filasAfectadas);
    }

    private Topico crearTopicoBase() {
        Usuario usuarioPrueba = registrarUsuario("usuarioPrueba", "123456", "ricardo@gmail.com");
        Curso cursoPrueba = new Curso("Programacion Java", "Objetos 2");
        return registrarTopico(
                "Pensadores",
                "Que pasa cuando dejamos de pensar en lo importante? Podemos analizarlo desde diferentes perspectivas, empezando por....etc.",
                new Date(),
                TopicStatus.OPEN,
                cursoPrueba,
                usuarioPrueba
        );
    }

    private Usuario registrarUsuario(String login, String clave, String email) {
        Usuario usuario = new Usuario();
        usuario.setLogin(login);
        usuario.setClave(clave);
        usuario.setEmail(email);
        usuarioRepository.persistAndFlush(usuario);
        return usuario;
    }

    private Topico registrarTopico(String titulo, String mensaje, Date fechaCreacion,
                                   TopicStatus status, Curso curso, Usuario autor) {
        Topico topico = new Topico();
        topico.setTitulo(titulo);
        topico.setMensaje(mensaje);
        topico.setFechaCreacion(fechaCreacion);
        topico.setStatus(status);
        topico.setAutor(autor);
        topico.setCurso(curso);
        topico.setNumRespuestas(0);
        topicoRepository.persistAndFlush(topico);
        return topico;
    }
}
