package foro.hub.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import foro.hub.api.domain.curso.Curso;
import foro.hub.api.domain.curso.DTOCurso;
import foro.hub.api.domain.perfil.Perfil;
import foro.hub.api.domain.respuestas.Respuesta;
import foro.hub.api.domain.respuestas.RespuestaRepository;
import foro.hub.api.domain.topico.DTOActualizarTopico;
import foro.hub.api.domain.topico.DTORegistroTopico;
import foro.hub.api.domain.topico.TopicStatus;
import foro.hub.api.domain.topico.Topico;
import foro.hub.api.domain.topico.TopicoRepository;
import foro.hub.api.domain.topico.TopicoService;
import foro.hub.api.domain.topico.validaciones.ValidadorDeDuplicados;
import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.infra.errores.AuthorizationException;
import foro.hub.api.infra.paginacion.PaginacionRequest;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ValidationException;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TopicoServiceTest {

    @Mock
    private TopicoRepository topicoRepository;

    @Mock
    private RespuestaRepository respuestaRepository;

    @Mock
    private ValidadorDeDuplicados validadorDeDuplicados;

    private TopicoService topicoService;

    private Usuario usuarioAutor;
    private Usuario usuarioAjeno;
    private Topico topicoPrueba;
    private DTOCurso dtoCurso;

    @BeforeEach
    void setUp() {
        topicoService = new TopicoService(
                topicoRepository,
                List.of(validadorDeDuplicados),
                respuestaRepository
        );

        Perfil perfil = new Perfil("Alumno");

        usuarioAutor = new Usuario(1L, "autorPrueba", "hash", "autor@mail.com", perfil);
        usuarioAjeno = new Usuario(2L, "usuarioAjeno", "hash", "ajeno@mail.com", perfil);

        dtoCurso = new DTOCurso("Java Object Oriented", "Programacion");
        Curso curso = new Curso(dtoCurso.nombre(), dtoCurso.categoria());

        topicoPrueba = new Topico(
                10L,
                "Titulo Original",
                "Mensaje de prueba con mas de 10 caracteres",
                new Date(),
                TopicStatus.OPEN,
                usuarioAutor,
                curso,
                0
        );
    }

    @Test
    @DisplayName("Deberia registrar un topico exitosamente cuando las validaciones pasan")
    void testRegistrarTopicoExitoso() {
        var datosRegistro = new DTORegistroTopico(
                "Titulo Nuevo",
                "Mensaje extenso para cumplir validacion",
                TopicStatus.OPEN,
                dtoCurso
        );

        var response = topicoService.registrarTopico(datosRegistro, usuarioAutor);

        assertNotNull(response);
        assertEquals("Titulo Nuevo", response.titulo());
        assertEquals(1L, response.autor().id());
        verify(validadorDeDuplicados, times(1)).validar(datosRegistro);
        verify(topicoRepository, times(1)).persist(any(Topico.class));
    }

    @Test
    @DisplayName("No deberia registrar el topico si el validador lanza ValidationException por duplicado")
    void testRegistrarTopicoDuplicadoFallido() {
        var datosRegistro = new DTORegistroTopico(
                "Titulo Duplicado",
                "Mensaje duplicado existente",
                TopicStatus.OPEN,
                dtoCurso
        );

        doThrow(new ValidationException("No se puede duplicar topicos ya existentes."))
                .when(validadorDeDuplicados).validar(datosRegistro);

        assertThrows(ValidationException.class, () ->
                topicoService.registrarTopico(datosRegistro, usuarioAutor)
        );

        verify(topicoRepository, never()).persist(any(Topico.class));
    }

    @Test
    @DisplayName("Deberia actualizar el topico cuando el usuario autenticado es el autor")
    void testActualizarTopicoExitoso() {
        var datosActualizar = new DTOActualizarTopico(10L, "Titulo Editado", "Mensaje Editado Valido", TopicStatus.CLOSED);
        when(topicoRepository.findByIdOptional(10L)).thenReturn(Optional.of(topicoPrueba));

        var response = topicoService.actualizarTopico(datosActualizar, usuarioAutor);

        assertNotNull(response);
        assertEquals("Titulo Editado", topicoPrueba.getTitulo());
        assertEquals("Mensaje Editado Valido", topicoPrueba.getMensaje());
        assertEquals(TopicStatus.CLOSED, topicoPrueba.getStatus());
        verify(validadorDeDuplicados, times(1)).validar(datosActualizar);
    }

    @Test
    @DisplayName("Deberia lanzar AuthorizationException al intentar actualizar un topico de otro usuario")
    void testActualizarTopicoSinAutorizacion() {
        var datosActualizar = new DTOActualizarTopico(10L, "Titulo Editado", "Mensaje Editado", TopicStatus.OPEN);
        when(topicoRepository.findByIdOptional(10L)).thenReturn(Optional.of(topicoPrueba));

        assertThrows(AuthorizationException.class, () ->
                topicoService.actualizarTopico(datosActualizar, usuarioAjeno)
        );

        verify(validadorDeDuplicados, never()).validar(datosActualizar);
    }

    @Test
    @DisplayName("Deberia lanzar EntityNotFoundException si el ID del topico a actualizar no existe")
    void testActualizarTopicoNoEncontrado() {
        var datosActualizar = new DTOActualizarTopico(99L, "Titulo", "Mensaje Valido", TopicStatus.OPEN);
        when(topicoRepository.findByIdOptional(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                topicoService.actualizarTopico(datosActualizar, usuarioAutor)
        );
    }

    @Test
    @DisplayName("Deberia eliminar el topico correctamente cuando el usuario es el autor")
    void testEliminarTopicoExitoso() {
        when(topicoRepository.findByIdOptional(10L)).thenReturn(Optional.of(topicoPrueba));

        topicoService.eliminarTopico(10L, usuarioAutor);

        verify(topicoRepository, times(1)).delete(topicoPrueba);
    }

    @Test
    @DisplayName("Deberia lanzar AuthorizationException al intentar eliminar un topico de otro usuario")
    void testEliminarTopicoSinAutorizacion() {
        when(topicoRepository.findByIdOptional(10L)).thenReturn(Optional.of(topicoPrueba));

        assertThrows(AuthorizationException.class, () ->
                topicoService.eliminarTopico(10L, usuarioAjeno)
        );

        verify(topicoRepository, never()).delete(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("Deberia retornar el detalle del topico con sus respuestas paginadas")
    void testRetornarDatosTopicoExitoso() {
        PaginacionRequest paginacion = new PaginacionRequest(0, 2, "solucion", Sort.Direction.Descending);
        PanacheQuery<Respuesta> queryMock = mock(PanacheQuery.class);

        when(topicoRepository.findByIdOptional(10L)).thenReturn(Optional.of(topicoPrueba));
        when(respuestaRepository.findByTopicoId(eqSort(10L), any(Sort.class))).thenReturn(queryMock);
        when(queryMock.page(any(Page.class))).thenReturn(queryMock);
        when(queryMock.list()).thenReturn(List.of());
        when(queryMock.count()).thenReturn(0L);
        when(queryMock.pageCount()).thenReturn(0);

        var resultado = topicoService.retornarDatosTopico(10L, paginacion);

        assertNotNull(resultado);
        assertEquals(10L, resultado.topico().id());
        assertEquals(0, resultado.respuestas().totalElements());
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("Deberia listar los topicos paginados con el ID real del autor")
    void testListarTopicosExitoso() {
        PaginacionRequest paginacion = new PaginacionRequest(0, 2, "fechaCreacion", Sort.Direction.Descending);
        PanacheQuery<Topico> queryMock = mock(PanacheQuery.class);

        when(topicoRepository.findAll(any(Sort.class))).thenReturn(queryMock);
        when(queryMock.page(any(Page.class))).thenReturn(queryMock);
        when(queryMock.list()).thenReturn(List.of(topicoPrueba));
        when(queryMock.count()).thenReturn(1L);
        when(queryMock.pageCount()).thenReturn(1);

        var resultado = topicoService.listar(paginacion);

        assertNotNull(resultado);
        assertEquals(1, resultado.totalElements());
        assertEquals(1L, resultado.content().get(0).autor().id());
    }

    private static Long eqSort(Long id) {
        return org.mockito.ArgumentMatchers.eq(id);
    }
}
