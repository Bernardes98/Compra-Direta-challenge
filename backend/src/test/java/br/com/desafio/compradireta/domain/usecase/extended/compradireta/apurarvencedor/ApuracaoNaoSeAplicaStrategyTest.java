package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class ApuracaoNaoSeAplicaStrategyTest {

    private ApuracaoNaoSeAplicaStrategy apuracaoNaoSeAplicaStrategy;

    @BeforeEach
    void setUp() {
        apuracaoNaoSeAplicaStrategy = ApuracaoNaoSeAplicaStrategy.builder().build();
    }

    @Test
    void deveAtenderCriterioNaoSeAplicaQuandoConsultadoTest() {
        assertEquals(CriterioJulgamento.NAO_SE_APLICA, apuracaoNaoSeAplicaStrategy.getCriterioJulgamento());
    }

    @Test
    void deveApurarUnicaPropostaQuandoExisteExatamenteUmaPropostaTest() {
        Proposta unica = proposta(1L);

        Proposta vencedora = apuracaoNaoSeAplicaStrategy.apurar(List.of(unica));

        assertSame(unica, vencedora);
    }

    @Test
    void deveLancarNegocioExceptionQuandoExisteMaisDeUmaPropostaTest() {
        assertThrows(NegocioException.class,
                () -> apuracaoNaoSeAplicaStrategy.apurar(List.of(proposta(1L), proposta(2L))));
    }

    @Test
    void deveLancarNegocioExceptionQuandoNaoExistePropostaTest() {
        assertThrows(NegocioException.class, () -> apuracaoNaoSeAplicaStrategy.apurar(List.of()));
    }

    private Proposta proposta(Long fornecedorId) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).build())
                .prazoEntregaDias(30)
                .build();
    }
}
