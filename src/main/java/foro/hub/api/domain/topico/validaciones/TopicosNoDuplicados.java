package foro.hub.api.domain.topico.validaciones;

import foro.hub.api.domain.topico.DTOActualizarTopico;
import foro.hub.api.domain.topico.DTORegistroTopico;
import foro.hub.api.domain.topico.TopicoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.ValidationException;
import java.util.Objects;

@ApplicationScoped
public class TopicosNoDuplicados implements ValidadorDeDuplicados {

    private final TopicoRepository repository;

    @Inject
    public TopicosNoDuplicados(TopicoRepository repository) {
        this.repository = repository;
    }

    @Override
    public void validar(DTORegistroTopico dtoRegistroTopico) {
        var topico = repository.findByTituloAndMensaje(dtoRegistroTopico.titulo(), dtoRegistroTopico.mensaje());
        if (topico.isPresent()) {
            throw new ValidationException("No se puede duplicar topicos ya existentes.");
        }
    }

    @Override
    public void validar(DTOActualizarTopico datos) {
        var topico = repository.findByTituloAndMensaje(datos.titulo(), datos.mensaje());
        if (topico.isPresent() && !Objects.equals(topico.get().getId(), datos.id())) {
            throw new ValidationException("No se puede duplicar topicos ya existentes.");
        }
    }
}
