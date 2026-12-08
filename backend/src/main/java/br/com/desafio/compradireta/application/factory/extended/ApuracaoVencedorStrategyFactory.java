package br.com.desafio.compradireta.application.factory.extended;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoMaiorDescontoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoMenorPrecoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoNaoSeAplicaStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoVencedorStrategyResolver;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.IApuracaoVencedorStrategy;

/**
 * Registro das estratégias de apuração de vencedor. Para um novo critério de julgamento basta criar a
 * implementação de {@link IApuracaoVencedorStrategy} e declará-la aqui como bean: o resolver recebe todas as
 * estratégias registradas no contexto.
 */
@Configuration
public class ApuracaoVencedorStrategyFactory {

    @Bean
    public IApuracaoVencedorStrategy apuracaoMenorPrecoStrategy() {
        return ApuracaoMenorPrecoStrategy.builder().build();
    }

    @Bean
    public IApuracaoVencedorStrategy apuracaoMaiorDescontoStrategy() {
        return ApuracaoMaiorDescontoStrategy.builder().build();
    }

    @Bean
    public IApuracaoVencedorStrategy apuracaoNaoSeAplicaStrategy() {
        return ApuracaoNaoSeAplicaStrategy.builder().build();
    }

    @Bean
    public ApuracaoVencedorStrategyResolver apuracaoVencedorStrategyResolver(List<IApuracaoVencedorStrategy> estrategias) {
        return new ApuracaoVencedorStrategyResolver(estrategias);
    }
}
