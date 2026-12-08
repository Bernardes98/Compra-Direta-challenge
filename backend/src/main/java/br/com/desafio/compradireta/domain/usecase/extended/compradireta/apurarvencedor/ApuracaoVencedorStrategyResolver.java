package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.exception.NegocioException;

/**
 * Indexa as estratégias disponíveis pelo critério de julgamento que cada uma atende. Uma nova estratégia passa a
 * ser usada apenas por estar registrada; nenhum código de decisão precisa ser alterado.
 */
public class ApuracaoVencedorStrategyResolver {

    private final Map<CriterioJulgamento, IApuracaoVencedorStrategy> estrategias = new EnumMap<>(CriterioJulgamento.class);

    public ApuracaoVencedorStrategyResolver(List<IApuracaoVencedorStrategy> estrategias) {
        estrategias.forEach(this::registrar);
    }

    public IApuracaoVencedorStrategy resolver(CriterioJulgamento criterioJulgamento) {
        IApuracaoVencedorStrategy estrategia = estrategias.get(criterioJulgamento);
        if (estrategia == null) {
            throw new NegocioException("Não há estratégia de apuração de vencedor para o critério " + criterioJulgamento);
        }
        return estrategia;
    }

    private void registrar(IApuracaoVencedorStrategy estrategia) {
        IApuracaoVencedorStrategy existente = estrategias.putIfAbsent(estrategia.getCriterioJulgamento(), estrategia);
        if (existente != null) {
            throw new IllegalStateException("Mais de uma estratégia de apuração registrada para o critério "
                    + estrategia.getCriterioJulgamento());
        }
    }
}
