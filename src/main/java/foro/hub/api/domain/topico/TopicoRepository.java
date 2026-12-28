package foro.hub.api.domain.topico;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.Optional;

@ApplicationScoped
public class TopicoRepository implements PanacheRepository<Topico> {

    public Optional<Topico> findByTituloAndMensaje(String titulo, String mensaje) {
        return find("titulo = ?1 and mensaje = ?2", titulo, mensaje).firstResultOptional();
    }

    @Transactional
    public int incrementarNumeroDeRespuestas(Long topicoId) {
        getEntityManager().flush();
        int filas = update("numRespuestas = numRespuestas + 1 where id = ?1", topicoId);
        getEntityManager().clear();
        return filas;
    }

    @Transactional
    public int decrementarNumeroDeRespuestas(Long topicoId) {
        getEntityManager().flush();
        int filas = update("numRespuestas = numRespuestas - 1 where id = ?1", topicoId);
        getEntityManager().clear();
        return filas;
    }
}
