package foro.hub.api.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import foro.hub.api.domain.curso.DTOCurso;
import foro.hub.api.domain.topico.DTOActualizarTopico;
import foro.hub.api.domain.topico.DTORegistroTopico;
import foro.hub.api.domain.topico.TopicStatus;
import foro.hub.api.domain.topico.Topico;
import foro.hub.api.domain.topico.TopicoRepository;
import foro.hub.api.domain.topico.validaciones.TopicosNoDuplicados;
import jakarta.validation.ValidationException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TopicosNoDuplicadosTest {

    @Mock
    private TopicoRepository topicoRepository;

    @InjectMocks
    private TopicosNoDuplicados validador;

    @Test
    @DisplayName("Deberia rechazar el registro si ya existe un topico con mismo titulo y mensaje")
    void testValidarRegistroDuplicado() {
        Topico existente = new Topico();
        existente.setId(5L);
        when(topicoRepository.findByTituloAndMensaje("Titulo", "Mensaje extenso"))
                .thenReturn(Optional.of(existente));

        var dto = new DTORegistroTopico("Titulo", "Mensaje extenso", TopicStatus.OPEN, new DTOCurso("Java", "Back"));

        assertThrows(ValidationException.class, () -> validador.validar(dto));
    }

    @Test
    @DisplayName("Deberia rechazar la actualizacion si colisiona con otro topico distinto")
    void testValidarActualizacionColisionConOtroTopico() {
        Topico otro = new Topico();
        otro.setId(5L);
        when(topicoRepository.findByTituloAndMensaje("Titulo", "Mensaje extenso"))
                .thenReturn(Optional.of(otro));

        var dto = new DTOActualizarTopico(10L, "Titulo", "Mensaje extenso", TopicStatus.CLOSED);

        assertThrows(ValidationException.class, () -> validador.validar(dto));
    }

    @Test
    @DisplayName("Deberia permitir actualizar el estado del mismo topico sin falso positivo de duplicado")
    void testValidarActualizacionMismoTopicoPermitida() {
        Topico mismo = new Topico();
        mismo.setId(10L);
        when(topicoRepository.findByTituloAndMensaje("Titulo", "Mensaje extenso"))
                .thenReturn(Optional.of(mismo));

        var dto = new DTOActualizarTopico(10L, "Titulo", "Mensaje extenso", TopicStatus.CLOSED);

        assertDoesNotThrow(() -> validador.validar(dto));
    }
}
