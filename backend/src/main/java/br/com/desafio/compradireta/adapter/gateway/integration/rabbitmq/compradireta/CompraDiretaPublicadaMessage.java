package br.com.desafio.compradireta.adapter.gateway.integration.rabbitmq.compradireta;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Contrato (payload JSON) da mensagem trafegada no RabbitMQ quando uma compra direta é publicada.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompraDiretaPublicadaMessage {

    private Long compraDiretaId;
    private String numero;
    private List<Long> fornecedoresConvidadosIds;
    private LocalDateTime dataPublicacao;
}
