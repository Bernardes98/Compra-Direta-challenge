package br.com.desafio.compradireta.application.factory.listener;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.desafio.compradireta.adapter.entrypoint.listener.compradireta.CompraDiretaPublicadaListener;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoUseCase;

@Configuration
public class ListenerFactory {

    @Bean
    public CompraDiretaPublicadaListener compraDiretaPublicadaListener(
            RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase) {
        return new CompraDiretaPublicadaListener(registrarNotificacoesPublicacaoUseCase);
    }
}
