package br.com.desafio.compradireta.domain.usecase.compradireta.apurar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.IPropostaDataProvider;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutput;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoMaiorDescontoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoMenorPrecoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoNaoSeAplicaStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoVencedorStrategyResolver;

@ExtendWith(MockitoExtension.class)
class ApurarVencedorCompraDiretaUseCaseTest {

    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private IPropostaDataProvider propostaDataProvider;

    private ApurarVencedorCompraDiretaUseCase apurarVencedorCompraDiretaUseCase;

    @BeforeEach
    void setUp() {
        ApuracaoVencedorStrategyResolver resolver = new ApuracaoVencedorStrategyResolver(List.of(
                ApuracaoMenorPrecoStrategy.builder().build(),
                ApuracaoMaiorDescontoStrategy.builder().build(),
                ApuracaoNaoSeAplicaStrategy.builder().build()));

        apurarVencedorCompraDiretaUseCase = ApurarVencedorCompraDiretaUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .propostaDataProvider(propostaDataProvider)
                .apuracaoVencedorStrategyResolver(resolver)
                .build();
    }

    @Test
    void deveHomologarComFornecedorDeMenorValorQuandoCriterioMenorPrecoTest() {
        Fornecedor alpha = fornecedor(1L);
        Fornecedor beta = fornecedor(2L);
        CompraDireta compraDireta = compraDiretaPublicada(CriterioJulgamento.MENOR_PRECO);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(List.of(
                propostaComValor(alpha, "200.00"),
                propostaComValor(beta, "180.00")));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompraDiretaResumoOutput output = apurarVencedorCompraDiretaUseCase.executar(10L);

        ArgumentCaptor<CompraDireta> captor = ArgumentCaptor.forClass(CompraDireta.class);
        verify(compraDiretaDataProvider).salvar(captor.capture());
        assertEquals(StatusCompraDireta.HOMOLOGADA, output.getStatus());
        assertEquals(2L, captor.getValue().getFornecedorVencedor().getId());
        assertNotNull(captor.getValue().getDataHomologacao());
    }

    @Test
    void deveHomologarComFornecedorDeMaiorDescontoQuandoCriterioMaiorDescontoTest() {
        Fornecedor alpha = fornecedor(1L);
        Fornecedor beta = fornecedor(2L);
        CompraDireta compraDireta = compraDiretaPublicada(CriterioJulgamento.MAIOR_DESCONTO);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(List.of(
                propostaComDesconto(alpha, "15.00"),
                propostaComDesconto(beta, "7.50")));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        apurarVencedorCompraDiretaUseCase.executar(10L);

        ArgumentCaptor<CompraDireta> captor = ArgumentCaptor.forClass(CompraDireta.class);
        verify(compraDiretaDataProvider).salvar(captor.capture());
        assertEquals(1L, captor.getValue().getFornecedorVencedor().getId());
    }

    @Test
    void deveHomologarComUnicoFornecedorQuandoCriterioNaoSeAplicaTest() {
        Fornecedor exclusivo = fornecedor(5L);
        CompraDireta compraDireta = compraDiretaPublicada(CriterioJulgamento.NAO_SE_APLICA);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(List.of(Proposta.builder()
                .fornecedor(exclusivo)
                .prazoEntregaDias(20)
                .dataEnvio(LocalDateTime.now())
                .build()));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        apurarVencedorCompraDiretaUseCase.executar(10L);

        ArgumentCaptor<CompraDireta> captor = ArgumentCaptor.forClass(CompraDireta.class);
        verify(compraDiretaDataProvider).salvar(captor.capture());
        assertEquals(5L, captor.getValue().getFornecedorVencedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoInexigibilidadeComMaisDeUmaPropostaTest() {
        CompraDireta compraDireta = compraDiretaPublicada(CriterioJulgamento.NAO_SE_APLICA);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(List.of(
                Proposta.builder().fornecedor(fornecedor(1L)).build(),
                Proposta.builder().fornecedor(fornecedor(2L)).build()));

        assertThrows(NegocioException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));
        verify(compraDiretaDataProvider, never()).salvar(any(CompraDireta.class));
    }

    @Test
    void deveLancarNegocioExceptionQuandoCompraNaoEstaPublicadaTest() {
        CompraDireta compraDireta = compraDiretaPublicada(CriterioJulgamento.MENOR_PRECO);
        compraDireta.setStatus(StatusCompraDireta.RASCUNHO);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));

        assertThrows(NegocioException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));
    }

    @Test
    void deveLancarNegocioExceptionQuandoNaoHaPropostasTest() {
        CompraDireta compraDireta = compraDiretaPublicada(CriterioJulgamento.MENOR_PRECO);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(List.of());

        assertThrows(NegocioException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoCompraNaoExisteTest() {
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));
    }

    private CompraDireta compraDiretaPublicada(CriterioJulgamento criterioJulgamento) {
        return CompraDireta.builder()
                .id(10L)
                .numero("CD-0001/2026")
                .criterioJulgamento(criterioJulgamento)
                .status(StatusCompraDireta.PUBLICADA)
                .build();
    }

    private Fornecedor fornecedor(Long id) {
        return Fornecedor.builder().id(id).razaoSocial("Fornecedor " + id).build();
    }

    private Proposta propostaComValor(Fornecedor fornecedor, String valor) {
        return Proposta.builder()
                .fornecedor(fornecedor)
                .valorProposto(new BigDecimal(valor))
                .prazoEntregaDias(10)
                .dataEnvio(LocalDateTime.now())
                .build();
    }

    private Proposta propostaComDesconto(Fornecedor fornecedor, String percentual) {
        return Proposta.builder()
                .fornecedor(fornecedor)
                .percentualDesconto(new BigDecimal(percentual))
                .prazoEntregaDias(10)
                .dataEnvio(LocalDateTime.now())
                .build();
    }
}
