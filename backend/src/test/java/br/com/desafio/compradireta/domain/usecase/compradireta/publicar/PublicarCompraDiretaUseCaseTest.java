package br.com.desafio.compradireta.domain.usecase.compradireta.publicar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDiretaFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.integration.ICompraDiretaPublicadaIntegration;
import br.com.desafio.compradireta.domain.interfaces.integration.dto.CompraDiretaPublicadaEvento;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutput;

@ExtendWith(MockitoExtension.class)
class PublicarCompraDiretaUseCaseTest {

    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private ICompraDiretaPublicadaIntegration compraDiretaPublicadaIntegration;

    private PublicarCompraDiretaUseCase publicarCompraDiretaUseCase;

    @BeforeEach
    void setUp() {
        publicarCompraDiretaUseCase = PublicarCompraDiretaUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .compraDiretaPublicadaIntegration(compraDiretaPublicadaIntegration)
                .build();
    }

    @Test
    void devePublicarCompraDiretaQuandoCompraEmRascunhoTest() {
        Fornecedor fornecedor = Fornecedor.builder().id(1L).razaoSocial("Alpha").email("alpha@teste.com").build();
        CompraDireta compraDireta = compraDiretaEmRascunho(fornecedor);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompraDiretaResumoOutput output = publicarCompraDiretaUseCase.executar(10L);

        assertEquals(StatusCompraDireta.PUBLICADA, output.getStatus());
    }

    @Test
    void deveNotificarFornecedoresConvidadosQuandoCompraPublicadaTest() {
        Fornecedor alpha = Fornecedor.builder().id(1L).razaoSocial("Alpha").build();
        Fornecedor beta = Fornecedor.builder().id(2L).razaoSocial("Beta").build();
        CompraDireta compraDireta = compraDiretaEmRascunho(alpha, beta);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        publicarCompraDiretaUseCase.executar(10L);

        ArgumentCaptor<CompraDiretaPublicadaEvento> captor = ArgumentCaptor.forClass(CompraDiretaPublicadaEvento.class);
        verify(compraDiretaPublicadaIntegration).notificarPublicacao(captor.capture());
        assertEquals(10L, captor.getValue().getCompraDiretaId());
        assertEquals("CD-0001/2026", captor.getValue().getNumero());
        assertEquals(List.of(1L, 2L), captor.getValue().getFornecedoresConvidadosIds());
        assertNotNull(captor.getValue().getDataPublicacao());
    }

    @Test
    void deveLancarNegocioExceptionQuandoCompraNaoEstaEmRascunhoTest() {
        CompraDireta compraDireta = compraDiretaEmRascunho(Fornecedor.builder().id(1L).build());
        compraDireta.setStatus(StatusCompraDireta.PUBLICADA);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));

        assertThrows(NegocioException.class, () -> publicarCompraDiretaUseCase.executar(10L));
        verify(compraDiretaPublicadaIntegration, never()).notificarPublicacao(any());
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoCompraNaoExisteTest() {
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> publicarCompraDiretaUseCase.executar(10L));
        verify(compraDiretaPublicadaIntegration, never()).notificarPublicacao(any());
    }

    private CompraDireta compraDiretaEmRascunho(Fornecedor... fornecedores) {
        CompraDireta compraDireta = CompraDireta.builder()
                .id(10L)
                .numero("CD-0001/2026")
                .status(StatusCompraDireta.RASCUNHO)
                .build();
        compraDireta.setFornecedoresConvidados(List.of(fornecedores).stream()
                .map(fornecedor -> CompraDiretaFornecedor.builder()
                        .compraDireta(compraDireta)
                        .fornecedor(fornecedor)
                        .build())
                .toList());
        return compraDireta;
    }
}
