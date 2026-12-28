package foro.hub.api.domain.respuestas;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
public class RespuestaRepository implements PanacheRepository<Respuesta> {

    public PanacheQuery<Respuesta> findByTopicoId(Long topicoId, Sort sort) {
        return find("topico.id", sort, topicoId);
    }

    public Optional<Respuesta> findByMensaje(String mensaje) {
        return find("mensaje", mensaje).firstResultOptional();
    }
}
