package br.com.desafio.compradireta.application.config.rabbitmq;

import java.util.Map;

import org.aopalliance.aop.Advice;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;

/**
 * Topologia RabbitMQ da notificação de publicação de compra direta.
 *
 * <pre>
 * compra-direta.events (topic) --[compra-direta.publicada]--> compra-direta.publicada.notificar-fornecedores
 *                                                                   | (rejeitada após esgotar as tentativas)
 *                                                                   v
 * compra-direta.events.dlx (direct) --[...dlq]--> compra-direta.publicada.notificar-fornecedores.dlq
 * </pre>
 *
 * Falhas transitórias (ex.: banco indisponível) são retentadas com backoff exponencial. Erros de negócio não são
 * retentados: a mensagem vai direto para a DLQ, onde pode ser inspecionada e reenviada pelo painel do RabbitMQ.
 */
@Configuration
@EnableConfigurationProperties(RabbitMQProperties.class)
public class RabbitMQConfig {

    @Bean
    public TopicExchange compraDiretaExchange(RabbitMQProperties properties) {
        return new TopicExchange(properties.getCompraDiretaPublicada().getExchange(), true, false);
    }

    @Bean
    public DirectExchange compraDiretaDeadLetterExchange(RabbitMQProperties properties) {
        return new DirectExchange(properties.getCompraDiretaPublicada().getDeadLetterExchange(), true, false);
    }

    @Bean
    public Queue compraDiretaPublicadaQueue(RabbitMQProperties properties) {
        RabbitMQProperties.CompraDiretaPublicada topologia = properties.getCompraDiretaPublicada();
        return QueueBuilder.durable(topologia.getQueue())
                .deadLetterExchange(topologia.getDeadLetterExchange())
                .deadLetterRoutingKey(topologia.getDeadLetterRoutingKey())
                .build();
    }

    @Bean
    public Queue compraDiretaPublicadaDeadLetterQueue(RabbitMQProperties properties) {
        return QueueBuilder.durable(properties.getCompraDiretaPublicada().getDeadLetterQueue()).build();
    }

    @Bean
    public Binding compraDiretaPublicadaBinding(Queue compraDiretaPublicadaQueue, TopicExchange compraDiretaExchange,
            RabbitMQProperties properties) {
        return BindingBuilder.bind(compraDiretaPublicadaQueue)
                .to(compraDiretaExchange)
                .with(properties.getCompraDiretaPublicada().getRoutingKey());
    }

    @Bean
    public Binding compraDiretaPublicadaDeadLetterBinding(Queue compraDiretaPublicadaDeadLetterQueue,
            DirectExchange compraDiretaDeadLetterExchange, RabbitMQProperties properties) {
        return BindingBuilder.bind(compraDiretaPublicadaDeadLetterQueue)
                .to(compraDiretaDeadLetterExchange)
                .with(properties.getCompraDiretaPublicada().getDeadLetterRoutingKey());
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer, ConnectionFactory connectionFactory,
            RabbitMQProperties properties) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setDefaultRequeueRejected(false);
        factory.setAdviceChain(retryInterceptor(properties.getRetry()));
        return factory;
    }

    private Advice retryInterceptor(RabbitMQProperties.Retry retry) {
        Map<Class<? extends Throwable>, Boolean> excecoesRetentaveis = Map.of(
                NegocioException.class, false,
                RecursoNaoEncontradoException.class, false,
                MessageConversionException.class, false);
        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy(retry.getMaxAttempts(), excecoesRetentaveis, true, true);

        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(retry.getInitialInterval());
        backOffPolicy.setMultiplier(retry.getMultiplier());
        backOffPolicy.setMaxInterval(retry.getMaxInterval());

        return RetryInterceptorBuilder.stateless()
                .retryPolicy(retryPolicy)
                .backOffPolicy(backOffPolicy)
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build();
    }
}
