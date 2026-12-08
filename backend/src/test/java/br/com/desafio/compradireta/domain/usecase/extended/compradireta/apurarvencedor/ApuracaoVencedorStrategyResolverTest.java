package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class ApuracaoVencedorStrategyResolverTest {

    @Test
    void deveResolverEstrategiaCorrespondenteQuandoCriterioRegistradoTest() {
        ApuracaoVencedorStrategyResolver resolver = new ApuracaoVencedorStrategyResolver(List.of(
                ApuracaoMenorPrecoStrategy.builder().build(),
                ApuracaoMaiorDescontoStrategy.builder().build(),
                ApuracaoNaoSeAplicaStrategy.builder().build()));

        assertInstanceOf(ApuracaoMenorPrecoStrategy.class, resolver.resolver(CriterioJulgamento.MENOR_PRECO));
        assertInstanceOf(ApuracaoMaiorDescontoStrategy.class, resolver.resolver(CriterioJulgamento.MAIOR_DESCONTO));
        assertInstanceOf(ApuracaoNaoSeAplicaStrategy.class, resolver.resolver(CriterioJulgamento.NAO_SE_APLICA));
    }

    @Test
    void deveLancarNegocioExceptionQuandoCriterioSemEstrategiaRegistradaTest() {
        ApuracaoVencedorStrategyResolver resolver = new ApuracaoVencedorStrategyResolver(List.of(
                ApuracaoMenorPrecoStrategy.builder().build()));

        assertThrows(NegocioException.class, () -> resolver.resolver(CriterioJulgamento.MAIOR_DESCONTO));
    }

    @Test
    void deveLancarIllegalStateExceptionQuandoDuasEstrategiasParaMesmoCriterioTest() {
        List<IApuracaoVencedorStrategy> estrategias = List.of(
                ApuracaoMenorPrecoStrategy.builder().build(),
                ApuracaoMenorPrecoStrategy.builder().build());

        assertThrows(IllegalStateException.class, () -> new ApuracaoVencedorStrategyResolver(estrategias));
    }
}
