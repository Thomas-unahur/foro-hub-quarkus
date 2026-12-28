package foro.hub.api.domain.perfil;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
public class PerfilRepository implements PanacheRepository<Perfil> {

    public Optional<Perfil> findByNombre(String nombre) {
        return find("nombre", nombre).firstResultOptional();
    }
}
