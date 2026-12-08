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

class ApuracaoMaiorDescontoStrategyTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 1, 10, 10, 0);

    private ApuracaoMaiorDescontoStrategy apuracaoMaiorDescontoStrategy;

    @BeforeEach
    void setUp() {
        apuracaoMaiorDescontoStrategy = ApuracaoMaiorDescontoStrategy.builder().build();
    }

    @Test
    void deveAtenderCriterioMaiorDescontoQuandoConsultadoTest() {
        assertEquals(CriterioJulgamento.MAIOR_DESCONTO, apuracaoMaiorDescontoStrategy.getCriterioJulgamento());
    }

    @Test
    void deveApurarPropostaDeMaiorDescontoQuandoHaVariasPropostasTest() {
        Proposta alpha = proposta(1L, "5.00", AGORA);
        Proposta beta = proposta(2L, "12.50", AGORA);
        Proposta gamma = proposta(3L, "8.00", AGORA);

        Proposta vencedora = apuracaoMaiorDescontoStrategy.apurar(List.of(alpha, beta, gamma));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveApurarPropostaEnviadaPrimeiroQuandoDescontosEmpatadosTest() {
        Proposta enviadaDepois = proposta(1L, "10.00", AGORA.plusMinutes(30));
        Proposta enviadaAntes = proposta(2L, "10.00", AGORA);

        Proposta vencedora = apuracaoMaiorDescontoStrategy.apurar(List.of(enviadaDepois, enviadaAntes));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoPropostaSemPercentualDescontoTest() {
        Proposta semDesconto = proposta(1L, null, AGORA);
        Proposta comDesconto = proposta(2L, "10.00", AGORA);

        assertThrows(NegocioException.class,
                () -> apuracaoMaiorDescontoStrategy.apurar(List.of(semDesconto, comDesconto)));
    }

    private Proposta proposta(Long fornecedorId, String percentualDesconto, LocalDateTime dataEnvio) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).razaoSocial("Fornecedor " + fornecedorId).build())
                .percentualDesconto(percentualDesconto == null ? null : new BigDecimal(percentualDesconto))
                .prazoEntregaDias(10)
                .dataEnvio(dataEnvio)
                .build();
    }
}
