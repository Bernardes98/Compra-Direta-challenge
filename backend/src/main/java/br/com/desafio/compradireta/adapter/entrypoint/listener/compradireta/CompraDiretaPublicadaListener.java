package br.com.desafio.compradireta.adapter.entrypoint.listener.compradireta;

import org.springframework.amqp.rabbit.annotation.RabbitListener;

import br.com.desafio.compradireta.adapter.gateway.integration.rabbitmq.compradireta.CompraDiretaPublicadaMessage;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoInput;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoUseCase;
import lombok.extern.slf4j.Slf4j;

/**
 * Consumidor da fila de compras diretas publicadas: registra a notificação de cada fornecedor convidado.
 * Retentativas e envio para a DLQ são tratados pelo container factory configurado em {@code RabbitMQConfig}.
 */
@Slf4j
public class CompraDiretaPublicadaListener {

    private final RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase;

    public CompraDiretaPublicadaListener(RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase) {
        this.registrarNotificacoesPublicacaoUseCase = registrarNotificacoesPublicacaoUseCase;
    }

    @RabbitListener(queues = "${app.rabbitmq.compra-direta-publicada.queue}")
    public void receber(CompraDiretaPublicadaMessage message) {
        log.info("Mensagem de publicação recebida para a compra direta {}", message.getNumero());

        int notificacoesCriadas = registrarNotificacoesPublicacaoUseCase.executar(
                new RegistrarNotificacoesPublicacaoInput(message.getCompraDiretaId(),
                        message.getFornecedoresConvidadosIds()));

        log.info("{} notificação(ões) registrada(s) para a compra direta {}", notificacoesCriadas, message.getNumero());
    }
}
