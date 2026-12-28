package foro.hub.api.domain.topico;

import foro.hub.api.domain.respuestas.DTOResponseRespuesta;
import foro.hub.api.infra.paginacion.PageResponse;

public record DTOTopicoYRespuestas(
        DTOResponseTopic topico,
        PageResponse<DTOResponseRespuesta> respuestas
) {
}
