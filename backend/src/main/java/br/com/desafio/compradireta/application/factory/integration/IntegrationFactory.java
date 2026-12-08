package br.com.desafio.compradireta.application.factory.integration;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.desafio.compradireta.adapter.gateway.integration.rabbitmq.compradireta.CompraDiretaPublicadaRabbitIntegrationImpl;
import br.com.desafio.compradireta.application.config.rabbitmq.RabbitMQProperties;
import br.com.desafio.compradireta.domain.interfaces.integration.ICompraDiretaPublicadaIntegration;

@Configuration
public class IntegrationFactory {

    @Bean
    public ICompraDiretaPublicadaIntegration compraDiretaPublicadaIntegration(RabbitTemplate rabbitTemplate,
            RabbitMQProperties rabbitMQProperties) {
        return new CompraDiretaPublicadaRabbitIntegrationImpl(rabbitTemplate,
                rabbitMQProperties.getCompraDiretaPublicada().getExchange(),
                rabbitMQProperties.getCompraDiretaPublicada().getRoutingKey());
    }
}
