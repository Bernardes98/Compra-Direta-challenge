package br.com.desafio.compradireta.adapter.entrypoint.listener.compradireta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.adapter.gateway.integration.rabbitmq.compradireta.CompraDiretaPublicadaMessage;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoInput;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoUseCase;

@ExtendWith(MockitoExtension.class)
class CompraDiretaPublicadaListenerTest {

    @Mock
    private RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase;

    private CompraDiretaPublicadaListener compraDiretaPublicadaListener;

    @BeforeEach
    void setUp() {
        compraDiretaPublicadaListener = new CompraDiretaPublicadaListener(registrarNotificacoesPublicacaoUseCase);
    }

    @Test
    void deveRegistrarNotificacoesQuandoMensagemRecebidaTest() {
        CompraDiretaPublicadaMessage message = CompraDiretaPublicadaMessage.builder()
                .compraDiretaId(10L)
                .numero("CD-0001/2026")
                .fornecedoresConvidadosIds(List.of(1L, 2L, 3L))
                .build();
        when(registrarNotificacoesPublicacaoUseCase.executar(any())).thenReturn(3);

        compraDiretaPublicadaListener.receber(message);

        ArgumentCaptor<RegistrarNotificacoesPublicacaoInput> captor = ArgumentCaptor
                .forClass(RegistrarNotificacoesPublicacaoInput.class);
        verify(registrarNotificacoesPublicacaoUseCase).executar(captor.capture());
        assertEquals(10L, captor.getValue().getCompraDiretaId());
        assertEquals(List.of(1L, 2L, 3L), captor.getValue().getFornecedoresIds());
    }

    @Test
    void devePropagarExcecaoQuandoUseCaseFalhaTest() {
        CompraDiretaPublicadaMessage message = CompraDiretaPublicadaMessage.builder()
                .compraDiretaId(99L)
                .numero("CD-0099/2026")
                .fornecedoresConvidadosIds(List.of(1L))
                .build();
        when(registrarNotificacoesPublicacaoUseCase.executar(any()))
                .thenThrow(new RecursoNaoEncontradoException("Compra direta não encontrada"));

        assertThrows(RecursoNaoEncontradoException.class, () -> compraDiretaPublicadaListener.receber(message));
    }
}
