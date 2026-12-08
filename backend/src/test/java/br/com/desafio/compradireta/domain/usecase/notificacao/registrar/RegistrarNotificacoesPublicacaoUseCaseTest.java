package br.com.desafio.compradireta.domain.usecase.notificacao.registrar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.constant.StatusNotificacao;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDiretaFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.NotificacaoFornecedor;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.INotificacaoFornecedorDataProvider;

@ExtendWith(MockitoExtension.class)
class RegistrarNotificacoesPublicacaoUseCaseTest {

    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider;

    private RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase;

    @BeforeEach
    void setUp() {
        registrarNotificacoesPublicacaoUseCase = RegistrarNotificacoesPublicacaoUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .notificacaoFornecedorDataProvider(notificacaoFornecedorDataProvider)
                .build();
    }

    @Test
    void deveRegistrarNotificacaoParaCadaFornecedorQuandoNenhumaNotificacaoExisteTest() {
        CompraDireta compraDireta = compraDiretaPublicada(1L, 2L, 3L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(any(), any())).thenReturn(false);

        int criadas = registrarNotificacoesPublicacaoUseCase
                .executar(new RegistrarNotificacoesPublicacaoInput(10L, List.of(1L, 2L, 3L)));

        ArgumentCaptor<NotificacaoFornecedor> captor = ArgumentCaptor.forClass(NotificacaoFornecedor.class);
        verify(notificacaoFornecedorDataProvider, times(3)).salvar(captor.capture());
        assertEquals(3, criadas);
        assertEquals(List.of(1L, 2L, 3L), captor.getAllValues().stream().map(n -> n.getFornecedor().getId()).toList());
        captor.getAllValues().forEach(notificacao -> {
            assertEquals(StatusNotificacao.ENVIADA, notificacao.getStatus());
            assertEquals(10L, notificacao.getCompraDireta().getId());
        });
    }

    @Test
    void naoDeveDuplicarNotificacaoQuandoMensagemReprocessadaTest() {
        CompraDireta compraDireta = compraDiretaPublicada(1L, 2L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 1L)).thenReturn(true);
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 2L)).thenReturn(false);

        int criadas = registrarNotificacoesPublicacaoUseCase
                .executar(new RegistrarNotificacoesPublicacaoInput(10L, List.of(1L, 2L)));

        ArgumentCaptor<NotificacaoFornecedor> captor = ArgumentCaptor.forClass(NotificacaoFornecedor.class);
        verify(notificacaoFornecedorDataProvider, times(1)).salvar(captor.capture());
        assertEquals(1, criadas);
        assertEquals(2L, captor.getValue().getFornecedor().getId());
    }

    @Test
    void naoDeveRegistrarNadaQuandoTodosFornecedoresJaNotificadosTest() {
        CompraDireta compraDireta = compraDiretaPublicada(1L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 1L)).thenReturn(true);

        int criadas = registrarNotificacoesPublicacaoUseCase
                .executar(new RegistrarNotificacoesPublicacaoInput(10L, List.of(1L, 1L)));

        assertEquals(0, criadas);
        verify(notificacaoFornecedorDataProvider, never()).salvar(any());
    }

    @Test
    void deveLancarNegocioExceptionQuandoFornecedorNaoConvidadoTest() {
        CompraDireta compraDireta = compraDiretaPublicada(1L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));

        assertThrows(NegocioException.class, () -> registrarNotificacoesPublicacaoUseCase
                .executar(new RegistrarNotificacoesPublicacaoInput(10L, List.of(1L, 99L))));
        verify(notificacaoFornecedorDataProvider, never()).salvar(any());
    }

    @Test
    void deveLancarNegocioExceptionQuandoSemFornecedoresTest() {
        assertThrows(NegocioException.class, () -> registrarNotificacoesPublicacaoUseCase
                .executar(new RegistrarNotificacoesPublicacaoInput(10L, List.of())));
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoCompraNaoExisteTest() {
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> registrarNotificacoesPublicacaoUseCase
                .executar(new RegistrarNotificacoesPublicacaoInput(10L, List.of(1L))));
    }

    private CompraDireta compraDiretaPublicada(Long... fornecedoresIds) {
        CompraDireta compraDireta = CompraDireta.builder()
                .id(10L)
                .numero("CD-0001/2026")
                .status(StatusCompraDireta.PUBLICADA)
                .build();
        compraDireta.setFornecedoresConvidados(List.of(fornecedoresIds).stream()
                .map(id -> CompraDiretaFornecedor.builder()
                        .compraDireta(compraDireta)
                        .fornecedor(Fornecedor.builder().id(id).razaoSocial("Fornecedor " + id).build())
                        .build())
                .toList());
        return compraDireta;
    }
}
