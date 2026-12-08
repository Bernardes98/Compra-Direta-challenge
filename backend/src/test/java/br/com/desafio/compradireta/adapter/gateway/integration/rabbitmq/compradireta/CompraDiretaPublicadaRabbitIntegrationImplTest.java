package br.com.desafio.compradireta.adapter.gateway.integration.rabbitmq.compradireta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import br.com.desafio.compradireta.domain.interfaces.integration.dto.CompraDiretaPublicadaEvento;

@ExtendWith(MockitoExtension.class)
class CompraDiretaPublicadaRabbitIntegrationImplTest {

    private static final String EXCHANGE = "compra-direta.events";
    private static final String ROUTING_KEY = "compra-direta.publicada";

    @Mock
    private RabbitTemplate rabbitTemplate;

    private CompraDiretaPublicadaRabbitIntegrationImpl compraDiretaPublicadaRabbitIntegration;

    @BeforeEach
    void setUp() {
        compraDiretaPublicadaRabbitIntegration = new CompraDiretaPublicadaRabbitIntegrationImpl(rabbitTemplate,
                EXCHANGE, ROUTING_KEY);
    }

    @Test
    void devePublicarMensagemNaExchangeQuandoNotificarPublicacaoTest() {
        LocalDateTime dataPublicacao = LocalDateTime.of(2026, 3, 1, 9, 0);
        CompraDiretaPublicadaEvento evento = CompraDiretaPublicadaEvento.builder()
                .compraDiretaId(10L)
                .numero("CD-0001/2026")
                .fornecedoresConvidadosIds(List.of(1L, 2L, 3L))
                .dataPublicacao(dataPublicacao)
                .build();

        compraDiretaPublicadaRabbitIntegration.notificarPublicacao(evento);

        ArgumentCaptor<CompraDiretaPublicadaMessage> messageCaptor = ArgumentCaptor
                .forClass(CompraDiretaPublicadaMessage.class);
        ArgumentCaptor<MessagePostProcessor> postProcessorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate).convertAndSend(eq(EXCHANGE), eq(ROUTING_KEY), messageCaptor.capture(),
                postProcessorCaptor.capture());

        CompraDiretaPublicadaMessage message = messageCaptor.getValue();
        assertEquals(10L, message.getCompraDiretaId());
        assertEquals("CD-0001/2026", message.getNumero());
        assertEquals(List.of(1L, 2L, 3L), message.getFornecedoresConvidadosIds());
        assertEquals(dataPublicacao, message.getDataPublicacao());

        MessageProperties propriedadesOriginais = new MessageProperties();
        propriedadesOriginais.setDeliveryMode(MessageDeliveryMode.NON_PERSISTENT);
        Message mensagemAmqp = postProcessorCaptor.getValue()
                .postProcessMessage(new Message(new byte[0], propriedadesOriginais));
        assertEquals("compra-direta-publicada-10", mensagemAmqp.getMessageProperties().getMessageId());
        assertEquals(MessageDeliveryMode.PERSISTENT, mensagemAmqp.getMessageProperties().getDeliveryMode());
    }
}
