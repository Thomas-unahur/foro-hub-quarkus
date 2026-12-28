package foro.hub.api.domain.topico;

import foro.hub.api.domain.respuestas.DTOResponseRespuesta;
import foro.hub.api.domain.respuestas.Respuesta;
import foro.hub.api.domain.respuestas.RespuestaRepository;
import foro.hub.api.domain.topico.validaciones.ValidadorDeDuplicados;
import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.infra.errores.AuthorizationException;
import foro.hub.api.infra.paginacion.PageResponse;
import foro.hub.api.infra.paginacion.PaginacionRequest;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
@Transactional
public class TopicoService {

    private final TopicoRepository topicoRepository;
    private final Iterable<ValidadorDeDuplicados> validadores;
    private final RespuestaRepository respuestaRepository;

    @Inject
    public TopicoService(
            TopicoRepository topicoRepository,
            Instance<ValidadorDeDuplicados> validadoresInstance,
            RespuestaRepository respuestaRepository
    ) {
        this(topicoRepository, (Iterable<ValidadorDeDuplicados>) validadoresInstance, respuestaRepository);
    }

    public TopicoService(
            TopicoRepository topicoRepository,
            Iterable<ValidadorDeDuplicados> validadores,
            RespuestaRepository respuestaRepository
    ) {
        this.topicoRepository = topicoRepository;
        this.validadores = validadores;
        this.respuestaRepository = respuestaRepository;
    }

    public DTOResponseTopic registrarTopico(DTORegistroTopico datos, Usuario usuarioAutenticado) {
        Topico topico = new Topico(datos);
        topico.setAutor(usuarioAutenticado);

        validadores.forEach(v -> v.validar(datos));
        topicoRepository.persist(topico);

        return new DTOResponseTopic(topico);
    }

    public DTOResponseTopic actualizarTopico(DTOActualizarTopico datos, Usuario usuarioAutenticado) {
        Topico topico = topicoRepository.findByIdOptional(datos.id())
                .orElseThrow(() -> new EntityNotFoundException("Tópico no encontrado"));

        validarAutoria(topico, usuarioAutenticado, "No estas autorizado a realizar esta accion");
        validadores.forEach(v -> v.validar(datos));

        topico.actualizarDatos(datos);

        return new DTOResponseTopic(topico);
    }

    public void eliminarTopico(Long id, Usuario usuarioAutenticado) {
        Topico topico = topicoRepository.findByIdOptional(id)
                .orElseThrow(() -> new EntityNotFoundException("Tópico no encontrado"));

        validarAutoria(topico, usuarioAutenticado, "No estas autorizado a realizar esta accion");
        topicoRepository.delete(topico);
    }

    public DTOTopicoYRespuestas retornarDatosTopico(Long id, PaginacionRequest paginacion) {
        Topico topico = topicoRepository.findByIdOptional(id)
                .orElseThrow(() -> new EntityNotFoundException("Tópico no encontrado"));

        DTOResponseTopic dtoResponseTopic = new DTOResponseTopic(topico);

        Sort sort = Sort.by(paginacion.sortField(), paginacion.direction());
        PanacheQuery<Respuesta> queryRespuestas = respuestaRepository
                .findByTopicoId(id, sort)
                .page(Page.of(paginacion.page(), paginacion.size()));

        List<DTOResponseRespuesta> respuestas = queryRespuestas.list().stream()
                .map(DTOResponseRespuesta::new)
                .toList();

        PageResponse<DTOResponseRespuesta> paginaRespuestas = PageResponse.of(
                respuestas,
                paginacion.page(),
                paginacion.size(),
                queryRespuestas.count(),
                queryRespuestas.pageCount()
        );

        return new DTOTopicoYRespuestas(dtoResponseTopic, paginaRespuestas);
    }

    public PageResponse<DTOListadoTopico> listar(PaginacionRequest paginacion) {
        Sort sort = Sort.by(paginacion.sortField(), paginacion.direction());
        PanacheQuery<Topico> queryTopicos = topicoRepository
                .findAll(sort)
                .page(Page.of(paginacion.page(), paginacion.size()));

        List<DTOListadoTopico> listado = queryTopicos.list().stream()
                .map(DTOListadoTopico::new)
                .toList();

        return PageResponse.of(
                listado,
                paginacion.page(),
                paginacion.size(),
                queryTopicos.count(),
                queryTopicos.pageCount()
        );
    }

    private void validarAutoria(Topico topico, Usuario usuarioAutenticado, String mensajeDeError) {
        if (!topico.getAutor().getId().equals(usuarioAutenticado.getId())) {
            throw new AuthorizationException(mensajeDeError);
        }
    }
}
