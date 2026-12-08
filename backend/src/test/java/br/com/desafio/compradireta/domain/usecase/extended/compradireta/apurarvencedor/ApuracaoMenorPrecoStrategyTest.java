package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class ApuracaoMenorPrecoStrategyTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 1, 10, 10, 0);

    private ApuracaoMenorPrecoStrategy apuracaoMenorPrecoStrategy;

    @BeforeEach
    void setUp() {
        apuracaoMenorPrecoStrategy = ApuracaoMenorPrecoStrategy.builder().build();
    }

    @Test
    void deveAtenderCriterioMenorPrecoQuandoConsultadoTest() {
        assertEquals(CriterioJulgamento.MENOR_PRECO, apuracaoMenorPrecoStrategy.getCriterioJulgamento());
    }

    @Test
    void deveApurarPropostaDeMenorValorQuandoHaVariasPropostasTest() {
        Proposta alpha = proposta(1L, "150.00", AGORA);
        Proposta beta = proposta(2L, "99.90", AGORA);
        Proposta gamma = proposta(3L, "120.00", AGORA);

        Proposta vencedora = apuracaoMenorPrecoStrategy.apurar(List.of(alpha, beta, gamma));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveApurarPropostaEnviadaPrimeiroQuandoValoresEmpatadosTest() {
        Proposta enviadaDepois = proposta(1L, "100.00", AGORA.plusHours(1));
        Proposta enviadaAntes = proposta(2L, "100.00", AGORA);

        Proposta vencedora = apuracaoMenorPrecoStrategy.apurar(List.of(enviadaDepois, enviadaAntes));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoPropostaSemValorPropostoTest() {
        Proposta semValor = proposta(1L, null, AGORA);
        Proposta comValor = proposta(2L, "100.00", AGORA);

        assertThrows(NegocioException.class, () -> apuracaoMenorPrecoStrategy.apurar(List.of(semValor, comValor)));
    }

    @Test
    void deveLancarNegocioExceptionQuandoNaoHaPropostasTest() {
        assertThrows(NegocioException.class, () -> apuracaoMenorPrecoStrategy.apurar(List.of()));
    }

    private Proposta proposta(Long fornecedorId, String valorProposto, LocalDateTime dataEnvio) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).razaoSocial("Fornecedor " + fornecedorId).build())
                .valorProposto(valorProposto == null ? null : new BigDecimal(valorProposto))
                .prazoEntregaDias(10)
                .dataEnvio(dataEnvio)
                .build();
    }
}
