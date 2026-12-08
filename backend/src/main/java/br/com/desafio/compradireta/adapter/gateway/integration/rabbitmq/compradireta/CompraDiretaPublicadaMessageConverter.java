package br.com.desafio.compradireta.adapter.gateway.integration.rabbitmq.compradireta;

import br.com.desafio.compradireta.domain.interfaces.integration.dto.CompraDiretaPublicadaEvento;

public final class CompraDiretaPublicadaMessageConverter {

    private CompraDiretaPublicadaMessageConverter() {
    }

    public static CompraDiretaPublicadaMessage converter(CompraDiretaPublicadaEvento evento) {
        return CompraDiretaPublicadaMessage.builder()
                .compraDiretaId(evento.getCompraDiretaId())
                .numero(evento.getNumero())
                .fornecedoresConvidadosIds(evento.getFornecedoresConvidadosIds())
                .dataPublicacao(evento.getDataPublicacao())
                .build();
    }
}
