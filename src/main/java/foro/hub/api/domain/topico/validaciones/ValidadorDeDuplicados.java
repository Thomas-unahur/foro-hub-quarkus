package foro.hub.api.domain.topico.validaciones;

import foro.hub.api.domain.topico.DTOActualizarTopico;
import foro.hub.api.domain.topico.DTORegistroTopico;

public interface ValidadorDeDuplicados {

    void validar(DTORegistroTopico datos);

    void validar(DTOActualizarTopico datos);
}
