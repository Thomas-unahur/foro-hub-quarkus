package foro.hub.api.domain.usuarios;

import foro.hub.api.domain.perfil.Perfil;
import foro.hub.api.domain.perfil.PerfilRepository;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.ValidationException;

@ApplicationScoped
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;

    @Inject
    public UsuarioService(UsuarioRepository usuarioRepository, PerfilRepository perfilRepository) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
    }

    @Transactional
    public DTOResponseUsuario registrarUsuario(DTORegistroUsuario dtoRegistroUsuario) {
        if (usuarioRepository.findByEmail(dtoRegistroUsuario.email()).isPresent()) {
            throw new ValidationException("El email ingresado ya se encuentra registrado");
        }

        if (usuarioRepository.findByLogin(dtoRegistroUsuario.login()).isPresent()) {
            throw new ValidationException("El usuario ingresado ya existe");
        }

        if (perfilRepository.findByNombre(dtoRegistroUsuario.nombrePerfil()).isPresent()) {
            throw new ValidationException("El nombre de perfil ya esta en uso");
        }

        Usuario nuevoUsuario = new Usuario(
                dtoRegistroUsuario.login(),
                BcryptUtil.bcryptHash(dtoRegistroUsuario.clave()),
                dtoRegistroUsuario.email(),
                new Perfil(dtoRegistroUsuario.nombrePerfil())
        );

        usuarioRepository.persist(nuevoUsuario);

        return new DTOResponseUsuario(nuevoUsuario);
    }
}
