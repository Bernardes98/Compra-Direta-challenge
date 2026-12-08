package br.com.desafio.compradireta.application.config.rabbitmq;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.rabbitmq")
public class RabbitMQProperties {

    private CompraDiretaPublicada compraDiretaPublicada = new CompraDiretaPublicada();
    private Retry retry = new Retry();

    @Getter
    @Setter
    public static class CompraDiretaPublicada {

        private String exchange;
        private String routingKey;
        private String queue;
        private String deadLetterExchange;
        private String deadLetterRoutingKey;
        private String deadLetterQueue;
    }

    @Getter
    @Setter
    public static class Retry {

        private int maxAttempts = 3;
        private long initialInterval = 1000L;
        private double multiplier = 2.0;
        private long maxInterval = 10000L;
    }
}
