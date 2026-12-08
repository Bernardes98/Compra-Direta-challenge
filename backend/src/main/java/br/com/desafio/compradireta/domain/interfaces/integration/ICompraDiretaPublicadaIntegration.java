package br.com.desafio.compradireta.domain.interfaces.integration;

import br.com.desafio.compradireta.domain.interfaces.integration.dto.CompraDiretaPublicadaEvento;

/**
 * Porta de saída usada pelo domínio para avisar que uma compra direta foi publicada. O domínio não conhece o
 * mecanismo de transporte (a implementação atual publica uma mensagem no RabbitMQ).
 */
public interface ICompraDiretaPublicadaIntegration {

    void notificarPublicacao(CompraDiretaPublicadaEvento evento);
}
