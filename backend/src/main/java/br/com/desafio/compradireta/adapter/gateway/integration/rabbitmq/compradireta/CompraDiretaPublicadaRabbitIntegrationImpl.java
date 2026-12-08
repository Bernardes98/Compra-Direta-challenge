package br.com.desafio.compradireta.adapter.gateway.integration.rabbitmq.compradireta;

import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import br.com.desafio.compradireta.domain.interfaces.integration.ICompraDiretaPublicadaIntegration;
import br.com.desafio.compradireta.domain.interfaces.integration.dto.CompraDiretaPublicadaEvento;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CompraDiretaPublicadaRabbitIntegrationImpl implements ICompraDiretaPublicadaIntegration {

    private static final String PREFIXO_MESSAGE_ID = "compra-direta-publicada-";

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;

    public CompraDiretaPublicadaRabbitIntegrationImpl(RabbitTemplate rabbitTemplate, String exchange, String routingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    @Override
    public void notificarPublicacao(CompraDiretaPublicadaEvento evento) {
        CompraDiretaPublicadaMessage message = CompraDiretaPublicadaMessageConverter.converter(evento);

        rabbitTemplate.convertAndSend(exchange, routingKey, message, mensagem -> {
            mensagem.getMessageProperties().setMessageId(PREFIXO_MESSAGE_ID + evento.getCompraDiretaId());
            mensagem.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            return mensagem;
        });

        log.info("Publicação da compra direta {} enviada para notificação de {} fornecedor(es)",
                evento.getNumero(), evento.getFornecedoresConvidadosIds().size());
    }
}
